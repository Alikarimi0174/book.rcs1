package com.example.ui.emergency

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.EmergencySmsTemplateEntity
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import java.util.Locale

@Composable
fun EmergencySosCard(
    userCoordinates: Pair<Double, Double>,
    isLocating: Boolean,
    onTriggerSos: () -> Unit,
    onRefreshGps: () -> Unit,
    onDial112: () -> Unit,
    outboxItems: List<com.example.model.EmergencyOutboxItem> = emptyList(),
    onRetrySendOutboxItem: (com.example.model.EmergencyOutboxItem) -> Unit = {},
    onRemoveOutboxItem: (String) -> Unit = {},
    onOpenAiSearch: () -> Unit = {},
    smsTemplates: List<EmergencySmsTemplateEntity> = emptyList(),
    onOpenSmsTemplates: () -> Unit = {},
    onQuickSendSmsTemplate: (EmergencySmsTemplateEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    var isTriggeredVisualActive by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "sos_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("emergency_sos_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (appColors.isDark) appColors.redSoftContainer.copy(alpha = 0.45f) else RedPrimary.copy(alpha = 0.06f)
        ),
        border = BorderStroke(1.5.dp, appColors.redBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // SOS Badge Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RedPrimary,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = WhitePure,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "سامانه درخواست امداد فوری SOS",
                            color = WhitePure,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRefreshGps,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("refresh_gps_button")
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = RedPrimary)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "بروزرسانی موقعیت GPS",
                                tint = appColors.textAccentNavy,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "بروزرسانی GPS",
                        fontSize = 11.sp,
                        color = appColors.textAccentNavy,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Pulsing SOS Button with Visual Confirmation Feedback
            Box(
                modifier = Modifier.size(126.dp),
                contentAlignment = Alignment.Center
            ) {
                // Outer Pulse Ring
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(RedPrimary.copy(alpha = 0.22f))
                )

                // Middle Ring
                Box(
                    modifier = Modifier
                        .size(98.dp)
                        .clip(CircleShape)
                        .background(RedPrimary.copy(alpha = 0.45f))
                )

                // Inner Interactive SOS Core with Tap Trigger
                Surface(
                    shape = CircleShape,
                    color = RedPrimary,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .clickable {
                            isTriggeredVisualActive = true
                            onTriggerSos()
                        }
                        .testTag("emergency_sos_button")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "SOS",
                            color = WhitePure,
                            fontWeight = FontWeight.Black,
                            fontSize = 25.sp
                        )
                        Text(
                            text = "امداد فوری",
                            color = WhitePure.copy(alpha = 0.95f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "با فشردن دکمه SOS، سیگنال هشدار لرزشی فعال، موقعیت ماهواره‌ای ثبت و درخواست امداد ارسال می‌گردد. در صورت عدم پوشش شبکه، پیام در صف خروجی ذخیره شده و پس از اتصال خودکار ارسال خواهد شد.",
                fontSize = 11.sp,
                color = appColors.textSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Current GPS Coordinates Tag
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = appColors.cardSurface,
                border = BorderStroke(1.dp, appColors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = appColors.success,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "مختصات GPS شما:",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }

                    Text(
                        text = "${String.format(Locale.US, "%.4f", userCoordinates.first)}° N , ${String.format(Locale.US, "%.4f", userCoordinates.second)}° E",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textAccentNavy
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Call Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onDial112,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sos_dial_112_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = null,
                        tint = WhitePure,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "تماس با ۱۱۲",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhitePure,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (smsTemplates.isNotEmpty()) {
                            onOpenSmsTemplates()
                        } else {
                            isTriggeredVisualActive = true
                            onTriggerSos()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("send_sms_sos_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    border = BorderStroke(1.5.dp, appColors.textAccentNavy)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sms,
                        contentDescription = null,
                        tint = appColors.textAccentNavy,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ارسال پیامک",
                        fontSize = 13.sp,
                        color = appColors.textAccentNavy,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 1-Tap Pre-Filled Emergency SMS Templates from Room
            if (smsTemplates.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_sms_templates_section")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "پیامک سریع حادثه به ۱۱۲ (بدون تایپ):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textAccentNavy
                        )
                        Text(
                            text = "همه الگوها (${smsTemplates.size}) ↗",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.redText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenSmsTemplates() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("open_all_sms_templates_link")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(smsTemplates.take(5), key = { it.id }) { tpl ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = appColors.cardSurface,
                                border = BorderStroke(1.dp, appColors.redBorder),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        isTriggeredVisualActive = true
                                        onQuickSendSmsTemplate(tpl)
                                    }
                                    .testTag("quick_sms_chip_${tpl.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Sms,
                                        contentDescription = null,
                                        tint = RedPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tpl.title,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = appColors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // AI Search Grounding Button (Gemini 2.5 Flash + Google Search)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = appColors.aiSoftContainer,
                border = BorderStroke(1.dp, appColors.aiPurple.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAiSearch() }
                    .testTag("open_ai_search_grounding_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = appColors.aiPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "جستجوی برخط مراکز و خدمات هلال احمر",
                            fontSize = 11.sp,
                            color = appColors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(text = "جستجو ↗", fontSize = 10.sp, color = appColors.aiPurple, fontWeight = FontWeight.Bold)
                }
            }

            // Outbox Queue Display
            if (outboxItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                EmergencyOutboxCard(
                    outboxItems = outboxItems,
                    onRetrySend = onRetrySendOutboxItem,
                    onDeleteItem = onRemoveOutboxItem
                )
            }
        }
    }
}
