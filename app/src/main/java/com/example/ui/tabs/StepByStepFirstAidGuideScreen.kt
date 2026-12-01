package com.example.ui.tabs

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Topic
import com.example.model.VideoTutorial
import com.example.ui.components.HandsFreeTtsBar
import com.example.ui.components.buildTopicTtsSections
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedLight
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

@Composable
fun StepByStepFirstAidGuideScreen(
    topic: Topic,
    isCompleted: Boolean,
    isDownloaded: Boolean,
    onBack: () -> Unit,
    onMarkCompleted: () -> Unit,
    onToggleDownload: () -> Unit,
    onStartQuiz: () -> Unit,
    onOpenFullDetail: () -> Unit,
    onWatchVideo: (VideoTutorial) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBack()
    }

    val appColors = MaterialTheme.appColors
    val totalSteps = topic.steps.size.coerceAtLeast(1)
    var currentStepIndex by remember(topic.id) { mutableIntStateOf(0) }
    var showAllStepsMode by remember(topic.id) { mutableStateOf(false) }
    var checkedSteps by remember(topic.id) { mutableStateOf(setOf<Int>()) }

    val safeIndex = currentStepIndex.coerceIn(0, totalSteps - 1)
    val currentStep = topic.steps.getOrNull(safeIndex)
    val stepProgress by animateFloatAsState(
        targetValue = (safeIndex + 1).toFloat() / totalSteps.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "step_progress"
    )
    val ttsSections = remember(topic) { buildTopicTtsSections(topic) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("step_by_step_guide_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("step_guide_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "بازگشت به دسته‌بندی‌ها",
                                tint = appColors.textPrimary
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = topic.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = appColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = topic.category,
                                fontSize = 11.sp,
                                color = appColors.textMuted
                            )
                        }

                        IconButton(
                            onClick = onToggleDownload,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("step_guide_download_btn")
                        ) {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Default.CloudDone else Icons.Default.Download,
                                contentDescription = "ذخیره آفلاین",
                                tint = if (isDownloaded) appColors.success else appColors.textPrimary
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { stepProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = RedPrimary,
                        trackColor = appColors.cardSurfaceElevated
                    )
                }
            }
        },
        bottomBar = {
            if (!showAllStepsMode && topic.steps.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (safeIndex > 0) currentStepIndex = safeIndex - 1
                            },
                            enabled = safeIndex > 0,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .heightIn(min = 48.dp)
                                .testTag("step_prev_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("گام قبلی", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        val isLastStep = safeIndex >= totalSteps - 1
                        Button(
                            onClick = {
                                currentStep?.let { checkedSteps = checkedSteps + it.stepNumber }
                                if (!isLastStep) {
                                    currentStepIndex = safeIndex + 1
                                } else {
                                    onMarkCompleted()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLastStep) SuccessGreen else RedPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .testTag("step_next_btn")
                        ) {
                            Text(
                                text = if (!isLastStep) {
                                    "گام بعدی"
                                } else if (isCompleted) {
                                    "تکمیل شده ✓"
                                } else {
                                    "تکمیل آموزش (+${topic.points} امتیاز)"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = WhitePure,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isLastStep) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = WhitePure,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Overview Brief Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                border = BorderStroke(1.dp, appColors.borderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = topic.shortDesc,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    if (topic.overview.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = topic.overview,
                            fontSize = 12.sp,
                            color = appColors.textSecondary,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // View Mode Switcher: Interactive Step-by-Step vs All Steps
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showAllStepsMode,
                    onClick = { showAllStepsMode = false },
                    leadingIcon = {
                        Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = {
                        Text(
                            text = "آموزش گام‌به‌گام",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NavyPrimary,
                        selectedLabelColor = WhitePure,
                        selectedLeadingIconColor = WhitePure,
                        containerColor = appColors.cardSurface,
                        labelColor = appColors.textPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("step_mode_interactive_btn")
                )

                FilterChip(
                    selected = showAllStepsMode,
                    onClick = { showAllStepsMode = true },
                    leadingIcon = {
                        Icon(Icons.Default.FormatListNumbered, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = {
                        Text(
                            text = "همه مراحل (${topic.steps.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NavyPrimary,
                        selectedLabelColor = WhitePure,
                        selectedLeadingIconColor = WhitePure,
                        containerColor = appColors.cardSurface,
                        labelColor = appColors.textPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("step_mode_all_btn")
                )
            }

            if (!showAllStepsMode && currentStep != null) {
                // Clickable Step Pills Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("step_pills_row")
                ) {
                    itemsIndexed(topic.steps) { idx, step ->
                        val isActive = idx == safeIndex
                        val isStepChecked = checkedSteps.contains(step.stepNumber)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isActive -> RedPrimary
                                isStepChecked -> appColors.successSoftContainer
                                else -> appColors.cardSurface
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = when {
                                    isActive -> RedPrimary
                                    isStepChecked -> SuccessGreen.copy(alpha = 0.5f)
                                    else -> appColors.borderSubtle
                                }
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { currentStepIndex = idx }
                                .testTag("step_pill_${step.stepNumber}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isStepChecked && !isActive) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = "گام ${step.stepNumber}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isActive -> WhitePure
                                        isStepChecked -> appColors.success
                                        else -> appColors.textPrimary
                                    }
                                )
                            }
                        }
                    }
                }

                // Active Step Hero Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("active_step_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                    border = BorderStroke(1.4.dp, RedPrimary.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(RedPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${currentStep.stepNumber}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = WhitePure
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "گام ${safeIndex + 1} از $totalSteps",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.redText,
                                    modifier = Modifier.testTag("active_step_counter")
                                )
                            }

                            val isStepChecked = checkedSteps.contains(currentStep.stepNumber)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isStepChecked) appColors.successSoftContainer else appColors.cardSurfaceElevated,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        checkedSteps = if (isStepChecked) {
                                            checkedSteps - currentStep.stepNumber
                                        } else {
                                            checkedSteps + currentStep.stepNumber
                                        }
                                    }
                                    .testTag("toggle_step_checked_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isStepChecked) Icons.Default.CheckCircle else Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (isStepChecked) SuccessGreen else appColors.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isStepChecked) "مرور شد ✓" else "ثبت مرور گام",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isStepChecked) appColors.success else appColors.textPrimary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = currentStep.title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = appColors.textPrimary,
                            modifier = Modifier.testTag("active_step_title")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = currentStep.description,
                            fontSize = 14.sp,
                            lineHeight = 24.sp,
                            color = appColors.textSecondary,
                            modifier = Modifier.testTag("active_step_description")
                        )

                        AnimatedVisibility(visible = currentStep.caution != null) {
                            currentStep.caution?.let { cautionText ->
                                Column {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = appColors.redSoftContainer,
                                        border = BorderStroke(1.dp, RedPrimary.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = "هشدار احتیاطی",
                                                tint = appColors.redText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "احتیاط: $cautionText",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = appColors.redOnSoftContainer,
                                                lineHeight = 20.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // All-Steps Sequential List View
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("all_steps_list_view")
                ) {
                    topic.steps.forEach { step ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                            border = BorderStroke(1.dp, appColors.borderSubtle)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(RedPrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${step.stepNumber}",
                                            color = WhitePure,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = step.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = appColors.textPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = step.description,
                                    fontSize = 13.sp,
                                    color = appColors.textSecondary,
                                    lineHeight = 21.sp
                                )
                                if (step.caution != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "⚠️ احتیاط: ${step.caution}",
                                        fontSize = 12.sp,
                                        color = appColors.redText,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Hands-Free Audio Reading
            HandsFreeTtsBar(
                sections = ttsSections,
                isEmergencyTheme = false
            )

            // Video Tutorial button if available
            if (topic.videoTutorial != null) {
                Button(
                    onClick = { onWatchVideo(topic.videoTutorial) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("step_guide_video_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.OndemandVideo,
                        contentDescription = null,
                        tint = RedLight,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "مشاهده ویدیوی آموزشی (${topic.videoTutorial.durationText})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhitePure
                    )
                }
            }

            // Actions for Full Detail (Dos/Donts & Equipment) + Quiz
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenFullDetail,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_full_topic_detail_btn")
                ) {
                    Text(
                        text = "بایدها، نبایدها و تجهیزات",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                }

                Button(
                    onClick = onStartQuiz,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("step_guide_quiz_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Quiz,
                        contentDescription = null,
                        tint = WhitePure,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "شرکت در آزمون",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhitePure
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
