package com.example.ui.classroom

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.ClassResource
import com.example.model.InstructorExam
import com.example.model.QuizQuestion
import com.example.model.ScopeType
import com.example.model.StudentExamSubmission
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.InAppFileViewerDialog
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

@Composable
fun ClassroomScreen(
    userProfile: UserProfile,
    classResources: List<ClassResource>,
    instructorExams: List<InstructorExam>,
    studentSubmissions: List<StudentExamSubmission>,
    onAddResource: (title: String, desc: String, fileType: String, fileName: String, fileSize: String, scope: ScopeType, allowDownload: Boolean, localFilePath: String, mimeType: String) -> Unit,
    onCreateExam: (title: String, desc: String, scope: ScopeType, questions: List<QuizQuestion>) -> Unit,
    onGradeSubmission: (submissionId: String, newScore: Int, feedback: String) -> Unit,
    onStartExam: (InstructorExam) -> Unit,
    onUpdateResource: (resourceId: String, title: String, desc: String, scope: ScopeType, allowDownload: Boolean, fileType: String?, fileName: String?, fileSize: String?, localFilePath: String?, mimeType: String?) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onToggleResourceDownloadPermission: (String) -> Unit = {},
    onToggleResourceScope: (String) -> Unit = {},
    onDownloadResource: (ClassResource) -> Unit = {},
    onDeleteResource: (String) -> Unit = {},
    onDeleteExam: (String) -> Unit = {},
    onOpenPayment: (InstructorExam) -> Unit = {},
    isExamUnlocked: (String) -> Boolean = { true },
    onToggleExamStatus: (String) -> Unit = {},
    onToggleExamPremium: (String) -> Unit = {},
    allProvinces: List<String> = emptyList(),
    onOpenInstructorRegistration: () -> Unit = {},
    onCreateCourse: (title: String, shortDesc: String, category: String, points: Int, overview: String, steps: List<String>) -> Unit = { _, _, _, _, _, _ -> },
    courseCategories: List<String> = emptyList(),
    topModeSwitcherContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Ø¬Ø²ÙˆØ§Øª Ùˆ ÙØ§ÛŒÙ„â€ŒÙ‡Ø§, 1: Ø¢Ø²Ù…ÙˆÙ†â€ŒÙ‡Ø§ÛŒ Ù…Ø±Ø¨ÛŒØ§Ù†, 2: Ù¾Ù†Ù„ Ù…Ø±Ø¨ÛŒ (Ø§Ú¯Ø± Ù…Ø±Ø¨ÛŒ Ø¨Ø§Ø´Ø¯)
    var showAddResourceDialog by remember { mutableStateOf(false) }
    var showCreateExamDialog by remember { mutableStateOf(false) }
    var showCreateCourseDialog by remember { mutableStateOf(false) }
    var activeGradingSubmission by remember { mutableStateOf<StudentExamSubmission?>(null) }
    var viewingResource by remember { mutableStateOf<ClassResource?>(null) }

    val instructorUiState = rememberInstructorPanelUiState()
    val isInstructor = userProfile.role == UserRole.INSTRUCTOR
    val tabs = if (isInstructor) {
        listOf("Ø¬Ø²ÙˆØ§Øª Ùˆ ÙØ§ÛŒÙ„â€ŒÙ‡Ø§", "Ø¢Ø²Ù…ÙˆÙ†â€ŒÙ‡Ø§", "Ù¾Ù†Ù„ Ø§Ø®ØªØµØ§ØµÛŒ Ù…Ø±Ø¨ÛŒ")
    } else {
        listOf("Ø¬Ø²ÙˆØ§Øª Ùˆ ÙØ§ÛŒÙ„â€ŒÙ‡Ø§", "Ø¢Ø²Ù…ÙˆÙ†â€ŒÙ‡Ø§ÛŒ Ù…Ø±Ø¨ÛŒØ§Ù†")
    }
    val safeSelectedTab = selectedTab.coerceIn(0, tabs.lastIndex)

    val filteredResources = remember(classResources, instructorUiState.scopeFilterIndex, userProfile.activityProvince) {
        when (instructorUiState.scopeFilterIndex) {
            1 -> classResources.filter { it.scope == ScopeType.PROVINCIAL && it.province == userProfile.activityProvince }
            2 -> classResources.filter { it.scope == ScopeType.NATIONWIDE }
            else -> classResources
        }
    }

    val filteredExams = remember(instructorExams, instructorUiState.scopeFilterIndex, userProfile.activityProvince) {
        when (instructorUiState.scopeFilterIndex) {
            1 -> instructorExams.filter { it.scope == ScopeType.PROVINCIAL && it.instructorProvince == userProfile.activityProvince }
            2 -> instructorExams.filter { it.scope == ScopeType.NATIONWIDE }
            else -> instructorExams
        }
    }

    val appColors = MaterialTheme.appColors
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(appColors.backgroundSubtle),
        contentPadding = PaddingValues(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (topModeSwitcherContent != null) {
            item(key = "classroom_top_mode_switcher") {
                topModeSwitcherContent()
            }
        }

        // Top Provincial Info Header & Tabs
        item(key = "classroom_provincial_header") {
            Surface(
                color = appColors.cardSurface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isInstructor) Icons.Default.School else Icons.Default.Person,
                                    contentDescription = null,
                                    tint = RedPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isInstructor) "Ù¾Ù†Ù„ Ú©Ù„Ø§Ø³ Ù…Ø±Ø¨ÛŒ Ù‡Ù„Ø§Ù„ Ø§Ø­Ù…Ø±" else "Ú©Ù„Ø§Ø³ Ø¢Ù…ÙˆØ²Ø´ Ø§Ø³ØªØ§Ù†ÛŒ Ùˆ Ø³Ø±Ø§Ø³Ø±ÛŒ",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = appColors.textAccentNavy,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Ø§Ø³ØªØ§Ù† ÙØ¹Ø§Ù„ÛŒØª: ${userProfile.activityProvince} | Ø¯Ø³ØªØ±Ø³ÛŒ: Ù…Ø·Ø§Ù„Ø¨ Ø§Ø³ØªØ§Ù†ÛŒ + Ø³Ø±Ø§Ø³Ø±ÛŒ",
                                    fontSize = 12.sp,
                                    color = appColors.textMuted
                                )
                            }
                        }

                        // Role Badge & Quick Instructor Registration Button for Students
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!isInstructor) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(RedPrimary)
                                        .clickable { onOpenInstructorRegistration() }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("classroom_register_instructor_btn")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = null,
                                            tint = WhitePure,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Ø«Ø¨Øªâ€ŒÙ†Ø§Ù… Ù…Ø±Ø¨ÛŒ",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = WhitePure
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isInstructor) appColors.redSoftContainer else appColors.navySoftContainer)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isInstructor) "Ù…Ø±Ø¨ÛŒ Ø±Ø³Ù…ÛŒ" else "ÙØ±Ø§Ú¯ÛŒØ±",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isInstructor) appColors.redOnSoftContainer else appColors.navyOnSoftContainer
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Adaptive Scrollable Tab Row so tabs never clip on narrow screens
                    ScrollableTabRow(
                        selectedTabIndex = safeSelectedTab,
                        edgePadding = 4.dp,
                        containerColor = Color.Transparent,
                        indicator = { tabPositions ->
                            if (safeSelectedTab < tabPositions.size) {
                                TabRowDefaults.SecondaryIndicator(
                                    Modifier.tabIndicatorOffset(tabPositions[safeSelectedTab]),
                                    color = RedPrimary,
                                    height = 3.dp
                                )
                            }
                        },
                        divider = {}
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = safeSelectedTab == index,
                                onClick = { selectedTab = index },
                                text = {
                                    Text(
                                        text = title,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        fontWeight = if (safeSelectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                        color = if (safeSelectedTab == index) appColors.redText else appColors.textMuted
                                    )
                                },
                                modifier = Modifier.testTag("classroom_tab_$index")
                            )
                        }
                    }
                }
            }
        }

        // Instructor shortcut: create a specialty course that is published to
        // both the website catalogue and the app in one step.
        if (isInstructor) {
            item(key = "classroom_create_course_banner") {
                CreateCourseBanner(onClick = { showCreateCourseDialog = true })
            }
        }

        // Main Tab Content (Directly inside unified LazyColumn so full page scrolls cleanly)
        when (safeSelectedTab) {
            0 -> {
                classResourcesItems(
                    resources = classResources,
                    userProvince = userProfile.activityProvince,
                    isInstructor = isInstructor,
                    onViewInApp = { res -> viewingResource = res },
                    onDownload = { res -> onDownloadResource(res) },
                    onOpenAddDialog = { showAddResourceDialog = true }
                )
            }
            1 -> {
                instructorExamsItems(
                    exams = instructorExams,
                    userProfile = userProfile,
                    onStartExam = onStartExam,
                    onOpenCreateExam = { showCreateExamDialog = true },
                    isInstructor = isInstructor,
                    onOpenPayment = onOpenPayment,
                    isExamUnlocked = isExamUnlocked
                )
            }
            2 -> {
                instructorPanelItems(
                    uiState = instructorUiState,
                    userProfile = userProfile,
                    resources = classResources,
                    filteredResources = filteredResources,
                    exams = instructorExams,
                    filteredExams = filteredExams,
                    submissions = studentSubmissions,
                    onToggleResourceDownloadPermission = onToggleResourceDownloadPermission,
                    onToggleResourceScope = onToggleResourceScope,
                    onStartExam = onStartExam,
                    onToggleExamStatus = onToggleExamStatus,
                    onToggleExamPremium = onToggleExamPremium,
                    allProvinces = allProvinces
                )
            }
        }
    }

    // Instructor Panel Modals (when Instructor Panel tab is active)
    if (isInstructor) {
        InstructorPanelDialogs(
            uiState = instructorUiState,
            userProvince = userProfile.activityProvince,
            onAddResource = onAddResource,
            onUpdateResource = onUpdateResource,
            onDownloadResource = onDownloadResource,
            onCreateExam = onCreateExam,
            onGradeSubmission = onGradeSubmission,
            onDeleteResource = onDeleteResource,
            onDeleteExam = onDeleteExam
        )
    }

    // In-App File Viewer Modal (Zero external apps required for PDF, PPTX, Images, Videos, Documents)
    viewingResource?.let { res ->
        InAppFileViewerDialog(
            resource = res,
            onDismiss = { viewingResource = null },
            onDownloadClick = if (res.allowDownload) {
                { onDownloadResource(res) }
            } else null
        )
    }

    // Add Resource Dialog (Real Device File Picker + Download Permission)
    if (showAddResourceDialog) {
        InstructorUploadOrEditResourceDialog(
            userProvince = userProfile.activityProvince,
            existingResource = null,
            onDismiss = { showAddResourceDialog = false },
            onConfirmAdd = { title, desc, fileType, fileName, fileSize, scope, allowDownload, localFilePath, mimeType ->
                onAddResource(title, desc, fileType, fileName, fileSize, scope, allowDownload, localFilePath, mimeType)
                showAddResourceDialog = false
            },
            onConfirmEdit = { _, _, _, _, _, _, _, _, _, _ -> }
        )
    }

    // Create Exam Dialog
    if (showCreateExamDialog) {
        CreateInstructorExamDialog(
            userProvince = userProfile.activityProvince,
            onDismiss = { showCreateExamDialog = false },
            onConfirm = { title, desc, scope, questions ->
                onCreateExam(title, desc, scope, questions)
                showCreateExamDialog = false
            }
        )
    }

    // Create Specialty Course Dialog
    if (showCreateCourseDialog) {
        CreateCourseDialog(
            categories = courseCategories,
            onDismiss = { showCreateCourseDialog = false },
            onConfirm = { title, desc, category, points, overview, steps ->
                onCreateCourse(title, desc, category, points, overview, steps)
                showCreateCourseDialog = false
            }
        )
    }

    // Grading Dialog
    if (activeGradingSubmission != null) {
        GradeStudentSubmissionDialog(
            submission = activeGradingSubmission!!,
            onDismiss = { activeGradingSubmission = null },
            onConfirm = { score, feedback ->
                onGradeSubmission(activeGradingSubmission!!.id, score, feedback)
                activeGradingSubmission = null
            }
        )
    }
}

