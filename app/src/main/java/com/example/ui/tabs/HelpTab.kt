package com.example.ui.tabs

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.EmergencySmsTemplateEntity
import com.example.data.local.SearchableStepResult
import com.example.model.EmergencyAction
import com.example.model.EmergencyOutboxItem
import com.example.model.RedCrescentCenter
import com.example.ui.components.ArticleReadingProgressBar
import com.example.ui.components.HandsFreeTtsBar
import com.example.ui.components.MedicalDisclaimerNoticeCard
import com.example.ui.components.buildEmergencyTtsSections
import com.example.ui.components.calculateReadingProgress
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.RedDark
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import com.example.ui.theme.isDarkTheme

@Composable
fun HelpTab(
    emergencyTopics: List<EmergencyAction>,
    showCoachmark: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: String = "همه",
    categories: List<String> = listOf("همه", "انسداد تنفسی", "بیهوشی و ریکاوری", "احیای قلبی و تنفسی", "تروما و خونریزی"),
    onCategorySelected: (String) -> Unit = {},
    onDismissCoachmark: () -> Unit,
    onSelectEmergency: (EmergencyAction) -> Unit,
    onDialEmergency: (String) -> Unit,
    isDarkMode: Boolean = MaterialTheme.isDarkTheme,
    onToggleTheme: () -> Unit = {},
    userCoordinates: Pair<Double, Double> = Pair(35.6892, 51.3890),
    isLocating: Boolean = false,
    outboxItems: List<EmergencyOutboxItem> = emptyList(),
    onTriggerSos: () -> Unit = {},
    onRefreshGps: () -> Unit = {},
    onRetrySendOutboxItem: (EmergencyOutboxItem) -> Unit = {},
    onRemoveOutboxItem: (String) -> Unit = {},
    onOpenAiSearch: () -> Unit = {},
    nearestCentersWithDistance: List<Pair<RedCrescentCenter, Double>> = emptyList(),
    savedProtocolIds: Set<String> = emptySet(),
    onlySavedProtocols: Boolean = false,
    onToggleOnlySavedProtocols: (Boolean) -> Unit = {},
    onToggleSaveProtocol: (String) -> Unit = {},
    onOpenProfile: () -> Unit = {},
    smsTemplates: List<EmergencySmsTemplateEntity> = emptyList(),
    onOpenSmsTemplates: () -> Unit = {},
    onQuickSendSmsTemplate: (EmergencySmsTemplateEntity) -> Unit = {},
    onOpenCategories: () -> Unit = {},
    procedureStepHits: List<SearchableStepResult> = emptyList(),
    onSelectProcedureId: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    val filtered = emergencyTopics.filter { action ->
        val matchesCategory = selectedCategory == "همه" || action.category == selectedCategory
        val q = searchQuery.trim()
        val matchesQuery = q.isBlank() ||
            action.title.contains(q, ignoreCase = true) ||
            action.category.contains(q, ignoreCase = true) ||
            action.subtitle.contains(q, ignoreCase = true) ||
            action.targetGroup.contains(q, ignoreCase = true)
        matchesCategory && matchesQuery
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(appColors.backgroundSubtle)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))

                // Title & Theme Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "کمک‌های اولیه",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = "اقدامات فوری و راهنمای سناریوهای بحرانی",
                            fontSize = 12.sp,
                            color = appColors.textMuted
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isDarkMode) NavyDark else appColors.redSoftContainer)
                                .then(if (isDarkMode) Modifier.border(1.dp, appColors.borderStrong, CircleShape) else Modifier)
                                .testTag("help_theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (isDarkMode) "تغییر به تم روز" else "حالت شب (دید اضطراری)",
                                tint = if (isDarkMode) GoldBadge else RedPrimary
                            )
                        }
                        IconButton(
                            onClick = onOpenProfile,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(appColors.navySoftContainer)
                                .testTag("help_open_profile_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "پروفایل و کارت سلامت",
                                tint = appColors.navyOnSoftContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Centered Search Bar across Room Emergency Scenarios
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = appColors.cardSurface,
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, appColors.borderStrong),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "جستجو",
                                tint = appColors.redText,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = appColors.textPrimary,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(RedPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("emergency_search_input"),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "جستجوی فوری (خفگی، سوختگی، خونریزی...)",
                                                fontSize = 13.sp,
                                                lineHeight = 20.sp,
                                                color = appColors.textMuted,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        }

                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("clear_emergency_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "پاک کردن جستجو",
                                    tint = appColors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(40.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Category Filter Chips synced with Room ScenarioEntity & SavedEmergencyProtocolEntity
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = onlySavedProtocols,
                            onClick = { onToggleOnlySavedProtocols(!onlySavedProtocols) },
                            label = {
                                Text(
                                    text = "پروتکل‌های ذخیره‌شده",
                                    fontSize = 12.sp,
                                    fontWeight = if (onlySavedProtocols) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.CloudDone,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (appColors.isDark) SuccessGreen else appColors.success,
                                selectedLabelColor = WhitePure,
                                selectedLeadingIconColor = WhitePure,
                                containerColor = appColors.cardSurface,
                                labelColor = appColors.textPrimary,
                                iconColor = appColors.success
                            ),
                            modifier = Modifier.testTag("emergency_only_saved_chip")
                        )
                    }

                    items(categories) { cat ->
                        val isSelected = selectedCategory == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = { onCategorySelected(cat) },
                            label = {
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RedPrimary,
                                selectedLabelColor = WhitePure,
                                containerColor = appColors.cardSurface,
                                labelColor = appColors.textPrimary
                            ),
                            modifier = Modifier.testTag("emergency_category_$cat")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenCategories)
                        .testTag("help_open_categories_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, RedPrimary.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(appColors.redSoftContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Category,
                                    contentDescription = null,
                                    tint = appColors.redText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "صفحه دسته‌بندی آموزشی موضوعات",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.textPrimary
                                )
                                Text(
                                    text = "سوختگی، شکستگی، احیای قلبی و آموزش گام‌به‌گام",
                                    fontSize = 11.sp,
                                    color = appColors.textMuted
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "باز کردن صفحه دسته‌بندی",
                            tint = appColors.redText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (searchQuery.isNotBlank() && procedureStepHits.isNotEmpty()) {
                    Text(
                        text = "گام‌های فوری منطبق با جستجو (${procedureStepHits.size} مورد)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.redText,
                        modifier = Modifier.testTag("emergency_step_hits_header")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("emergency_step_hits_row")
                    ) {
                        items(procedureStepHits, key = { it.step.id }) { hit ->
                            QuickEmergencyStepHitCard(
                                hit = hit,
                                onClick = { onSelectProcedureId(hit.step.procedureId) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Text(
                    text = "سناریوهای اضطراری ذخیره شده (${filtered.size} مورد)",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
            }

            if (filtered.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = appColors.textMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "سناریویی در پایگاه داده برای این جستجو یافت نشد.",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = appColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    onSearchChange("")
                                    onCategorySelected("همه")
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("نمایش همه سناریوها", fontSize = 12.sp, color = appColors.redText)
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { action ->
                    EmergencyActionCard(
                        action = action,
                        isSaved = savedProtocolIds.contains(action.id),
                        onToggleSave = { onToggleSaveProtocol(action.id) },
                        onClick = { onSelectEmergency(action) }
                    )
                }
            }

            item {
                MedicalDisclaimerNoticeCard()
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }

        if (showCoachmark) {
            EmergencyCoachmarkDialog(
                onDismiss = onDismissCoachmark,
                onNext = onDismissCoachmark
            )
        }
    }
}

@Composable
fun QuickEmergencyStepHitCard(
    hit: SearchableStepResult,
    onClick: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier
            .width(248.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("emergency_step_hit_${hit.step.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (hit.step.isCriticalStep || hit.severity == "CRITICAL") {
                RedPrimary.copy(alpha = 0.45f)
            } else {
                appColors.borderSubtle
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = appColors.redSoftContainer
                ) {
                    Text(
                        text = "گام ${hit.step.stepOrder}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.redText,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                if (hit.step.isCriticalStep || hit.severity == "CRITICAL") {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = RedPrimary
                    ) {
                        Text(
                            text = "اقدام فوری",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = hit.step.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = hit.step.instruction,
                fontSize = 11.sp,
                color = appColors.textSecondary,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${hit.procedureTitle} • ${hit.categoryTitle}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = appColors.textAccentNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmergencyActionCard(
    action: EmergencyAction,
    isSaved: Boolean = false,
    onToggleSave: () -> Unit = {},
    onClick: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("emergency_card_${action.id}"),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(appColors.redSoftContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (action.id == "em_unresponsive_abnormal_breathing")
                            Icons.Default.Favorite
                        else
                            Icons.Default.Warning,
                        contentDescription = null,
                        tint = appColors.redText,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = action.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = appColors.textPrimary,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = appColors.navySoftContainer
                    ) {
                        Text(
                            text = action.category,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textAccentNavy,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = action.subtitle,
                        fontSize = 12.sp,
                        color = appColors.textMuted,
                        maxLines = 2
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("save_protocol_${action.id}")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isSaved) "حذف از پروتکل‌های ذخیره‌شده" else "ذخیره پروتکل برای دسترسی آفلاین",
                        tint = if (isSaved) appColors.success else appColors.textMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "مشاهده",
                    tint = appColors.redText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun EmergencyCoachmarkDialog(
    onDismiss: () -> Unit,
    onNext: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x88000000))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("coachmark_dialog"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("coachmark_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "بستن",
                                tint = appColors.textPrimary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(appColors.redSoftContainer)
                            .border(2.dp, RedPrimary.copy(alpha = 0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MedicalServices,
                            contentDescription = null,
                            tint = appColors.redText,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "کمک‌های اولیه",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = appColors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "اقدامات سریع برای استفاده در سناریوهای اضطراری را ببینید و به محتوای کمک‌های اولیه اضطراری دسترسی پیدا کنید.",
                        fontSize = 14.sp,
                        color = appColors.textAccentNavy,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("coachmark_prev_button")
                        ) {
                            Text(
                                text = "قبلی",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.textPrimary
                            )
                        }

                        Button(
                            onClick = onNext,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("coachmark_next_button")
                        ) {
                            Text(
                                text = "بعدی",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = WhitePure
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmergencyDetailScreen(
    action: EmergencyAction,
    isCprActive: Boolean,
    cprCount: Int,
    onToggleCpr: () -> Unit,
    onBack: () -> Unit,
    onDialEmergency: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    val scrollState = rememberScrollState()
    val readingProgress by remember {
        derivedStateOf { calculateReadingProgress(scrollState.value, scrollState.maxValue) }
    }
    val ttsSections = remember(action) { buildEmergencyTtsSections(action) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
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
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("emergency_detail_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "بازگشت",
                                tint = appColors.textPrimary
                            )
                        }

                        Text(
                            text = action.title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )

                        IconButton(
                            onClick = { onDialEmergency("112") },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(appColors.redSoftContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "تماس با ۱۱۲",
                                tint = appColors.redText
                            )
                        }
                    }

                    ArticleReadingProgressBar(progress = readingProgress)
                }
            }
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onDialEmergency("115") },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("emergency_call_115_btn")
                    ) {
                        Icon(imageVector = Icons.Default.Call, contentDescription = null, tint = WhitePure)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "تماس با ۱۱۵ (اورژانس)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WhitePure)
                    }

                    OutlinedButton(
                        onClick = { onDialEmergency("112") },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(50.dp)
                            .testTag("emergency_call_112_btn")
                    ) {
                        Text(text = "۱۱۲ (هلال احمر)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = appColors.redText)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Critical Notice Banner
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.redSoftContainer)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = appColors.redText,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = action.criticalNotice,
                        fontSize = 13.sp,
                        color = appColors.redOnSoftContainer,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 20.sp
                    )
                }
            }

            // Hands-free Text-to-Speech emergency audio guide
            HandsFreeTtsBar(
                sections = ttsSections,
                isEmergencyTheme = true
            )

            // CPR Interactive Metronome Section
            if (action.hasCprMetronome) {
                CprMetronomeCard(
                    isActive = isCprActive,
                    compressionCount = cprCount,
                    onToggle = onToggleCpr
                )
            }

            // Steps
            Text(
                text = "مراحل گام‌به‌گام اقدام فوری:",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = appColors.textPrimary
            )

            action.steps.forEachIndexed { index, step ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(RedPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                color = WhitePure,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = step,
                            fontSize = 14.sp,
                            color = appColors.textSecondary,
                            lineHeight = 22.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Red Crescent Special Tip
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.infoSoftContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "💡 نکته امدادی هلال احمر:",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.infoBlue
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = action.redCrescentTip,
                        fontSize = 13.sp,
                        color = appColors.textPrimary,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun CprMetronomeCard(
    isActive: Boolean,
    compressionCount: Int,
    onToggle: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isActive) 1.25f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(270, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heart_beat"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (appColors.isDark) Modifier.border(1.dp, appColors.borderSubtle, RoundedCornerShape(16.dp)) else Modifier)
            .testTag("cpr_metronome_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NavyDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "مترونوم ریتم ماساژ قلبی (۱۱۰ ضربه در دقیقه)",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = WhitePure,
                textAlign = TextAlign.Center
            )
            Text(
                text = "همراه با لرزش هماهنگ جهت حفظ سرعت استاندارد CPR",
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .size(90.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(if (isActive) RedPrimary else RedDark),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = WhitePure,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = if (isActive) "$compressionCount / 30" else "آماده",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhitePure
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onToggle,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isActive) RedDark else RedPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("cpr_metronome_toggle_btn")
            ) {
                Icon(
                    imageVector = if (isActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = WhitePure
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isActive) "توقف ریتم" else "شروع ریتم ۱۱۰ BPM",
                    fontWeight = FontWeight.Bold,
                    color = WhitePure
                )
            }
        }
    }
}
