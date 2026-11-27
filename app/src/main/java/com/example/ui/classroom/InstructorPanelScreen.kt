package com.example.ui.classroom

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.ClassResource
import com.example.model.InstructorExam
import com.example.model.QuizQuestion
import com.example.model.ScopeType
import com.example.model.StudentExamSubmission
import com.example.model.UserProfile
import com.example.ui.components.InAppFileViewerDialog
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import com.example.util.FileStorageHelper

/**
 * State holder for Instructor Panel tabs, filters, and modal dialogs so both standalone
 * [InstructorPanelScreen] and unified-scroll [ClassroomScreen] share identical behavior.
 */
class InstructorPanelUiState {
    var activeSubTab by mutableIntStateOf(0)
    var scopeFilterIndex by mutableIntStateOf(0)
    var formatFilter by mutableStateOf("همه")
    var fileSearchQuery by mutableStateOf("")
    var gradingStatusFilter by mutableIntStateOf(0)
    var showAddFileDialog by mutableStateOf(false)
    var resourceToEdit by mutableStateOf<ClassResource?>(null)
    var showCreateExamDialog by mutableStateOf(false)
    var previewResource by mutableStateOf<ClassResource?>(null)
    var activeGradingSubmission by mutableStateOf<StudentExamSubmission?>(null)
    var resourceToDelete by mutableStateOf<ClassResource?>(null)
    var examToDelete by mutableStateOf<InstructorExam?>(null)
}

@Composable
fun rememberInstructorPanelUiState(): InstructorPanelUiState = remember { InstructorPanelUiState() }

/**
 * Modern, dedicated Instructor Panel UI for Red Crescent certified trainers.
 * Uses a single unified LazyColumn so headers, filters, file tools, and lists scroll cleanly
 * together without clipping on compact phones, foldables, or landscape layouts.
 */
@Composable
fun InstructorPanelScreen(
    userProfile: UserProfile,
    resources: List<ClassResource>,
    exams: List<InstructorExam>,
    submissions: List<StudentExamSubmission>,
    onAddResource: (title: String, desc: String, fileType: String, fileName: String, fileSize: String, scope: ScopeType, allowDownload: Boolean, localFilePath: String, mimeType: String) -> Unit,
    onUpdateResource: (resourceId: String, title: String, desc: String, scope: ScopeType, allowDownload: Boolean, fileType: String?, fileName: String?, fileSize: String?, localFilePath: String?, mimeType: String?) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onToggleResourceDownloadPermission: (String) -> Unit = {},
    onToggleResourceScope: (String) -> Unit = {},
    onDownloadResource: (ClassResource) -> Unit = {},
    onCreateExam: (title: String, desc: String, scope: ScopeType, questions: List<QuizQuestion>) -> Unit,
    onGradeSubmission: (submissionId: String, newScore: Int, feedback: String) -> Unit,
    onStartExam: (InstructorExam) -> Unit,
    onDeleteResource: (String) -> Unit = {},
    onDeleteExam: (String) -> Unit = {},
    onToggleExamStatus: (String) -> Unit = {},
    onToggleExamPremium: (String) -> Unit = {},
    allProvinces: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    val uiState = rememberInstructorPanelUiState()

    val filteredResources = remember(resources, uiState.scopeFilterIndex, userProfile.activityProvince) {
        when (uiState.scopeFilterIndex) {
            1 -> resources.filter { it.scope == ScopeType.PROVINCIAL && it.province == userProfile.activityProvince }
            2 -> resources.filter { it.scope == ScopeType.NATIONWIDE }
            else -> resources
        }
    }

    val filteredExams = remember(exams, uiState.scopeFilterIndex, userProfile.activityProvince) {
        when (uiState.scopeFilterIndex) {
            1 -> exams.filter { it.scope == ScopeType.PROVINCIAL && it.instructorProvince == userProfile.activityProvince }
            2 -> exams.filter { it.scope == ScopeType.NATIONWIDE }
            else -> exams
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.appColors.backgroundSubtle),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        instructorPanelItems(
            uiState = uiState,
            userProfile = userProfile,
            resources = resources,
            filteredResources = filteredResources,
            exams = exams,
            filteredExams = filteredExams,
            submissions = submissions,
            onToggleResourceDownloadPermission = onToggleResourceDownloadPermission,
            onToggleResourceScope = onToggleResourceScope,
            onStartExam = onStartExam,
            onToggleExamStatus = onToggleExamStatus,
            onToggleExamPremium = onToggleExamPremium,
            allProvinces = allProvinces
        )
    }

    InstructorPanelDialogs(
        uiState = uiState,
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

fun LazyListScope.instructorPanelItems(
    uiState: InstructorPanelUiState,
    userProfile: UserProfile,
    resources: List<ClassResource>,
    filteredResources: List<ClassResource>,
    exams: List<InstructorExam>,
    filteredExams: List<InstructorExam>,
    submissions: List<StudentExamSubmission>,
    onToggleResourceDownloadPermission: (String) -> Unit,
    onToggleResourceScope: (String) -> Unit,
    onStartExam: (InstructorExam) -> Unit,
    onToggleExamStatus: (String) -> Unit,
    onToggleExamPremium: (String) -> Unit,
    allProvinces: List<String>
) {
    // Instructor Header Card
    item(key = "instructor_header_card") {
        InstructorHeaderCard(
            userProfile = userProfile,
            totalResources = resources.size,
            totalExams = exams.size,
            totalSubmissions = submissions.size,
            totalDownloads = resources.sumOf { it.downloadCount }
        )
    }

    // Sub-Navigation Scrollable Tabs
    item(key = "instructor_sub_tabs") {
        val appColors = MaterialTheme.appColors
        Surface(
            color = appColors.cardSurface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            ScrollableTabRow(
                selectedTabIndex = uiState.activeSubTab,
                edgePadding = 12.dp,
                containerColor = Color.Transparent,
                indicator = { tabPositions ->
                    if (uiState.activeSubTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[uiState.activeSubTab]),
                            color = appColors.redText,
                            height = 3.dp
                        )
                    }
                },
                divider = {}
            ) {
                Tab(
                    selected = uiState.activeSubTab == 0,
                    onClick = { uiState.activeSubTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (uiState.activeSubTab == 0) appColors.redText else appColors.textMuted
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "مدیریت اسناد و PDF",
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = if (uiState.activeSubTab == 0) FontWeight.Bold else FontWeight.Medium,
                                color = if (uiState.activeSubTab == 0) appColors.redText else appColors.textMuted
                            )
                        }
                    },
                    modifier = Modifier.testTag("instructor_tab_files")
                )

                Tab(
                    selected = uiState.activeSubTab == 1,
                    onClick = { uiState.activeSubTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Quiz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (uiState.activeSubTab == 1) appColors.redText else appColors.textMuted
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "آزمون‌ساز شاگردان",
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = if (uiState.activeSubTab == 1) FontWeight.Bold else FontWeight.Medium,
                                color = if (uiState.activeSubTab == 1) appColors.redText else appColors.textMuted
                            )
                        }
                    },
                    modifier = Modifier.testTag("instructor_tab_exams")
                )

                Tab(
                    selected = uiState.activeSubTab == 2,
                    onClick = { uiState.activeSubTab = 2 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Grade,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (uiState.activeSubTab == 2) appColors.redText else appColors.textMuted
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "کارنامه و نمره‌دهی",
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = if (uiState.activeSubTab == 2) FontWeight.Bold else FontWeight.Medium,
                                color = if (uiState.activeSubTab == 2) appColors.redText else appColors.textMuted
                            )
                        }
                    },
                    modifier = Modifier.testTag("instructor_tab_grading")
                )

                Tab(
                    selected = uiState.activeSubTab == 3,
                    onClick = { uiState.activeSubTab = 3 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (uiState.activeSubTab == 3) appColors.redText else appColors.textMuted
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "داشبورد تحلیلی",
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = if (uiState.activeSubTab == 3) FontWeight.Bold else FontWeight.Medium,
                                color = if (uiState.activeSubTab == 3) appColors.redText else appColors.textMuted
                            )
                        }
                    },
                    modifier = Modifier.testTag("instructor_tab_dashboard")
                )
            }
        }
    }

    // Scope Filter Controller (in files and exams)
    if (uiState.activeSubTab == 0 || uiState.activeSubTab == 1) {
        item(key = "instructor_scope_filter") {
            ScopeFilterBar(
                selectedScopeIndex = uiState.scopeFilterIndex,
                userProvince = userProfile.activityProvince,
                onScopeSelected = { uiState.scopeFilterIndex = it }
            )
        }
    }

    when (uiState.activeSubTab) {
        0 -> {
            instructorFileManagerItems(
                resources = filteredResources,
                userProvince = userProfile.activityProvince,
                formatFilter = uiState.formatFilter,
                onFormatFilterChange = { uiState.formatFilter = it },
                searchQuery = uiState.fileSearchQuery,
                onSearchQueryChange = { uiState.fileSearchQuery = it },
                onOpenAddFileDialog = { uiState.showAddFileDialog = true },
                onPreviewFile = { res -> uiState.previewResource = res },
                onEditResource = { res -> uiState.resourceToEdit = res },
                onToggleDownloadPermission = { res -> onToggleResourceDownloadPermission(res.id) },
                onToggleScope = { res -> onToggleResourceScope(res.id) },
                onDeleteResource = { res -> uiState.resourceToDelete = res }
            )
        }
        1 -> {
            instructorExamManagerItems(
                exams = filteredExams,
                onOpenCreateExamDialog = { uiState.showCreateExamDialog = true },
                onStartExam = onStartExam,
                onDeleteExam = { exam -> uiState.examToDelete = exam },
                onToggleExamStatus = onToggleExamStatus,
                onToggleExamPremium = onToggleExamPremium
            )
        }
        2 -> {
            instructorGradingHubItems(
                submissions = submissions,
                statusFilter = uiState.gradingStatusFilter,
                onStatusFilterChange = { uiState.gradingStatusFilter = it },
                onGradeClick = { sub -> uiState.activeGradingSubmission = sub }
            )
        }
        3 -> {
            item(key = "instructor_dashboard_view") {
                InstructorDashboardView(
                    submissions = submissions,
                    allProvinces = allProvinces,
                    examsCount = exams.size,
                    resourcesCount = resources.size
                )
            }
        }
    }
}

