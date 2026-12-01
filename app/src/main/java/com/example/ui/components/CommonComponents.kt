package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Badge
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedAccent
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

@Composable
fun EmergencyQuickDialBar(
    onDial: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("emergency_dial_bar"),
        colors = CardDefaults.cardColors(containerColor = appColors.redSoftContainer),
        border = BorderStroke(1.dp, appColors.redBorder),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(RedPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "تماس اضطراری",
                            tint = WhitePure,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "تماس اضطراری تک‌لمسی",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = appColors.redOnSoftContainer
                        )
                        Text(
                            text = "در شرایط بحرانی بدون فوت وقت تماس بگیرید",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 112 Red Crescent
                Button(
                    onClick = { onDial("112") },
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dial_112_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = WhitePure
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "۱۱۲", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = WhitePure, maxLines = 1)
                        Text(text = "هلال احمر", fontSize = 10.sp, color = WhitePure, maxLines = 1)
                    }
                }

                // 115 Emergency Medical Services
                Button(
                    onClick = { onDial("115") },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dial_115_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalHospital,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = WhitePure
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "۱۱۵", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = WhitePure, maxLines = 1)
                        Text(text = "اورژانس", fontSize = 10.sp, color = WhitePure, maxLines = 1)
                    }
                }

                // 125 Fire & Rescue
                OutlinedButton(
                    onClick = { onDial("125") },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, appColors.redBorder),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .testTag("dial_125_button")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "۱۲۵", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = appColors.redOnSoftContainer, maxLines = 1)
                        Text(text = "آتش‌نشانی", fontSize = 9.sp, color = appColors.textMuted, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineSyncBanner(
    pendingActions: Int,
    isSyncing: Boolean,
    onSyncClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, appColors.borderSubtle, RoundedCornerShape(12.dp)),
        color = appColors.cardSurfaceElevated
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (pendingActions > 0) Icons.Default.Sync else Icons.Default.CloudDone,
                    contentDescription = "وضعیت آفلاین",
                    tint = if (pendingActions > 0) RedAccent else appColors.success,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (pendingActions > 0) "دارای $pendingActions تغییر آفلاین نیازمند همگام‌سازی" else "آماده‌به‌کار کامل آفلاین و همگام",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = appColors.textSecondary
                    )
                    Text(
                        text = "بدون نیاز به اینترنت می‌توانید مطالعه و آزمون دهید",
                        fontSize = 10.sp,
                        color = appColors.textMuted
                    )
                }
            }

            if (isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = RedPrimary
                )
            } else {
                Button(
                    onClick = onSyncClick,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("sync_offline_button")
                ) {
                    Text("همگام‌سازی", fontSize = 11.sp, color = WhitePure)
                }
            }
        }
    }
}

@Composable
fun BadgeItem(
    badge: Badge,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = modifier
            .width(120.dp)
            .height(130.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUnlocked) appColors.warningSoftContainer else appColors.cardSurfaceElevated
        ),
        border = BorderStroke(
            1.dp,
            if (isUnlocked) GoldBadge.copy(alpha = 0.5f) else appColors.borderSubtle
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isUnlocked) 2.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (isUnlocked) GoldBadge.copy(alpha = if (appColors.isDark) 0.22f else 0.28f)
                        else appColors.borderSubtle
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge.iconEmoji,
                    fontSize = 24.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = badge.title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isUnlocked) appColors.textPrimary else appColors.textMuted,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = if (isUnlocked) "+${badge.pointsAwarded} امتیاز" else "قفل",
                fontSize = 10.sp,
                color = if (isUnlocked) GoldBadge else appColors.textMuted,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun appOutlinedTextFieldColors(): TextFieldColors {
    val appColors = MaterialTheme.appColors
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RedPrimary,
        focusedLabelColor = RedPrimary,
        unfocusedLabelColor = appColors.textMuted,
        unfocusedBorderColor = appColors.borderStrong,
        focusedTextColor = appColors.textPrimary,
        unfocusedTextColor = appColors.textPrimary,
        focusedContainerColor = appColors.cardSurface,
        unfocusedContainerColor = appColors.cardSurface,
        focusedPlaceholderColor = appColors.textMuted,
        unfocusedPlaceholderColor = appColors.textMuted
    )
}

@Composable
fun MedicalDisclaimerNoticeCard(
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("medical_disclaimer_banner"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.infoSoftContainer),
        border = BorderStroke(1.dp, appColors.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "اطلاعیه آموزشی و پزشکی",
                tint = appColors.infoBlue,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "یادآوری مهم: محتوای این برنامه جنبه آموزشی کمک‌های اولیه داشته و جایگزین تشخیص پزشک یا تماس با اورژانس ۱۱۵ و ۱۱۲ نیست.",
                fontSize = 11.sp,
                color = appColors.textSecondary,
                lineHeight = 17.sp
            )
        }
    }
}
