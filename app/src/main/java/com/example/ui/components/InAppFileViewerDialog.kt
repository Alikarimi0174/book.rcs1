package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ClassResource
import com.example.ui.theme.NavyDark
import com.example.ui.theme.RedDark
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import com.example.util.FileStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipInputStream

data class ParsedSlide(
    val slideNumber: Int,
    val title: String,
    val bodyLines: List<String>,
    val images: List<Bitmap>
)

@Composable
fun InAppFileViewerDialog(
    resource: ClassResource,
    onDismiss: () -> Unit,
    onDownloadClick: (() -> Unit)? = null
) {
    val resolvedType = remember(resource) {
        val detected = FileStorageHelper.detectFileType(resource.fileName, resource.mimeType)
        when {
            resource.fileType.equals("PDF", true) || resource.fileType.contains("PDF", true) -> "PDF"
            resource.fileType.equals("PPTX", true) || detected == "PPTX" -> "PPTX"
            resource.fileType.equals("PPT", true) || detected == "PPT" -> "PPT"
            resource.fileType.equals("IMAGE", true) || detected == "IMAGE" -> "IMAGE"
            resource.fileType.equals("VIDEO", true) || detected == "VIDEO" -> "VIDEO"
            else -> detected
        }
    }

    val appColors = MaterialTheme.appColors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("in_app_file_viewer_dialog"),
            color = appColors.backgroundSubtle
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Viewer Header Bar
                Surface(
                    color = NavyDark,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(RedPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (resolvedType) {
                                            "PDF" -> Icons.Default.PictureAsPdf
                                            "PPTX", "PPT" -> Icons.Default.Slideshow
                                            "IMAGE" -> Icons.Default.Image
                                            "VIDEO" -> Icons.Default.OndemandVideo
                                            else -> Icons.Default.Description
                                        },
                                        contentDescription = null,
                                        tint = WhitePure,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = resource.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = WhitePure,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${resource.fileName} • ${resource.fileSize} • $resolvedType",
                                        fontSize = 11.sp,
                                        color = Color(0xFFCBD5E1),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("viewer_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "بستن نمایشگر",
                                    tint = WhitePure
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF1E293B)
                            ) {
                                Text(
                                    text = "نمایشگر داخلی سامانه (بدون نیاز به برنامه جانبی)",
                                    fontSize = 10.sp,
                                    color = Color(0xFF93C5FD),
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            if (resource.allowDownload && onDownloadClick != null) {
                                Button(
                                    onClick = onDownloadClick,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("viewer_download_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "ذخیره در دستگاه",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = WhitePure
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = RedDark.copy(alpha = 0.85f),
                                    modifier = Modifier.testTag("viewer_download_locked_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = WhitePure,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "فقط مشاهده درون‌برنامه‌ای",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = WhitePure
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Body content routed to native in-app renderer
                val file = remember(resource.localFilePath) {
                    if (resource.localFilePath.isNotBlank()) File(resource.localFilePath) else null
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (file == null || !file.exists() || file.length() == 0L) {
                        MissingOrMetadataDocumentView(resource = resource, resolvedType = resolvedType)
                    } else {
                        when (resolvedType) {
                            "PDF" -> InAppPdfRendererView(file = file, resource = resource)
                            "IMAGE" -> InAppImageViewer(file = file)
                            "PPTX" -> InAppPptxViewer(file = file, resource = resource)
                            "PPT" -> InAppLegacyPptViewer(file = file, resource = resource)
                            "VIDEO" -> InAppVideoPlayerView(file = file, resource = resource)
                            else -> InAppTextOrDocumentView(file = file, resource = resource)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InAppPdfRendererView(
    file: File,
    resource: ClassResource
) {
    var pageCount by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    val rendererHolder = remember(file.absolutePath) {
        try {
            val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(fd)
            pageCount = renderer.pageCount
            Pair(fd, renderer)
        } catch (e: Exception) {
            errorMsg = "خطا در خواندن فایل PDF: ${e.message ?: "قالب نامعتبر"}"
            null
        }
    }

    DisposableEffect(rendererHolder) {
        onDispose {
            try {
                rendererHolder?.second?.close()
                rendererHolder?.first?.close()
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(rendererHolder, currentPage, zoomScale) {
        val renderer = rendererHolder?.second ?: run {
            isLoading = false
            return@LaunchedEffect
        }
        if (renderer.pageCount <= 0) {
            errorMsg = "سند PDF فاقد صفحه است."
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        val bmp = withContext(Dispatchers.IO) {
            try {
                val safeIndex = currentPage.coerceIn(0, renderer.pageCount - 1)
                renderer.openPage(safeIndex).use { page ->
                    val renderScale = (2f * zoomScale.coerceIn(1f, 2.5f))
                    val w = (page.width * renderScale).toInt().coerceIn(400, 2200)
                    val h = (page.height * renderScale).toInt().coerceIn(400, 3200)
                    val bitmap = createBitmap(w, h)
                    val canvas = AndroidCanvas(bitmap)
                    canvas.drawColor(AndroidColor.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            } catch (e: Exception) {
                errorMsg = "خطا در رندر صفحه: ${e.message}"
                null
            }
        }
        renderedBitmap = bmp
        isLoading = false
    }

    val appColors = MaterialTheme.appColors
    Column(modifier = Modifier.fillMaxSize()) {
        // PDF Controls Bar
        Surface(
            color = appColors.cardSurface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (currentPage > 0) currentPage -= 1 },
                        enabled = currentPage > 0,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "صفحه قبل",
                            tint = if (currentPage > 0) appColors.textPrimary else appColors.borderStrong
                        )
                    }
                    Text(
                        text = if (pageCount > 0) "صفحه ${currentPage + 1} از $pageCount" else "در حال بارگذاری",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    IconButton(
                        onClick = { if (currentPage < pageCount - 1) currentPage += 1 },
                        enabled = currentPage < pageCount - 1,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "صفحه بعد",
                            tint = if (currentPage < pageCount - 1) appColors.textPrimary else appColors.borderStrong
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(0.75f) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "کوچک‌نمایی", tint = appColors.textPrimary)
                    }
                    Text(
                        text = "${(zoomScale * 100).toInt()}٪",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textAccentNavy
                    )
                    IconButton(
                        onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(2.5f) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "بزرگ‌نمایی", tint = appColors.textPrimary)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(if (appColors.isDark) Color(0xFF0F172A) else Color(0xFFE2E8F0))
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                errorMsg != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(text = errorMsg ?: "", color = appColors.redOnSoftContainer, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = resource.description, color = appColors.textSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
                isLoading -> {
                    CircularProgressIndicator(color = RedPrimary)
                }
                renderedBitmap != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            elevation = CardDefaults.cardElevation(4.dp),
                            colors = CardDefaults.cardColors(containerColor = WhitePure),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                bitmap = renderedBitmap!!.asImageBitmap(),
                                contentDescription = "صفحه ${currentPage + 1} سند PDF",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InAppImageViewer(file: File) {
    val appColors = MaterialTheme.appColors
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var scale by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(file.absolutePath) {
        isLoading = true
        bitmap = withContext(Dispatchers.IO) {
            decodeSampledBitmap(file, maxDim = 2048)
        }
        isLoading = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = appColors.cardSurface, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "بزرگ‌نمایی دو انگشتی یا دکمه‌های کنترل", fontSize = 11.sp, color = appColors.textMuted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scale = (scale - 0.5f).coerceAtLeast(1f) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "کوچک‌نمایی", tint = appColors.textPrimary)
                    }
                    Text("${(scale * 100).toInt()}٪", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = appColors.textAccentNavy)
                    IconButton(onClick = { scale = (scale + 0.5f).coerceAtMost(4f) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "بزرگ‌نمایی", tint = appColors.textPrimary)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A))
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 4f)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> CircularProgressIndicator(color = RedPrimary)
                bitmap != null -> {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = "تصویر آموزشی",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale
                            )
                    )
                }
                else -> {
                    Text(
                        text = "امکان رمزگشایی فایل تصویر وجود ندارد.",
                        color = WhitePure,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun InAppPptxViewer(
    file: File,
    resource: ClassResource
) {
    var slides by remember { mutableStateOf<List<ParsedSlide>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var currentSlideIndex by remember { mutableIntStateOf(0) }
    var parseError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(file.absolutePath) {
        isLoading = true
        withContext(Dispatchers.IO) {
            try {
                slides = parsePptxSlides(file)
                parseError = null
            } catch (e: Exception) {
                parseError = "خطا در خواندن اسلایدهای پاورپوینت: ${e.message ?: "ساختار نامعتبر"}"
            }
        }
        isLoading = false
    }

    val appColors = MaterialTheme.appColors
    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = RedPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Text("در حال پردازش اسلایدهای پاورپوینت در برنامه...", fontSize = 12.sp, color = appColors.textMuted)
            }
        }
        return
    }

    if (parseError != null || slides.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = parseError ?: "متنی در اسلایدهای این فایل پاورپوینت یافت نشد.",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.redOnSoftContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "توضیحات مربی: ${resource.description}", fontSize = 12.sp, color = appColors.textSecondary)
                }
            }
        }
        return
    }

    val safeIdx = currentSlideIndex.coerceIn(0, slides.lastIndex)
    val activeSlide = slides[safeIdx]

    Column(modifier = Modifier.fillMaxSize()) {
        // Slide Navigator Strip
        Surface(color = appColors.cardSurface, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (safeIdx > 0) currentSlideIndex = safeIdx - 1 },
                        enabled = safeIdx > 0,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "اسلاید قبلی",
                            tint = if (safeIdx > 0) appColors.textPrimary else appColors.borderStrong
                        )
                    }

                    Text(
                        text = "اسلاید ${safeIdx + 1} از ${slides.size}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )

                    IconButton(
                        onClick = { if (safeIdx < slides.lastIndex) currentSlideIndex = safeIdx + 1 },
                        enabled = safeIdx < slides.lastIndex,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "اسلاید بعدی",
                            tint = if (safeIdx < slides.lastIndex) appColors.textPrimary else appColors.borderStrong
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(slides) { index, _ ->
                        FilterChip(
                            selected = index == safeIdx,
                            onClick = { currentSlideIndex = index },
                            label = { Text("اسلاید ${index + 1}", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RedPrimary,
                                selectedLabelColor = WhitePure,
                                containerColor = appColors.cardSurface,
                                labelColor = appColors.textPrimary
                            )
                        )
                    }
                }
            }
        }

        // Slide Canvas Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(if (appColors.isDark) appColors.backgroundSubtle else Color(0xFFE2E8F0))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
                elevation = CardDefaults.cardElevation(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = appColors.navySoftContainer
                    ) {
                        Text(
                            text = "اسلاید ${activeSlide.slideNumber}: ${activeSlide.title}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = appColors.navyOnSoftContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    HorizontalDivider(color = appColors.borderSubtle)

                    if (activeSlide.bodyLines.isEmpty() && activeSlide.images.isEmpty()) {
                        Text(
                            text = "(این اسلاید فاقد متن قابل استخراج است)",
                            fontSize = 12.sp,
                            color = appColors.textMuted
                        )
                    }

                    activeSlide.bodyLines.forEach { line ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 7.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(RedPrimary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = line,
                                fontSize = 13.sp,
                                color = appColors.textSecondary,
                                lineHeight = 22.sp
                            )
                        }
                    }

                    activeSlide.images.forEach { img ->
                        Image(
                            bitmap = img.asImageBitmap(),
                            contentDescription = "تصویر داخل اسلاید",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, appColors.borderSubtle, RoundedCornerShape(10.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InAppLegacyPptViewer(
    file: File,
    resource: ClassResource
) {
    val appColors = MaterialTheme.appColors
    var extractedLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(file.absolutePath) {
        isLoading = true
        extractedLines = withContext(Dispatchers.IO) {
            extractReadableLegacyPptText(file)
        }
        isLoading = false
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = RedPrimary)
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "نمایشگر اسلاید پاورپوینت (.ppt)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                if (extractedLines.isEmpty()) {
                    Text(
                        text = "محتوای متنی قابل نمایش در این فایل باینری قدیمی یافت نشد. توضیحات مربی:\n${resource.description}",
                        fontSize = 12.sp,
                        color = appColors.textSecondary,
                        lineHeight = 20.sp
                    )
                } else {
                    extractedLines.forEachIndexed { idx, block ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = appColors.cardSurfaceElevated,
                            border = androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "بخش ${idx + 1}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.redText
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = block, fontSize = 12.sp, color = appColors.textSecondary, lineHeight = 20.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InAppVideoPlayerView(
    file: File,
    resource: ClassResource
) {
    var playbackError by remember(file.absolutePath) { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .padding(12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!file.exists() || !file.canRead() || playbackError != null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.OndemandVideo,
                        contentDescription = null,
                        tint = RedPrimary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = playbackError ?: "فایل ویدیویی در حافظه داخلی قابل خواندن نیست.",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhitePure,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "نام فایل: ${resource.fileName.ifBlank { file.name }}",
                        fontSize = 12.sp,
                        color = Color(0xFFCBD5E1),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        val controller = MediaController(ctx)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setVideoURI(file.toUri())
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            start()
                        }
                        setOnErrorListener { _, _, _ ->
                            playbackError = "فرمت این ویدیو در دستگاه شما پشتیبانی نمی‌شود (${resource.fileType})."
                            true
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = resource.description.ifBlank { resource.title },
                fontSize = 12.sp,
                color = WhitePure,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun InAppTextOrDocumentView(
    file: File,
    resource: ClassResource
) {
    var contentText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(file.absolutePath) {
        isLoading = true
        contentText = withContext(Dispatchers.IO) {
            try {
                val lower = file.name.lowercase(Locale.US)
                if (lower.endsWith(".docx")) {
                    extractDocxText(file)
                } else {
                    val raw = file.readText(Charsets.UTF_8)
                    raw.take(25000)
                }
            } catch (e: Exception) {
                ""
            }
        }
        isLoading = false
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = RedPrimary)
        }
        return
    }

    val displayText = contentText.ifBlank {
        resource.description.ifBlank { "محتوای متنی برای این سند ثبت شده است." }
    }
    val scrollState = rememberScrollState()
    val readingProgress by remember {
        derivedStateOf { calculateReadingProgress(scrollState.value, scrollState.maxValue) }
    }
    val ttsSections = remember(resource.title, displayText) {
        buildDocumentTtsSections(resource.title, displayText)
    }

    val appColors = MaterialTheme.appColors
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = appColors.cardSurface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            ArticleReadingProgressBar(progress = readingProgress)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HandsFreeTtsBar(sections = ttsSections)

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = resource.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Text(
                        text = "مربی: ${resource.instructorName} (${resource.province}) • ${resource.fileName}",
                        fontSize = 11.sp,
                        color = appColors.textMuted
                    )
                    HorizontalDivider(color = appColors.borderSubtle)
                    Text(
                        text = displayText,
                        fontSize = 13.sp,
                        color = appColors.textSecondary,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MissingOrMetadataDocumentView(
    resource: ClassResource,
    resolvedType: String
) {
    val appColors = MaterialTheme.appColors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = resource.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                Text(
                    text = "مدرس: ${resource.instructorName} • استان: ${resource.province}",
                    fontSize = 12.sp,
                    color = appColors.textAccentNavy
                )
                Text(
                    text = "قالب: $resolvedType • نام فایل: ${resource.fileName} (${resource.fileSize})",
                    fontSize = 11.sp,
                    color = appColors.textMuted
                )
                HorizontalDivider(color = appColors.borderSubtle)
                Text(
                    text = "شرح و محتوای درس:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Text(
                    text = resource.description.ifBlank { "فایل پیوست محلی برای این منبع انتخاب نشده است؛ می‌توانید از پنل مربی فایل اصلی را ویرایش و بارگذاری کنید." },
                    fontSize = 13.sp,
                    color = appColors.textSecondary,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

private fun decodeSampledBitmap(file: File, maxDim: Int): Bitmap? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    } catch (_: Exception) {
        null
    }
}

internal fun parsePptxSlides(file: File): List<ParsedSlide> {
    val entries = mutableMapOf<String, ByteArray>()
    ZipInputStream(FileInputStream(file)).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
            if (!entry.isDirectory) {
                entries[entry.name] = zis.readBytes()
            }
            zis.closeEntry()
            entry = zis.nextEntry
        }
    }

    val slideRegex = Regex("""ppt/slides/slide(\d+)\.xml$""")
    val slideEntries = entries.keys
        .mapNotNull { name ->
            slideRegex.matchEntire(name)?.groupValues?.get(1)?.toIntOrNull()?.let { num -> num to name }
        }
        .sortedBy { it.first }

    val mediaBitmaps = entries
        .filterKeys { it.startsWith("ppt/media/") }
        .mapValues { (_, bytes) ->
            try {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            } catch (_: Exception) {
                null
            }
        }

    return slideEntries.map { (num, path) ->
        val xmlBytes = entries[path] ?: ByteArray(0)
        val paragraphs = extractXmlParagraphs(xmlBytes, textTag = "t", paraTag = "p")
        val relPath = "ppt/slides/_rels/slide$num.xml.rels"
        val relTargets = entries[relPath]?.let { extractRelTargets(it) }.orEmpty()
        val slideBitmaps = relTargets.mapNotNull { target ->
            val normalized = if (target.startsWith("../")) "ppt/" + target.removePrefix("../") else target
            mediaBitmaps[normalized]
        }
        val title = paragraphs.firstOrNull().orEmpty().ifBlank { "محتوای اسلاید $num" }
        val body = if (paragraphs.size > 1) paragraphs.drop(1) else emptyList()
        ParsedSlide(
            slideNumber = num,
            title = title,
            bodyLines = body,
            images = slideBitmaps
        )
    }
}

private fun extractXmlParagraphs(xmlBytes: ByteArray, textTag: String, paraTag: String): List<String> {
    if (xmlBytes.isEmpty()) return emptyList()
    val result = mutableListOf<String>()
    try {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var currentPara = StringBuilder()
        var inText = false
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == paraTag) {
                        currentPara = StringBuilder()
                    } else if (parser.name == textTag) {
                        inText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inText) {
                        currentPara.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == textTag) {
                        inText = false
                    } else if (parser.name == paraTag) {
                        val text = currentPara.toString().trim()
                        if (text.isNotEmpty()) {
                            result.add(text)
                        }
                    }
                }
            }
            eventType = parser.next()
        }
    } catch (_: Exception) {}
    return result
}

private fun extractRelTargets(relsBytes: ByteArray): List<String> {
    val targets = mutableListOf<String>()
    try {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(relsBytes), "UTF-8")
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name == "Relationship") {
                val type = parser.getAttributeValue(null, "Type") ?: ""
                val target = parser.getAttributeValue(null, "Target") ?: ""
                if (type.contains("image", ignoreCase = true) && target.isNotBlank()) {
                    targets.add(target)
                }
            }
            eventType = parser.next()
        }
    } catch (_: Exception) {}
    return targets
}

private fun extractDocxText(file: File): String {
    ZipInputStream(FileInputStream(file)).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
            if (entry.name == "word/document.xml") {
                val bytes = zis.readBytes()
                return extractXmlParagraphs(bytes, textTag = "t", paraTag = "p").joinToString("\n\n")
            }
            zis.closeEntry()
            entry = zis.nextEntry
        }
    }
    return ""
}

private fun extractReadableLegacyPptText(file: File): List<String> {
    return try {
        val bytes = file.readBytes()
        val utf16Text = String(bytes, StandardCharsets.UTF_16LE)
        val matches = Regex("""[\u0600-\u06FFa-zA-Z0-9][\u0600-\u06FFa-zA-Z0-9\s،.:\-()]{6,}""")
            .findAll(utf16Text)
            .map { it.value.trim() }
            .filter { it.length >= 8 && it.any { ch -> ch.isLetter() } }
            .distinct()
            .take(40)
            .toList()
        matches
    } catch (_: Exception) {
        emptyList()
    }
}
