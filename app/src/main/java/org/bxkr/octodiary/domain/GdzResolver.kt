package org.bxkr.octodiary.domain

import android.content.Context
import androidx.annotation.Keep
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Request
import org.bxkr.octodiary.LocalNotesStore
import org.bxkr.octodiary.models.profile.Children
import org.bxkr.octodiary.network.NetworkService
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

@Keep
enum class GdzSearchProvider(val labelRu: String) {
    YANDEX_GDZ("GDZ.ru напрямую"),
    GOOGLE_GDZ("GDZ.ru напрямую"),
    GDZ_CATALOG("Каталог GDZ.ru");

    companion object {
        fun fromId(id: String?): GdzSearchProvider {
            if (id.isNullOrBlank()) return GDZ_CATALOG
            return values().firstOrNull { it.name.equals(id.trim(), ignoreCase = true) } ?: GDZ_CATALOG
        }
    }
}

enum class GdzTaskKind(val prefixRu: String) {
    EXERCISE("№"),
    PAGE("стр."),
    PARAGRAPH("§")
}

data class GdzTaskRef(
    val kind: GdzTaskKind,
    val number: String,
    val queryTermRu: String,
    val pillLabel: String
)

@Keep
data class GdzBookOption(
    val path: String,
    val title: String,
    val isSupplemental: Boolean
)

data class GdzFetchedPage(
    val finalPath: String,
    val html: String
)

data class GdzHomeworkMatch(
    val canonicalSubject: String,
    val gdzSubjectSlug: String,
    val grade: Int?,
    val savedAuthor: String?,
    val savedBookPath: String?,
    val savedBookTitle: String?,
    val tasks: List<GdzTaskRef>,
    val catalogUrl: String,
    val preferWorkbook: Boolean = false,
    val partHint: Int? = null
)

object GdzResolver {

    private val GRADE_PREFIX_REGEX = Regex("""^\s*(\d{1,2})""")
    private val GRADE_ANY_REGEX = Regex("""(?iu)\b(1[01]|[1-9])\s*(?:класс|кл\.?|[а-яА-Яa-zA-Z])\b""")

    private val EXCLUDED_SUBJECT_TOKENS = listOf(
        "физкультур",
        "физическая культ",
        "музык",
        "изобразительн",
        "технолог",
        "разговоры о важном",
        "орксэ",
        "основы религиоз",
        "обж",
        "основы безопасности",
        "хореограф",
        "ритмик",
        "проектная деятельн"
    )

    private val SUPPLEMENTAL_BOOK_TOKENS = listOf(
        "рабочая тетрадь",
        "тетрадь",
        "workbook",
        "контрольные",
        "самостоятельные",
        "дидактические",
        "проверочные",
        "тесты",
        "тренажер",
        "тренажёр",
        "контурные карты",
        "атлас",
        "методическое пособие"
    )

    private val WORKBOOK_HINT_REGEX = Regex("""(?iu)(?:(?<![а-яёa-z])рт(?![а-яёa-z])|р\.т\.|рабоч(?:ая|ую|ей)\s+тетрад|(?<![a-z])wb(?![a-z])|(?<![a-z])workbook(?![a-z]))""")
    private val PART_HINT_BEFORE_REGEX = Regex("""(?iu)(?:част[ьи]|ч\.?|part)\s*([1-4])(?![а-яёa-z0-9])""")
    private val PART_HINT_AFTER_REGEX = Regex("""(?iu)(?<![0-9])([1-4])\s*(?:часть|ч\.)""")

