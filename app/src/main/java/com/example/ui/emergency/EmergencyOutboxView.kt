package com.example.ui.emergency

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EmergencyOutboxItem
import com.example.model.OutboxStatus
import com.example.ui.theme.appColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EmergencyOutboxCard(
    outboxItems: List<EmergencyOutboxItem>,
    onRetrySend: (EmergencyOutboxItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (outboxItems.isEmpty()) return

    val appColors = MaterialTheme.appColors
    val queuedCount = outboxItems.count { it.status == OutboxStatus.QUEUED || it.status == OutboxStatus.ATTEMPTING_SEND }
    var isExpanded by remember { mutableStateOf(queuedCount > 0) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("emergency_outbox_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (queuedCount > 0) appColors.warningSoftContainer else appColors.backgroundSubtle
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.2.dp,
            if (queuedCount > 0) appColors.warningAmber.copy(alpha = 0.6f) else appColors.borderStrong
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (queuedCount > 0) appColors.warningAmber.copy(alpha = 0.22f)
                                else appColors.cardSurfaceElevated
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (queuedCount > 0) Icons.Default.WifiOff else Icons.Default.Wifi,
                            contentDescription = null,
                            tint = if (queuedCount > 0) appColors.warningAmber else appColors.textAccentNavy,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "صندوق پیامک‌های اضطراری دستگاه",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = if (queuedCount > 0) "$queuedCount پیام در صف ارسال خودکار پس از اتصال" else "تمام پیام‌های اضطراری ارسال شده‌اند",
                            fontSize = 10.sp,
                            color = if (queuedCount > 0) appColors.warningAmber else appColors.textMuted
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = appColors.cardSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle)
                ) {
                    androidx.compose.material3.TextButton(
                        onClick = { isExpanded = !isExpanded },
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            text = if (isExpanded) "بستن لیست" else "مشاهده (${outboxItems.size})",
                            fontSize = 11.sp,
                            color = appColors.textAccentNavy,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = appColors.borderSubtle)
                    Spacer(modifier = Modifier.height(10.dp))

                    outboxItems.forEach { item ->
                        OutboxItemRow(
                            item = item,
                            onRetry = { onRetrySend(item) },
                            onDelete = { onDeleteItem(item.id) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun OutboxItemRow(
    item: EmergencyOutboxItem,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    val dateFormat = remember { SimpleDateFormat("HH:mm - yyyy/MM/dd", Locale.getDefault()) }
    val formattedDate = remember(item.timestamp) { dateFormat.format(Date(item.timestamp)) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = appColors.cardSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("outbox_item_${item.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status Badge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (item.status) {
                        OutboxStatus.QUEUED -> {
                            Icon(imageVector = Icons.Default.HourglassTop, contentDescription = null, tint = appColors.warningAmber, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "در انتظار شبکه (ارسال خودکار)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = appColors.warningAmber)
                        }
                        OutboxStatus.ATTEMPTING_SEND -> {
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp, color = appColors.textAccentNavy)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "در حال ارسال...", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = appColors.textAccentNavy)
                        }
                        OutboxStatus.SENT -> {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = appColors.success, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "ارسال شد به ${item.targetNumber}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = appColors.success)
                        }
                        OutboxStatus.FAILED -> {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = appColors.redText, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "خطا در ارسال", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = appColors.redText)
                        }
                    }
                }

                Text(
                    text = formattedDate,
                    fontSize = 10.sp,
                    color = appColors.textMuted
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "مختصات: ${String.format(Locale.US, "%.4f", item.latitude)}° N , ${String.format(Locale.US, "%.4f", item.longitude)}° E | مقصد: ${item.targetNumber} هلال احمر",
                fontSize = 10.sp,
                color = appColors.textSecondary,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.status != OutboxStatus.SENT) {
                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("retry_outbox_${item.id}"),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.textAccentNavy)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "تلاش مجدد ارسال", fontSize = 10.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف پیام", tint = appColors.textMuted, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
