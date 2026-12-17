package org.bxkr.octodiary.components

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.bxkr.octodiary.BuildConfig
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.LocalAppCustomization
import org.bxkr.octodiary.LocalNotesStore
import org.bxkr.octodiary.domain.GdzResolver
import org.bxkr.octodiary.domain.GdzSearchProvider
import org.bxkr.octodiary.openUri
import org.bxkr.octodiary.ui.adaptive.LocalAdaptiveMetrics
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.watch.hasWatchWebView
import org.bxkr.octodiary.webViewDialogLive

fun openGdzUrl(
    context: Context,
    url: String,
    title: String,
    canonicalSubject: String,
    grade: Int?,
    openInWebView: Boolean
) {
    if (!openInWebView || !context.hasWatchWebView()) {
        context.openUri(url)
        return
    }
    webViewDialogLive.postValue {
        GdzWebViewDialog(
            url = url,
            title = title,
            canonicalSubject = canonicalSubject,
            grade = grade,
            onDismissRequest = { webViewDialogLive.postValue(null) }
        )
    }
}

/**
 * Compact inline GDZ pills for homework cards and lesson homework blocks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GdzQuickPillsRow(
    subjectName: String?,
    homeworkText: String,
    description: String = "",
    maxInlineTasks: Int = 3,
    showCatalogWhenNoNumbers: Boolean = false
) {
    val metrics = LocalAdaptiveMetrics.current
    val custom = LocalAppCustomization.current
    if (metrics.isWatch || BuildConfig.IS_WATCH_BUILD || !custom.showGdzHelper) return

    val context = LocalContext.current
    val gdzVersion by LocalNotesStore.gdzVersion.collectAsState()
    val child = DataService.currentChildOrNull()
    val grade = remember(child?.classLevelId, child?.className, custom.gdzGradeOverride) {
        GdzResolver.resolveStudentGrade(child, custom.gdzGradeOverride)
    }
    val provider = remember(custom.gdzProviderId) { GdzSearchProvider.fromId(custom.gdzProviderId) }

    val match = remember(subjectName, homeworkText, description, grade, gdzVersion) {
        val mapped = GdzResolver.mapSubjectToGdz(subjectName) ?: return@remember null
        val canonical = mapped.first
        GdzResolver.resolveHomework(
            subjectName = subjectName,
            text = homeworkText,
            description = description,
            grade = grade,
            savedAuthor = LocalNotesStore.getGdzAuthor(context, canonical),
            savedUrlTemplate = LocalNotesStore.getGdzUrlTemplate(context, canonical, grade)
        )
    } ?: return

    if (match.tasks.isEmpty() && !showCatalogWhenNoNumbers) return

    Spacer(Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (match.tasks.isNotEmpty()) {
            match.tasks.take(maxInlineTasks).forEach { task ->
                LiquidGlassPill(
                    selected = false,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                    onClick = {
                        val url = GdzResolver.buildTaskUrl(match, task, provider)
                        val title = "${match.canonicalSubject}${match.grade?.let { " $it кл." }.orEmpty()} · ${task.kind.prefixRu} ${task.number}"
                        openGdzUrl(
                            context = context,
                            url = url,
                            title = title,
                            canonicalSubject = match.canonicalSubject,
                            grade = match.grade,
                            openInWebView = custom.gdzOpenInWebView
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = task.pillLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                    )
                }
            }
            if (match.tasks.size > maxInlineTasks) {
                Text(
                    text = "+${match.tasks.size - maxInlineTasks}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        } else {
            LiquidGlassPill(
                selected = false,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                onClick = {
                    val title = "ГДЗ · ${match.canonicalSubject}${match.grade?.let { " $it кл." }.orEmpty()}"
                    openGdzUrl(
                        context = context,
                        url = match.catalogUrl,
                        title = title,
                        canonicalSubject = match.canonicalSubject,
                        grade = match.grade,
                        openInWebView = custom.gdzOpenInWebView
                    )
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "ГДЗ${match.grade?.let { " · $it кл." }.orEmpty()}",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

/**
 * Full Auto-GDZ panel inside Homework Detail modal with 1-tap number links,
 * GDZ.ru catalog shortcut, and per-subject textbook author / saved URL template selector.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GdzHomeworkDetailCard(
    subjectName: String?,
    homeworkText: String,
    description: String = ""
) {
    val metrics = LocalAdaptiveMetrics.current
    val custom = LocalAppCustomization.current
    if (metrics.isWatch || BuildConfig.IS_WATCH_BUILD || !custom.showGdzHelper) return

    val context = LocalContext.current
    val gdzVersion by LocalNotesStore.gdzVersion.collectAsState()
    val child = DataService.currentChildOrNull()
    val grade = remember(child?.classLevelId, child?.className, custom.gdzGradeOverride) {
        GdzResolver.resolveStudentGrade(child, custom.gdzGradeOverride)
    }
    val provider = remember(custom.gdzProviderId) { GdzSearchProvider.fromId(custom.gdzProviderId) }

    val match = remember(subjectName, homeworkText, description, grade, gdzVersion) {
        val mapped = GdzResolver.mapSubjectToGdz(subjectName) ?: return@remember null
        val canonical = mapped.first
        GdzResolver.resolveHomework(
            subjectName = subjectName,
            text = homeworkText,
            description = description,
            grade = grade,
            savedAuthor = LocalNotesStore.getGdzAuthor(context, canonical),
            savedUrlTemplate = LocalNotesStore.getGdzUrlTemplate(context, canonical, grade)
        )
    } ?: return

    val authors = remember(match.canonicalSubject) {
        GdzResolver.popularAuthorsForSubject(match.canonicalSubject)
    }
    var showAuthors by remember(match.canonicalSubject) { mutableStateOf(false) }

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Авто-ГДЗ · ${match.canonicalSubject}${match.grade?.let { " · $it кл." }.orEmpty()}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = when {
                            !match.savedUrlTemplate.isNullOrBlank() -> "Прямой учебник GDZ.ru сохранен"
                            !match.savedAuthor.isNullOrBlank() -> "Учебник: ${match.savedAuthor}"
                            else -> "Нажмите номер, чтобы открыть решение на GDZ.ru"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.62f)
                    )
                }
                if (authors.isNotEmpty() || !match.savedUrlTemplate.isNullOrBlank()) {
                    LiquidGlassPill(
                        selected = showAuthors,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                        onClick = { showAuthors = !showAuthors }
                    ) {
                        Text(
                            text = match.savedAuthor ?: "Учебник",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            if (showAuthors) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiquidGlassPill(
                        selected = match.savedAuthor.isNullOrBlank(),
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                        onClick = { LocalNotesStore.setGdzAuthor(context, match.canonicalSubject, null) }
                    ) {
                        Text("Авто", style = MaterialTheme.typography.labelSmall)
                    }
                    authors.forEach { author ->
                        LiquidGlassPill(
                            selected = match.savedAuthor.equals(author, ignoreCase = true),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                            onClick = {
                                LocalNotesStore.setGdzAuthor(context, match.canonicalSubject, author)
                                LocalNotesStore.setGdzUrlTemplate(context, match.canonicalSubject, match.grade, null)
                                Toast.makeText(context, "Учебник: $author", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text(author, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (!match.savedUrlTemplate.isNullOrBlank()) {
                        LiquidGlassPill(
                            selected = false,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                            onClick = {
                                LocalNotesStore.setGdzUrlTemplate(context, match.canonicalSubject, match.grade, null)
                                Toast.makeText(context, "Сохраненный URL учебника сброшен", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text("Сбросить URL", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                match.tasks.forEach { task ->
                    LiquidGlassPill(
                        selected = true,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        onClick = {
                            val url = GdzResolver.buildTaskUrl(match, task, provider)
                            val title = "${match.canonicalSubject}${match.grade?.let { " $it кл." }.orEmpty()} · ${task.kind.prefixRu} ${task.number}"
                            openGdzUrl(
                                context = context,
                                url = url,
                                title = title,
                                canonicalSubject = match.canonicalSubject,
                                grade = match.grade,
                                openInWebView = custom.gdzOpenInWebView
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = task.pillLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                        )
                    }
                }
                LiquidGlassPill(
                    selected = match.tasks.isEmpty(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    onClick = {
                        val title = "Каталог GDZ.ru · ${match.canonicalSubject}"
                        openGdzUrl(
                            context = context,
                            url = match.catalogUrl,
                            title = title,
                            canonicalSubject = match.canonicalSubject,
                            grade = match.grade,
                            openInWebView = custom.gdzOpenInWebView
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Каталог GDZ.ru",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
fun GdzWebViewDialog(
    url: String,
    title: String,
    canonicalSubject: String,
    grade: Int?,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var currentUrl by remember(url) { mutableStateOf(url) }
    var progress by remember(url) { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var savedTemplate by remember(canonicalSubject, grade) {
        mutableStateOf(LocalNotesStore.getGdzUrlTemplate(context, canonicalSubject, grade))
    }

    val detectedTemplate = remember(currentUrl) {
        GdzResolver.extractGdzBookTemplateFromUrl(currentUrl)
    }
    val isTemplateSaved = detectedTemplate != null && detectedTemplate == savedTemplate

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onDismissRequest()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0A0A0A))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onDismissRequest) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Назад",
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = currentUrl.removePrefix("https://").removePrefix("http://"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = {
                    clipboard.setText(AnnotatedString(currentUrl))
                    Toast.makeText(context, "Ссылка скопирована", Toast.LENGTH_SHORT).show()
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = "Скопировать ссылку",
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
            IconButton(
                onClick = { context.openUri(currentUrl) }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Открыть в браузере",
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        if (detectedTemplate != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111111))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isTemplateSaved) {
                        "Учебник сохранен для «$canonicalSubject»"
                    } else {
                        "Найден учебник GDZ.ru — запомнить для прямого открытия?"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                LiquidGlassPill(
                    selected = isTemplateSaved,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    onClick = {
                        LocalNotesStore.setGdzUrlTemplate(context, canonicalSubject, grade, detectedTemplate)
                        savedTemplate = detectedTemplate
                        Toast.makeText(
                            context,
                            "Учебник запомнен — следующие номера откроются сразу на GDZ.ru",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Icon(
                        imageVector = if (isTemplateSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isTemplateSaved) "Запомнен" else "Запомнить",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = Color.White,
                trackColor = Color(0xFF1F1F1F)
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { ctx ->
                    runCatching {
                        createIsolatedGdzWebView(
                            context = ctx,
                            initialUrl = url,
                            onUrlChanged = { nextUrl -> currentUrl = nextUrl },
                            onProgressChanged = { p -> progress = p }
                        ).also { wv -> webViewRef = wv }
                    }.getOrElse { View(ctx) }
                },
                onRelease = { view ->
                    (view as? WebView)?.let { wv ->
                        runCatching {
                            wv.stopLoading()
                            wv.destroy()
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createIsolatedGdzWebView(
    context: Context,
    initialUrl: String,
    onUrlChanged: (String) -> Unit,
    onProgressChanged: (Int) -> Unit
): WebView {
    return WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        setBackgroundColor(android.graphics.Color.BLACK)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgressChanged(newProgress)
            }
        }
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val target = request?.url?.toString().orEmpty()
                return !(target.startsWith("https://") || target.startsWith("http://"))
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                if (!url.isNullOrBlank()) {
                    onUrlChanged(url)
                }
                super.doUpdateVisitedHistory(view, url, isReload)
            }
        }
        loadUrl(initialUrl)
    }
}
