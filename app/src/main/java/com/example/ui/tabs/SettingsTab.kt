package com.example.ui.tabs

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SyncConflictEntity
import com.example.model.OfflineCacheStatus
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.DeleteAccountConfirmDialog
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import com.example.ui.theme.isDarkTheme

@Composable
fun SettingsTab(
    profile: UserProfile,
    isDarkMode: Boolean = MaterialTheme.isDarkTheme,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    offlineCacheStatus: OfflineCacheStatus = OfflineCacheStatus(),
    onDownloadAllOfflineCache: () -> Unit = {},
    onClearOfflineCache: () -> Unit = {},
    onOpenInstructorRegistration: () -> Unit = {},
    onOpenServerGuide: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenMedicalDisclaimer: () -> Unit = {},
    onOpenAboutApp: () -> Unit = {},
    onDeleteAccountData: () -> Unit = {},
    onLogout: () -> Unit = {},
    syncStatusMessage: String = "",
    isSyncing: Boolean = false,
    openSyncConflicts: List<SyncConflictEntity> = emptyList(),
    onTriggerBidirectionalSync: () -> Unit = {},
    onResolveSyncConflict: (String, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    var disasterAlertsEnabled by remember { mutableStateOf(true) }
    var practiceRemindersEnabled by remember { mutableStateOf(true) }
    var newsAlertsEnabled by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }

    if (showDeleteAccountConfirm) {
        DeleteAccountConfirmDialog(
            onConfirmDelete = {
                showDeleteAccountConfirm = false
                onDeleteAccountData()
            },
            onDismiss = { showDeleteAccountConfirm = false }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(appColors.backgroundSubtle)
            .padding(horizontal = 16.dp)
            .testTag("settings_tab_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "تنظیمات",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = appColors.textPrimary
                )
                Text(
                    text = "ظاهر و تم، حافظه آفلاین، اعلان‌ها، حریم خصوصی و حساب کاربری",
                    fontSize = 12.sp,
                    color = appColors.textMuted
                )
            }
        }

        item {
            ThemeSettingsCard(
                profile = profile,
                isDarkMode = isDarkMode,
                onSelectThemeMode = onSelectThemeMode,
                onToggleTheme = onToggleTheme
            )
        }

        item {
            OfflineCacheManagerCard(
                cacheStatus = offlineCacheStatus,
                onDownloadAll = onDownloadAllOfflineCache,
                onClearCache = onClearOfflineCache
            )
        }

        item {
            SyncAndConflictCard(
                syncStatusMessage = syncStatusMessage,
                isSyncing = isSyncing,
                openConflicts = openSyncConflicts,
                onTriggerSync = onTriggerBidirectionalSync,
                onResolveConflict = onResolveSyncConflict
            )
        }

        item {
            NotificationSettingsCard(
                disasterAlertsEnabled = disasterAlertsEnabled,
                onDisasterChange = { disasterAlertsEnabled = it },
                practiceRemindersEnabled = practiceRemindersEnabled,
                onPracticeChange = { practiceRemindersEnabled = it },
                newsAlertsEnabled = newsAlertsEnabled,
                onNewsChange = { newsAlertsEnabled = it }
            )
        }

        item {
            LegalAndPrivacyCard(
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                onOpenMedicalDisclaimer = onOpenMedicalDisclaimer,
                onOpenAboutApp = onOpenAboutApp,
                onRequestDeleteAccount = { showDeleteAccountConfirm = true }
            )
        }

        item {
            AccountAndRoleSettingsCard(
                profile = profile,
                onOpenInstructorRegistration = onOpenInstructorRegistration,
                onOpenServerGuide = onOpenServerGuide,
                onLogout = onLogout
            )
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun OfflineCacheManagerCard(
    cacheStatus: OfflineCacheStatus,
    onDownloadAll: () -> Unit,
    onClearCache: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    val isFullyCached = cacheStatus.isFullyCached
    val progressValue = if (cacheStatus.isDownloading) {
        cacheStatus.downloadProgress.coerceIn(0f, 1f)
    } else {
        cacheStatus.coverageFraction
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_cache_manager_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isFullyCached) appColors.success.copy(alpha = 0.45f) else appColors.borderSubtle
        )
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (isFullyCached) appColors.success.copy(alpha = 0.16f)
                                else appColors.infoSoftContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFullyCached) Icons.Default.CloudDone else Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = if (isFullyCached) appColors.success else appColors.infoBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "مدیریت حافظه آفلاین (Offline Cache)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = "ذخیره کامل پروتکل‌های امدادی و دروس برای شرایط بدون اینترنت",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isFullyCached) appColors.success.copy(alpha = 0.16f) else appColors.redSoftContainer
                ) {
                    Text(
                        text = when {
                            cacheStatus.isDownloading -> "در حال دانلود..."
                            isFullyCached -> "آماده ۱۰۰٪ ✓"
                            else -> "${cacheStatus.totalCachedCount}/${cacheStatus.totalAvailableCount}"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFullyCached) appColors.success else appColors.redOnSoftContainer,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("offline_cache_status_badge")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { progressValue },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .testTag("offline_cache_progress_bar"),
                color = if (isFullyCached) appColors.success else RedPrimary,
                trackColor = appColors.cardSurfaceElevated
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("offline_cache_articles_count"),
                    shape = RoundedCornerShape(10.dp),
                    color = appColors.cardSurfaceElevated
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "دروس و مقالات آموزشی",
                            fontSize = 10.sp,
                            color = appColors.textMuted
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${cacheStatus.cachedArticlesCount} از ${cacheStatus.totalArticlesCount} مورد",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("offline_cache_protocols_count"),
                    shape = RoundedCornerShape(10.dp),
                    color = appColors.cardSurfaceElevated
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "پروتکل‌های امداد فوری",
                            fontSize = 10.sp,
                            color = appColors.textMuted
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${cacheStatus.cachedProtocolsCount} از ${cacheStatus.totalProtocolsCount} مورد",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "قالب پیامک و شعب ذخیره‌شده: ${cacheStatus.cachedSmsTemplatesCount + cacheStatus.cachedCentersCount} مورد",
                    fontSize = 11.sp,
                    color = appColors.textSecondary
                )
                Text(
                    text = "حجم حافظه: ${cacheStatus.estimatedSizeKb} KB",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textAccentNavy
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onDownloadAll,
                    enabled = !cacheStatus.isDownloading,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFullyCached) NavyPrimary else RedPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("offline_download_all_btn")
                ) {
                    if (cacheStatus.isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = WhitePure
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "در حال دانلود (${(cacheStatus.downloadProgress * 100).toInt()}٪)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure,
                            maxLines = 1
                        )
                    } else {
                        Icon(
                            imageVector = if (isFullyCached) Icons.Default.Refresh else Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = WhitePure,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isFullyCached) "بروزرسانی بسته آفلاین" else "دانلود کل پروتکل‌ها",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure,
                            maxLines = 1
                        )
                    }
                }

                if (cacheStatus.totalCachedCount > 0) {
                    OutlinedButton(
                        onClick = onClearCache,
                        enabled = !cacheStatus.isDownloading,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, appColors.redBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.redText),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("offline_clear_cache_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "پاک‌سازی کش آفلاین",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "پاک‌سازی",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeSettingsCard(
    profile: UserProfile,
    isDarkMode: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleTheme: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme_settings_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
        border = BorderStroke(1.dp, appColors.borderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isDarkMode) NavyDark else appColors.redSoftContainer)
                            .then(if (isDarkMode) Modifier.border(1.dp, appColors.borderStrong, CircleShape) else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (profile.themeMode) {
                                ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                ThemeMode.DARK -> Icons.Default.DarkMode
                                ThemeMode.LIGHT -> Icons.Default.LightMode
                            },
                            contentDescription = null,
                            tint = if (isDarkMode) GoldBadge else RedPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "تنظیمات ظاهر و تم (تیره / روشن / سیستم)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = when (profile.themeMode) {
                                ThemeMode.SYSTEM -> "پیروی خودکار از سیستم (وضعیت فعلی: ${if (isDarkMode) "تیره" else "روشن"})"
                                ThemeMode.DARK -> "حالت تیره فعال — خوانایی بالا در شرایط اضطراری شب"
                                ThemeMode.LIGHT -> "حالت روشن فعال — وضوح بالا در نور روز"
                            },
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }
                }

                Switch(
                    checked = isDarkMode,
                    onCheckedChange = { onToggleTheme() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = WhitePure,
                        checkedTrackColor = RedPrimary,
                        uncheckedThumbColor = appColors.textMuted,
                        uncheckedTrackColor = appColors.cardSurface,
                        uncheckedBorderColor = appColors.borderStrong
                    ),
                    modifier = Modifier.testTag("profile_dark_mode_switch")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(appColors.cardSurface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val modes = listOf(
                    Triple(ThemeMode.SYSTEM, "پیروی از سیستم", Icons.Default.BrightnessAuto),
                    Triple(ThemeMode.LIGHT, "روشن", Icons.Default.LightMode),
                    Triple(ThemeMode.DARK, "تیره", Icons.Default.DarkMode)
                )
                modes.forEach { (mode, label, icon) ->
                    val selected = profile.themeMode == mode
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) RedPrimary else Color.Transparent)
                            .clickable { onSelectThemeMode(mode) }
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                            .testTag("theme_mode_${mode.name.lowercase()}"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (selected) WhitePure else appColors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) WhitePure else appColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationSettingsCard(
    disasterAlertsEnabled: Boolean,
    onDisasterChange: (Boolean) -> Unit,
    practiceRemindersEnabled: Boolean,
    onPracticeChange: (Boolean) -> Unit,
    newsAlertsEnabled: Boolean,
    onNewsChange: (Boolean) -> Unit
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notification_settings_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
        border = BorderStroke(1.dp, appColors.borderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Notifications, contentDescription = null, tint = appColors.redText, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("تنظیمات اعلان و هشدارها", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
            }
            Spacer(modifier = Modifier.height(10.dp))
            NotificationRow("هشدارهای حوادث طبیعی و بحران (سیل، زلزله)", disasterAlertsEnabled, onDisasterChange)
            NotificationRow("یادآور تمرین ماهانه احیای قلبی و کمک‌های اولیه", practiceRemindersEnabled, onPracticeChange)
            NotificationRow("اخبار و دوره‌های تخصصی آموزشی", newsAlertsEnabled, onNewsChange)
        }
    }
}