    // Supports: "№ 412", "№ 14.3", "№ 412-415", "№ 412, 415", "№ 412 и 415", "№ 412а", "упр. 412(а,б)"
    private val EXERCISE_PREFIX_REGEX = Regex(
        """(?iu)(?:№+|номер(?:а|ов)?|упр(?:ажнени[еяй])?\.?|зад(?:ач[аи]|ани[еяй])?\.?|ex\.?|task)\s*([0-9]{1,4}(?:\.[0-9]{1,3})?[а-яa-z]?(?:\s*\([а-яa-z,\s]+\))?(?:\s*(?:[-–—]|[,;]|(?<![а-яёa-z])и(?![а-яёa-z]))\s*[0-9]{1,4}(?:\.[0-9]{1,3})?[а-яa-z]?(?:\s*\([а-яa-z,\s]+\))?)*)"""
    )
    private val PAGE_PREFIX_REGEX = Regex(
        """(?iu)(?:стр(?:аниц[аы])?\.?|(?:^|[\s,(])с\.|(?:^|[\s,(])p\.)\s*([0-9]{1,4}(?:\s*(?:[-–—]|[,;]|(?<![а-яёa-z])и(?![а-яёa-z]))\s*[0-9]{1,4})*)"""
    )
    private val PARAGRAPH_PREFIX_REGEX = Regex(
        """(?iu)(?:§+|пар(?:аграф)?\.?|(?:^|[\s,(])п\.)\s*([0-9]{1,3}(?:\.[0-9]{1,3})?(?:\s*(?:[-–—]|[,;]|(?<![а-яёa-z])и(?![а-яёa-z]))\s*[0-9]{1,3}(?:\.[0-9]{1,3})?)*)"""
    )
    private val STANDALONE_NUMBER_REGEX = Regex("""\b(\d{1,4})\b""")
    private val COUNT_UNIT_FOLLOW_REGEX = Regex(
        """(?iu)^\s*(?:слов|слово|предложен|задач|задани|уравнен|пример|строк|минут|мин\.|час|част|вариант|глав|раз|балл|класс|кл\.|тест|вопрос|абзац|страниц|лет|год|г\.)"""
    )
    private val DATE_OR_TIME_FOLLOW_REGEX = Regex("""^\s*(?:[./:]\s*\d{1,2}|\s*(?:янв|фев|мар|апр|ма[йя]|июн|июл|авг|сен|окт|ноя|дек))""", RegexOption.IGNORE_CASE)
    private val DATE_BEFORE_HINT_REGEX = Regex("""(?iu)(?:до|на|от)\s+$""")

