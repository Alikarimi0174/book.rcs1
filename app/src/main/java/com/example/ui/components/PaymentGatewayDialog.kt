package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.InstructorExam
import com.example.model.PaymentReceipt
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

@Composable
fun PaymentGatewayDialog(
    exam: InstructorExam,
    isProcessing: Boolean,
    onConfirmPayment: (cardMask: String, gateway: String) -> Unit,
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    var selectedUnlockMode by remember { mutableStateOf("فعال‌سازی رایگان آموزشی (بورسیه فراگیر)") }
    var classAccessCode by remember { mutableStateOf("") }

    val modes = listOf(
        "فعال‌سازی رایگان آموزشی (بورسیه فراگیر)",
        "ثبت کد کلاسی مربی"
    )
    val isCodeMode = selectedUnlockMode == modes[1]
    val canSubmit = !isProcessing && (!isCodeMode || classAccessCode.trim().length >= 4)

    Dialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .clip(RoundedCornerShape(20.dp)),
            color = appColors.cardSurface,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyPrimary)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            enabled = !isProcessing,
                            modifier = Modifier.testTag("close_payment_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "بستن پنجره",
                                tint = WhitePure
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    tint = GoldBadge,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "فعال‌سازی دسترسی آزمون تخصصی",
                                    color = WhitePure,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                            Text(
                                text = "دسترسی آموزشی درون‌برنامه‌ای بدون دریافت اطلاعات بانکی",
                                color = WhitePure.copy(alpha = 0.8f),
                                fontSize = 11.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(RedPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockOpen,
                                contentDescription = null,
                                tint = WhitePure,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
                        border = BorderStroke(1.dp, appColors.borderSubtle),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "آزمون و بانک نمونه سوالات کمک‌های اولیه",
                                fontSize = 12.sp,
                                color = appColors.textMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = exam.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.textAccentNavy
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = appColors.borderSubtle)
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "وضعیت دسترسی فراگیر:",
                                    fontSize = 12.sp,
                                    color = appColors.textSecondary
                                )
                                Text(
                                    text = "رایگان با کد کلاسی یا بورسیه",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = appColors.success
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = appColors.infoSoftContainer),
                        border = BorderStroke(1.dp, appColors.borderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = appColors.infoBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "جهت رعایت شفافیت و امنیت کاربران کافه‌بازار، هیچ اطلاعات کارت بانکی، CVV2 یا رمز پویا در این برنامه دریافت نمی‌شود. دسترسی به آزمون با یکی از روش‌های زیر فعال می‌گردد.",
                                fontSize = 11.sp,
                                color = appColors.textPrimary,
                                lineHeight = 18.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "انتخاب روش فعال‌سازی دسترسی:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        modes.forEach { mode ->
                            val isSelected = selectedUnlockMode == mode
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) appColors.redSoftContainer else appColors.cardSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) RedPrimary else appColors.borderSubtle,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedUnlockMode = mode }
                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = mode,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) appColors.redOnSoftContainer else appColors.textSecondary
                                )
                            }
                        }
                    }

                    if (isCodeMode) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = classAccessCode,
                            onValueChange = { classAccessCode = it },
                            label = { Text("کد دسترسی کلاس (حداقل ۴ کاراکتر)") },
                            placeholder = { Text("مثال: AID-2026") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Key, contentDescription = null, tint = RedPrimary)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("exam_access_code_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = appOutlinedTextFieldColors(),
                            singleLine = true
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(appColors.cardSurfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = appColors.success,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "فعال‌سازی امن آموزشی • بدون دریافت اطلاعات مالی",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            val accessLabel = if (isCodeMode) {
                                "کد کلاسی: ${classAccessCode.trim()}"
                            } else {
                                "بورسیه آموزشی فراگیر"
                            }
                            onConfirmPayment(accessLabel, selectedUnlockMode)
                        },
                        enabled = canSubmit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_payment_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                color = WhitePure,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text = "در حال ثبت دسترسی آزمون...", fontSize = 14.sp, color = WhitePure)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LockOpen,
                                    contentDescription = null,
                                    tint = WhitePure,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "تایید و بازگشایی رایگان آزمون",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WhitePure
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isProcessing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cancel_payment_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "انصراف و بازگشت به برنامه", color = appColors.textMuted, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentReceiptDialog(
    receipt: PaymentReceipt,
    onContinueToExam: () -> Unit,
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = if (appColors.isDark) BorderStroke(1.dp, appColors.borderSubtle) else null,
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(appColors.successSoftContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = appColors.success,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "دسترسی آزمون با موفقیت فعال شد",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.success
                )

                Text(
                    text = "آزمون ویژه و بانک نمونه سوالات برای شما بازگشایی شد",
                    fontSize = 12.sp,
                    color = appColors.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
                    border = BorderStroke(1.dp, appColors.borderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReceiptRow(label = "عنوان دوره / آزمون:", value = receipt.title)
                        ReceiptRow(label = "وضعیت دسترسی:", value = receipt.status)
                        ReceiptRow(label = "کد پیگیری فعال‌سازی:", value = receipt.trackingCode, isHighlight = true)
                        ReceiptRow(label = "شناسه ثبت:", value = receipt.transactionId)
                        ReceiptRow(label = "شیوه فعال‌سازی:", value = receipt.cardNumberMasked)
                        ReceiptRow(label = "تاریخ و ساعت ثبت:", value = receipt.date)
                        ReceiptRow(label = "مسیر تایید:", value = receipt.gatewayProvider)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onContinueToExam,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("receipt_start_exam_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "ورود به آزمون و مشاهده سوالات", fontWeight = FontWeight.Bold, color = WhitePure)
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "بستن رسید", color = appColors.textMuted)
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    isHighlight: Boolean = false
) {
    val appColors = MaterialTheme.appColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 11.sp, color = appColors.textMuted)
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Medium,
            color = if (isHighlight) appColors.redText else appColors.textPrimary
        )
    }
}
