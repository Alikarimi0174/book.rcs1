package com.example.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Sanitizer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Quiz
import com.example.model.Topic
import com.example.model.VideoTutorial
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedDark
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

enum class FirstAidTopicGroup(val label: String) {
    ALL("همه موضوعات"),
    BURNS("سوختگی و حرارتی"),
    FRACTURE("شکستگی و آتل"),
    CPR("احیای قلبی (CPR)"),
    CHOKING_BLEEDING("خفگی و خونریزی"),
    POISON_PREP("مسمومیت و آمادگی")
}

private data class CategoryVisualStyle(
    val icon: ImageVector,
    val accentColor: Color,
    val badgeLabel: String
)

private fun resolveTopicStyle(topic: Topic, accentFallback: Color): CategoryVisualStyle {
    return when (topic.id) {
        "burns_topic" -> CategoryVisualStyle(
            icon = Icons.Default.LocalFireDepartment,
            accentColor = Color(0xFFEA580C),
            badgeLabel = "سوختگی"
        )
        "fracture_topic" -> CategoryVisualStyle(
            icon = Icons.Default.Healing,
            accentColor = Color(0xFF0284C7),
            badgeLabel = "شکستگی"
        )
        "cpr_topic" -> CategoryVisualStyle(
            icon = Icons.Default.Favorite,
            accentColor = RedPrimary,
            badgeLabel = "احیای قلبی"
        )
        "choking_topic" -> CategoryVisualStyle(
            icon = Icons.Default.Air,
            accentColor = Color(0xFF7C3AED),
            badgeLabel = "انسداد تنفسی"
        )
        "bleeding_topic" -> CategoryVisualStyle(
            icon = Icons.Default.Warning,
            accentColor = Color(0xFFBE123C),
            badgeLabel = "خونریزی"
        )
        "poisoning_topic" -> CategoryVisualStyle(
            icon = Icons.Default.Sanitizer,
            accentColor = Color(0xFF0F766E),
            badgeLabel = "مسمومیت و گزش"
        )
        "heatstroke_topic" -> CategoryVisualStyle(
            icon = Icons.Default.Thermostat,
            accentColor = Color(0xFFD97706),
            badgeLabel = "گرما و سرما"
        )
        "home_kit" -> CategoryVisualStyle(
            icon = Icons.Default.MedicalServices,
            accentColor = Color(0xFF15803D),
            badgeLabel = "کیت خانگی"
        )
        else -> CategoryVisualStyle(
            icon = Icons.Default.LocalHospital,
            accentColor = accentFallback,
            badgeLabel = topic.category
        )
    }
}

private fun matchesCategoryGroup(topic: Topic, group: FirstAidTopicGroup): Boolean {
    return when (group) {
        FirstAidTopicGroup.ALL -> true
        FirstAidTopicGroup.BURNS -> topic.id == "burns_topic" || topic.id == "heatstroke_topic" ||
            topic.title.contains("سوختگی") || topic.title.contains("گرما")
        FirstAidTopicGroup.FRACTURE -> topic.id == "fracture_topic" || topic.title.contains("شکستگی")
        FirstAidTopicGroup.CPR -> topic.id == "cpr_topic" || topic.title.contains("احیای قلبی")
        FirstAidTopicGroup.CHOKING_BLEEDING -> topic.id == "choking_topic" || topic.id == "bleeding_topic" ||
            topic.title.contains("خفگی") || topic.title.contains("خونریزی")
        FirstAidTopicGroup.POISON_PREP -> topic.id == "poisoning_topic" || topic.id == "home_kit" ||
            topic.title.contains("مسمومیت") || topic.title.contains("کیت")
    }
}

