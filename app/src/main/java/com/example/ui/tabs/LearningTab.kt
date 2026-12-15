package com.example.ui.tabs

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Sanitizer
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import com.example.model.ClassResource
import com.example.model.InstructorExam
import com.example.model.QuizQuestion
import com.example.model.ScopeType
import com.example.model.StudentExamSubmission
import com.example.model.UserProfile
import com.example.model.VideoTutorial
import com.example.ui.classroom.ClassroomScreen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.components.ArticleReadingProgressBar
import com.example.ui.components.MedicalDisclaimerNoticeCard
import com.example.ui.components.HandsFreeTtsBar
import com.example.ui.components.InteractiveQuickQuizSection
import com.example.ui.components.OfflineSyncBanner
import com.example.ui.components.buildTopicTtsSections
import com.example.ui.components.calculateReadingProgress
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedLight
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import com.example.ui.theme.isDarkTheme

@Composable
fun LearningTab(
    topics: List<Topic>,
    completedTopicIds: Set<String>,
    downloadedTopicIds: Set<String>,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    onTopicSelected: (Topic) -> Unit,
    onDownloadAll: () -> Unit,
    onSyncClick: () -> Unit,
    onToggleDownload: (String) -> Unit,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    selectedCategory: String = "همه",
    categories: List<String> = listOf("همه", "تجهیزات و آمادگی", "اقدامات حیات‌بخش", "انسداد تنفسی", "تروما و جراحات", "حوادث و تروما"),
    onCategorySelected: (String) -> Unit = {},
    onlySavedOffline: Boolean = false,
    onToggleOnlySaved: (Boolean) -> Unit = {},
    isDarkMode: Boolean = MaterialTheme.isDarkTheme,
    onToggleTheme: () -> Unit = {},
    userProfile: UserProfile,
    classResources: List<ClassResource> = emptyList(),
    instructorExams: List<InstructorExam> = emptyList(),
    studentSubmissions: List<StudentExamSubmission> = emptyList(),
    onAddResource: (title: String, desc: String, fileType: String, fileName: String, fileSize: String, scope: ScopeType, allowDownload: Boolean, localFilePath: String, mimeType: String) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onUpdateResource: (resourceId: String, title: String, desc: String, scope: ScopeType, allowDownload: Boolean, fileType: String?, fileName: String?, fileSize: String?, localFilePath: String?, mimeType: String?) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onToggleResourceDownloadPermission: (String) -> Unit = {},
    onToggleResourceScope: (String) -> Unit = {},
    onDownloadResource: (ClassResource) -> Unit = {},
    onCreateExam: (title: String, desc: String, scope: ScopeType, questions: List<QuizQuestion>) -> Unit = { _, _, _, _ -> },
    onCreateCourse: (title: String, shortDesc: String, category: String, points: Int, overview: String, steps: List<String>) -> Unit = { _, _, _, _, _, _ -> },
    onGradeSubmission: (submissionId: String, newScore: Int, feedback: String) -> Unit = { _, _, _ -> },
    onStartExam: (InstructorExam) -> Unit = {},
    onDeleteResource: (String) -> Unit = {},
    onDeleteExam: (String) -> Unit = {},
    onWatchVideo: (VideoTutorial) -> Unit = {},
    onOpenPayment: (InstructorExam) -> Unit = {},
    isExamUnlocked: (String) -> Boolean = { true },
    onToggleExamStatus: (String) -> Unit = {},
    onToggleExamPremium: (String) -> Unit = {},
    allProvinces: List<String> = emptyList(),
    onOpenInstructorRegistration: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onQuickQuizCompleted: (topicTitle: String, correctCount: Int, totalCount: Int) -> Unit = { _, _, _ -> },
    allTopics: List<Topic> = topics,
    onMarkTopicCompleted: (String) -> Unit = {},
    onStartQuiz: (Quiz) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var currentSection by remember { mutableIntStateOf(0) } // 0: دوره‌ها, 1: دسته‌بندی موضوعات, 2: کلاس و آزمون استانی
    val appColors = MaterialTheme.appColors

    if (currentSection == 1) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(appColors.backgroundSubtle)
        ) {
            LearningModeHeaderBar(
                currentSection = currentSection,
                onSelectSection = { currentSection = it },
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme,
                themeButtonTestTag = "categories_theme_toggle_button"
            )
            FirstAidCategoriesScreen(
                topics = allTopics.ifEmpty { topics },
                completedTopicIds = completedTopicIds,
                downloadedTopicIds = downloadedTopicIds,
                onMarkTopicCompleted = onMarkTopicCompleted,
                onToggleDownload = onToggleDownload,
                onStartQuiz = onStartQuiz,
                onOpenFullTopicDetail = onTopicSelected,
                onWatchVideo = onWatchVideo,
                modifier = Modifier.weight(1f)
            )
        }
        return
    }

    if (currentSection == 2) {
        ClassroomScreen(
            userProfile = userProfile,
            classResources = classResources,
            instructorExams = instructorExams,
            studentSubmissions = studentSubmissions,
            onAddResource = onAddResource,
            onUpdateResource = onUpdateResource,
            onToggleResourceDownloadPermission = onToggleResourceDownloadPermission,
            onToggleResourceScope = onToggleResourceScope,
            onDownloadResource = onDownloadResource,
            onCreateExam = onCreateExam,
            onCreateCourse = onCreateCourse,
            courseCategories = categories,
            onGradeSubmission = onGradeSubmission,
            onStartExam = onStartExam,
            onDeleteResource = onDeleteResource,
            onDeleteExam = onDeleteExam,
            onOpenPayment = onOpenPayment,
            isExamUnlocked = isExamUnlocked,
            onToggleExamStatus = onToggleExamStatus,
            onToggleExamPremium = onToggleExamPremium,
            allProvinces = allProvinces,
            onOpenInstructorRegistration = onOpenInstructorRegistration,
            topModeSwitcherContent = {
                LearningModeHeaderBar(
                    currentSection = currentSection,
                    onSelectSection = { currentSection = it },
                    isDarkMode = isDarkMode,
                    onToggleTheme = onToggleTheme,
                    themeButtonTestTag = "classroom_theme_toggle_button"
                )
            },
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(appColors.backgroundSubtle)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))

            // Mode Switcher Tab Row (دوره‌های تخصصی / دسته‌بندی موضوعات / کلاس و آزمون استانی)
            TabRow(
                selectedTabIndex = currentSection,
                containerColor = appColors.cardSurface,
                contentColor = appColors.redText,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, appColors.borderSubtle, RoundedCornerShape(12.dp)),
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[currentSection]),
                        color = RedPrimary,
                        height = 3.dp
                    )
                },
                divider = {}
            ) {
                Tab(
                    selected = currentSection == 0,
                    onClick = { currentSection = 0 },
                    modifier = Modifier.testTag("learning_mode_courses"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Book,
                                contentDescription = null,
                                tint = if (currentSection == 0) appColors.redText else appColors.textMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "دوره‌ها",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (currentSection == 0) appColors.redText else appColors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
                Tab(
                    selected = currentSection == 1,
                    onClick = { currentSection = 1 },
                    modifier = Modifier.testTag("learning_mode_categories"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Category,
                                contentDescription = null,
                                tint = if (currentSection == 1) appColors.redText else appColors.textMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "دسته‌بندی‌ها",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (currentSection == 1) appColors.redText else appColors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
                Tab(
                    selected = currentSection == 2,
                    onClick = { currentSection = 2 },
                    modifier = Modifier.testTag("learning_mode_classroom"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.School,
                                contentDescription = null,
                                tint = if (currentSection == 2) appColors.redText else appColors.textMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "کلاس و آزمون",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (currentSection == 2) appColors.redText else appColors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Header Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "دوره‌های تخصصی",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = appColors.textPrimary
                    )
                    Text(
                        text = "دوره‌های تخصصی و کلاس‌های جمعیت هلال احمر",
                        fontSize = 12.sp,
                        color = appColors.textMuted
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Theme Toggle Button
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isDarkMode) NavyDark else appColors.redSoftContainer)
                            .then(if (isDarkMode) Modifier.border(1.dp, appColors.borderStrong, CircleShape) else Modifier)
                            .testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isDarkMode) "تغییر به تم روز" else "حالت شب (دید اضطراری)",
                            tint = if (isDarkMode) GoldBadge else RedPrimary
                        )
                    }

                    // Download all button
                    IconButton(
                        onClick = onDownloadAll,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(appColors.redSoftContainer)
                            .testTag("download_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = "دانلود همه دوره‌ها برای استفاده آفلاین",
                            tint = appColors.redText
                        )
                    }

                    // Profile & Health Card button
                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(appColors.navySoftContainer)
                            .testTag("learning_open_profile_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "پروفایل و تنظیمات",
                            tint = appColors.navyOnSoftContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quiz Report & Scores Card (کارنامه و نمرات آزمون‌ها - منتقل‌شده به بالای تب دوره‌های تخصصی)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quizzes_history_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Quiz,
                                contentDescription = null,
                                tint = appColors.redText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "کارنامه و نمرات آزمون‌ها",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.textPrimary
                            )
                        }
                        if (userProfile.quizScores.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = appColors.infoSoftContainer
                            ) {
                                Text(
                                    text = "${userProfile.quizScores.size} آزمون",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.infoBlue,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (userProfile.quizScores.isEmpty()) {
                        Text(
                            text = "هنوز در هیچ آزمونی شرکت نکرده‌اید. پس از مطالعه دوره‌ها، در آزمون‌های همین بخش شرکت کنید.",
                            fontSize = 12.sp,
                            color = appColors.textMuted,
                            lineHeight = 20.sp
                        )
                    } else {
                        userProfile.quizScores.forEach { (quizId, score) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (quizId) {
                                        "quiz_home_kit" -> "آزمون کیت خانگی"
                                        "quiz_cpr" -> "آزمون احیای قلبی ریوی"
                                        "quiz_choking" -> "آزمون رفع خفگی"
                                        "quiz_bleeding" -> "آزمون مهار خونریزی"
                                        "quiz_burns" -> "آزمون سوختگی‌ها"
                                        "quiz_fracture" -> "آزمون شکستگی و آتل‌بندی"
                                        "quiz_poisoning" -> "آزمون مسمومیت‌ها و گزش"
                                        "quiz_heatstroke" -> "آزمون گرمازدگی و سرمازدگی"
                                        "quick_cpr" -> "آزمون سریع احیای قلبی (CPR)"
                                        "quick_choking" -> "آزمون سریع رفع خفگی"
                                        "quick_burns" -> "آزمون سریع سوختگی‌ها"
                                        "quick_bleeding" -> "آزمون سریع مهار خونریزی"
                                        else -> quizId
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = appColors.textSecondary
                                )
                                Text(
                                    text = "$score ٪ ${if (score >= 60) "قبول ✓" else "نیاز به تکرار"}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (score >= 60) appColors.success else appColors.redText
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Prominent Shortcut Card to First Aid Categorized Step-by-Step Guide
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { currentSection = 1 }
                    .testTag("open_first_aid_categories_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.redSoftContainer),
                border = androidx.compose.foundation.BorderStroke(1.dp, RedPrimary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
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
                                imageVector = Icons.Default.Category,
                                contentDescription = null,
                                tint = WhitePure,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "دسته‌بندی موضوعات کمک‌های اولیه",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = appColors.redOnSoftContainer
                            )
                            Text(
                                text = "سوختگی، شکستگی، احیای قلبی و ... با مراحل گام‌به‌گام",
                                fontSize = 11.sp,
                                color = appColors.textSecondary
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "مشاهده دسته‌بندی‌ها",
                        tint = appColors.redText,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar backed by Room database
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "جستجوی دوره یا مبحث (احیا، سوختگی، آتل...)",
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "جستجو",
                        tint = appColors.textPrimary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "پاک کردن جستجو",
                                tint = appColors.textMuted
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("learning_search_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RedPrimary,
                    unfocusedBorderColor = appColors.borderStrong,
                    focusedContainerColor = appColors.cardSurface,
                    unfocusedContainerColor = appColors.cardSurface,
                    focusedTextColor = appColors.textPrimary,
                    unfocusedTextColor = appColors.textPrimary,
                    focusedPlaceholderColor = appColors.textMuted,
                    unfocusedPlaceholderColor = appColors.textMuted
                ),
                singleLine = true
            )
        }

        // Offline and Sync Banner
        item {
            OfflineSyncBanner(
                pendingActions = pendingSyncCount,
                isSyncing = isSyncing,
                onSyncClick = onSyncClick
            )
        }

        // Interactive Quick Quiz Section (Choking, Burns, CPR, Bleeding)
        item {
            InteractiveQuickQuizSection(
                onQuizCompleted = onQuickQuizCompleted
            )
        }

        // Categories & Saved-Only Offline Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = onlySavedOffline,
                            onClick = { onToggleOnlySaved(!onlySavedOffline) },
                            label = {
                                Text(
                                    text = "فقط ذخیره‌شده‌ها (آفلاین)",
                                    fontSize = 12.sp,
                                    fontWeight = if (onlySavedOffline) FontWeight.Bold else FontWeight.Medium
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
                            modifier = Modifier.testTag("learning_only_saved_chip")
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
                            modifier = Modifier.testTag("learning_category_$cat")
                        )
                    }
                }

                Text(
                    text = "فیلتر مستقیم از پایگاه داده محلی (Room) • ${topics.size} درس",
                    fontSize = 11.sp,
                    color = appColors.textMuted
                )
            }
        }

        // Empty Search Results State
        if (topics.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = appColors.cardSurface)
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
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "نتیجه‌ای برای جستجوی شما یافت نشد",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = appColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "عبارت دیگری مانند «احیا»، «خفگی»، «سوختگی» یا «کیت» را جستجو کنید.",
                            fontSize = 12.sp,
                            color = appColors.textMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                onSearchQueryChange("")
                                onCategorySelected("همه")
                                onToggleOnlySaved(false)
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("پاک کردن فیلترها", fontSize = 12.sp, color = appColors.redText)
                        }
                    }
                }
            }
        }

        // Course / Topic Cards
        items(topics) { topic ->
            val isCompleted = completedTopicIds.contains(topic.id)
            val isDownloaded = downloadedTopicIds.contains(topic.id)

            TopicItemCard(
                topic = topic,
                isCompleted = isCompleted,
                isDownloaded = isDownloaded,
                onCardClick = { onTopicSelected(topic) },
                onToggleDownload = { onToggleDownload(topic.id) },
                onWatchVideo = onWatchVideo
            )
        }

        item {
            MedicalDisclaimerNoticeCard()
        }

        item {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun LearningModeHeaderBar(
    currentSection: Int,
    onSelectSection: (Int) -> Unit,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    themeButtonTestTag: String
) {
    val appColors = MaterialTheme.appColors
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TabRow(
                selectedTabIndex = currentSection,
                modifier = Modifier.weight(1f),
                containerColor = Color.Transparent,
                contentColor = appColors.redText,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[currentSection]),
                        color = RedPrimary,
                        height = 3.dp
                    )
                },
                divider = {}
            ) {
                Tab(
                    selected = currentSection == 0,
                    onClick = { onSelectSection(0) },
                    text = {
                        Text(
                            "دوره‌ها",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (currentSection == 0) appColors.redText else appColors.textMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                )
                Tab(
                    selected = currentSection == 1,
                    onClick = { onSelectSection(1) },
                    text = {
                        Text(
                            "دسته‌بندی‌ها",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (currentSection == 1) appColors.redText else appColors.textMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                )
                Tab(
                    selected = currentSection == 2,
                    onClick = { onSelectSection(2) },
                    text = {
                        Text(
                            "کلاس و آزمون",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (currentSection == 2) appColors.redText else appColors.textMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isDarkMode) NavyDark else appColors.redSoftContainer)
                    .then(if (isDarkMode) Modifier.border(1.dp, appColors.borderStrong, CircleShape) else Modifier)
                    .testTag(themeButtonTestTag)
            ) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = "تغییر تم",
                    tint = if (isDarkMode) GoldBadge else RedPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun TopicItemCard(
    topic: Topic,
    isCompleted: Boolean,
    isDownloaded: Boolean,
    onCardClick: () -> Unit,
    onToggleDownload: () -> Unit,
    onWatchVideo: ((VideoTutorial) -> Unit)? = null
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onCardClick)
            .testTag("topic_card_${topic.id}"),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCompleted) appColors.successSoftContainer else appColors.redSoftContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (topic.iconName) {
                                "kit" -> Icons.Default.MedicalServices
                                "cpr" -> Icons.Default.Favorite
                                "choking" -> Icons.Default.Warning
                                "fracture" -> Icons.Default.Healing
                                else -> Icons.Default.LocalHospital
                            },
                            contentDescription = null,
                            tint = if (isCompleted) appColors.success else appColors.redText,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = topic.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = appColors.textPrimary
                            )
                            if (isCompleted) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "تکمیل شده",
                                    tint = appColors.success,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = topic.category,
                            fontSize = 12.sp,
                            color = appColors.textMuted
                        )
                    }
                }

                IconButton(
                    onClick = onToggleDownload,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isDownloaded) Icons.Default.CloudDone else Icons.Default.Download,
                        contentDescription = "دانلود آفلاین",
                        tint = if (isDownloaded) appColors.success else appColors.textMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = topic.shortDesc,
                fontSize = 13.sp,
                color = appColors.textSecondary,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = appColors.warningSoftContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = GoldBadge,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+${topic.points} امتیاز",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (topic.videoTutorial != null && onWatchVideo != null) {
                        OutlinedButton(
                            onClick = { onWatchVideo(topic.videoTutorial) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.textPrimary),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("video_btn_${topic.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.OndemandVideo,
                                contentDescription = null,
                                tint = appColors.redText,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "ویدیو", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = onCardClick,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isCompleted) NavyPrimary else RedPrimary),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("start_topic_${topic.id}")
                    ) {
                        Text(
                            text = if (isCompleted) "مرور و آزمون" else "شروع آموزش",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TopicDetailScreen(
    topic: Topic,
    isCompleted: Boolean,
    isDownloaded: Boolean,
    onBack: () -> Unit,
    onStartQuiz: (Quiz) -> Unit,
    onMarkCompleted: (String) -> Unit,
    onToggleDownload: (String) -> Unit,
    onWatchVideo: (VideoTutorial) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("اقدامات و مراحل", "بایدها و نبایدها", "اقلام و تجهیزات")
    val scrollState = rememberScrollState()
    val readingProgress by remember {
        derivedStateOf { calculateReadingProgress(scrollState.value, scrollState.maxValue) }
    }
    val ttsSections = remember(topic) { buildTopicTtsSections(topic) }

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
                            modifier = Modifier.testTag("topic_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "بازگشت",
                                tint = appColors.textPrimary
                            )
                        }

                        Text(
                            text = topic.title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )

                        IconButton(
                            onClick = { onToggleDownload(topic.id) },
                            modifier = Modifier.testTag("topic_detail_download_button")
                        ) {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Default.CloudDone else Icons.Default.Download,
                                contentDescription = "دانلود",
                                tint = if (isDownloaded) appColors.success else appColors.textPrimary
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
                        onClick = { onStartQuiz(topic.quiz) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("take_quiz_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Quiz,
                            contentDescription = null,
                            tint = WhitePure,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "شرکت در آزمون",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure
                        )
                    }

                    OutlinedButton(
                        onClick = { onMarkCompleted(topic.id) },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(50.dp)
                            .testTag("mark_lesson_done_button")
                    ) {
                        Icon(
                            imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.Check,
                            contentDescription = null,
                            tint = if (isCompleted) appColors.success else appColors.redText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCompleted) "تکمیل شد ✓" else "پایان مطالعه",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCompleted) appColors.success else appColors.redText
                        )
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
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .background(appColors.heroIllustrationBg),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(70.dp, 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF42A5F5))
                    )
                    Icon(
                        imageVector = Icons.Default.Sanitizer,
                        contentDescription = null,
                        tint = Color(0xFF64B5F6),
                        modifier = Modifier.size(54.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(60.dp, 36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFFFB74D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("SOAP", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NavyDark)
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(74.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF607274))
                        .border(3.dp, appColors.cardSurface, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MedicalServices,
                        contentDescription = null,
                        tint = WhitePure,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = topic.title,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = appColors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = topic.shortDesc,
                    fontSize = 14.sp,
                    color = appColors.textAccentNavy,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = appColors.redSoftContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Book,
                            contentDescription = null,
                            tint = appColors.redText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "دروس",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.redOnSoftContainer
                        )
                    }
                }

                if (topic.overview.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = topic.overview,
                            fontSize = 13.sp,
                            color = appColors.textSecondary,
                            lineHeight = 21.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HandsFreeTtsBar(
                    sections = ttsSections,
                    isEmergencyTheme = false
                )

                if (topic.videoTutorial != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onWatchVideo(topic.videoTutorial) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (appColors.isDark) Color(0xFF1E3A5F) else NavyDark
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("watch_video_tutorial_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.OndemandVideo,
                            contentDescription = null,
                            tint = RedLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "مشاهده ویدیوی آموزشی تعاملی (${topic.videoTutorial.durationText})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = appColors.cardSurface,
                contentColor = appColors.redText,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = RedPrimary
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 13.sp,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == index) appColors.redText else appColors.textMuted
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (selectedTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        topic.steps.forEach { step ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle)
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
                                        lineHeight = 22.sp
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
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "بایدها (اقدامات صحیح):",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.success
                        )
                        topic.dos.forEach { item ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("✅", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(item, fontSize = 13.sp, color = appColors.textSecondary, lineHeight = 20.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "نبایدها (خطاهای رایج):",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.redText
                        )
                        topic.donts.forEach { item ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("❌", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(item, fontSize = 13.sp, color = appColors.textSecondary, lineHeight = 20.sp)
                            }
                        }
                    }
                }
                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "اقلام ضروری و کاربردی:",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        topic.items.forEach { eq ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(appColors.cardSurfaceElevated)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = appColors.redText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = eq, fontSize = 13.sp, color = appColors.textSecondary)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}
