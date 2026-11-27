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
import java.util.Locale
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
    topModeSwitcherContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: جزوات و فایل‌ها, 1: آزمون‌های مربیان, 2: پنل مربی (اگر مربی باشد)
    var showAddResourceDialog by remember { mutableStateOf(false) }
    var showCreateExamDialog by remember { mutableStateOf(false) }
    var activeGradingSubmission by remember { mutableStateOf<StudentExamSubmission?>(null) }
    var viewingResource by remember { mutableStateOf<ClassResource?>(null) }

    val instructorUiState = rememberInstructorPanelUiState()
    val isInstructor = userProfile.role == UserRole.INSTRUCTOR
    val tabs = if (isInstructor) {
        listOf("جزوات و فایل‌ها", "آزمون‌ها", "پنل اختصاصی مربی")
    } else {
        listOf("جزوات و فایل‌ها", "آزمون‌های مربیان")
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
                                    text = if (isInstructor) "پنل کلاس مربی هلال احمر" else "کلاس آموزش استانی و سراسری",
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
                                    text = "استان فعالیت: ${userProfile.activityProvince} | دسترسی: مطالب استانی + سراسری",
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
                                            text = "ثبت‌نام مربی",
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
                                    text = if (isInstructor) "مربی رسمی" else "فراگیر",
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
                            text = "بارگذاری جزوه، پاورپوینت یا فایل کلاسی جدید",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "پشتیبانی از PDF، پاورپوینت، تصویر و ویدیو • تعیین مجوز دانلود",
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
                        Text(text = "افزودن فایل", fontSize = 12.sp, color = WhitePure)
                    }
                }
            }
        }
    }

    item(key = "classroom_resources_count") {
        val colors = MaterialTheme.appColors
        Text(
            text = "جزوات و فایل‌های آموزشی در دسترس شما (${resources.size} مورد)",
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
                        text = "هنوز فایلی برای استان $userProvince یا سراسری ثبت نشده است.",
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
                            text = "مربی: ${resource.instructorName}",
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
                            text = if (isNationwide) "سراسری" else resource.province,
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
                    text = "${resource.fileType} | حجم: ${resource.fileSize}",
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
                            text = if (resource.allowDownload) "مجاز به ذخیره" else "فقط نمایش درون‌برنامه‌ای",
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
                    Text(text = "مشاهده در برنامه", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WhitePure)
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
                        Text(text = "ذخیره در دستگاه", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                            text = "طراحی آزمون کلاسی جدید",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "طراحی سوالات و ارزیابی نمره فراگیران استان یا کل کشور",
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
                        Text(text = "ساخت آزمون", fontSize = 12.sp, color = WhitePure)
                    }
                }
            }
        }
    }

    item(key = "classroom_exams_count") {
        val colors = MaterialTheme.appColors
        Text(
            text = "آزمون‌های کلاسی برای شما (${exams.size} آزمون)",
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
                        text = "آزمونی برای استان ${userProfile.activityProvince} یا سراسری فعال نیست.",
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
                            text = "طراح: ${exam.instructorName} (${exam.instructorProvince})",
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
                            text = if (isNationwide) "سراسری" else exam.instructorProvince,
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
                                text = "غیرفعال موقت",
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
                                text = "دسترسی ویژه به بانک نمونه سوالات و آزمون",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.textPrimary
                            )
                        }
                        Text(
                            text = "${String.format(Locale.US, "%,d", if (exam.priceRials > 0) exam.priceRials else 350000L)} ریال",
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
                    text = "${exam.questions.size} سوال • زمان: ${exam.timeLimitMinutes} دقیقه",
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
                            Text(text = "غیرفعال توسط مربی", fontSize = 11.sp)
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
                                Text(text = "خرید و فعال‌سازی آنلاین", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WhitePure)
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
                            Text(text = "شروع آزمون", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WhitePure)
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
                        text = "طراحی آزمون کلاسی جدید",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "بستن", tint = appColors.textMuted)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان آزمون", fontSize = 12.sp) },
                    placeholder = { Text("مثال: کوییز کلاسی احیای قلبی ریوی", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات و راهنمای شرکت در آزمون", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Scope
                Text(
                    text = "محدوده برگزاری آزمون:",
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
                            label = { Text("فقط استان من ($userProvince)", fontSize = 11.sp) },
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
                            label = { Text("سراسری کشور", fontSize = 11.sp) },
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
                    text = "سوال نمونه برای آزمون:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = q1Text,
                    onValueChange = { q1Text = it },
                    label = { Text("متن سوال", fontSize = 11.sp) },
                    placeholder = { Text("مثال: نسبت ماساژ به تنفس در احیای بزرگسال چقدر است؟", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = q1Opt0,
                    onValueChange = { q1Opt0 = it },
                    label = { Text("گزینه ۱ (صحیح)", fontSize = 11.sp) },
                    placeholder = { Text("۳۰ ماساژ به ۲ تنفس", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = q1Opt1,
                    onValueChange = { q1Opt1 = it },
                    label = { Text("گزینه ۲", fontSize = 11.sp) },
                    placeholder = { Text("۱۵ ماساژ به ۲ تنفس", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = q1Opt2,
                    onValueChange = { q1Opt2 = it },
                    label = { Text("گزینه ۳", fontSize = 11.sp) },
                    placeholder = { Text("فقط ماساژ بدون تنفس", fontSize = 10.sp) },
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
                            error = "عنوان آزمون نمی‌تواند خالی باشد."
                            return@Button
                        }
                        if (q1Text.isBlank()) {
                            error = "متن سوال اول آزمون نمی‌تواند خالی باشد."
                            return@Button
                        }
                        val opt0 = q1Opt0.trim()
                        val opt1 = q1Opt1.trim()
                        val opt2 = q1Opt2.trim()
                        if (opt0.isBlank() || opt1.isBlank() || opt2.isBlank()) {
                            error = "لطفاً هر ۳ گزینه سوال را تکمیل کنید."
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
                            explanation = "پاسخ صحیح: ${optionsList[q1Correct.coerceIn(0, optionsList.lastIndex)]}"
                        )
                        error = null
                        onConfirm(title.trim(), description.trim(), selectedScope, listOf(question))
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_create_exam")
                ) {
                    Text(text = "ایجاد آزمون کلاسی", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WhitePure)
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
                        text = "ثبت نمره و ارزیابی فراگیر",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "بستن", tint = appColors.textMuted)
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
                            text = "نام فراگیر: ${submission.studentName}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = "کد ملی: ${submission.studentNationalCode} | استان: ${submission.studentProvince}",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                        Text(
                            text = "آزمون: ${submission.examTitle}",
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
                        text = "نمره اختصاص داده شده:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    Text(
                        text = "${scoreSlider.toInt()} از ۱۰۰",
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
                    label = { Text("بازخورد و راهنمایی مربی برای فراگیر", fontSize = 12.sp) },
                    placeholder = { Text("مثال: پاسخ‌ها بسیار خوب بود، در بخش ماساژ قلبی دقت بیشتری شود.", fontSize = 11.sp) },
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
                    Text(text = "ثبت نمره و ارسال برای فراگیر", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                }
            }
        }
    }
}