    private val ANCHOR_TAG_REGEX = Regex("""<a\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val HREF_ATTR_REGEX = Regex("""href\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val TITLE_ATTR_REGEX = Regex("""title\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val CLASS_ATTR_REGEX = Regex("""class\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val BOOK_PATH_VALID_REGEX = Regex("""^/class-(?:1[01]|[1-9])/[a-z0-9_-]+/[a-z0-9_-]+/$""", RegexOption.IGNORE_CASE)
    private val ANY_BOOK_HREF_PREFIX_REGEX = Regex("""^(/class-(?:1[01]|[1-9])/[a-z0-9_-]+/[a-z0-9_-]+/)""", RegexOption.IGNORE_CASE)
    private val CHAPTER_EXERCISE_REGEX = Regex(
        """^(\d+)-(?:prt|ch|chapter|par|p|part|glava|section|v|u|r)-(\d+)$""",
        RegexOption.IGNORE_CASE
    )
    private val PAGE_COMPOSITE_REGEX = Regex("""^\d+-(?:page|s)-(\d+)$""", RegexOption.IGNORE_CASE)

    fun resolveStudentGrade(child: Children?, overrideGrade: Int = 0): Int? {
        if (overrideGrade in 1..11) return overrideGrade
        if (child == null) return null
        val level = child.classLevelId.toInt()
        if (level in 1..11) return level
        return parseGradeFromClassName(child.className)
    }

    fun parseGradeFromClassName(className: String?): Int? {
        val raw = className?.trim().orEmpty()
        if (raw.isBlank()) return null
        val prefix = GRADE_PREFIX_REGEX.find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (prefix != null && prefix in 1..11) return prefix
        val any = GRADE_ANY_REGEX.find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
        return any?.takeIf { it in 1..11 }
    }

    /**
     * Maps Russian school subjects and common abbreviations to exact verified `gdz.ru` URL slugs.
     */
    fun mapSubjectToGdz(rawSubject: String?): Pair<String, String>? {
        val raw = rawSubject?.trim().orEmpty()
        if (raw.isBlank()) return null
        val lower = raw.lowercase()
        if (lower == "изо" || lower == "труд" || EXCLUDED_SUBJECT_TOKENS.any { it in lower }) {
            return null
        }

        return when {
            "алгебр" in lower -> "Алгебра" to "algebra"
            "геометр" in lower -> "Геометрия" to "geometria"
            "вероятност" in lower && "статист" in lower -> "Вероятность и статистика" to "matematika"
            "математ" in lower || lower.startsWith("матем.") -> "Математика" to "matematika"
            ("русск" in lower && ("язык" in lower || "родн" in lower || lower == "русский")) ||
                lower.startsWith("рус. яз") || lower == "рус.яз" ->
                "Русский язык" to "russkii_yazik"
            "литератур" in lower || lower == "лит." || lower == "лит-ра" -> "Литература" to "literatura"
            "англ" in lower || "english" in lower || ("иностран" in lower && "немец" !in lower && "франц" !in lower && "испан" !in lower) ->
                "Английский язык" to "english"
            "немец" in lower -> "Немецкий язык" to "nemeckiy_yazik"
            "француз" in lower -> "Французский язык" to "francuzskiy_yazik"
            "испанск" in lower -> "Испанский язык" to "spanish"
            "физик" in lower || lower == "физ." -> "Физика" to "fizika"
            "хими" in lower -> "Химия" to "himiya"
            "биолог" in lower -> "Биология" to "biologiya"
            "географ" in lower -> "География" to "geografiya"
            "истори" in lower -> "История" to "istoriya"
            "обществозн" in lower || lower.startsWith("обществ.") -> "Обществознание" to "obshhestvoznanie"
            "информат" in lower || lower.startsWith("инф.") -> "Информатика" to "informatika"
            "окружающ" in lower || lower == "окр. мир" -> "Окружающий мир" to "okruzhajushhij_mir"
            "черчен" in lower -> "Черчение" to "cherchenie"
            else -> null
        }
    }

    fun detectWorkbookHint(text: String, description: String = ""): Boolean {
        val combined = "$text $description"
        return WORKBOOK_HINT_REGEX.containsMatchIn(combined)
    }

    fun detectPartHint(text: String, description: String = ""): Int? {
        val combined = "$text $description"
        PART_HINT_BEFORE_REGEX.find(combined)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }
        return PART_HINT_AFTER_REGEX.find(combined)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun expandNumberGroup(rawGroup: String): List<String> {
        val out = mutableListOf<String>()
        val normalized = rawGroup
            .replace(Regex("""\([^)]*\)"""), "")
            .replace(Regex("""(?iu)\s+(?<![а-яёa-z])и(?![а-яёa-z])\s+"""), ",")
        val parts = normalized.split(Regex("[,;]"))
        for (part in parts) {
            val clean = part.trim()
            if (clean.isEmpty()) continue
            val stripped = clean.replace(Regex("""[а-яА-Яa-zA-Z]+$"""), "").trim()
            // Preserve dotted numbers like "14.3"
            if (Regex("""^\d{1,4}\.\d{1,3}$""").matches(stripped)) {
                out.add(stripped)
                continue
            }
            val rangeParts = stripped.split(Regex("[-–—]")).map { it.trim() }.filter { it.isNotEmpty() }
            if (rangeParts.size == 2) {
                val start = rangeParts[0].toIntOrNull()
                val end = rangeParts[1].toIntOrNull()
                if (start != null && end != null && start > 0 && end >= start) {
                    if (end - start in 1..5) {
                        for (n in start..end) out.add(n.toString())
                    } else {
                        out.add(start.toString())
                        if (end != start) out.add(end.toString())
                    }
                    continue
                }
            } else if (rangeParts.size == 3 && rangeParts.all { it.toIntOrNull() != null && it.toInt() > 0 }) {
                out.add(rangeParts.joinToString("-"))
                continue
            }
            val single = stripped.toIntOrNull()
            if (single != null && single > 0) {
                out.add(single.toString())
            }
        }
        return out
    }

    fun extractHomeworkTasks(text: String, description: String = ""): List<GdzTaskRef> {
        val combined = listOf(text, description)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")
        if (combined.isBlank()) return emptyList()

        val exercises = LinkedHashMap<String, GdzTaskRef>()
        val pages = LinkedHashMap<String, GdzTaskRef>()
        val paragraphs = LinkedHashMap<String, GdzTaskRef>()
        val consumedRanges = mutableListOf<IntRange>()

        for (match in EXERCISE_PREFIX_REGEX.findAll(combined)) {
            consumedRanges.add(match.range)
            val prefixLower = match.value.trim().lowercase()
            val isUpr = prefixLower.startsWith("упр")
            val nums = expandNumberGroup(match.groupValues[1])
            for (n in nums) {
                if (n.toIntOrNull() in 1900..2100) continue
                val qTerm = if (isUpr) "упражнение $n" else "номер $n"
                val label = if (isUpr) "ГДЗ упр. $n" else "ГДЗ № $n"
                exercises.putIfAbsent(n, GdzTaskRef(GdzTaskKind.EXERCISE, n, qTerm, label))
            }
        }

        for (match in PAGE_PREFIX_REGEX.findAll(combined)) {
            consumedRanges.add(match.range)
            val nums = expandNumberGroup(match.groupValues[1])
            for (n in nums) {
                if (n.toIntOrNull() in 1900..2100) continue
                pages.putIfAbsent(n, GdzTaskRef(GdzTaskKind.PAGE, n, "стр $n", "ГДЗ стр. $n"))
            }
        }

        for (match in PARAGRAPH_PREFIX_REGEX.findAll(combined)) {
            consumedRanges.add(match.range)
            val nums = expandNumberGroup(match.groupValues[1])
            for (n in nums) {
                if (n.toIntOrNull() in 1900..2100) continue
                paragraphs.putIfAbsent(n, GdzTaskRef(GdzTaskKind.PARAGRAPH, n, "параграф $n", "ГДЗ § $n"))
            }
        }

        if (exercises.isEmpty() && pages.isEmpty() && paragraphs.isEmpty()) {
            for (match in STANDALONE_NUMBER_REGEX.findAll(combined)) {
                val range = match.range
                if (consumedRanges.any { range.first in it || range.last in it }) continue
                val nStr = match.groupValues[1]
                val nInt = nStr.toIntOrNull() ?: continue
                if (nInt <= 0 || nInt in 1900..2100) continue
                val after = combined.substring((range.last + 1).coerceAtMost(combined.length))
                val before = combined.substring(0, range.first)
                if (COUNT_UNIT_FOLLOW_REGEX.containsMatchIn(after)) continue
                if (DATE_OR_TIME_FOLLOW_REGEX.containsMatchIn(after)) continue
                val beforeChar = before.lastOrNull()
                if (beforeChar == '.' || beforeChar == '/' || beforeChar == ':') continue
                if (DATE_BEFORE_HINT_REGEX.containsMatchIn(before) && nInt <= 31) continue
                exercises.putIfAbsent(nStr, GdzTaskRef(GdzTaskKind.EXERCISE, nStr, "номер $nStr", "ГДЗ № $nStr"))
            }
        }

        return (exercises.values + pages.values + paragraphs.values).take(8)
    }

    fun popularAuthorsForSubject(canonicalSubject: String): List<String> = when (canonicalSubject) {
        "Алгебра" -> listOf("Макарычев", "Мерзляк", "Мордкович", "Алимов", "Колягин", "Никольский", "Дорофеев")
        "Геометрия" -> listOf("Атанасян", "Мерзляк", "Погорелов", "Бутузов")
        "Математика" -> listOf("Виленкин", "Мерзляк", "Никольский", "Дорофеев", "Петерсон", "Моро")
        "Русский язык" -> listOf("Бархударов", "Ладыженская", "Тростенцова", "Разумовская", "Рыбченкова")
        "Физика" -> listOf("Перышкин", "Лукашик", "Генденштейн", "Мякишев", "Марон")
        "Химия" -> listOf("Габриелян", "Рудзитис", "Еремин", "Кузнецова")
        "Английский язык" -> listOf("Ваулина", "Spotlight", "Афанасьева", "Starlight", "Кузовлев")
        "Информатика" -> listOf("Босова", "Поляков", "Семакин")
        "Биология" -> listOf("Пасечник", "Пономарева", "Сивоглазов")
        "География" -> listOf("Алексеев", "Климанова", "Домогацких")
        "История" -> listOf("Мединский", "Торкунов", "Арсентьев", "Вигасин")
        "Обществознание" -> listOf("Боголюбов", "Котова")
        "Литература" -> listOf("Коровина", "Меркин")
        "Вероятность и статистика" -> listOf("Высоцкий", "Ященко", "Тюрин", "Бунимович")
        else -> emptyList()
    }

    fun normalizeBookPath(raw: String?): String? {
        val clean = raw?.trim().orEmpty()
            .removePrefix("https://gdz.ru")
            .removePrefix("https://www.gdz.ru")
            .substringBefore('?')
            .substringBefore('#')
        if (clean.isBlank()) return null
        val normalized = "/" + clean.trim('/') + "/"
        return normalized.takeIf { BOOK_PATH_VALID_REGEX.matches(it) }
    }

    fun buildCatalogUrl(slug: String, grade: Int?): String =
        if (grade != null && grade in 1..11) {
            "https://gdz.ru/class-$grade/$slug/"
        } else {
            "https://gdz.ru/"
        }

    fun buildBookUrl(bookPath: String): String =
        "https://gdz.ru" + (normalizeBookPath(bookPath) ?: "/")

    /**
     * Parses real `<a class="book__link" href="/class-.../..." title="...">` textbook entries
     * from a `https://gdz.ru/class-{grade}/{slug}/` HTML page.
     */
    fun parseBooksFromCatalogHtml(html: String, subjectSlug: String): List<GdzBookOption> {
        if (html.isBlank()) return emptyList()
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<GdzBookOption>()
        val slugNeedle = "/${subjectSlug.lowercase()}/"

        for (tagMatch in ANCHOR_TAG_REGEX.findAll(html)) {
            val tag = tagMatch.value
            val cls = CLASS_ATTR_REGEX.find(tag)?.groupValues?.getOrNull(1).orEmpty()
            if (!cls.contains("book__link", ignoreCase = true)) continue
            val hrefRaw = HREF_ATTR_REGEX.find(tag)?.groupValues?.getOrNull(1) ?: continue
            val path = normalizeBookPath(hrefRaw) ?: continue
            if (!path.lowercase().contains(slugNeedle)) continue
            if (!seen.add(path)) continue

            val rawTitle = TITLE_ATTR_REGEX.find(tag)?.groupValues?.getOrNull(1).orEmpty()
                .replace(Regex("""^ГДЗ\s+""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""\s+"""), " ")
                .trim()
            val title = rawTitle.ifBlank { path.trim('/').substringAfterLast('/') }
            val lower = (title + " " + path).lowercase()
            val isSupplemental = SUPPLEMENTAL_BOOK_TOKENS.any { it in lower }
            result.add(GdzBookOption(path = path, title = title, isSupplemental = isSupplemental))
        }
        return result
    }

    private fun normalizeCyrillicForMatch(text: String): String =
        text.lowercase().replace('ё', 'е').trim()

    fun pickPreferredBook(
        books: List<GdzBookOption>,
        savedBookPath: String?,
        savedAuthor: String?,
        canonicalSubject: String? = null,
        preferWorkbook: Boolean = false
    ): GdzBookOption? {
        if (books.isEmpty()) return null
        val normSavedPath = normalizeBookPath(savedBookPath)
        if (normSavedPath != null) {
            books.firstOrNull { it.path.equals(normSavedPath, ignoreCase = true) }?.let { return it }
        }
        val cleanAuthor = savedAuthor?.trim()?.takeIf { it.isNotBlank() }
        if (cleanAuthor != null) {
            val tokens = normalizeCyrillicForMatch(cleanAuthor)
                .split(Regex("""\s+"""))
                .filter { it.length >= 3 }
            if (tokens.isNotEmpty()) {
                val authorBooks = books.filter { book ->
                    tokens.any { tok ->
                        normalizeCyrillicForMatch(book.title).contains(tok) ||
                            book.path.lowercase().contains(tok)
                    }
                }
                if (preferWorkbook) {
                    authorBooks.firstOrNull { it.isSupplemental }?.let { return it }
                }
                authorBooks.firstOrNull { !it.isSupplemental }?.let { return it }
                authorBooks.firstOrNull()?.let { return it }
            }
        }
        if (preferWorkbook) {
            books.firstOrNull { book ->
                val l = (book.title + " " + book.path).lowercase()
                "рабочая тетрадь" in l || "workbook" in l || "tetrad" in l
            }?.let { return it }
            books.firstOrNull { it.isSupplemental }?.let { return it }
        }
        if (canonicalSubject == "Вероятность и статистика") {
            books.firstOrNull { book ->
                val l = normalizeCyrillicForMatch(book.title)
                "вероятност" in l || "статист" in l
            }?.let { return it }
        }
        return books.firstOrNull { !it.isSupplemental } ?: books.first()
    }

    private fun extractDominantBookPrefix(bookHtml: String): String? {
        val counts = HashMap<String, Int>()
        for (hrefMatch in HREF_ATTR_REGEX.findAll(bookHtml)) {
            val raw = hrefMatch.groupValues[1].substringBefore('?').substringBefore('#')
            val pref = ANY_BOOK_HREF_PREFIX_REGEX.find(raw)?.groupValues?.getOrNull(1) ?: continue
            val rest = raw.substring(pref.length).trim('/')
            if (rest.isEmpty() || rest.contains('/')) continue
            counts[pref] = (counts[pref] ?: 0) + 1
        }
        return counts.maxByOrNull { it.value }?.takeIf { it.value >= 3 }?.key
    }

    /**
     * Scans a real `gdz.ru` textbook HTML page for the exact task link matching [task].
     * Supports redirects (dominant prefix auto-detection), `task-412`, `88-nom`, `11-chapter-1025`,
     * `1-prt-145` (respecting [partHint]), `42-str`, `42-s`, and `1-19-1`.
     */
    fun findBestTaskUrlInBookHtml(
        bookPath: String,
        bookHtml: String,
        task: GdzTaskRef,
        partHint: Int? = null
    ): String? {
        val initialPath = normalizeBookPath(bookPath) ?: return null
        if (bookHtml.isBlank()) return null
        val n = task.number.trim()
        if (n.isBlank()) return null

        fun collectTailsFor(prefix: String): LinkedHashSet<String> {
            val prefixLower = prefix.lowercase()
            val out = LinkedHashSet<String>()
            for (hrefMatch in HREF_ATTR_REGEX.findAll(bookHtml)) {
                val rawHref = hrefMatch.groupValues[1].substringBefore('?').substringBefore('#')
                if (!rawHref.lowercase().startsWith(prefixLower)) continue
                val rest = rawHref.substring(prefix.length).trim('/')
                if (rest.isEmpty() || rest.contains('/')) continue
                out.add(rest)
            }
            return out
        }

        var effectivePath = initialPath
        var tails = collectTailsFor(effectivePath)
        if (tails.isEmpty()) {
            val detected = extractDominantBookPrefix(bookHtml)
            if (detected != null) {
                effectivePath = detected
                tails = collectTailsFor(detected)
            }
        }
        if (tails.isEmpty()) return null

        var bestTail: String? = null
        var bestScore = Int.MAX_VALUE

        val nDash = n.replace('.', '-')
        for (tail in tails) {
            val lower = tail.lowercase()
            val score: Int? = when (task.kind) {
                GdzTaskKind.EXERCISE -> {
                    val chapterMatch = CHAPTER_EXERCISE_REGEX.matchEntire(lower)
                    val chPrefix = chapterMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
                    val chNum = chapterMatch?.groupValues?.getOrNull(2)
                    when {
                        lower == "task-$n" || lower == "task-$nDash" || lower == "$n-nom" || lower == "$nDash-nom" || lower == n || lower == nDash -> 1
                        lower == "$n-task" || lower == "$nDash-task" || lower == "$n-item" || lower == "item-$n" ||
                            lower == "upr-$n" || lower == "$n-upr" || lower == "nom-$n" ||
                            lower == "z-$n" || lower == "$n-z" || lower == "${nDash}_nom" || lower == "nom-$nDash" -> 2
                        chNum == n && partHint != null && chPrefix == partHint -> 2
                        chNum == n -> 3
                        chapterMatch == null && (lower.endsWith("-$n") || lower.endsWith("-$nDash")) && !lower.contains("-str") && !lower.contains("-page") && !lower.endsWith("-s") -> 5
                        chapterMatch == null && lower.startsWith("$n-") && !lower.contains("-chapter-") && !lower.contains("-prt-") && !lower.contains("-str") && !lower.contains("-par") && !lower.contains("-page") && lower != "$n-s" -> 6
                        else -> null
                    }
                }
                GdzTaskKind.PAGE -> {
                    val pageComp = PAGE_COMPOSITE_REGEX.matchEntire(lower)
                    when {
                        lower == "$n-str" || lower == "str-$n" || lower == "page-$n" ||
                            lower == "$n-page" || lower == "s-$n" || lower == "$n-s" -> 1
                        pageComp != null && pageComp.groupValues[1] == n -> 2
                        lower.contains("str-$n") || lower.contains("page-$n") || lower.contains("$n-str") -> 4
                        else -> null
                    }
                }
                GdzTaskKind.PARAGRAPH -> {
                    when {
                        lower == "$n-par" || lower == "$nDash-par" || lower == "par-$n" || lower == "par-$nDash" ||
                            lower == "p-$n" || lower == "$n-p" || lower == "paragraph-$n" -> 1
                        Regex("""^\d+-${Regex.escape(nDash)}-1$""").matches(lower) -> 2
                        Regex("""^${Regex.escape(nDash)}-1$""").matches(lower) -> 3
                        else -> null
                    }
                }
            }
            if (score != null && score < bestScore) {
                bestScore = score
                bestTail = tail
                if (bestScore == 1) break
            }
        }

        return bestTail?.let { "https://gdz.ru$effectivePath$it/" }
    }

    fun resolveHomework(
        subjectName: String?,
        text: String,
        description: String = "",
        grade: Int?,
        savedAuthor: String? = null,
        savedBookPath: String? = null,
        savedBookTitle: String? = null
    ): GdzHomeworkMatch? {
        val mapped = mapSubjectToGdz(subjectName) ?: return null
        val (canonical, slug) = mapped
        val tasks = extractHomeworkTasks(text, description)
        return GdzHomeworkMatch(
            canonicalSubject = canonical,
            gdzSubjectSlug = slug,
            grade = grade?.takeIf { it in 1..11 },
            savedAuthor = savedAuthor?.trim()?.takeIf { it.isNotBlank() },
            savedBookPath = normalizeBookPath(savedBookPath),
            savedBookTitle = savedBookTitle?.trim()?.takeIf { it.isNotBlank() },
            tasks = tasks,
            catalogUrl = buildCatalogUrl(slug, grade),
            preferWorkbook = detectWorkbookHint(text, description),
            partHint = detectPartHint(text, description)
        )
    }
}

/**
 * Fetches & caches real `gdz.ru` textbook catalogs and exercise links with a dedicated
 * DDoS-Guard CookieJar, redirect tracking, concurrency throttling, and in-flight deduplication.
 */
object GdzDirectNavigator {
    private const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val cookieStore = ConcurrentHashMap<String, List<Cookie>>()
    private val inMemoryCookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val host = url.host().lowercase()
            val merged = (cookieStore[host].orEmpty().associateBy { it.name() } +
                cookies.associateBy { it.name() }).values.toList()
            cookieStore[host] = merged
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val host = url.host().lowercase()
            return cookieStore[host].orEmpty()
        }
    }