@Composable
fun InstructorPanelDialogs(
    uiState: InstructorPanelUiState,
    userProvince: String,
    onAddResource: (title: String, desc: String, fileType: String, fileName: String, fileSize: String, scope: ScopeType, allowDownload: Boolean, localFilePath: String, mimeType: String) -> Unit,
    onUpdateResource: (resourceId: String, title: String, desc: String, scope: ScopeType, allowDownload: Boolean, fileType: String?, fileName: String?, fileSize: String?, localFilePath: String?, mimeType: String?) -> Unit,
    onDownloadResource: (ClassResource) -> Unit,
    onCreateExam: (title: String, desc: String, scope: ScopeType, questions: List<QuizQuestion>) -> Unit,
    onGradeSubmission: (submissionId: String, newScore: Int, feedback: String) -> Unit,
    onDeleteResource: (String) -> Unit,
    onDeleteExam: (String) -> Unit
) {
    if (uiState.showAddFileDialog) {
        InstructorUploadOrEditResourceDialog(
            userProvince = userProvince,
            existingResource = null,
            onDismiss = { uiState.showAddFileDialog = false },
            onConfirmAdd = { title, desc, fileType, fileName, fileSize, scope, allowDownload, localPath, mimeType ->
                onAddResource(title, desc, fileType, fileName, fileSize, scope, allowDownload, localPath, mimeType)
                uiState.showAddFileDialog = false
            },
            onConfirmEdit = { _, _, _, _, _, _, _, _, _, _ -> }
        )
    }

    uiState.resourceToEdit?.let { editing ->
        InstructorUploadOrEditResourceDialog(
            userProvince = userProvince,
            existingResource = editing,
            onDismiss = { uiState.resourceToEdit = null },
            onConfirmAdd = { _, _, _, _, _, _, _, _, _ -> },
            onConfirmEdit = { id, title, desc, scope, allowDownload, fType, fName, fSize, localPath, mime ->
                onUpdateResource(id, title, desc, scope, allowDownload, fType, fName, fSize, localPath, mime)
                uiState.resourceToEdit = null
            }
        )
    }

    if (uiState.showCreateExamDialog) {
        InstructorExamBuilderDialog(
            userProvince = userProvince,
            onDismiss = { uiState.showCreateExamDialog = false },
            onConfirm = { title, desc, scope, questions ->
                onCreateExam(title, desc, scope, questions)
                uiState.showCreateExamDialog = false
            }
        )
    }

    uiState.previewResource?.let { res ->
        InAppFileViewerDialog(
            resource = res,
            onDismiss = { uiState.previewResource = null },
            onDownloadClick = if (res.allowDownload) {
                { onDownloadResource(res) }
            } else null
        )
    }

    uiState.activeGradingSubmission?.let { submission ->
        GradeStudentSubmissionDialog(
            submission = submission,
            onDismiss = { uiState.activeGradingSubmission = null },
            onConfirm = { score, feedback ->
                onGradeSubmission(submission.id, score, feedback)
                uiState.activeGradingSubmission = null
            }
        )
    }

    val appColors = MaterialTheme.appColors
    uiState.resourceToDelete?.let { res ->
        AlertDialog(
            onDismissRequest = { uiState.resourceToDelete = null },
            containerColor = appColors.cardSurface,
            title = {
                Text(text = "حذف فایل کلاسی", fontWeight = FontWeight.Bold, color = appColors.textPrimary, fontSize = 16.sp)
            },
            text = {
                Text(
                    text = "آیا از حذف سند «${res.title}» اطمینان دارید؟ پس از حذف، این فایل برای فراگیران قابل دسترسی نخواهد بود.",
                    fontSize = 13.sp,
                    color = appColors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteResource(res.id)
                        uiState.resourceToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary, contentColor = WhitePure)
                ) {
                    Text("بله، حذف شود", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { uiState.resourceToDelete = null }) {
                    Text("انصراف", color = appColors.textMuted)
                }
            }
        )
    }

    uiState.examToDelete?.let { exam ->
        AlertDialog(
            onDismissRequest = { uiState.examToDelete = null },
            containerColor = appColors.cardSurface,
            title = {
                Text(text = "حذف آزمون اختصاصی", fontWeight = FontWeight.Bold, color = appColors.textPrimary, fontSize = 16.sp)
            },
            text = {
                Text(
                    text = "آیا از حذف آزمون «${exam.title}» اطمینان دارید؟",
                    fontSize = 13.sp,
                    color = appColors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExam(exam.id)
                        uiState.examToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary, contentColor = WhitePure)
                ) {
                    Text("بله، حذف شود", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { uiState.examToDelete = null }) {
                    Text("انصراف", color = appColors.textMuted)
                }
            }
        )
    }
}