@Composable
private fun LegalAndPrivacyCard(
    onOpenPrivacyPolicy: () -> Unit,
    onOpenMedicalDisclaimer: () -> Unit,
    onOpenAboutApp: () -> Unit,
    onRequestDeleteAccount: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("legal_and_privacy_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
        border = BorderStroke(1.dp, appColors.borderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.PrivacyTip,
                    contentDescription = null,
                    tint = appColors.infoBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "حریم خصوصی، اطلاعات پزشکی و شفافیت",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
            }

            SettingsMenuActionRow(
                icon = Icons.Default.PrivacyTip,
                iconTint = appColors.infoBlue,
                title = "سیاست حفظ حریم خصوصی",
                subtitle = "نحوه نگهداری داده‌های محلی و عدم اشتراک‌گذاری اطلاعات",
                onClick = onOpenPrivacyPolicy,
                testTag = "settings_privacy_policy_btn"
            )
            HorizontalDivider(color = appColors.borderSubtle)
            SettingsMenuActionRow(
                icon = Icons.Default.MedicalServices,
                iconTint = appColors.redText,
                title = "سلب مسئولیت پزشکی و محدوده کاربرد",
                subtitle = "اطلاعیه آموزشی و عدم جایگزینی تشخیص پزشک یا ۱۱۵",
                onClick = onOpenMedicalDisclaimer,
                testTag = "settings_medical_disclaimer_btn"
            )
            HorizontalDivider(color = appColors.borderSubtle)
            SettingsMenuActionRow(
                icon = Icons.Default.Info,
                iconTint = appColors.textAccentNavy,
                title = "درباره برنامه و سازنده",
                subtitle = "سازنده: علی اکبر کریمی • ایمیل و شماره پشتیبانی",
                onClick = onOpenAboutApp,
                testTag = "settings_about_app_btn"
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = appColors.cardSurface,
                border = BorderStroke(1.dp, appColors.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_creator_info_box")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "سازنده و توسعه‌دهنده: علی اکبر کریمی",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textAccentNavy
                    )
                    Text(
                        text = "ایمیل: alikarimi0174@gmail.com",
                        fontSize = 11.sp,
                        color = appColors.textSecondary
                    )
                    Text(
                        text = "شماره تماس: 09016348994",
                        fontSize = 11.sp,
                        color = appColors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedButton(
                onClick = onRequestDeleteAccount,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, appColors.redBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.redText),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_delete_account_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = null,
                    tint = appColors.redText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "حذف حساب و پاک‌سازی کامل داده‌های من",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SettingsMenuActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val appColors = MaterialTheme.appColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = appColors.textMuted
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = title,
            tint = appColors.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun AccountAndRoleSettingsCard(
    profile: UserProfile,
    onOpenInstructorRegistration: () -> Unit,
    onOpenServerGuide: () -> Unit,
    onLogout: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_role_settings_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
        border = BorderStroke(1.dp, appColors.borderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (profile.role == UserRole.STUDENT) RedPrimary.copy(alpha = 0.45f) else appColors.borderStrong,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onOpenInstructorRegistration() }
                    .testTag("profile_register_instructor_card"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (profile.role == UserRole.STUDENT) appColors.redSoftContainer else appColors.backgroundSubtle
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(RedPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, tint = WhitePure, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (profile.role == UserRole.STUDENT) "ارتقای حساب به مربی آموزشی" else "ثبت‌نام مربی جدید / بروزرسانی کد مدرسی",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = appColors.textPrimary
                            )
                            Text(
                                text = if (profile.role == UserRole.STUDENT) "ارتقای حساب فراگیر به مربی و دسترسی به انتشار جزوه و مدیریت پایگاه‌ها" else "ثبت مربی دیگر یا ویرایش شناسه مدرسی",
                                fontSize = 10.sp,
                                color = appColors.textMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenInstructorRegistration,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("profile_register_instructor_btn")
                    ) {
                        Icon(Icons.Default.School, contentDescription = null, tint = WhitePure, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (profile.role == UserRole.STUDENT) "تغییر نقش به مربی / ثبت‌نام" else "ثبت‌نام مربی جدید",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure
                        )
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenServerGuide() }
                    .testTag("profile_server_guide_card"),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Cloud, contentDescription = null, tint = appColors.redText, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("راهنمای اتصال به سرور mt-dev.ir (API) و نسخه وب app.mt-dev.ir", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = appColors.textPrimary)
                        Text("تست پینگ، وضعیت API، همگام‌سازی دوطرفه و کش آفلاین Room", fontSize = 10.sp, color = appColors.textMuted)
                    }
                    Icon(Icons.Default.Language, contentDescription = null, tint = appColors.textMuted, modifier = Modifier.size(16.dp))
                }
            }

            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.redText),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("logout_button")
            ) {
                Text(text = "خروج از حساب / تغییر کاربر و مربی", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SyncAndConflictCard(
    syncStatusMessage: String,
    isSyncing: Boolean,
    openConflicts: List<SyncConflictEntity>,
    onTriggerSync: () -> Unit,
    onResolveConflict: (String, Boolean) -> Unit
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sync_and_conflict_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
        border = BorderStroke(
            width = 1.dp,
            color = if (openConflicts.isNotEmpty()) RedPrimary.copy(alpha = 0.6f) else appColors.borderSubtle
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = null,
                        tint = if (openConflicts.isEmpty()) appColors.success else RedPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "همگام‌سازی دوطرفه (mt-dev.ir/api)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = syncStatusMessage.ifBlank { "آماده همگام‌سازی دوره‌ها، آزمون‌ها و منابع کلاسی" },
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                        Text(
                            text = "مسیر داده‌ها: https://mt-dev.ir/api/sync/pull",
                            fontSize = 10.sp,
                            color = appColors.textAccentNavy
                        )
                    }
                }
            }

            Button(
                onClick = onTriggerSync,
                enabled = !isSyncing,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("trigger_bidirectional_sync_btn")
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = WhitePure
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("در حال همگام‌سازی دوطرفه...", fontSize = 12.sp, color = WhitePure)
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = WhitePure,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("همگام‌سازی فوری با سرور و نسخه وب", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                }
            }

            if (openConflicts.isNotEmpty()) {
                HorizontalDivider(color = appColors.borderSubtle)
                Text(
                    text = "تداخل‌های همگام‌سازی نیازمند تصمیم (${openConflicts.size} مورد):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.redText
                )
                openConflicts.forEach { conflict ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = appColors.cardSurface,
                        border = BorderStroke(1.dp, appColors.redBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_conflict_item_${conflict.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${conflict.entityType}: ${conflict.title}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.textPrimary
                            )
                            Text(
                                text = "این مورد هم روی دستگاه و هم در سامانه وب تغییر یافته است. کدام نسخه حفظ شود؟",
                                fontSize = 11.sp,
                                color = appColors.textMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onResolveConflict(conflict.id, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("نسخه دستگاه من", fontSize = 11.sp, color = WhitePure)
                                }
                                OutlinedButton(
                                    onClick = { onResolveConflict(conflict.id, false) },
                                    border = BorderStroke(1.dp, appColors.borderStrong),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Text("نسخه سرور", fontSize = 11.sp, color = appColors.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