    @Volatile
    private var lastBaseClientRef: okhttp3.OkHttpClient? = null
    @Volatile
    private var cachedGdzClient: okhttp3.OkHttpClient? = null

    private fun currentGdzClient(): okhttp3.OkHttpClient {
        val base = NetworkService.activeClient()
        val existing = cachedGdzClient
        if (existing != null && lastBaseClientRef === base) return existing
        synchronized(this) {
            val recheck = cachedGdzClient
            if (recheck != null && lastBaseClientRef === base) return recheck
            val built = base.newBuilder()
                .cookieJar(inMemoryCookieJar)
                .connectTimeout(6500, TimeUnit.MILLISECONDS)
                .readTimeout(8000, TimeUnit.MILLISECONDS)
                .followRedirects(true)
                .build()
            lastBaseClientRef = base
            cachedGdzClient = built
            return built
        }
    }

    private const val MAX_BOOK_CACHE_ENTRIES = 16
    private val navScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    private val fetchSemaphore = Semaphore(2)
    private val catalogCache = ConcurrentHashMap<String, List<GdzBookOption>>()
    private val bookPageCacheLock = Any()
    private val bookPageCache = object : LinkedHashMap<String, GdzFetchedPage>(MAX_BOOK_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, GdzFetchedPage>?): Boolean =
            size > MAX_BOOK_CACHE_ENTRIES
    }
    private val inFlightCatalogs = ConcurrentHashMap<String, CompletableDeferred<List<GdzBookOption>>>()
    private val inFlightBooks = ConcurrentHashMap<String, CompletableDeferred<GdzFetchedPage?>>()

    private fun getCachedBookPage(norm: String): GdzFetchedPage? =
        synchronized(bookPageCacheLock) { bookPageCache[norm] }

    private fun putCachedBookPage(norm: String, page: GdzFetchedPage) {
        synchronized(bookPageCacheLock) { bookPageCache[norm] = page }
    }

    private suspend fun executeCancellable(req: Request): GdzFetchedPage? =
        kotlinx.coroutines.suspendCancellableCoroutine { cont ->
            val call = currentGdzClient().newCall(req)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                    if (cont.isActive) cont.resumeWith(Result.failure(e))
                }

                override fun onResponse(call: okhttp3.Call, resp: okhttp3.Response) {
                    resp.use { r ->
                        if (!cont.isActive) return
                        if (!r.isSuccessful) {
                            cont.resumeWith(Result.failure(IllegalStateException("HTTP_${r.code()}")))
                            return
                        }
                        val body = runCatching { r.body()?.string().orEmpty() }.getOrDefault("")
                        val finalPath = GdzResolver.normalizeBookPath(r.request().url().encodedPath())
                            ?: r.request().url().encodedPath()
                        if (body.isBlank()) {
                            cont.resumeWith(Result.success(null))
                        } else {
                            cont.resumeWith(Result.success(GdzFetchedPage(finalPath, body)))
                        }
                    }
                }
            })
        }

    private suspend fun fetchGdzPageSuspend(url: String): GdzFetchedPage? {
        if (!url.startsWith("https://gdz.ru/")) return null
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "ru-RU,ru;q=0.9")
            .build()
        for (attempt in 0..1) {
            val res = try {
                executeCancellable(req) to false
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val msg = t.message.orEmpty()
                val retryable = attempt == 0 && (msg == "HTTP_503" || msg == "HTTP_403" || msg == "HTTP_429" || !msg.startsWith("HTTP_"))
                null to retryable
            }
            if (res.first != null) return res.first
            if (!res.second) break
            kotlinx.coroutines.delay(350L)
        }
        return null
    }

    suspend fun fetchBooks(grade: Int, slug: String): List<GdzBookOption> {
        if (grade !in 1..11 || slug.isBlank()) return emptyList()
        val key = "$grade::$slug"
        catalogCache[key]?.let { return it }
        inFlightCatalogs[key]?.let { return it.await() }

        val deferred = CompletableDeferred<List<GdzBookOption>>()
        val existing = inFlightCatalogs.putIfAbsent(key, deferred)
        if (existing != null) return existing.await()

        navScope.launch {
            try {
                val url = GdzResolver.buildCatalogUrl(slug, grade)
                val page = withTimeoutOrNull(8500L) {
                    fetchSemaphore.withPermit { fetchGdzPageSuspend(url) }
                }
                val parsed = if (page != null) GdzResolver.parseBooksFromCatalogHtml(page.html, slug) else emptyList()
                if (parsed.isNotEmpty()) {
                    catalogCache[key] = parsed
                }
                deferred.complete(parsed)
            } catch (_: Throwable) {
                deferred.complete(emptyList())
            } finally {
                inFlightCatalogs.remove(key)
            }
        }
        return deferred.await()
    }

    private suspend fun fetchBookPage(bookPath: String): GdzFetchedPage? {
        val norm = GdzResolver.normalizeBookPath(bookPath) ?: return null
        getCachedBookPage(norm)?.let { return it }
        inFlightBooks[norm]?.let { return it.await() }

        val deferred = CompletableDeferred<GdzFetchedPage?>()
        val existing = inFlightBooks.putIfAbsent(norm, deferred)
        if (existing != null) return existing.await()

        navScope.launch {
            try {
                val page = withTimeoutOrNull(8500L) {
                    fetchSemaphore.withPermit { fetchGdzPageSuspend("https://gdz.ru$norm") }
                }
                if (page != null && page.html.isNotBlank()) {
                    putCachedBookPage(norm, page)
                }
                deferred.complete(page)
            } catch (_: Throwable) {
                deferred.complete(null)
            } finally {
                inFlightBooks.remove(norm)
            }
        }
        return deferred.await()
    }

    suspend fun prefetchForMatch(match: GdzHomeworkMatch) {
        val grade = match.grade ?: return
        val savedPath = match.savedBookPath
        if (savedPath != null) {
            fetchBookPage(savedPath)
            return
        }
        val books = fetchBooks(grade, match.gdzSubjectSlug)
        val preferred = GdzResolver.pickPreferredBook(
            books = books,
            savedBookPath = null,
            savedAuthor = match.savedAuthor,
            canonicalSubject = match.canonicalSubject,
            preferWorkbook = match.preferWorkbook
        ) ?: return
        fetchBookPage(preferred.path)
    }

    /**
     * Resolves a direct `https://gdz.ru/...` URL for [task] in [match].
     * Uses redirect `finalPath`, respects `partHint`, and falls back to sibling `PAGE`/`PARAGRAPH`
     * tasks for page-indexed books (e.g. English Spotlight `42-s`).
     */
    suspend fun resolveDirectGdzUrl(
        context: Context,
        match: GdzHomeworkMatch,
        task: GdzTaskRef?
    ): String {
        val grade = match.grade ?: return match.catalogUrl
        val savedBookPath = match.savedBookPath
            ?: LocalNotesStore.getGdzBookPath(context, match.canonicalSubject, grade)

        val chosenPath = if (savedBookPath != null) {
            savedBookPath
        } else {
            val books = fetchBooks(grade, match.gdzSubjectSlug)
            GdzResolver.pickPreferredBook(
                books = books,
                savedBookPath = null,
                savedAuthor = match.savedAuthor,
                canonicalSubject = match.canonicalSubject,
                preferWorkbook = match.preferWorkbook
            )?.path
        }

        if (chosenPath == null) {
            return match.catalogUrl
        }
        if (task == null) {
            return GdzResolver.buildBookUrl(chosenPath)
        }

        val fetchedPage = fetchBookPage(chosenPath)
        if (fetchedPage != null && fetchedPage.html.isNotBlank()) {
            val lookupPath = GdzResolver.normalizeBookPath(fetchedPage.finalPath) ?: chosenPath
            val exact = GdzResolver.findBestTaskUrlInBookHtml(lookupPath, fetchedPage.html, task, match.partHint)
            if (!exact.isNullOrBlank()) {
                return exact
            }
            // Page-indexed books fallback (e.g. English Spotlight: homework says "ex. 3 p. 42", book uses "42-s")
            if (task.kind == GdzTaskKind.EXERCISE) {
                val fallbackCandidates = match.tasks.filter {
                    it.kind == GdzTaskKind.PAGE || it.kind == GdzTaskKind.PARAGRAPH
                }
                for (alt in fallbackCandidates) {
                    val altUrl = GdzResolver.findBestTaskUrlInBookHtml(lookupPath, fetchedPage.html, alt, match.partHint)
                    if (!altUrl.isNullOrBlank()) {
                        return altUrl
                    }
                }
            }
            return GdzResolver.buildBookUrl(lookupPath)
        }
        return GdzResolver.buildBookUrl(chosenPath)
    }
}
