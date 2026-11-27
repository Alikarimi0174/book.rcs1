package com.example.ui.components

import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EmergencyAction
import com.example.model.Topic
import com.example.ui.theme.NavyDark
import com.example.ui.theme.RedDark
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import java.util.Locale
import kotlin.math.roundToInt

data class TtsSection(
    val label: String,
    val spokenText: String
)

/**
 * Computes normalized scroll reading progress in [0f, 1f].
 * Guards against unmeasured Compose ScrollState (maxScrollValue == Int.MAX_VALUE or <= 0).
 */
fun calculateReadingProgress(scrollValue: Int, maxScrollValue: Int): Float {
    if (maxScrollValue <= 0 || maxScrollValue == Int.MAX_VALUE) return 0f
    return (scrollValue.toFloat() / maxScrollValue.toFloat()).coerceIn(0f, 1f)
}

fun buildTopicTtsSections(topic: Topic): List<TtsSection> {
    val sections = mutableListOf<TtsSection>()
    val intro = buildString {
        append(topic.title)
        append(". ")
        if (topic.shortDesc.isNotBlank()) {
            append(topic.shortDesc)
            append(". ")
        }
        if (topic.overview.isNotBlank()) {
            append(topic.overview)
        }
    }.trim()
    if (intro.isNotBlank()) {
        sections.add(TtsSection(label = "مقدمه و خلاصه درس", spokenText = intro))
    }

    topic.steps.forEach { step ->
        val stepText = buildString {
            append("مرحله ")
            append(step.stepNumber)
            append(": ")
            append(step.title)
            append(". ")
            append(step.description)
            if (!step.caution.isNullOrBlank()) {
                append(". احتیاط: ")
                append(step.caution)
            }
        }
        sections.add(TtsSection(label = "مرحله ${step.stepNumber}: ${step.title}", spokenText = stepText))
    }

    if (topic.dos.isNotEmpty()) {
        sections.add(
            TtsSection(
                label = "بایدهای مهم",
                spokenText = "بایدها و اقدامات صحیح: " + topic.dos.joinToString(separator = ". ")
            )
        )
    }

    if (topic.donts.isNotEmpty()) {
        sections.add(
            TtsSection(
                label = "نبایدها و هشدارها",
                spokenText = "نبایدها و خطاهای رایج: " + topic.donts.joinToString(separator = ". ")
            )
        )
    }

    if (topic.items.isNotEmpty()) {
        sections.add(
            TtsSection(
                label = "اقلام و تجهیزات ضروری",
                spokenText = "اقلام ضروری: " + topic.items.joinToString(separator = "، ")
            )
        )
    }

    return sections
}

fun buildEmergencyTtsSections(action: EmergencyAction): List<TtsSection> {
    val sections = mutableListOf<TtsSection>()
    val noticeText = buildString {
        append(action.title)
        append(". هشدار فوری: ")
        append(action.criticalNotice)
    }
    sections.add(TtsSection(label = "هشدار حیاتی و ارزیابی اولیه", spokenText = noticeText))

    action.steps.forEachIndexed { index, step ->
        sections.add(
            TtsSection(
                label = "گام ${index + 1} از ${action.steps.size}",
                spokenText = "گام ${index + 1}: $step"
            )
        )
    }

    if (action.redCrescentTip.isNotBlank()) {
        sections.add(
            TtsSection(
                label = "نکته امدادی هلال احمر",
                spokenText = "نکته امدادی هلال احمر: ${action.redCrescentTip}"
            )
        )
    }
    return sections
}

fun buildDocumentTtsSections(title: String, bodyText: String): List<TtsSection> {
    val cleanLines = bodyText
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotBlank() }

    if (cleanLines.isEmpty()) {
        return listOf(TtsSection(label = title, spokenText = title))
    }

    val sections = mutableListOf<TtsSection>()
    val buffer = StringBuilder()
    var partNumber = 1
    for (line in cleanLines) {
        if (buffer.length + line.length > 420 && buffer.isNotEmpty()) {
            sections.add(TtsSection(label = "بخش $partNumber", spokenText = buffer.toString().trim()))
            buffer.clear()
            partNumber += 1
        }
        if (buffer.isNotEmpty()) buffer.append(". ")
        buffer.append(line)
    }
    if (buffer.isNotEmpty()) {
        sections.add(TtsSection(label = "بخش $partNumber", spokenText = buffer.toString().trim()))
    }
    return sections
}