/**
 * Top Instructor Identity & Performance Analytics Card
 */
@Composable
private fun InstructorHeaderCard(
    userProfile: UserProfile,
    totalResources: Int,
    totalExams: Int,
    totalSubmissions: Int,
    totalDownloads: Int
) {
    Card(
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = NavyDark),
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(RedPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = WhitePure,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = userProfile.name.ifBlank { "مربی هلال احمر" },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = WhitePure
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(GoldBadge.copy(alpha = 0.2f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "مربی رسمی",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBadge
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "کد مربیگری: ${userProfile.instructorLicenseId.ifBlank { "IRC-55421" }} | استان: ${userProfile.activityProvince}",
                            fontSize = 11.sp,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFF1E293B))
            Spacer(modifier = Modifier.height(12.dp))

            // Analytics Grid (Files, Exams, Submissions, Downloads)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnalyticsStatItem(
                    label = "اسناد و فایل‌ها",
                    value = "$totalResources",
                    icon = Icons.Default.PictureAsPdf,
                    accentColor = RedPrimary
                )
                AnalyticsStatItem(
                    label = "آزمون‌ها",
                    value = "$totalExams",
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    accentColor = Color(0xFF38BDF8)
                )
                AnalyticsStatItem(
                    label = "پاسخ شاگردان",
                    value = "$totalSubmissions",
                    icon = Icons.Default.Person,
                    accentColor = GoldBadge
                )
                AnalyticsStatItem(
                    label = "دانلودها",
                    value = "$totalDownloads",
                    icon = Icons.Default.Download,
                    accentColor = Color(0xFF4ADE80)
                )
            }
        }
    }
}

@Composable
private fun AnalyticsStatItem(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = WhitePure
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color(0xFF94A3B8)
        )
    }
}

/**
 * Scope & Province Audience Filter Controller
 * Allows instructors to instantly filter between:
 * - همه مطالب
 * - فقط استان من
 * - انتشار سراسری کل کشور
 */
@Composable
private fun ScopeFilterBar(
    selectedScopeIndex: Int,
    userProvince: String,
    onScopeSelected: (Int) -> Unit
) {
    val appColors = MaterialTheme.appColors
    Surface(
        color = appColors.cardSurfaceElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = null,
                        tint = appColors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "فیلتر محدوده دسترسی مخاطبان:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                }

                // Scope description pill
                Text(
                    text = when (selectedScopeIndex) {
                        1 -> "محدود به استان $userProvince"
                        2 -> "قابل رویت کل کشور"
                        else -> "نمایش کلیه موارد"
                    },
                    fontSize = 10.sp,
                    color = appColors.textMuted
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedScopeIndex == 0,
                        onClick = { onScopeSelected(0) },
                        label = { Text("همه مطالب", fontSize = 11.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (appColors.isDark) appColors.infoBlue else NavyDark,
                            selectedLabelColor = if (appColors.isDark) NavyDark else WhitePure,
                            containerColor = appColors.cardSurface,
                            labelColor = appColors.textPrimary
                        ),
                        modifier = Modifier.testTag("scope_filter_all")
                    )
                }

                item {
                    FilterChip(
                        selected = selectedScopeIndex == 1,
                        onClick = { onScopeSelected(1) },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("فقط استان من ($userProvince)", fontSize = 11.sp, maxLines = 1)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RedPrimary,
                            selectedLabelColor = WhitePure,
                            containerColor = appColors.cardSurface,
                            labelColor = appColors.textPrimary
                        ),
                        modifier = Modifier.testTag("scope_filter_provincial")
                    )
                }

                item {
                    FilterChip(
                        selected = selectedScopeIndex == 2,
                        onClick = { onScopeSelected(2) },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("سراسری کشور", fontSize = 11.sp, maxLines = 1)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (appColors.isDark) appColors.infoBlue else NavyPrimary,
                            selectedLabelColor = if (appColors.isDark) NavyDark else WhitePure,
                            containerColor = appColors.cardSurface,
                            labelColor = appColors.textPrimary
                        ),
                        modifier = Modifier.testTag("scope_filter_nationwide")
                    )
                }
            }
        }
    }
}

/**
 * 1. Full File Management Items for Instructors (PDF, PowerPoint, Images, Video, Documents)
 */
