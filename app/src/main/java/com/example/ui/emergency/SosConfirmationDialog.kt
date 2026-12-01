package com.example.ui.emergency

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import com.example.ui.viewmodel.SosConfirmationEvent

@Composable
fun SosConfirmationDialog(
    event: SosConfirmationEvent,
    onDial112: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "confirmation_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dialog_pulse_scale"
    )

    val appColors = MaterialTheme.appColors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
    ) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("sos_confirmation_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
            border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Dismiss
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (event.isOfflineQueued) appColors.warningSoftContainer else appColors.successSoftContainer
                    ) {
                        Text(
                            text = if (event.isOfflineQueued) "ذخیره در صف خروجی" else "مخابره موفقیت‌آمیز",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (event.isOfflineQueued) appColors.warningAmber else appColors.success,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن",
                            tint = appColors.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Pulsing Confirmation Shield
                Box(
                    modifier = Modifier.size(90.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(
                                if (event.isOfflineQueued) appColors.warningAmber.copy(alpha = 0.2f)
                                else appColors.success.copy(alpha = 0.2f)
                            )
                    )

                    Surface(
                        shape = CircleShape,
                        color = if (event.isOfflineQueued) appColors.warningAmber else appColors.success,
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (event.isOfflineQueued) Icons.Default.HourglassTop else Icons.Default.Check,
                                contentDescription = null,
                                tint = WhitePure,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "سیگنال اضطراری با موفقیت ثبت شد!",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    color = appColors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (event.isOfflineQueued) {
                        "به دلیل عدم پوشش آنتن یا اینترنت، درخواست امداد شما در «صندوق خروجی دستگاه» ذخیره شد و به محض اتصال به شبکه به طور خودکار به ۱۱۲ هلال احمر ارسال می‌گردد."
                    } else {
                        "مختصات دقیق ماهواره‌ای GPS شما استخراج گردید و پیامک درخواست فوری نجات به سرشماره ۱۱۲ جمعیت هلال احمر ارسال شد."
                    },
                    fontSize = 12.sp,
                    color = appColors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Details Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = appColors.cardSurfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.GpsFixed,
                                    contentDescription = null,
                                    tint = appColors.redText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "موقعیت GPS مخابره‌شده:", fontSize = 11.sp, color = appColors.textMuted)
                            }
                            Text(
                                text = "${String.format(java.util.Locale.US, "%.4f", event.latitude)}° N , ${String.format(java.util.Locale.US, "%.4f", event.longitude)}° E",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.textAccentNavy
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = appColors.borderSubtle)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (event.isOfflineQueued) Icons.Default.WifiOff else Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = if (event.isOfflineQueued) appColors.warningAmber else appColors.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "وضعیت انتقال:", fontSize = 11.sp, color = appColors.textMuted)
                            }
                            Text(
                                text = if (event.isOfflineQueued) "در صف ارسال خودکار" else "ارسال‌شده به ۱۱۲",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (event.isOfflineQueued) appColors.warningAmber else appColors.success
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Actions
                Button(
                    onClick = onDial112,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("dialog_dial_112_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary, contentColor = WhitePure),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "برقراری تماس صوتی مستقیم با ۱۱۲", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("dialog_dismiss_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "متوجه شدم و بازگشت به برنامه", fontSize = 12.sp, color = appColors.textAccentNavy, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
