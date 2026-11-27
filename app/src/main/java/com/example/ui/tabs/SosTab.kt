package com.example.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.EmergencySmsTemplateEntity
import com.example.model.EmergencyOutboxItem
import com.example.ui.components.EmergencyQuickDialBar
import com.example.ui.emergency.EmergencySosCard
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.appColors
import com.example.ui.theme.isDarkTheme

@Composable
fun SosTab(
    userCoordinates: Pair<Double, Double> = Pair(35.6892, 51.3890),
    isLocating: Boolean = false,
    onTriggerSos: () -> Unit = {},
    onRefreshGps: () -> Unit = {},
    onDialEmergency: (String) -> Unit = {},
    outboxItems: List<EmergencyOutboxItem> = emptyList(),
    onRetrySendOutboxItem: (EmergencyOutboxItem) -> Unit = {},
    onRemoveOutboxItem: (String) -> Unit = {},
    onOpenAiSearch: () -> Unit = {},
    smsTemplates: List<EmergencySmsTemplateEntity> = emptyList(),
    onOpenSmsTemplates: () -> Unit = {},
    onQuickSendSmsTemplate: (EmergencySmsTemplateEntity) -> Unit = {},
    isDarkMode: Boolean = MaterialTheme.isDarkTheme,
    onToggleTheme: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(appColors.backgroundSubtle)
            .padding(horizontal = 16.dp)
            .testTag("sos_tab_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "امداد فوری SOS",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = appColors.textPrimary
                    )
                    Text(
                        text = "درخواست امداد با موقعیت GPS و تماس اضطراری تک‌لمسی",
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
                            .testTag("sos_theme_toggle_button")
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
                            .testTag("sos_open_profile_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "پروفایل و کارت سلامت",
                            tint = appColors.navyOnSoftContainer
                        )
                    }
                }
            }
        }

        item {
            EmergencySosCard(
                userCoordinates = userCoordinates,
                isLocating = isLocating,
                onTriggerSos = onTriggerSos,
                onRefreshGps = onRefreshGps,
                onDial112 = { onDialEmergency("112") },
                outboxItems = outboxItems,
                onRetrySendOutboxItem = onRetrySendOutboxItem,
                onRemoveOutboxItem = onRemoveOutboxItem,
                onOpenAiSearch = onOpenAiSearch,
                smsTemplates = smsTemplates,
                onOpenSmsTemplates = onOpenSmsTemplates,
                onQuickSendSmsTemplate = onQuickSendSmsTemplate
            )
        }

        item {
            EmergencyQuickDialBar(onDial = onDialEmergency)
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