@Composable
fun FirstAidCategoriesScreen(
    topics: List<Topic>,
    completedTopicIds: Set<String>,
    downloadedTopicIds: Set<String>,
    onMarkTopicCompleted: (String) -> Unit,
    onToggleDownload: (String) -> Unit,
    onStartQuiz: (Quiz) -> Unit,
    onOpenFullTopicDetail: (Topic) -> Unit,
    onWatchVideo: (VideoTutorial) -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    var selectedGroup by remember { mutableStateOf(FirstAidTopicGroup.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var activeStepTopic by remember { mutableStateOf<Topic?>(null) }

    // If user clicked a category card, show its dedicated interactive step-by-step guide
    val currentTopic = activeStepTopic
    if (currentTopic != null) {
        StepByStepFirstAidGuideScreen(
            topic = currentTopic,
            isCompleted = completedTopicIds.contains(currentTopic.id),
            isDownloaded = downloadedTopicIds.contains(currentTopic.id),
            onBack = { activeStepTopic = null },
            onMarkCompleted = { onMarkTopicCompleted(currentTopic.id) },
            onToggleDownload = { onToggleDownload(currentTopic.id) },
            onStartQuiz = { onStartQuiz(currentTopic.quiz) },
            onOpenFullDetail = {
                activeStepTopic = null
                onOpenFullTopicDetail(currentTopic)
            },
            onWatchVideo = onWatchVideo,
            modifier = modifier
        )
        return
    }

    val filteredTopics = remember(topics, selectedGroup, searchQuery) {
        val q = searchQuery.trim()
        topics.filter { topic ->
            val groupMatch = matchesCategoryGroup(topic, selectedGroup)
            val queryMatch = q.isBlank() ||
                topic.title.contains(q, ignoreCase = true) ||
                topic.shortDesc.contains(q, ignoreCase = true) ||
                topic.category.contains(q, ignoreCase = true)
            groupMatch && queryMatch
        }
    }

    val completedCount = topics.count { completedTopicIds.contains(it.id) }
    val completionFraction = if (topics.isNotEmpty()) {
        (completedCount.toFloat() / topics.size.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val heroBrush = if (appColors.isDark) {
        Brush.linearGradient(listOf(NavyDark, Color(0xFF28131A)))
    } else {
        Brush.linearGradient(listOf(RedDark, RedPrimary))
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(appColors.backgroundSubtle)
            .padding(horizontal = 16.dp)
            .testTag("first_aid_categories_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp)
    ) {
        // Optional Top Bar if opened via dedicated route
        if (onBack != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("categories_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = appColors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "بازگشت به صفحه قبل",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                }
            }
        }

        // Hero Educational Categories Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("categories_hero_banner"),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBrush)
                        .padding(18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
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
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(WhitePure.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = WhitePure,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "دسته‌بندی موضوعات کمک‌های اولیه",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = WhitePure
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "برای مشاهده آموزش گام‌به‌گام روی هر موضوع کلیک کنید",
                                        fontSize = 11.sp,
                                        color = WhitePure.copy(alpha = 0.88f)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldBadge
                            ) {
                                Text(
                                    text = "${topics.size} مبحث",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NavyDark,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "پیشرفت مطالعه شما: $completedCount از ${topics.size} موضوع",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = WhitePure.copy(alpha = 0.92f)
                            )
                            Text(
                                text = "${(completionFraction * 100).toInt()}٪",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldBadge
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { completionFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = GoldBadge,
                            trackColor = WhitePure.copy(alpha = 0.24f)
                        )
                    }
                }
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "جستجو در دسته‌ها (سوختگی، شکستگی، احیای قلبی...)",
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "جستجو", tint = appColors.redText)
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "پاک کردن", tint = appColors.textMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RedPrimary,
                    unfocusedBorderColor = appColors.borderStrong,
                    focusedContainerColor = appColors.cardSurface,
                    unfocusedContainerColor = appColors.cardSurface,
                    focusedTextColor = appColors.textPrimary,
                    unfocusedTextColor = appColors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("categories_search_input")
            )
        }

        // Group Filter Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("categories_filter_row")
            ) {
                items(FirstAidTopicGroup.entries) { group ->
                    val selected = selectedGroup == group
                    FilterChip(
                        selected = selected,
                        onClick = { selectedGroup = group },
                        label = {
                            Text(
                                text = group.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RedPrimary,
                            selectedLabelColor = WhitePure,
                            containerColor = appColors.cardSurface,
                            labelColor = appColors.textPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = appColors.borderSubtle,
                            selectedBorderColor = RedPrimary
                        ),
                        modifier = Modifier.testTag("category_chip_${group.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredTopics.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                    border = BorderStroke(1.dp, appColors.borderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = appColors.textMuted,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "موضوعی با این عنوان یافت نشد",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                searchQuery = ""
                                selectedGroup = FirstAidTopicGroup.ALL
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("نمایش همه موضوعات", color = appColors.redText)
                        }
                    }
                }
            }
        } else {
            // Adaptive grid: 2 columns on standard/wide widths, 1 column on very narrow viewports
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth >= 320.dp) 2 else 1
                    val rows = filteredTopics.chunked(columns)

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        rows.forEach { rowTopics ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowTopics.forEach { topic ->
                                    CategoryTopicCard(
                                        topic = topic,
                                        isCompleted = completedTopicIds.contains(topic.id),
                                        onClick = { activeStepTopic = topic },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowTopics.size < columns) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTopicCard(
    topic: Topic,
    isCompleted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    val style = resolveTopicStyle(topic, appColors.redText)

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("category_topic_card_${topic.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isCompleted) appColors.success.copy(alpha = 0.5f) else style.accentColor.copy(alpha = 0.25f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(style.accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = style.icon,
                        contentDescription = topic.title,
                        tint = style.accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                if (isCompleted) {
                    Surface(
                        shape = CircleShape,
                        color = appColors.successSoftContainer
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "مطالعه تکمیل شده",
                            tint = SuccessGreen,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(18.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = style.accentColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = style.badgeLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = style.accentColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = topic.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = appColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = topic.shortDesc,
                fontSize = 11.sp,
                color = appColors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = appColors.cardSurfaceElevated
                ) {
                    Text(
                        text = "${topic.steps.size} گام آموزشی",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textAccentNavy,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "شروع",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = style.accentColor
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = style.accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