private fun LazyListScope.instructorFileManagerItems(
    resources: List<ClassResource>,
    userProvince: String,
    formatFilter: String,
    onFormatFilterChange: (String) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenAddFileDialog: () -> Unit,
    onPreviewFile: (ClassResource) -> Unit,
    onEditResource: (ClassResource) -> Unit,
    onToggleDownloadPermission: (ClassResource) -> Unit,
    onToggleScope: (ClassResource) -> Unit,
    onDeleteResource: (ClassResource) -> Unit
) {
    val formatOptions = listOf("همه", "PDF", "پاورپوینت", "تصویر", "ویدیو", "سایر فایل‌ها")

    val displayedResources = resources.filter { item ->
        val lowerName = item.fileName.lowercase()
        val matchFormat = when (formatFilter) {
            "PDF" -> item.fileType.equals("PDF", true) || lowerName.endsWith(".pdf")
            "پاورپوینت" -> item.fileType.contains("PPT", true) || lowerName.endsWith(".ppt") || lowerName.endsWith(".pptx")
            "تصویر" -> item.fileType.equals("IMAGE", true) || item.mimeType.startsWith("image/")
            "ویدیو" -> item.fileType.equals("VIDEO", true) || item.mimeType.startsWith("video/")
            "سایر فایل‌ها" -> !item.fileType.equals("PDF", true) && !item.fileType.contains("PPT", true) &&
                !item.fileType.equals("IMAGE", true) && !item.fileType.equals("VIDEO", true)
            else -> true
        }
        val matchSearch = searchQuery.isBlank() ||
            item.title.contains(searchQuery, ignoreCase = true) ||
            item.description.contains(searchQuery, ignoreCase = true) ||
            item.fileName.contains(searchQuery, ignoreCase = true)

        matchFormat && matchSearch
    }

    // Upload Action Button & Real Dynamic Summary Card
    item(key = "file_manager_summary_card") {
        val appColors = MaterialTheme.appColors
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            elevation = CardDefaults.cardElevation(2.dp),
            border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ابزار مدیریت کامل فایل‌ها و مطالب کلاسی",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "آپلود PDF، پاورپوینت، تصویر و ویدیو • تعیین اجازه دانلود و ویرایش/حذف",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onOpenAddFileDialog,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary, contentColor = WhitePure),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("upload_pdf_action_button")
                    ) {
                        Icon(imageVector = Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "بارگذاری فایل", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = appColors.borderSubtle)
                Spacer(modifier = Modifier.height(10.dp))

                val downloadAllowedCount = resources.count { it.allowDownload }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Text(
                        text = "کل فایل‌ها: ${resources.size} مورد",
                        fontSize = 11.sp,
                        color = appColors.textAccentNavy,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "دانلود مجاز: $downloadAllowedCount مورد",
                        fontSize = 11.sp,
                        color = appColors.textMuted
                    )
                    Text(
                        text = "ذخیره‌سازی‌ها: ${resources.sumOf { it.downloadCount }} بار",
                        fontSize = 11.sp,
                        color = appColors.success,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Search Bar for Files
    item(key = "file_manager_search_bar") {
        val appColors = MaterialTheme.appColors
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("جستجو در عنوان یا نام فایل‌های بارگذاری‌شده...", fontSize = 12.sp) },
            leadingIcon = {
                Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = appColors.textPrimary, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = "پاک کردن", tint = appColors.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("file_search_field"),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RedPrimary,
                unfocusedBorderColor = appColors.borderSubtle,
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

    // Format Filter Chips
    item(key = "file_manager_format_chips") {
        val appColors = MaterialTheme.appColors
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(formatOptions) { format ->
                FilterChip(
                    selected = formatFilter == format,
                    onClick = { onFormatFilterChange(format) },
                    label = { Text(text = format, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (format == "PDF" || format == "پاورپوینت") appColors.redSoftContainer else appColors.navySoftContainer,
                        selectedLabelColor = if (format == "PDF" || format == "پاورپوینت") appColors.redOnSoftContainer else appColors.navyOnSoftContainer,
                        containerColor = appColors.cardSurface,
                        labelColor = appColors.textPrimary
                    )
                )
            }
        }
    }

    // File List Header
    item(key = "file_manager_list_header") {
        val appColors = MaterialTheme.appColors
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "لیست مطالب و فایل‌ها (${displayedResources.size} مورد)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = appColors.textPrimary
            )

            Text(
                text = "استان شما: $userProvince",
                fontSize = 11.sp,
                color = appColors.textMuted
            )
        }
    }

    if (displayedResources.isEmpty()) {
        item(key = "file_manager_empty") {
            val appColors = MaterialTheme.appColors
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                modifier = Modifier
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
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = appColors.textMuted,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (resources.isEmpty())
                            "هنوز مطلب یا فایلی بارگذاری نشده است. با دکمه «بارگذاری فایل» اولین فایل خود را اضافه کنید."
                        else
                            "فایلی با فیلترهای انتخابی یافت نشد.",
                        fontSize = 12.sp,
                        color = appColors.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else {
        items(displayedResources, key = { "res_${it.id}" }) { resource ->
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                InstructorResourceItemCard(
                    resource = resource,
                    onPreviewFile = { onPreviewFile(resource) },
                    onEdit = { onEditResource(resource) },
                    onToggleDownloadPermission = { onToggleDownloadPermission(resource) },
                    onToggleScope = { onToggleScope(resource) },
                    onDelete = { onDeleteResource(resource) }
                )
            }
        }
    }
}

/**
 * Rich Card representing a Managed Class Resource (PDF, PowerPoint, Image, Video, Document)
 */
@Composable
private fun InstructorResourceItemCard(
    resource: ClassResource,
    onPreviewFile: () -> Unit,
    onEdit: () -> Unit,
    onToggleDownloadPermission: () -> Unit,
    onToggleScope: () -> Unit,
    onDelete: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    val typeUpper = resource.fileType.uppercase()
    val isPdf = typeUpper.contains("PDF") || resource.fileName.endsWith(".pdf", true)
    val isPpt = typeUpper.contains("PPT") || resource.fileName.endsWith(".ppt", true) || resource.fileName.endsWith(".pptx", true)
    val isImage = typeUpper == "IMAGE" || resource.mimeType.startsWith("image/")
    val isVideo = typeUpper == "VIDEO" || resource.mimeType.startsWith("video/")
    val isNationwide = resource.scope == ScopeType.NATIONWIDE

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
        elevation = CardDefaults.cardElevation(2.dp),
        border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("instructor_resource_${resource.id}")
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isPdf || isPpt) appColors.redSoftContainer else appColors.navySoftContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isPdf -> Icons.Default.PictureAsPdf
                                isPpt -> Icons.Default.Slideshow
                                isImage -> Icons.Default.Image
                                isVideo -> Icons.Default.OndemandVideo
                                else -> Icons.Default.Description
                            },
                            contentDescription = null,
                            tint = if (isPdf || isPpt) appColors.redOnSoftContainer else appColors.navyOnSoftContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = resource.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "مربی: ${resource.instructorName} (${resource.province})",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }
                }

                // Tappable Scope Pill (toggle Provincial <-> Nationwide)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isNationwide) (if (appColors.isDark) appColors.cardSurfaceElevated else NavyDark) else RedPrimary)
                        .clickable { onToggleScope() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("toggle_scope_${resource.id}")
                ) {
                    Text(
                        text = if (isNationwide) "🌐 سراسری (تغییر)" else "📍 استانی (تغییر)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhitePure
                    )
                }
            }

            if (resource.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = resource.description,
                    fontSize = 12.sp,
                    color = appColors.textSecondary,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // File metadata info row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(appColors.cardSurfaceElevated)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${resource.fileType} • ${resource.fileName}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = appColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 175.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "(${resource.fileSize})",
                            fontSize = 10.sp,
                            color = appColors.textMuted
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = appColors.success,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${resource.downloadCount} دانلود",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.success
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Download Permission Switch for Students
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (resource.allowDownload) appColors.successSoftContainer else appColors.redSoftContainer,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (resource.allowDownload) appColors.success.copy(alpha = 0.35f) else appColors.redBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (resource.allowDownload) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (resource.allowDownload) appColors.success else appColors.redOnSoftContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (resource.allowDownload)
                                "اجازه دانلود و ذخیره در دستگاه فراگیر: فعال"
                            else
                                "دانلود مسدود است (فقط مشاهده درون‌برنامه‌ای)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (resource.allowDownload) appColors.success else appColors.redOnSoftContainer
                        )
                    }

                    Switch(
                        checked = resource.allowDownload,
                        onCheckedChange = { onToggleDownloadPermission() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = WhitePure,
                            checkedTrackColor = SuccessGreen,
                            uncheckedThumbColor = WhitePure,
                            uncheckedTrackColor = RedPrimary
                        ),
                        modifier = Modifier.testTag("toggle_download_perm_${resource.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = appColors.borderSubtle)
            Spacer(modifier = Modifier.height(8.dp))

            // Action Buttons: View In-App, Edit, Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPreviewFile,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.textPrimary),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("preview_pdf_${resource.id}")
                ) {
                    Icon(imageVector = Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "مشاهده در برنامه", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.textAccentNavy),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("edit_file_${resource.id}")
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "ویرایش", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(appColors.redSoftContainer)
                            .testTag("delete_file_${resource.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "حذف کامل مطلب",
                            tint = appColors.redText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. Custom Exam Creator & Manager Items for Instructors
 */
private fun LazyListScope.instructorExamManagerItems(
    exams: List<InstructorExam>,
    onOpenCreateExamDialog: () -> Unit,
    onStartExam: (InstructorExam) -> Unit,
    onDeleteExam: (InstructorExam) -> Unit,
    onToggleExamStatus: (String) -> Unit = {},
    onToggleExamPremium: (String) -> Unit = {}
) {
    // Creator Action Card
    item(key = "exam_manager_creator_card") {
        val appColors = MaterialTheme.appColors
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            elevation = CardDefaults.cardElevation(2.dp),
            border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "سامانه طراحی و تعریف آزمون‌های اختصاصی",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "طراحی سوالات تستی چندگزینه‌ای، تعیین مدت زمان و کلید صحیح سوالات",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onOpenCreateExamDialog,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (appColors.isDark) appColors.infoBlue else NavyPrimary,
                            contentColor = WhitePure
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("create_exam_action_button")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "طراحی آزمون", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    item(key = "exam_manager_header") {
        Text(
            text = "آزمون‌های تعریف‌شده برای شاگردان (${exams.size} آزمون)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.appColors.textPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )
    }

    if (exams.isEmpty()) {
        item(key = "exam_manager_empty") {
            val appColors = MaterialTheme.appColors
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.Assignment, contentDescription = null, tint = appColors.textMuted, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "آزمونی با فیلتر انتخابی تعریف نشده است. می‌توانید با دکمه «طراحی آزمون» سوالات جدید بسازید.",
                        fontSize = 12.sp,
                        color = appColors.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else {
        items(exams, key = { "exam_${it.id}" }) { exam ->
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                InstructorManagedExamCard(
                    exam = exam,
                    onStart = { onStartExam(exam) },
                    onDelete = { onDeleteExam(exam) },
                    onToggleStatus = { onToggleExamStatus(exam.id) },
                    onTogglePremium = { onToggleExamPremium(exam.id) }
                )
            }
        }
    }
}

@Composable
private fun InstructorManagedExamCard(
    exam: InstructorExam,
    onStart: () -> Unit,
    onDelete: () -> Unit,
    onToggleStatus: () -> Unit,
    onTogglePremium: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    val isNationwide = exam.scope == ScopeType.NATIONWIDE

    Card(
        shape = RoundedCornerShape(14.dp),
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
            .testTag("instructor_exam_card_${exam.id}")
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
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (exam.isActive) appColors.navySoftContainer else appColors.cardSurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Quiz,
                            contentDescription = null,
                            tint = if (exam.isActive) appColors.navyOnSoftContainer else appColors.textMuted,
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

                // Scope badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isNationwide) (if (appColors.isDark) appColors.cardSurfaceElevated else NavyDark) else RedPrimary)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isNationwide) "سراسری کشور" else "استانی: ${exam.instructorProvince}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhitePure
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = exam.description,
                fontSize = 12.sp,
                color = appColors.textSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Active/Inactive & Payment Controls Surface
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = appColors.cardSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    // Manual Activate / Deactivate Toggle Switch (مربی می‌تواند آزمون را فعال یا غیرفعال کند)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (exam.isActive) appColors.success else appColors.redText)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (exam.isActive) "وضعیت: فعال برای فراگیران" else "وضعیت: غیرفعال دستی توسط مربی",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (exam.isActive) appColors.success else appColors.redText
                            )
                        }

                        Switch(
                            checked = exam.isActive,
                            onCheckedChange = { onToggleStatus() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = WhitePure,
                                checkedTrackColor = SuccessGreen,
                                uncheckedThumbColor = WhitePure,
                                uncheckedTrackColor = appColors.borderStrong,
                                uncheckedBorderColor = appColors.borderStrong
                            ),
                            modifier = Modifier.testTag("toggle_exam_status_${exam.id}")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Premium / Online Payment Required Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (exam.isPremium) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = null,
                                tint = if (exam.isPremium) GoldBadge else appColors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (exam.isPremium) "آزمون ویژه (نیازمند خرید اینترنتی شاپرک)" else "آزمون رایگان",
                                fontSize = 11.sp,
                                color = if (exam.isPremium) appColors.textPrimary else appColors.textMuted,
                                fontWeight = if (exam.isPremium) FontWeight.Bold else FontWeight.Normal
                            )
                        }

                        FilterChip(
                            selected = exam.isPremium,
                            onClick = onTogglePremium,
                            label = {
                                Text(
                                    text = if (exam.isPremium) "ویژه / پولی" else "رایگان",
                                    fontSize = 10.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldBadge,
                                selectedLabelColor = NavyDark,
                                containerColor = appColors.cardSurface,
                                labelColor = appColors.textPrimary
                            ),
                            modifier = Modifier.testTag("toggle_exam_premium_${exam.id}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Exam specs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Quiz, contentDescription = null, tint = appColors.redText, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "${exam.questions.size} سوال تستی", fontSize = 11.sp, color = appColors.textPrimary, fontWeight = FontWeight.Medium)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Star, contentDescription = null, tint = GoldBadge, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "زمان: ${exam.timeLimitMinutes} دقیقه", fontSize = 11.sp, color = appColors.textPrimary, fontWeight = FontWeight.Medium)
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
                // Delete button
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(appColors.redSoftContainer)
                        .testTag("delete_exam_${exam.id}")
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف آزمون", tint = appColors.redText, modifier = Modifier.size(18.dp))
                }

                // Start / Test exam button
                Button(
                    onClick = onStart,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (appColors.isDark) appColors.infoBlue else NavyDark,
                        contentColor = WhitePure
                    ),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("start_exam_btn_${exam.id}")
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "آزمایش و پاسخگویی به آزمون", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * 3. Student Evaluation & Grading Hub Items
 */
private fun LazyListScope.instructorGradingHubItems(
    submissions: List<StudentExamSubmission>,
    statusFilter: Int,
    onStatusFilterChange: (Int) -> Unit,
    onGradeClick: (StudentExamSubmission) -> Unit
) {
    val filteredSubmissions = when (statusFilter) {
        1 -> submissions.filter { !it.isGraded }
        2 -> submissions.filter { it.isGraded }
        else -> submissions
    }

    // Status Filter Chips (LazyRow prevents horizontal overflow on narrow screens)
    item(key = "grading_status_chips") {
        val appColors = MaterialTheme.appColors
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = statusFilter == 0,
                    onClick = { onStatusFilterChange(0) },
                    label = { Text("همه فراگیران (${submissions.size})", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = appColors.navySoftContainer,
                        selectedLabelColor = appColors.navyOnSoftContainer,
                        containerColor = appColors.cardSurface,
                        labelColor = appColors.textPrimary
                    )
                )
            }
            item {
                FilterChip(
                    selected = statusFilter == 1,
                    onClick = { onStatusFilterChange(1) },
                    label = { Text("در انتظار بررسی (${submissions.count { !it.isGraded }})", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = appColors.warningSoftContainer,
                        selectedLabelColor = appColors.warningAmber,
                        containerColor = appColors.cardSurface,
                        labelColor = appColors.textPrimary
                    )
                )
            }
            item {
                FilterChip(
                    selected = statusFilter == 2,
                    onClick = { onStatusFilterChange(2) },
                    label = { Text("نمره‌دهی شده (${submissions.count { it.isGraded }})", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = appColors.successSoftContainer,
                        selectedLabelColor = appColors.success,
                        containerColor = appColors.cardSurface,
                        labelColor = appColors.textPrimary
                    )
                )
            }
        }
    }

    if (filteredSubmissions.isEmpty()) {
        item(key = "grading_empty") {
            val appColors = MaterialTheme.appColors
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "کارنامه‌ای در این بخش یافت نشد.",
                        fontSize = 12.sp,
                        color = appColors.textMuted
                    )
                }
            }
        }
    } else {
        items(filteredSubmissions, key = { "sub_${it.id}" }) { submission ->
            val appColors = MaterialTheme.appColors
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                    elevation = CardDefaults.cardElevation(2.dp),
                    border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grading_card_${submission.id}")
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = submission.studentName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "کد ملی: ${submission.studentNationalCode} | استان: ${submission.studentProvince}",
                                    fontSize = 11.sp,
                                    color = appColors.textMuted
                                )
                            }

                            // Score Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            submission.scorePercentage >= 70 -> appColors.successSoftContainer
                                            submission.scorePercentage >= 50 -> appColors.warningSoftContainer
                                            else -> appColors.redSoftContainer
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${submission.scorePercentage} از ۱۰۰",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        submission.scorePercentage >= 70 -> appColors.success
                                        submission.scorePercentage >= 50 -> appColors.warningAmber
                                        else -> appColors.redOnSoftContainer
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "آزمون: ${submission.examTitle}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = appColors.textAccentNavy
                        )

                        if (submission.instructorFeedback.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(appColors.cardSurfaceElevated)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "بازخورد مربی: ${submission.instructorFeedback}",
                                    fontSize = 11.sp,
                                    color = appColors.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (submission.isGraded) "وضعیت: نمره‌دهی شده ✓" else "وضعیت: در انتظار بررسی مربی",
                                fontSize = 11.sp,
                                color = if (submission.isGraded) appColors.success else appColors.warningAmber,
                                fontWeight = FontWeight.Bold
                            )

                            Button(
                                onClick = { onGradeClick(submission) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (submission.isGraded) (if (appColors.isDark) appColors.infoBlue else NavyDark) else RedPrimary,
                                    contentColor = WhitePure
                                ),
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("grade_action_btn_${submission.id}")
                            ) {
                                Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (submission.isGraded) "ویرایش نمره و نظر" else "ثبت نمره و بازخورد",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modal Dialog: Real Device File Upload or Edit Resource (PDF, PowerPoint, Image, Video, Document)
 */
@Composable
fun InstructorUploadOrEditResourceDialog(
    userProvince: String,
    existingResource: ClassResource?,
    onDismiss: () -> Unit,
    onConfirmAdd: (
        title: String,
        desc: String,
        fileType: String,
        fileName: String,
        fileSize: String,
        scope: ScopeType,
        allowDownload: Boolean,
        localFilePath: String,
        mimeType: String
    ) -> Unit,
    onConfirmEdit: (
        resourceId: String,
        title: String,
        desc: String,
        scope: ScopeType,
        allowDownload: Boolean,
        fileType: String?,
        fileName: String?,
        fileSize: String?,
        localFilePath: String?,
        mimeType: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val isEditMode = existingResource != null

    var title by remember { mutableStateOf(existingResource?.title ?: "") }
    var description by remember { mutableStateOf(existingResource?.description ?: "") }
    var fileType by remember { mutableStateOf(existingResource?.fileType ?: "PDF") }
    var fileName by remember { mutableStateOf(existingResource?.fileName ?: "") }
    var fileSize by remember { mutableStateOf(existingResource?.fileSize ?: "") }
    var localFilePath by remember { mutableStateOf(existingResource?.localFilePath ?: "") }
    var mimeType by remember { mutableStateOf(existingResource?.mimeType ?: "") }
    var selectedScope by remember { mutableStateOf(existingResource?.scope ?: ScopeType.PROVINCIAL) }
    var allowDownload by remember { mutableStateOf(existingResource?.allowDownload ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    fun handlePickedUri(uri: android.net.Uri?) {
        if (uri != null) {
            val picked = FileStorageHelper.copyUriToInternalStorage(context, uri)
            if (picked != null) {
                localFilePath = picked.localFilePath
                fileName = picked.fileName
                fileSize = picked.fileSizeText
                fileType = picked.fileType
                mimeType = picked.mimeType
                if (title.isBlank()) {
                    title = picked.fileName.substringBeforeLast('.')
                }
                error = null
            } else {
                error = "خطا در خواندن فایل انتخاب‌شده از حافظه دستگاه."
            }
        }
    }

    val getContentFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        handlePickedUri(uri)
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        handlePickedUri(uri)
    }

    val appColors = MaterialTheme.appColors
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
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
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(imageVector = Icons.Default.UploadFile, contentDescription = null, tint = appColors.redText)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEditMode) "ویرایش مطلب و فایل کلاسی" else "بارگذاری فایل، تصویر، PDF یا پاورپوینت",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "بستن", tint = appColors.textMuted)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Pick File Button using Android Storage Access Framework (with GetContent fallback for MIUI/EMUI)
                OutlinedButton(
                    onClick = {
                        try {
                            documentPickerLauncher.launch(
                                arrayOf(
                                    "application/pdf",
                                    "application/vnd.ms-powerpoint",
                                    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                                    "image/*",
                                    "video/*",
                                    "application/msword",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "text/plain",
                                    "*/*"
                                )
                            )
                        } catch (_: Exception) {
                            try {
                                getContentFallbackLauncher.launch("*/*")
                            } catch (_: Exception) {
                                error = "دسترسی به انتخاب‌گر فایل در این دستگاه امکان‌پذیر نیست."
                            }
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_device_file_btn")
                ) {
                    Icon(imageVector = Icons.Default.AttachFile, contentDescription = null, tint = appColors.redText)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (localFilePath.isNotBlank()) "تغییر فایل انتخاب‌شده ($fileName)" else "انتخاب فایل از دستگاه (PDF / PPTX / تصویر / ویدیو)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (fileName.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = appColors.successSoftContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = appColors.success, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "فایل آماده: $fileName ($fileType • ${fileSize.ifBlank { "سند متنی" }})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.success
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان مطلب یا فایل آموزشی *", fontSize = 12.sp) },
                    placeholder = { Text("مثال: اسلایدهای آموزش تریاژ یا پوستر CPR", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth().testTag("resource_title_input"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات و محتوای تکمیلی", fontSize = 12.sp) },
                    placeholder = { Text("توضیحات آموزشی برای مطالعه فراگیران...", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth().testTag("resource_desc_input"),
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Format Type Selector
                Text(text = "نوع محتوا:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val types = listOf("PDF" to "PDF", "PPTX" to "پاورپوینت", "IMAGE" to "تصویر", "VIDEO" to "ویدیو", "DOCUMENT" to "متن/جزوه")
                    items(types) { (code, label) ->
                        FilterChip(
                            selected = fileType.equals(code, true) || (code == "PPTX" && fileType.equals("PPT", true)),
                            onClick = { fileType = code },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (code == "PDF" || code == "PPTX") appColors.redSoftContainer else appColors.navySoftContainer,
                                selectedLabelColor = if (code == "PDF" || code == "PPTX") appColors.redOnSoftContainer else appColors.navyOnSoftContainer,
                                containerColor = appColors.cardSurface,
                                labelColor = appColors.textPrimary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Download Permission Toggle
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (allowDownload) appColors.successSoftContainer else appColors.redSoftContainer,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (allowDownload) appColors.success.copy(alpha = 0.4f) else appColors.redBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "اجازه دانلود و ذخیره توسط فراگیران",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.textPrimary
                            )
                            Text(
                                text = if (allowDownload)
                                    "کاربران می‌توانند فایل را در حافظه گوشی خود ذخیره کنند."
                                else
                                    "فایل فقط داخل برنامه نمایش داده می‌شود و قابل ذخیره نیست.",
                                fontSize = 10.sp,
                                color = appColors.textMuted
                            )
                        }
                        Switch(
                            checked = allowDownload,
                            onCheckedChange = { allowDownload = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = WhitePure,
                                checkedTrackColor = SuccessGreen,
                                uncheckedThumbColor = WhitePure,
                                uncheckedTrackColor = RedPrimary
                            ),
                            modifier = Modifier.testTag("dialog_allow_download_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scope selector (Provincial vs. Nationwide)
                Text(
                    text = "تعیین محدوده دسترسی و انتشار:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedScope = ScopeType.PROVINCIAL }
                        .background(if (selectedScope == ScopeType.PROVINCIAL) appColors.redSoftContainer else appColors.cardSurfaceElevated)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedScope == ScopeType.PROVINCIAL,
                        onClick = { selectedScope = ScopeType.PROVINCIAL },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = RedPrimary,
                            unselectedColor = appColors.textMuted
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "فقط برای استان من ($userProvince)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = "فقط فراگیران استان $userProvince به این فایل دسترسی دارند.",
                            fontSize = 10.sp,
                            color = appColors.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedScope = ScopeType.NATIONWIDE }
                        .background(if (selectedScope == ScopeType.NATIONWIDE) appColors.navySoftContainer else appColors.cardSurfaceElevated)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedScope == ScopeType.NATIONWIDE,
                        onClick = { selectedScope = ScopeType.NATIONWIDE },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = appColors.textPrimary,
                            unselectedColor = appColors.textMuted
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "انتشار سراسری (کل کشور)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = "این مطلب برای تمامی کاربران در کل کشور منتشر می‌شود.",
                            fontSize = 10.sp,
                            color = appColors.textMuted
                        )
                    }
                }

                error?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = err, fontSize = 11.sp, color = appColors.redText)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (title.isBlank()) {
                            error = "لطفاً عنوان مطلب را وارد فرمایید."
                            return@Button
                        }
                        if (localFilePath.isBlank() && description.isBlank()) {
                            error = "لطفاً یک فایل از دستگاه انتخاب کنید یا متن آموزشی را وارد نمایید."
                            return@Button
                        }
                        val ext = when (fileType.uppercase()) {
                            "PDF" -> "pdf"
                            "PPTX", "PPT" -> "pptx"
                            "IMAGE" -> "jpg"
                            "VIDEO" -> "mp4"
                            else -> "txt"
                        }
                        val resolvedFileName = fileName.ifBlank { "${title.trim().replace(" ", "_")}.$ext" }
                        val resolvedSize = fileSize.ifBlank { FileStorageHelper.formatFileSize(description.toByteArray().size.toLong()) }
                        if (isEditMode && existingResource != null) {
                            onConfirmEdit(
                                existingResource.id,
                                title.trim(),
                                description.trim(),
                                selectedScope,
                                allowDownload,
                                fileType,
                                resolvedFileName,
                                resolvedSize,
                                localFilePath,
                                mimeType
                            )
                        } else {
                            onConfirmAdd(
                                title.trim(),
                                description.trim(),
                                fileType,
                                resolvedFileName,
                                resolvedSize,
                                selectedScope,
                                allowDownload,
                                localFilePath,
                                mimeType
                            )
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary, contentColor = WhitePure),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("confirm_upload_pdf")
                ) {
                    Text(
                        text = if (isEditMode) "ذخیره تغییرات مطلب" else "ثبت و انتشار نهایی",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Modal Dialog: Dynamic Multi-Question Exam Builder for Instructors (Strict validation, zero silent dummy fallback)
 */
@Composable
fun InstructorExamBuilderDialog(
    userProvince: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, desc: String, scope: ScopeType, questions: List<QuizQuestion>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var timeLimitMinutes by remember { mutableIntStateOf(15) }
    var selectedScope by remember { mutableStateOf(ScopeType.PROVINCIAL) }
    var error by remember { mutableStateOf<String?>(null) }

    var q1Prompt by remember { mutableStateOf("") }
    var q1Option0 by remember { mutableStateOf("") }
    var q1Option1 by remember { mutableStateOf("") }
    var q1Option2 by remember { mutableStateOf("") }
    var q1Option3 by remember { mutableStateOf("") }
    var q1CorrectIndex by remember { mutableIntStateOf(0) }
    var q1Explanation by remember { mutableStateOf("") }

    var hasSecondQuestion by remember { mutableStateOf(false) }
    var q2Prompt by remember { mutableStateOf("") }
    var q2Option0 by remember { mutableStateOf("") }
    var q2Option1 by remember { mutableStateOf("") }
    var q2Option2 by remember { mutableStateOf("") }
    var q2Option3 by remember { mutableStateOf("") }
    var q2CorrectIndex by remember { mutableIntStateOf(0) }
    var q2Explanation by remember { mutableStateOf("") }

    val appColors = MaterialTheme.appColors
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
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
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(imageVector = Icons.Default.Quiz, contentDescription = null, tint = appColors.textPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تعریف و طراحی آزمون اختصاصی",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "بستن", tint = appColors.textMuted)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان آزمون کلاسی *", fontSize = 12.sp) },
                    placeholder = { Text("مثال: آزمون ارزیابی تریاژ و شکستگی‌ها", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات و دستورالعمل آزمون", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(text = "مدت زمان پاسخگویی:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(10, 15, 20, 30)) { mins ->
                        FilterChip(
                            selected = timeLimitMinutes == mins,
                            onClick = { timeLimitMinutes = mins },
                            label = { Text("$mins دقیقه", fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(text = "محدوده برگزاری آزمون:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            label = { Text("سراسری کل کشور", fontSize = 11.sp) },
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

                Text(text = "سوال ۱ (الزامی):", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.redText)
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = q1Prompt,
                    onValueChange = { q1Prompt = it },
                    label = { Text("متن سوال ۱ *", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                listOf(
                    Triple(0, q1Option0, { s: String -> q1Option0 = s }),
                    Triple(1, q1Option1, { s: String -> q1Option1 = s }),
                    Triple(2, q1Option2, { s: String -> q1Option2 = s }),
                    Triple(3, q1Option3, { s: String -> q1Option3 = s })
                ).forEach { (idx, optValue, onOptChange) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = q1CorrectIndex == idx,
                            onClick = { q1CorrectIndex = idx },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = appColors.success,
                                unselectedColor = appColors.textMuted
                            )
                        )
                        OutlinedTextField(
                            value = optValue,
                            onValueChange = onOptChange,
                            label = { Text(if (q1CorrectIndex == idx) "گزینه ${idx + 1} (پاسخ صحیح ✓)" else "گزینه ${idx + 1}", fontSize = 10.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                OutlinedTextField(
                    value = q1Explanation,
                    onValueChange = { q1Explanation = it },
                    label = { Text("پاسخ تشریحی و نکته آموزشی", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (!hasSecondQuestion) {
                    OutlinedButton(
                        onClick = { hasSecondQuestion = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "افزودن سوال دوم به این آزمون", fontSize = 11.sp)
                    }
                } else {
                    HorizontalDivider(color = appColors.borderSubtle)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "سوال ۲:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.textAccentNavy)
                        TextButton(onClick = { hasSecondQuestion = false }) {
                            Text("حذف این سوال", color = appColors.redText, fontSize = 11.sp)
                        }
                    }

                    OutlinedTextField(
                        value = q2Prompt,
                        onValueChange = { q2Prompt = it },
                        label = { Text("متن سوال ۲", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    listOf(
                        Triple(0, q2Option0, { s: String -> q2Option0 = s }),
                        Triple(1, q2Option1, { s: String -> q2Option1 = s }),
                        Triple(2, q2Option2, { s: String -> q2Option2 = s }),
                        Triple(3, q2Option3, { s: String -> q2Option3 = s })
                    ).forEach { (idx, optValue, onOptChange) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = q2CorrectIndex == idx,
                                onClick = { q2CorrectIndex = idx },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = appColors.success,
                                    unselectedColor = appColors.textMuted
                                )
                            )
                            OutlinedTextField(
                                value = optValue,
                                onValueChange = onOptChange,
                                label = { Text(if (q2CorrectIndex == idx) "گزینه ${idx + 1} (پاسخ صحیح ✓)" else "گزینه ${idx + 1}", fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    OutlinedTextField(
                        value = q2Explanation,
                        onValueChange = { q2Explanation = it },
                        label = { Text("پاسخ تشریحی سوال ۲", fontSize = 10.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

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
                        if (q1Prompt.isBlank()) {
                            error = "لطفاً متن سوال اول را وارد کنید."
                            return@Button
                        }
                        val q1RawOpts = listOf(q1Option0.trim(), q1Option1.trim(), q1Option2.trim(), q1Option3.trim())
                        val q1Opts = q1RawOpts.filter { it.isNotBlank() }
                        if (q1Opts.size < 2) {
                            error = "برای سوال ۱ حداقل دو گزینه وارد نمایید."
                            return@Button
                        }
                        val q1CorrectText = q1RawOpts.getOrNull(q1CorrectIndex).orEmpty()
                        val resolvedQ1Correct = q1Opts.indexOf(q1CorrectText).let { if (it >= 0) it else 0 }

                        val questionsList = mutableListOf(
                            QuizQuestion(
                                id = 1,
                                questionText = q1Prompt.trim(),
                                options = q1Opts,
                                correctOptionIndex = resolvedQ1Correct,
                                explanation = q1Explanation.trim()
                            )
                        )

                        if (hasSecondQuestion) {
                            if (q2Prompt.isBlank()) {
                                error = "متن سوال دوم را وارد کنید یا آن را حذف نمایید."
                                return@Button
                            }
                            val q2RawOpts = listOf(q2Option0.trim(), q2Option1.trim(), q2Option2.trim(), q2Option3.trim())
                            val q2Opts = q2RawOpts.filter { it.isNotBlank() }
                            if (q2Opts.size < 2) {
                                error = "برای سوال ۲ حداقل دو گزینه وارد نمایید."
                                return@Button
                            }
                            val q2CorrectText = q2RawOpts.getOrNull(q2CorrectIndex).orEmpty()
                            val resolvedQ2Correct = q2Opts.indexOf(q2CorrectText).let { if (it >= 0) it else 0 }
                            questionsList.add(
                                QuizQuestion(
                                    id = 2,
                                    questionText = q2Prompt.trim(),
                                    options = q2Opts,
                                    correctOptionIndex = resolvedQ2Correct,
                                    explanation = q2Explanation.trim()
                                )
                            )
                        }

                        onConfirm(title.trim(), description.trim(), selectedScope, questionsList)
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (appColors.isDark) appColors.infoBlue else NavyDark,
                        contentColor = WhitePure
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_create_exam_btn")
                ) {
                    Text(text = "ثبت و انتشار آزمون کلاسی", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
