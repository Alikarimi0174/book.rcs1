package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
import kotlinx.coroutines.delay

@Composable
fun PaymentGatewayDialog(
    exam: InstructorExam,
    isProcessing: Boolean,
    onConfirmPayment: (cardMask: String, gateway: String) -> Unit,
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    var cardNumber by remember { mutableStateOf("6037991823456789") }
    var cvv2 by remember { mutableStateOf("482") }
    var expireMonth by remember { mutableStateOf("09") }
    var expireYear by remember { mutableStateOf("06") }
    var otpCode by remember { mutableStateOf("") }
    var selectedGateway by remember { mutableStateOf("زرین‌پال (شاپرک)") }

    var otpTimer by remember { mutableIntStateOf(120) }
    var isOtpRequested by remember { mutableStateOf(false) }
    var otpSentToast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isOtpRequested) {
        if (isOtpRequested) {
            otpTimer = 120
            while (otpTimer > 0) {
                delay(1000)
                otpTimer--
            }
        }
    }

    val priceFormatted = remember(exam.priceRials) {
        val amount = if (exam.priceRials > 0) exam.priceRials else 350000L
        val formatted = String.format("%,d", amount)
        "$formatted ریال"
    }

    val cardBankTitle = remember(cardNumber) {
        when {
            cardNumber.startsWith("603799") -> "بانک ملی ایران"
            cardNumber.startsWith("610433") -> "بانک ملت"
            cardNumber.startsWith("621986") -> "بانک سامان"
            cardNumber.startsWith("589210") -> "بانک سپه"
            cardNumber.startsWith("622106") -> "بانک پارسیان"
            cardNumber.startsWith("502229") -> "بانک پاسارگاد"
            else -> "شبکه شتاب بانکی"
        }
    }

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
                // Header - Shaparak & Zarinpal / Red Crescent Branding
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
                                contentDescription = "بستن درگاه",
                                tint = WhitePure
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = GoldBadge,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "درگاه پرداخت اینترنتی شاپرک",
                                    color = WhitePure,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                            Text(
                                text = "سامانه رسمی پرداخت الکترونیک هلال احمر",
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
                                imageVector = Icons.Default.Shield,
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
                    // Order Summary Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
                        border = BorderStroke(1.dp, appColors.borderSubtle),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "پذیرنده: مرکز آموزش‌های تخصصی هلال احمر",
                                    fontSize = 12.sp,
                                    color = appColors.textMuted
                                )
                                Text(
                                    text = "ترمینال: ۹۸۲۳۰۴۱",
                                    fontSize = 11.sp,
                                    color = appColors.textMuted
                                )
                            }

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
                                    text = "مبلغ قابل پرداخت:",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = appColors.textSecondary
                                )
                                Text(
                                    text = priceFormatted,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = appColors.redText
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Gateway Selection Chips
                    Text(
                        text = "انتخاب درگاه پرداخت امن:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("زرین‌پال (شاپرک)", "سداد ملی", "به‌پرداخت ملت").forEach { gateway ->
                            val isSelected = selectedGateway == gateway
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) appColors.redSoftContainer else appColors.cardSurfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) RedPrimary else appColors.borderSubtle,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedGateway = gateway }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = gateway,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) appColors.redOnSoftContainer else appColors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val paymentFieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RedPrimary,
                        focusedLabelColor = RedPrimary,
                        unfocusedLabelColor = appColors.textMuted,
                        unfocusedBorderColor = appColors.borderStrong,
                        focusedTextColor = appColors.textPrimary,
                        unfocusedTextColor = appColors.textPrimary
                    )

                    // Card Number Field
                    OutlinedTextField(
                        value = cardNumber,
                        onValueChange = { if (it.length <= 16) cardNumber = it.filter { ch -> ch.isDigit() } },
                        label = { Text("شماره ۱۶ رقمی کارت بانکی") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.CreditCard, contentDescription = null, tint = RedPrimary)
                        },
                        trailingIcon = {
                            Text(
                                text = cardBankTitle,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.textAccentNavy,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_card_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = paymentFieldColors,
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // CVV2 and Expiry Date Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = cvv2,
                            onValueChange = { if (it.length <= 4) cvv2 = it.filter { ch -> ch.isDigit() } },
                            label = { Text("CVV2") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("payment_cvv2_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = paymentFieldColors,
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = expireMonth,
                            onValueChange = { if (it.length <= 2) expireMonth = it.filter { ch -> ch.isDigit() } },
                            label = { Text("ماه") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.8f),
                            shape = RoundedCornerShape(12.dp),
                            colors = paymentFieldColors,
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = expireYear,
                            onValueChange = { if (it.length <= 2) expireYear = it.filter { ch -> ch.isDigit() } },
                            label = { Text("سال (۱۴۰x)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.9f),
                            shape = RoundedCornerShape(12.dp),
                            colors = paymentFieldColors,
                            singleLine = true
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Dynamic OTP (رمز پویا)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { if (it.length <= 7) otpCode = it.filter { ch -> ch.isDigit() } },
                            label = { Text("رمز دوم پویا (پیامک شده)") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = RedPrimary)
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("payment_otp_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = paymentFieldColors,
                            singleLine = true
                        )

                        Button(
                            onClick = {
                                isOtpRequested = true
                                otpCode = (123456..987654).random().toString()
                                otpSentToast = "رمز پویا به شماره همراه شما پیامک شد: $otpCode"
                            },
                            enabled = otpTimer <= 0 || !isOtpRequested,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (otpTimer > 0 && isOtpRequested) appColors.textMuted else NavyPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("request_otp_button")
                        ) {
                            if (isOtpRequested && otpTimer > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Timer, contentDescription = null, tint = WhitePure, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "$otpTimer ثانیه", fontSize = 12.sp, color = WhitePure)
                                }
                            } else {
                                Text(text = "دریافت رمز پویا", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                            }
                        }
                    }

                    AnimatedVisibility(visible = otpSentToast != null) {
                        Surface(
                            color = appColors.successSoftContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = appColors.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = otpSentToast ?: "",
                                    fontSize = 11.sp,
                                    color = appColors.success,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Security Badges
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(appColors.cardSurfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.VerifiedUser, contentDescription = null, tint = appColors.success, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "اتصال امن SSL ۲۵۶ بیت", fontSize = 10.sp, color = appColors.textMuted)
                        }
                        Text(text = "•", color = appColors.textMuted)
                        Text(text = "دارای نماد اعتماد الکترونیک", fontSize = 10.sp, color = appColors.textMuted)
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Pay and Cancel Buttons
                    Button(
                        onClick = {
                            val masked = if (cardNumber.length >= 8) {
                                "${cardNumber.take(4)}-****-****-${cardNumber.takeLast(4)}"
                            } else "۶۰۳۷-۹۹**-****-۱۲۳۴"
                            onConfirmPayment(masked, selectedGateway)
                        },
                        enabled = !isProcessing && cardNumber.length >= 12,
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
                            Text(text = "در حال ارتباط با سوئیچ شاپرک...", fontSize = 14.sp, color = WhitePure)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = WhitePure, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "پرداخت و فعال‌سازی آزمون ($priceFormatted)",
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
                    text = "پرداخت با موفقیت انجام شد",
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
                        ReceiptRow(label = "مبلغ پرداختی:", value = "${String.format("%,d", receipt.amountRials)} ریال")
                        ReceiptRow(label = "کد رهگیری شاپرک:", value = receipt.trackingCode, isHighlight = true)
                        ReceiptRow(label = "شناسه تراکنش:", value = receipt.transactionId)
                        ReceiptRow(label = "شماره کارت پرداخت‌کننده:", value = receipt.cardNumberMasked)
                        ReceiptRow(label = "تاریخ و ساعت ثبت:", value = receipt.date)
                        ReceiptRow(label = "درگاه پذیرنده:", value = receipt.gatewayProvider)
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
