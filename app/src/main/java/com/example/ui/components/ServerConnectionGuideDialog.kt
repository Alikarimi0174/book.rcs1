package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.ServerConnectionResult
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

@Composable
fun ServerConnectionGuideDialog(
    connectionResult: ServerConnectionResult?,
    isChecking: Boolean,
    onCheckConnection: () -> Unit,
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.90f)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, appColors.borderSubtle, RoundedCornerShape(20.dp)),
            color = appColors.backgroundSubtle
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyDark)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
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
                                    imageVector = Icons.Default.Cloud,
                                    contentDescription = null,
                                    tint = WhitePure,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "راهنمای اتصال به سرور مرکزی",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WhitePure
                                )
                                Text(
                                    text = "وبسایت: www.mt-dev.ir",
                                    fontSize = 11.sp,
                                    color = Color(0xFFCBD5E1),
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "بستن",
                                tint = WhitePure
                            )
                        }
                    }
                }

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp)
                ) {
                    // 1. Live Server Status Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("server_status_card"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (connectionResult?.isSuccess == true) appColors.successSoftContainer else appColors.cardSurface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (connectionResult?.isSuccess == true) appColors.success else appColors.borderSubtle
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (connectionResult?.isSuccess == true) Icons.Default.CloudDone else Icons.Default.Language,
                                        contentDescription = null,
                                        tint = if (connectionResult?.isSuccess == true) appColors.success else appColors.textAccentNavy,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "وضعیت برقراری اتصال با سرور",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = appColors.textPrimary
                                    )
                                }

                                Button(
                                    onClick = onCheckConnection,
                                    enabled = !isChecking,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                                    modifier = Modifier.testTag("ping_server_btn")
                                ) {
                                    if (isChecking) {
                                        CircularProgressIndicator(
                                            color = WhitePure,
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = "بررسی...", fontSize = 11.sp, color = WhitePure)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = WhitePure
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = "تست اتصال", fontSize = 11.sp, color = WhitePure)
                                    }
                                }
                            }

                            if (connectionResult != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = appColors.borderSubtle)
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (connectionResult.isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                                        contentDescription = null,
                                        tint = if (connectionResult.isSuccess) appColors.success else appColors.redOnSoftContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = connectionResult.message,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (connectionResult.isSuccess) appColors.success else appColors.redOnSoftContainer
                                    )
                                }

                                if (connectionResult.latencyMs > 0) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "⏱ زمان پاسخ‌دهی سرور (Latency): ${connectionResult.latencyMs} میلی‌ثانیه",
                                        fontSize = 11.sp,
                                        color = appColors.textMuted
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Server Specifications & Endpoints
                    Text(
                        text = "۱. مشخصات و نشانی سرور API:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = appColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                        border = BorderStroke(1.dp, appColors.borderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            EndpointRow(label = "آدرس وبسایت اصلی:", value = "https://www.mt-dev.ir")
                            EndpointRow(label = "آدرس پایه سرویس‌ها:", value = "https://www.mt-dev.ir/api/")
                            EndpointRow(label = "سرویس احراز هویت و ثبت‌نام:", value = "POST /api/auth/register")
                            EndpointRow(label = "سرویس ورود کاربر و مربی:", value = "POST /api/auth/login")
                            EndpointRow(label = "سرویس دریافت آموزش‌ها و سناریوها:", value = "GET /api/topics/sync")
                            EndpointRow(label = "سرویس فایل‌ها و ویدئوهای کلاسی:", value = "GET /api/resources/classroom")
                            EndpointRow(label = "سرویس درگاه‌های پرداخت آنلاین:", value = "POST /api/payment/shaparak/init")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. Online Data & Offline Room Cache
                    Text(
                        text = "۲. فراخوانی آنلاین داده‌ها با لایه کش آفلاین (Room Database):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = appColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                        border = BorderStroke(1.dp, appColors.borderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            FeaturePoint(
                                icon = Icons.Default.Cloud,
                                title = "فراخوانی آنلاین سرور",
                                desc = "تمام محتوای متنی، عکس‌ها، ویدیوهای آموزشی و فایل‌های PDF مربیان مستقیماً از وبسایت www.mt-dev.ir فراخوانی می‌شوند."
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FeaturePoint(
                                icon = Icons.Default.Storage,
                                title = "پایگاه داده آفلاین Room",
                                desc = "مطالب و سناریوهای اضطراری در پایگاه داده محلی Room ذخیره می‌شوند تا در جاده‌ها و مناطق بحرانی بدون پوشش اینترنت، برنامه ۱۰۰٪ کارآمد باشد."
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FeaturePoint(
                                icon = Icons.Default.Security,
                                title = "جلوگیری از کد ملی و شماره همراه تکراری",
                                desc = "در پایگاه داده و سرور، کدملی و شماره همراه به عنوان کلید یکتا (Unique Index) تعریف شده و ورود بدون ثبت‌نام اولیه امکان‌پذیر نیست."
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4. Iranian Bank Gateways (az-iranian-bank-gateways)
                    Text(
                        text = "۳. معماری درگاه‌های پرداخت بانکی بر اساس سورس گیت‌هاب:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = appColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
                        border = BorderStroke(1.dp, appColors.borderStrong)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Code,
                                    contentDescription = null,
                                    tint = appColors.textAccentNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "ریپازیتوری مرجع گیت‌هاب:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "https://github.com/ali-zahedi/az-iranian-bank-gateways.git",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = appColors.redText,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "درگاه‌های پیاده‌سازی شده بر اساس ساختار این پکیج شامل موارد زیر است:",
                                fontSize = 11.sp,
                                color = appColors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            val gateways = listOf(
                                "زرین‌پال (ZarinPal) - درگاه پرداخت واسط هوشمند شاپرک",
                                "به‌پرداخت ملت (Mellat) - پروتکل SOAP و REST",
                                "پرداخت الکترونیک سامان (Saman / SEP)",
                                "تجارت الکترونیک پارسیان (Parsian / PEC)",
                                "پرداخت الکترونیک سداد (Sadad - بانک ملی)",
                                "پرداخت الکترونیک پاسارگاد (Pasargad / PEP)",
                                "آسان پرداخت (Asan Pardakht - آپ)"
                            )

                            gateways.forEach { gw ->
                                Row(
                                    modifier = Modifier.padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(RedPrimary)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = gw, fontSize = 11.sp, color = appColors.textPrimary)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Footer Close Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(appColors.cardSurface)
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (appColors.isDark) NavyPrimary else NavyDark
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "متوجه شدم و بستن راهنما",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EndpointRow(label: String, value: String) {
    val appColors = MaterialTheme.appColors
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(text = label, fontSize = 11.sp, color = appColors.textMuted)
        Text(
            text = value,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = appColors.textPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FeaturePoint(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    val appColors = MaterialTheme.appColors
    Row(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(appColors.redSoftContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = appColors.redText,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
            Text(text = desc, fontSize = 11.sp, color = appColors.textMuted, lineHeight = 16.sp)
        }
    }
}