/**
 * Compact, pinned Reading Progress Indicator displaying scroll completion percentage and bar.
 */
@Composable
fun ArticleReadingProgressBar(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "reading_progress_anim"
    )
    val percent = (animatedProgress * 100f).roundToInt().coerceIn(0, 100)
    val isFinished = percent >= 98
    val barColor by animateColorAsState(
        targetValue = if (isFinished) appColors.success else RedPrimary,
        label = "reading_progress_color"
    )

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isFinished) "مطالعه مقاله تکمیل شد ✓" else "پیشرفت مطالعه مقاله",
                fontSize = 11.sp,
                fontWeight = if (isFinished) FontWeight.Bold else FontWeight.Medium,
                color = if (isFinished) appColors.success else appColors.textMuted
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isFinished) appColors.successSoftContainer else appColors.navySoftContainer
            ) {
                Text(
                    text = "$percent٪",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isFinished) appColors.success else appColors.navyOnSoftContainer,
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .testTag("reading_progress_label")
                )
            }
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .testTag("reading_progress_bar"),
            color = barColor,
            trackColor = appColors.borderSubtle
        )
    }
}

/**
 * Hands-free offline Android TextToSpeech bar with step-by-step playback,
 * section skipping, and speech rate toggle for emergency situations.
 */
@Composable
fun HandsFreeTtsBar(
    sections: List<TtsSection>,
    isEmergencyTheme: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (sections.isEmpty()) return

    val appColors = MaterialTheme.appColors
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }
    var isReady by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentIndex by remember(sections) { mutableIntStateOf(0) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val utteranceCounter = remember { intArrayOf(0) }

    fun speakSectionAt(index: Int, rate: Float = speechRate) {
        val engine = ttsInstance ?: return
        if (!isReady || index !in sections.indices) return
        val seq = ++utteranceCounter[0]
        val utteranceId = "ircs_tts_$seq"
        engine.setSpeechRate(rate)
        engine.speak(sections[index].spokenText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        utteranceCounter[0]++
        isPlaying = false
        try {
            ttsInstance?.stop()
        } catch (_: Exception) {
        }
    }

    DisposableEffect(context) {
        var createdEngine: TextToSpeech? = null
        try {
            createdEngine = TextToSpeech(context.applicationContext) { status ->
                mainHandler.post {
                    val engine = createdEngine ?: return@post
                    if (status == TextToSpeech.SUCCESS) {
                        val faLocale = Locale.forLanguageTag("fa-IR")
                        val langResult = engine.setLanguage(faLocale)
                        if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                            langResult == TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            val fallback = engine.setLanguage(Locale.getDefault())
                            if (fallback == TextToSpeech.LANG_MISSING_DATA ||
                                fallback == TextToSpeech.LANG_NOT_SUPPORTED
                            ) {
                                engine.setLanguage(Locale.US)
                            }
                            statusMessage = "بسته صوتی فارسی روی دستگاه نصب نیست؛ از زبان پیش‌فرض استفاده می‌شود."
                        } else {
                            statusMessage = null
                        }
                        isReady = true
                    } else {
                        isReady = false
                        statusMessage = "سرویس تبدیل متن به گفتار روی این دستگاه در دسترس نیست."
                    }
                }
            }
            createdEngine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}

                override fun onDone(utteranceId: String?) {
                    mainHandler.post {
                        val expectedId = "ircs_tts_${utteranceCounter[0]}"
                        if (utteranceId == expectedId && isPlaying) {
                            val nextIdx = currentIndex + 1
                            if (nextIdx < sections.size) {
                                currentIndex = nextIdx
                                speakSectionAt(nextIdx)
                            } else {
                                isPlaying = false
                                currentIndex = 0
                            }
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post {
                        val expectedId = "ircs_tts_${utteranceCounter[0]}"
                        if (utteranceId == expectedId) {
                            isPlaying = false
                            statusMessage = "خطا در پخش صوتی راهنما."
                        }
                    }
                }
            })
            ttsInstance = createdEngine
        } catch (_: Exception) {
            isReady = false
            statusMessage = "امکان راه‌اندازی پخش صوتی در این دستگاه وجود ندارد."
        }

        onDispose {
            utteranceCounter[0]++
            try {
                createdEngine?.stop()
                createdEngine?.shutdown()
            } catch (_: Exception) {
            }
            ttsInstance = null
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "tts_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isPlaying) 1.2f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tts_icon_scale"
    )

    val safeIndex = currentIndex.coerceIn(0, sections.lastIndex)
    val accentColor = if (isEmergencyTheme) RedPrimary else appColors.textAccentNavy
    val containerBg = if (isPlaying) {
        if (isEmergencyTheme) appColors.redSoftContainer else appColors.infoSoftContainer
    } else {
        appColors.cardSurfaceElevated
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hands_free_tts_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerBg),
        border = BorderStroke(
            width = if (isPlaying) 1.5.dp else 1.dp,
            color = if (isPlaying) accentColor else appColors.borderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(if (isPlaying) RedPrimary else NavyDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "راهنمای صوتی بدون دست",
                            tint = WhitePure,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isPlaying) "در حال خواندن دستورالعمل..." else "شنیدن صوتی راهنما (بدون نیاز به دست)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = "بخش ${safeIndex + 1} از ${sections.size}: ${sections[safeIndex].label}",
                            fontSize = 11.sp,
                            color = if (isPlaying) appColors.redOnSoftContainer else appColors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("tts_current_section_label")
                        )
                    }
                }

                // Speed toggle chip (48dp touch target)
                OutlinedButton(
                    onClick = {
                        val nextRate = when {
                            speechRate < 0.95f -> 1.0f
                            speechRate < 1.15f -> 1.25f
                            else -> 0.85f
                        }
                        speechRate = nextRate
                        if (isPlaying && isReady) {
                            speakSectionAt(safeIndex, nextRate)
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, appColors.borderStrong),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tts_speed_btn")
                ) {
                    val speedLabel = when {
                        speechRate < 0.95f -> "۰.۸۵x"
                        speechRate > 1.15f -> "۱.۲۵x"
                        else -> "۱x"
                    }
                    Text(
                        text = speedLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val prev = (safeIndex - 1).coerceAtLeast(0)
                        currentIndex = prev
                        if (isPlaying && isReady) {
                            speakSectionAt(prev)
                        }
                    },
                    enabled = safeIndex > 0,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(appColors.cardSurface)
                        .testTag("tts_prev_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "بخش قبلی",
                        tint = if (safeIndex > 0) appColors.textPrimary else appColors.textMuted
                    )
                }

                Button(
                    onClick = {
                        if (isPlaying) {
                            stopSpeaking()
                        } else if (isReady) {
                            isPlaying = true
                            speakSectionAt(safeIndex)
                        } else {
                            statusMessage = "سرویس گفتار هنوز آماده نیست یا روی دستگاه نصب نشده است."
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlaying) RedDark else if (isEmergencyTheme) RedPrimary else NavyDark
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tts_play_pause_btn")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = WhitePure,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlaying) "توقف پخش صوتی" else "شروع پخش صوتی",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhitePure
                    )
                }

                IconButton(
                    onClick = {
                        val next = (safeIndex + 1).coerceAtMost(sections.lastIndex)
                        currentIndex = next
                        if (isPlaying && isReady) {
                            speakSectionAt(next)
                        }
                    },
                    enabled = safeIndex < sections.lastIndex,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(appColors.cardSurface)
                        .testTag("tts_next_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "بخش بعدی",
                        tint = if (safeIndex < sections.lastIndex) appColors.textPrimary else appColors.textMuted
                    )
                }
            }

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    fontSize = 11.sp,
                    color = appColors.textSecondary,
                    lineHeight = 16.sp,
                    modifier = Modifier.testTag("tts_status_message")
                )
            }
        }
    }
}