private fun LazyListScope.classResourcesItems(
    resources: List<ClassResource>,
    userProvince: String,
    isInstructor: Boolean,
    onViewInApp: (ClassResource) -> Unit,
    onDownload: (ClassResource) -> Unit,
    onOpenAddDialog: () -> Unit
) {
    if (isInstructor) {
        item(key = "classroom_add_resource_banner") {
            val colors = MaterialTheme.appColors
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                border = if (colors.isDark) androidx.compose.foundation.BorderStroke(1.dp, colors.borderSubtle) else null,
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ø¨Ø§Ø±Ú¯Ø°Ø§Ø±ÛŒ Ø¬Ø²ÙˆÙ‡ØŒ Ù¾Ø§ÙˆØ±Ù¾ÙˆÛŒÙ†Øª ÛŒØ§ ÙØ§ÛŒÙ„ Ú©Ù„Ø§Ø³ÛŒ Ø¬Ø¯ÛŒØ¯",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Ù¾Ø´ØªÛŒØ¨Ø§Ù†ÛŒ Ø§Ø² PDFØŒ Ù¾Ø§ÙˆØ±Ù¾ÙˆÛŒÙ†ØªØŒ ØªØµÙˆÛŒØ± Ùˆ ÙˆÛŒØ¯ÛŒÙˆ â€¢ ØªØ¹ÛŒÛŒÙ† Ù…Ø¬ÙˆØ² Ø¯Ø§Ù†Ù„ÙˆØ¯",
                            fontSize = 11.sp,
                            color = colors.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onOpenAddDialog,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                        modifier = Modifier.testTag("add_resource_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = WhitePure
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Ø§ÙØ²ÙˆØ¯Ù† ÙØ§ÛŒÙ„", fontSize = 12.sp, color = WhitePure)
                    }
                }
            }
        }
    }

    item(key = "classroom_resources_count") {
        val colors = MaterialTheme.appColors
        Text(
            text = "Ø¬Ø²ÙˆØ§Øª Ùˆ ÙØ§ÛŒÙ„â€ŒÙ‡Ø§ÛŒ Ø¢Ù…ÙˆØ²Ø´ÛŒ Ø¯Ø± Ø¯Ø³ØªØ±Ø³ Ø´Ù…Ø§ (${resources.size} Ù…ÙˆØ±Ø¯)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }

    if (resources.isEmpty()) {
        item(key = "classroom_resources_empty") {
            val colors = MaterialTheme.appColors
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                border = if (colors.isDark) androidx.compose.foundation.BorderStroke(1.dp, colors.borderSubtle) else null,
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Ù‡Ù†ÙˆØ² ÙØ§ÛŒÙ„ÛŒ Ø¨Ø±Ø§ÛŒ Ø§Ø³ØªØ§Ù† $userProvince ÛŒØ§ Ø³Ø±Ø§Ø³Ø±ÛŒ Ø«Ø¨Øª Ù†Ø´Ø¯Ù‡ Ø§Ø³Øª.",
                        fontSize = 13.sp,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else {
        items(resources, key = { "class_res_${it.id}" }) { resource ->
            Box(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                ClassResourceCard(
                    resource = resource,
                    onViewInApp = { onViewInApp(resource) },
                    onDownload = { onDownload(resource) }
                )
            }
        }
    }
}

@Composable
fun ClassResourceCard(
    resource: ClassResource,
    onViewInApp: () -> Unit = {},
    onDownload: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    val typeUpper = resource.fileType.uppercase()
    val iconVector = when {
        typeUpper.contains("PPT") -> Icons.Default.Slideshow
        typeUpper.contains("IMAGE") -> Icons.Default.Image
        typeUpper.contains("VIDEO") -> Icons.Default.OndemandVideo
        else -> Icons.Default.Description
    }
    val iconBg = when {
        typeUpper.contains("PDF") -> appColors.redSoftContainer
        typeUpper.contains("PPT") -> appColors.warningSoftContainer
        typeUpper.contains("IMAGE") -> appColors.successSoftContainer
        else -> appColors.navySoftContainer
    }
    val iconTint = when {
        typeUpper.contains("PDF") -> appColors.redOnSoftContainer
        typeUpper.contains("PPT") -> appColors.warningAmber
        typeUpper.contains("IMAGE") -> appColors.success
        else -> appColors.navyOnSoftContainer
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
        border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onViewInApp() }
            .testTag("resource_card_${resource.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = resource.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Ù…Ø±Ø¨ÛŒ: ${resource.instructorName}",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }
                }

                // Scope Tag
                val isNationwide = resource.scope == ScopeType.NATIONWIDE
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isNationwide) NavyDark else RedPrimary)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isNationwide) Icons.Default.Public else Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = WhitePure,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isNationwide) "Ø³Ø±Ø§Ø³Ø±ÛŒ" else resource.province,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = resource.description,
                fontSize = 12.sp,
                color = appColors.textSecondary,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${resource.fileType} | Ø­Ø¬Ù…: ${resource.fileSize}",
                    fontSize = 11.sp,
                    color = appColors.textMuted
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (resource.allowDownload) appColors.successSoftContainer else appColors.cardSurfaceElevated
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (resource.allowDownload) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (resource.allowDownload) appColors.success else appColors.textMuted,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (resource.allowDownload) "Ù…Ø¬Ø§Ø² Ø¨Ù‡ Ø°Ø®ÛŒØ±Ù‡" else "ÙÙ‚Ø· Ù†Ù…Ø§ÛŒØ´ Ø¯Ø±ÙˆÙ†â€ŒØ¨Ø±Ù†Ø§Ù…Ù‡â€ŒØ§ÛŒ",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (resource.allowDownload) appColors.success else appColors.textMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = appColors.borderSubtle)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onViewInApp,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (appColors.isDark) NavyPrimary else NavyDark
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("view_resource_${resource.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = WhitePure,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Ù…Ø´Ø§Ù‡Ø¯Ù‡ Ø¯Ø± Ø¨Ø±Ù†Ø§Ù…Ù‡", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                }

                if (resource.allowDownload) {
                    OutlinedButton(
                        onClick = onDownload,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.redText),
                        border = androidx.compose.foundation.BorderStroke(1.dp, appColors.redBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("download_resource_${resource.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Ø°Ø®ÛŒØ±Ù‡ Ø¯Ø± Ø¯Ø³ØªÚ¯Ø§Ù‡", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun LazyListScope.instructorExamsItems(
    exams: List<InstructorExam>,
    userProfile: UserProfile,
    onStartExam: (InstructorExam) -> Unit,
    onOpenCreateExam: () -> Unit,
    isInstructor: Boolean,
    onOpenPayment: (InstructorExam) -> Unit = {},
    isExamUnlocked: (String) -> Boolean = { true }
) {
    if (isInstructor) {
        item(key = "classroom_create_exam_banner") {
            val colors = MaterialTheme.appColors
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                border = if (colors.isDark) androidx.compose.foundation.BorderStroke(1.dp, colors.borderSubtle) else null,
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ø·Ø±Ø§Ø­ÛŒ Ø¢Ø²Ù…ÙˆÙ† Ú©Ù„Ø§Ø³ÛŒ Ø¬Ø¯ÛŒØ¯",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Ø·Ø±Ø§Ø­ÛŒ Ø³ÙˆØ§Ù„Ø§Øª Ùˆ Ø§Ø±Ø²ÛŒØ§Ø¨ÛŒ Ù†Ù…Ø±Ù‡ ÙØ±Ø§Ú¯ÛŒØ±Ø§Ù† Ø§Ø³ØªØ§Ù† ÛŒØ§ Ú©Ù„ Ú©Ø´ÙˆØ±",
                            fontSize = 11.sp,
                            color = colors.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onOpenCreateExam,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                        modifier = Modifier.testTag("create_exam_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = WhitePure
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Ø³Ø§Ø®Øª Ø¢Ø²Ù…ÙˆÙ†", fontSize = 12.sp, color = WhitePure)
                    }
                }
            }
        }
    }

    item(key = "classroom_exams_count") {
        val colors = MaterialTheme.appColors
        Text(
            text = "Ø¢Ø²Ù…ÙˆÙ†â€ŒÙ‡Ø§ÛŒ Ú©Ù„Ø§Ø³ÛŒ Ø¨Ø±Ø§ÛŒ Ø´Ù…Ø§ (${exams.size} Ø¢Ø²Ù…ÙˆÙ†)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }

    if (exams.isEmpty()) {
        item(key = "classroom_exams_empty") {
            val colors = MaterialTheme.appColors
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
                border = if (colors.isDark) androidx.compose.foundation.BorderStroke(1.dp, colors.borderSubtle) else null,
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Assignment,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Ø¢Ø²Ù…ÙˆÙ†ÛŒ Ø¨Ø±Ø§ÛŒ Ø§Ø³ØªØ§Ù† ${userProfile.activityProvince} ÛŒØ§ Ø³Ø±Ø§Ø³Ø±ÛŒ ÙØ¹Ø§Ù„ Ù†ÛŒØ³Øª.",
                        fontSize = 13.sp,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else {
        items(exams, key = { "class_exam_${it.id}" }) { exam ->
            val isUnlocked = isExamUnlocked(exam.id)
            Box(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                InstructorExamCard(
                    exam = exam,
                    isUnlocked = isUnlocked,
                    onStart = { onStartExam(exam) },
                    onOpenPayment = { onOpenPayment(exam) }
                )
            }
        }
    }
}

@Composable
fun InstructorExamCard(
    exam: InstructorExam,
    isUnlocked: Boolean = true,
    onStart: () -> Unit,
    onOpenPayment: () -> Unit = {}
) {
    val appColors = MaterialTheme.appColors
    val isNationwide = exam.scope == ScopeType.NATIONWIDE

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (exam.isActive) appColors.cardSurface else appColors.cardSurfaceElevated
        ),
        elevation = CardDefaults.cardElevation(2.dp),
        border = when {
            !exam.isActive -> androidx.compose.foundation.BorderStroke(1.dp, appColors.borderStrong)
            appColors.isDark -> androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle)
            else -> null
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exam_card_${exam.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    !exam.isActive -> appColors.borderSubtle
                                    exam.isPremium && !isUnlocked -> GoldBadge.copy(alpha = 0.2f)
                                    else -> appColors.redSoftContainer
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (exam.isPremium && !isUnlocked) Icons.Default.Lock else Icons.AutoMirrored.Filled.Assignment,
                            contentDescription = null,
                            tint = when {
                                !exam.isActive -> appColors.textMuted
                                exam.isPremium && !isUnlocked -> GoldBadge
                                else -> appColors.redOnSoftContainer
                            },
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = exam.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (exam.isActive) appColors.textPrimary else appColors.textMuted
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Ø·Ø±Ø§Ø­: ${exam.instructorName} (${exam.instructorProvince})",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }
                }

                // Scope Tag & Status Badge
                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isNationwide) NavyDark else RedPrimary)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isNationwide) "Ø³Ø±Ø§Ø³Ø±ÛŒ" else exam.instructorProvince,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure
                        )
                    }

                    if (!exam.isActive) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = appColors.borderSubtle
                        ) {
                            Text(
                                text = "ØºÛŒØ±ÙØ¹Ø§Ù„ Ù…ÙˆÙ‚Øª",
                                fontSize = 9.sp,
                                color = appColors.textMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = exam.description,
                fontSize = 12.sp,
                color = appColors.textSecondary
            )

            if (exam.isPremium && !isUnlocked) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GoldBadge.copy(alpha = 0.14f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldBadge.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = GoldBadge, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ø¯Ø³ØªØ±Ø³ÛŒ ÙˆÛŒÚ˜Ù‡ Ú©Ù„Ø§Ø³ÛŒ Ø¨Ù‡ Ø¨Ø§Ù†Ú© Ù†Ù…ÙˆÙ†Ù‡ Ø³ÙˆØ§Ù„Ø§Øª",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.textPrimary
                            )
                        }
                        Text(
                            text = "Ù†ÛŒØ§Ø²Ù…Ù†Ø¯ Ú©Ø¯ Ú©Ù„Ø§Ø³ÛŒ / Ø¨ÙˆØ±Ø³ÛŒÙ‡",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = appColors.redText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = appColors.borderSubtle)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${exam.questions.size} Ø³ÙˆØ§Ù„ â€¢ Ø²Ù…Ø§Ù†: ${exam.timeLimitMinutes} Ø¯Ù‚ÛŒÙ‚Ù‡",
                    fontSize = 11.sp,
                    color = appColors.textMuted
                )

                when {
                    !exam.isActive -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                disabledContainerColor = appColors.borderStrong,
                                disabledContentColor = appColors.textMuted
                            ),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(text = "ØºÛŒØ±ÙØ¹Ø§Ù„ ØªÙˆØ³Ø· Ù…Ø±Ø¨ÛŒ", fontSize = 11.sp)
                        }
                    }
                    exam.isPremium && !isUnlocked -> {
                        Button(
                            onClick = onOpenPayment,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("pay_exam_button_${exam.id}")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = WhitePure, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "ÙØ¹Ø§Ù„â€ŒØ³Ø§Ø²ÛŒ Ø¯Ø³ØªØ±Ø³ÛŒ Ø¢Ø²Ù…ÙˆÙ†", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                            }
                        }
                    }
                    else -> {
                        Button(
                            onClick = onStart,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("start_exam_${exam.id}")
                        ) {
                            Text(text = "Ø´Ø±ÙˆØ¹ Ø¢Ø²Ù…ÙˆÙ†", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                        }
                    }
                }
            }
        }
    }
}

