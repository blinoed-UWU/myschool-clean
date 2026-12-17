package org.bxkr.octodiary.domain

import androidx.annotation.Keep
import org.bxkr.octodiary.models.profile.Children
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@Keep
enum class GdzSearchProvider(val labelRu: String) {
    YANDEX_GDZ("Яндекс -> GDZ.ru"),
    GOOGLE_GDZ("Google -> GDZ.ru"),
    GDZ_CATALOG("Каталог GDZ.ru");

    companion object {
        fun fromId(id: String?): GdzSearchProvider {
            if (id.isNullOrBlank()) return YANDEX_GDZ
            return values().firstOrNull { it.name.equals(id.trim(), ignoreCase = true) } ?: YANDEX_GDZ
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

data class GdzHomeworkMatch(
    val canonicalSubject: String,
    val gdzSubjectSlug: String,
    val grade: Int?,
    val savedAuthor: String?,
    val savedUrlTemplate: String?,
    val tasks: List<GdzTaskRef>,
    val catalogUrl: String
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

    private val EXERCISE_PREFIX_REGEX = Regex(
        """(?iu)(?:№+|номер(?:а|ов)?|упр(?:ажнени[еяй])?\.?|зад(?:ач[аи]|ани[еяй])?\.?|ex\.?|task)\s*([0-9]{1,4}(?:\s*[-–—]\s*[0-9]{1,4}|\s*[,;]\s*[0-9]{1,4})*)"""
    )
    private val PAGE_PREFIX_REGEX = Regex(
        """(?iu)(?:стр(?:аниц[аы])?\.?|(?:^|[\s,(])с\.|(?:^|[\s,(])p\.)\s*([0-9]{1,4}(?:\s*[-–—]\s*[0-9]{1,4})?)"""
    )
    private val PARAGRAPH_PREFIX_REGEX = Regex(
        """(?iu)(?:§+|пар(?:аграф)?\.?|(?:^|[\s,(])п\.)\s*([0-9]{1,3}(?:\s*[-–—]\s*[0-9]{1,3})?)"""
    )
    private val STANDALONE_NUMBER_REGEX = Regex("""\b(\d{1,4})\b""")
    private val COUNT_UNIT_FOLLOW_REGEX = Regex(
        """(?iu)^\s*(?:слов|слово|предложен|задач|задани|уравнен|пример|строк|минут|мин\.|час|част|вариант|глав|раз|балл|класс|кл\.|тест|вопрос|абзац|страниц|лет|год|г\.)"""
    )
    private val DATE_NEIGHBOR_REGEX = Regex("""^\s*[./]\s*\d{1,2}""")
    private val GDZ_BOOK_URL_REGEX = Regex(
        """^https://(?:www\.)?gdz\.ru/(?:gdz/)?class-(\d{1,2})/([a-z0-9_-]+)/([a-z0-9_-]+)/([^/?#]+)/?(?:\?.*)?$""",
        RegexOption.IGNORE_CASE
    )
    private val SEGMENT_NUMBER_REGEX = Regex("""\d{1,4}""")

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

    fun mapSubjectToGdz(rawSubject: String?): Pair<String, String>? {
        val raw = rawSubject?.trim().orEmpty()
        if (raw.isBlank()) return null
        val lower = raw.lowercase()
        if (lower == "изо" || lower == "труд" || EXCLUDED_SUBJECT_TOKENS.any { it in lower }) {
            return null
        }

        return when {
            "алгебр" in lower -> "Алгебра" to "algebra"
            "геометр" in lower -> "Геометрия" to "geometriya"
            "вероятност" in lower && "статист" in lower -> "Вероятность и статистика" to "matematika"
            "математ" in lower -> "Математика" to "matematika"
            "русск" in lower && ("язык" in lower || "родн" in lower || lower == "русский") ->
                "Русский язык" to "russkii_yazik"
            "литератур" in lower -> "Литература" to "literatura"
            "англ" in lower -> "Английский язык" to "angliyskiy_yazyk"
            "немец" in lower -> "Немецкий язык" to "nemeckiy_yazyk"
            "француз" in lower -> "Французский язык" to "francuzskiy_yazyk"
            "испанск" in lower -> "Испанский язык" to "ispanskiy_yazyk"
            "физик" in lower -> "Физика" to "fizika"
            "хими" in lower -> "Химия" to "himiya"
            "биолог" in lower -> "Биология" to "biologiya"
            "географ" in lower -> "География" to "geografiya"
            "истори" in lower -> "История" to "istoriya"
            "обществозн" in lower -> "Обществознание" to "obshestvoznanie"
            "информат" in lower -> "Информатика" to "informatika"
            "окружающ" in lower -> "Окружающий мир" to "okruzhayushchiy_mir"
            "экономик" in lower -> "Экономика" to "ekonomika"
            "астроном" in lower -> "Астрономия" to "astronomiya"
            else -> null
        }
    }

    private fun expandNumberGroup(rawGroup: String): List<String> {
        val out = mutableListOf<String>()
        val parts = rawGroup.split(Regex("[,;]"))
        for (part in parts) {
            val clean = part.trim()
            if (clean.isEmpty()) continue
            val rangeParts = clean.split(Regex("[-–—]"))
            if (rangeParts.size == 2) {
                val start = rangeParts[0].trim().toIntOrNull()
                val end = rangeParts[1].trim().toIntOrNull()
                if (start != null && end != null && start > 0 && end >= start) {
                    if (end - start in 1..5) {
                        for (n in start..end) out.add(n.toString())
                    } else {
                        out.add(start.toString())
                        if (end != start) out.add(end.toString())
                    }
                    continue
                }
            }
            val single = clean.toIntOrNull()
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
            val prefixLower = match.value.lowercase()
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

        // Fallback for bare task numbers like "412, 415" when no explicit prefix matched
        if (exercises.isEmpty() && pages.isEmpty() && paragraphs.isEmpty()) {
            for (match in STANDALONE_NUMBER_REGEX.findAll(combined)) {
                val range = match.range
                if (consumedRanges.any { range.first in it || range.last in it }) continue
                val nStr = match.groupValues[1]
                val nInt = nStr.toIntOrNull() ?: continue
                if (nInt <= 0 || nInt in 1900..2100) continue
                val after = combined.substring((range.last + 1).coerceAtMost(combined.length))
                if (COUNT_UNIT_FOLLOW_REGEX.containsMatchIn(after)) continue
                if (DATE_NEIGHBOR_REGEX.containsMatchIn(after)) continue
                val beforeChar = combined.getOrNull(range.first - 1)
                if (beforeChar == '.' || beforeChar == '/') continue
                exercises.putIfAbsent(nStr, GdzTaskRef(GdzTaskKind.EXERCISE, nStr, "номер $nStr", "ГДЗ № $nStr"))
            }
        }

        return (exercises.values + pages.values + paragraphs.values).take(8)
    }

    fun popularAuthorsForSubject(canonicalSubject: String): List<String> = when (canonicalSubject) {
        "Алгебра" -> listOf("Макарычев", "Мерзляк", "Мордкович", "Алимов", "Колягин", "Никольский")
        "Геометрия" -> listOf("Атанасян", "Мерзляк", "Погорелов", "Бутузов")
        "Математика" -> listOf("Виленкин", "Мерзляк", "Никольский", "Дорофеев", "Петерсон", "Моро")
        "Русский язык" -> listOf("Ладыженская", "Бархударов", "Разумовская", "Рыбченкова", "Тростенцова")
        "Физика" -> listOf("Пёрышкин", "Лукашик", "Генденштейн", "Мякишев", "Марон")
        "Химия" -> listOf("Габриелян", "Рудзитис", "Еремин", "Кузнецова")
        "Английский язык" -> listOf("Spotlight Ваулина", "Spotlight Афанасьева", "Starlight", "Rainbow", "Кузовлев")
        "Информатика" -> listOf("Босова", "Поляков", "Семакин")
        "Биология" -> listOf("Пасечник", "Пономарева", "Сивоглазов")
        "География" -> listOf("Алексеев", "Климанова", "Домогацких")
        "История" -> listOf("Мединский", "Торкунов", "Арсентьев", "Вигасин")
        "Обществознание" -> listOf("Боголюбов", "Котова Лискова")
        "Литература" -> listOf("Коровина", "Меркин")
        "Вероятность и статистика" -> listOf("Высоцкий Ященко", "Тюрин", "Бунимович")
        else -> emptyList()
    }

    /**
     * Converts a visited GDZ.ru exercise URL like
     * `https://gdz.ru/class-9/algebra/makarichev-14/412-nom/`
     * into a reusable template `https://gdz.ru/class-9/algebra/makarichev-14/{num}-nom/`.
     */
    fun extractGdzBookTemplateFromUrl(url: String): String? {
        val clean = url.trim()
        val m = GDZ_BOOK_URL_REGEX.matchEntire(clean) ?: return null
        val grade = m.groupValues[1]
        val subj = m.groupValues[2]
        val book = m.groupValues[3]
        val tailSegment = m.groupValues[4]
        if (!SEGMENT_NUMBER_REGEX.containsMatchIn(tailSegment)) return null
        val templatedTail = SEGMENT_NUMBER_REGEX.replaceFirst(tailSegment, "{num}")
        return "https://gdz.ru/class-$grade/$subj/$book/$templatedTail/"
    }

    fun buildCatalogUrl(slug: String, grade: Int?): String =
        if (grade != null && grade in 1..11) {
            "https://gdz.ru/class-$grade/$slug/"
        } else {
            "https://gdz.ru/"
        }

    fun buildTaskUrl(
        match: GdzHomeworkMatch,
        task: GdzTaskRef,
        provider: GdzSearchProvider = GdzSearchProvider.YANDEX_GDZ
    ): String {
        val template = match.savedUrlTemplate?.trim()
        if (task.kind == GdzTaskKind.EXERCISE &&
            !template.isNullOrBlank() &&
            template.startsWith("https://gdz.ru/", ignoreCase = true) &&
            template.contains("{num}")
        ) {
            return template.replace("{num}", encodeUrlPart(task.number))
        }

        if (provider == GdzSearchProvider.GDZ_CATALOG) {
            return match.catalogUrl
        }

        val queryParts = buildList<String> {
            add("site:gdz.ru")
            add(match.canonicalSubject)
            if (match.grade != null && match.grade in 1..11) {
                add("${match.grade} класс")
            }
            match.savedAuthor?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
            add(task.queryTermRu)
        }
        val encoded = encodeUrlPart(queryParts.joinToString(" "))
        return when (provider) {
            GdzSearchProvider.YANDEX_GDZ -> "https://yandex.ru/search/?text=$encoded"
            GdzSearchProvider.GOOGLE_GDZ -> "https://www.google.com/search?q=$encoded"
            GdzSearchProvider.GDZ_CATALOG -> match.catalogUrl
        }
    }

    fun resolveHomework(
        subjectName: String?,
        text: String,
        description: String = "",
        grade: Int?,
        savedAuthor: String? = null,
        savedUrlTemplate: String? = null
    ): GdzHomeworkMatch? {
        val mapped = mapSubjectToGdz(subjectName) ?: return null
        val (canonical, slug) = mapped
        val tasks = extractHomeworkTasks(text, description)
        return GdzHomeworkMatch(
            canonicalSubject = canonical,
            gdzSubjectSlug = slug,
            grade = grade?.takeIf { it in 1..11 },
            savedAuthor = savedAuthor?.trim()?.takeIf { it.isNotBlank() },
            savedUrlTemplate = savedUrlTemplate?.trim()?.takeIf { it.isNotBlank() },
            tasks = tasks,
            catalogUrl = buildCatalogUrl(slug, grade)
        )
    }

    private fun encodeUrlPart(raw: String): String =
        URLEncoder.encode(raw, StandardCharsets.UTF_8.name())
}