// Dialog: Create Instructor Exam
@Composable
fun CreateInstructorExamDialog(
    userProvince: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, desc: String, scope: ScopeType, questions: List<QuizQuestion>) -> Unit
) {
    val appColors = MaterialTheme.appColors
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedScope by remember { mutableStateOf(ScopeType.PROVINCIAL) }
    var q1Text by remember { mutableStateOf("") }
    var q1Opt0 by remember { mutableStateOf("") }
    var q1Opt1 by remember { mutableStateOf("") }
    var q1Opt2 by remember { mutableStateOf("") }
    var q1Opt3 by remember { mutableStateOf("") }
    var q1Correct by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ø·Ø±Ø§Ø­ÛŒ Ø¢Ø²Ù…ÙˆÙ† Ú©Ù„Ø§Ø³ÛŒ Ø¬Ø¯ÛŒØ¯",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Ø¨Ø³ØªÙ†", tint = appColors.textMuted)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Ø¹Ù†ÙˆØ§Ù† Ø¢Ø²Ù…ÙˆÙ†", fontSize = 12.sp) },
                    placeholder = { Text("Ù…Ø«Ø§Ù„: Ú©ÙˆÛŒÛŒØ² Ú©Ù„Ø§Ø³ÛŒ Ø§Ø­ÛŒØ§ÛŒ Ù‚Ù„Ø¨ÛŒ Ø±ÛŒÙˆÛŒ", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("ØªÙˆØ¶ÛŒØ­Ø§Øª Ùˆ Ø±Ø§Ù‡Ù†Ù…Ø§ÛŒ Ø´Ø±Ú©Øª Ø¯Ø± Ø¢Ø²Ù…ÙˆÙ†", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Scope
                Text(
                    text = "Ù…Ø­Ø¯ÙˆØ¯Ù‡ Ø¨Ø±Ú¯Ø²Ø§Ø±ÛŒ Ø¢Ø²Ù…ÙˆÙ†:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedScope == ScopeType.PROVINCIAL,
                            onClick = { selectedScope = ScopeType.PROVINCIAL },
                            label = { Text("ÙÙ‚Ø· Ø§Ø³ØªØ§Ù† Ù…Ù† ($userProvince)", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = appColors.redSoftContainer,
                                selectedLabelColor = appColors.redOnSoftContainer,
                                containerColor = appColors.cardSurface,
                                labelColor = appColors.textPrimary
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedScope == ScopeType.NATIONWIDE,
                            onClick = { selectedScope = ScopeType.NATIONWIDE },
                            label = { Text("Ø³Ø±Ø§Ø³Ø±ÛŒ Ú©Ø´ÙˆØ±", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = appColors.navySoftContainer,
                                selectedLabelColor = appColors.navyOnSoftContainer,
                                containerColor = appColors.cardSurface,
                                labelColor = appColors.textPrimary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = appColors.borderSubtle)
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Ø³ÙˆØ§Ù„ Ù†Ù…ÙˆÙ†Ù‡ Ø¨Ø±Ø§ÛŒ Ø¢Ø²Ù…ÙˆÙ†:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = q1Text,
                    onValueChange = { q1Text = it },
                    label = { Text("Ù…ØªÙ† Ø³ÙˆØ§Ù„", fontSize = 11.sp) },
                    placeholder = { Text("Ù…Ø«Ø§Ù„: Ù†Ø³Ø¨Øª Ù…Ø§Ø³Ø§Ú˜ Ø¨Ù‡ ØªÙ†ÙØ³ Ø¯Ø± Ø§Ø­ÛŒØ§ÛŒ Ø¨Ø²Ø±Ú¯Ø³Ø§Ù„ Ú†Ù‚Ø¯Ø± Ø§Ø³ØªØŸ", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = q1Opt0,
                    onValueChange = { q1Opt0 = it },
                    label = { Text("Ú¯Ø²ÛŒÙ†Ù‡ Û± (ØµØ­ÛŒØ­)", fontSize = 11.sp) },
                    placeholder = { Text("Û³Û° Ù…Ø§Ø³Ø§Ú˜ Ø¨Ù‡ Û² ØªÙ†ÙØ³", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = q1Opt1,
                    onValueChange = { q1Opt1 = it },
                    label = { Text("Ú¯Ø²ÛŒÙ†Ù‡ Û²", fontSize = 11.sp) },
                    placeholder = { Text("Û±Ûµ Ù…Ø§Ø³Ø§Ú˜ Ø¨Ù‡ Û² ØªÙ†ÙØ³", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = q1Opt2,
                    onValueChange = { q1Opt2 = it },
                    label = { Text("Ú¯Ø²ÛŒÙ†Ù‡ Û³", fontSize = 11.sp) },
                    placeholder = { Text("ÙÙ‚Ø· Ù…Ø§Ø³Ø§Ú˜ Ø¨Ø¯ÙˆÙ† ØªÙ†ÙØ³", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth()
                )

                error?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = err, fontSize = 11.sp, color = appColors.redText)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (title.isBlank()) {
                            error = "Ø¹Ù†ÙˆØ§Ù† Ø¢Ø²Ù…ÙˆÙ† Ù†Ù…ÛŒâ€ŒØªÙˆØ§Ù†Ø¯ Ø®Ø§Ù„ÛŒ Ø¨Ø§Ø´Ø¯."
                            return@Button
                        }
                        if (q1Text.isBlank()) {
                            error = "Ù…ØªÙ† Ø³ÙˆØ§Ù„ Ø§ÙˆÙ„ Ø¢Ø²Ù…ÙˆÙ† Ù†Ù…ÛŒâ€ŒØªÙˆØ§Ù†Ø¯ Ø®Ø§Ù„ÛŒ Ø¨Ø§Ø´Ø¯."
                            return@Button
                        }
                        val opt0 = q1Opt0.trim()
                        val opt1 = q1Opt1.trim()
                        val opt2 = q1Opt2.trim()
                        if (opt0.isBlank() || opt1.isBlank() || opt2.isBlank()) {
                            error = "Ù„Ø·ÙØ§Ù‹ Ù‡Ø± Û³ Ú¯Ø²ÛŒÙ†Ù‡ Ø³ÙˆØ§Ù„ Ø±Ø§ ØªÚ©Ù…ÛŒÙ„ Ú©Ù†ÛŒØ¯."
                            return@Button
                        }
                        val optionsList = listOfNotNull(
                            opt0,
                            opt1,
                            opt2,
                            q1Opt3.trim().takeIf { it.isNotBlank() }
                        )
                        val question = QuizQuestion(
                            id = 1,
                            questionText = q1Text.trim(),
                            options = optionsList,
                            correctOptionIndex = q1Correct.coerceIn(0, optionsList.lastIndex),
                            explanation = "Ù¾Ø§Ø³Ø® ØµØ­ÛŒØ­: ${optionsList[q1Correct.coerceIn(0, optionsList.lastIndex)]}"
                        )
                        error = null
                        onConfirm(title.trim(), description.trim(), selectedScope, listOf(question))
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_create_exam")
                ) {
                    Text(text = "Ø§ÛŒØ¬Ø§Ø¯ Ø¢Ø²Ù…ÙˆÙ† Ú©Ù„Ø§Ø³ÛŒ", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                }
            }
        }
    }
}

// Dialog: Grade Student Submission
@Composable
fun GradeStudentSubmissionDialog(
    submission: StudentExamSubmission,
    onDismiss: () -> Unit,
    onConfirm: (score: Int, feedback: String) -> Unit
) {
    val appColors = MaterialTheme.appColors
    var scoreSlider by remember { mutableFloatStateOf(submission.scorePercentage.toFloat()) }
    var feedback by remember { mutableStateOf(submission.instructorFeedback) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ø«Ø¨Øª Ù†Ù…Ø±Ù‡ Ùˆ Ø§Ø±Ø²ÛŒØ§Ø¨ÛŒ ÙØ±Ø§Ú¯ÛŒØ±",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Ø¨Ø³ØªÙ†", tint = appColors.textMuted)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Student Details Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(appColors.cardSurfaceElevated)
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "Ù†Ø§Ù… ÙØ±Ø§Ú¯ÛŒØ±: ${submission.studentName}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = "Ú©Ø¯ Ù…Ù„ÛŒ: ${submission.studentNationalCode} | Ø§Ø³ØªØ§Ù†: ${submission.studentProvince}",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                        Text(
                            text = "Ø¢Ø²Ù…ÙˆÙ†: ${submission.examTitle}",
                            fontSize = 11.sp,
                            color = appColors.textAccentNavy
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Score Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ù†Ù…Ø±Ù‡ Ø§Ø®ØªØµØ§Øµ Ø¯Ø§Ø¯Ù‡ Ø´Ø¯Ù‡:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    Text(
                        text = "${scoreSlider.toInt()} Ø§Ø² Û±Û°Û°",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.redText
                    )
                }

                Slider(
                    value = scoreSlider,
                    onValueChange = { scoreSlider = it },
                    valueRange = 0f..100f,
                    steps = 19,
                    colors = SliderDefaults.colors(
                        thumbColor = RedPrimary,
                        activeTrackColor = RedPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = feedback,
                    onValueChange = { feedback = it },
                    label = { Text("Ø¨Ø§Ø²Ø®ÙˆØ±Ø¯ Ùˆ Ø±Ø§Ù‡Ù†Ù…Ø§ÛŒÛŒ Ù…Ø±Ø¨ÛŒ Ø¨Ø±Ø§ÛŒ ÙØ±Ø§Ú¯ÛŒØ±", fontSize = 12.sp) },
                    placeholder = { Text("Ù…Ø«Ø§Ù„: Ù¾Ø§Ø³Ø®â€ŒÙ‡Ø§ Ø¨Ø³ÛŒØ§Ø± Ø®ÙˆØ¨ Ø¨ÙˆØ¯ØŒ Ø¯Ø± Ø¨Ø®Ø´ Ù…Ø§Ø³Ø§Ú˜ Ù‚Ù„Ø¨ÛŒ Ø¯Ù‚Øª Ø¨ÛŒØ´ØªØ±ÛŒ Ø´ÙˆØ¯.", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        onConfirm(scoreSlider.toInt(), feedback.trim())
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_grade_submission")
                ) {
                    Text(text = "Ø«Ø¨Øª Ù†Ù…Ø±Ù‡ Ùˆ Ø§Ø±Ø³Ø§Ù„ Ø¨Ø±Ø§ÛŒ ÙØ±Ø§Ú¯ÛŒØ±", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                }
            }
        }
    }
}

// Banner: create a new specialty course (published to site + app)
@Composable
private fun CreateCourseBanner(onClick: () -> Unit) {
    val colors = MaterialTheme.appColors
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colors.cardSurface),
        border = if (colors.isDark) androidx.compose.foundation.BorderStroke(1.dp, colors.borderSubtle) else null,
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier
            .widthIn(max = 840.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("create_course_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ساخت دوره تخصصی جدید",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "دوره در دسته انتخابی ثبت و همزمان در سایت و اپلیکیشن نمایش داده می‌شود",
                    fontSize = 11.sp,
                    color = colors.textMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                modifier = Modifier.testTag("add_course_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = WhitePure
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "افزودن دوره جدید", fontSize = 12.sp, color = WhitePure)
            }
        }
    }
}

// Dialog: create a new specialty course
@Composable
fun CreateCourseDialog(
    categories: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, shortDesc: String, category: String, points: Int, overview: String, steps: List<String>) -> Unit
) {
    val appColors = MaterialTheme.appColors
    val availableCategories = remember(categories) { categories.filter { it.isNotBlank() && it != "همه" } }
    var title by remember { mutableStateOf("") }
    var shortDesc by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(availableCategories.firstOrNull().orEmpty()) }
    var customCategory by remember { mutableStateOf("") }
    var pointsText by remember { mutableStateOf("60") }
    var overview by remember { mutableStateOf("") }
    var stepsText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "افزودن دوره جدید",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "بستن", tint = appColors.textMuted)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان دوره", fontSize = 12.sp) },
                    placeholder = { Text("مثال: کمک‌های اولیه در حوادث جاده‌ای", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth().testTag("course_title_field"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = shortDesc,
                    onValueChange = { shortDesc = it },
                    label = { Text("توضیح کوتاه", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "دسته‌بندی دوره:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (availableCategories.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableCategories) { category ->
                            FilterChip(
                                selected = customCategory.isBlank() && selectedCategory == category,
                                onClick = {
                                    selectedCategory = category
                                    customCategory = ""
                                },
                                label = { Text(category, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = appColors.redSoftContainer,
                                    selectedLabelColor = appColors.redOnSoftContainer,
                                    containerColor = appColors.cardSurface,
                                    labelColor = appColors.textPrimary
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = customCategory,
                    onValueChange = { customCategory = it },
                    label = { Text("یا نام دسته جدید (اختیاری)", fontSize = 12.sp) },
                    placeholder = { Text("مثلاً: دوره‌های تخصصی امداد", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth().testTag("course_category_field"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = pointsText,
                    onValueChange = { pointsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("امتیاز دوره", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = overview,
                    onValueChange = { overview = it },
                    label = { Text("معرفی دوره", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it },
                    label = { Text("گام‌های آموزشی (هر گام در یک خط)", fontSize = 12.sp) },
                    placeholder = { Text("گام اول\nگام دوم\nگام سوم", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth().testTag("course_steps_field"),
                    minLines = 4
                )

                if (error != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = error!!, fontSize = 11.sp, color = appColors.redOnSoftContainer)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        val steps = stepsText.lines().map { it.trim() }.filter { it.isNotBlank() }
                        val category = customCategory.trim().ifBlank { selectedCategory }
                        when {
                            title.isBlank() -> error = "عنوان دوره را وارد کنید."
                            steps.isEmpty() -> error = "حداقل یک گام آموزشی وارد کنید."
                            category.isBlank() -> error = "یک دسته‌بندی انتخاب یا نام دسته جدید را وارد کنید."
                            else -> onConfirm(
                                title.trim(),
                                shortDesc.trim(),
                                category,
                                pointsText.toIntOrNull() ?: 60,
                                overview.trim(),
                                steps
                            )
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_create_course")
                ) {
                    Text(
                        text = "ثبت دوره و انتشار در سایت و اپلیکیشن",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhitePure
                    )
                }
            }
        }
    }
}