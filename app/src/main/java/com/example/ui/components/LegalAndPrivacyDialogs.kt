package com.example.ui.components

import android.content.Intent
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import com.example.BuildConfig
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    ComplianceInfoDialog(
        title = "سیاست حفظ حریم خصوصی",
        subtitle = "شفافیت داده‌ها و حقوق کاربران",
        icon = Icons.Default.PrivacyTip,
        iconTint = appColors.infoBlue,
        iconBg = appColors.infoSoftContainer,
        dialogTag = "privacy_policy_dialog",
        onDismiss = onDismiss
    ) {
        PolicyParagraph(
            heading = "۱. داده‌های نگهداری‌شده در دستگاه",
            body = "مشخصات هویتی و پزشکی ثبت‌شده توسط شما (نام، کدملی، شماره تماس، استان فعالیت، گروه خونی، شماره تماس اضطراری، نمرات آزمون‌ها و الگوهای پیامک ۱۱۲) در حافظه محلی دستگاه (پایگاه داده Room و SharedPreferences) ذخیره می‌شوند تا در شرایط قطع کامل اینترنت قابل استفاده باشند."
        )
        PolicyParagraph(
            heading = "۲. دسترسی موقعیت مکانی (GPS)",
            body = "دسترسی به موقعیت مکانی فقط به صورت لحظه‌ای (Foreground) و هنگام زدن دکمه بروزرسانی GPS، ارسال پیام اضطراری SOS یا ارسال الگوی پیامک به ۱۱۲ درخواست می‌شود. برنامه هیچ ردیابی پس‌زمینه‌ای (Background Location) انجام نمی‌دهد."
        )
        PolicyParagraph(
            heading = "۳. ارتباط با سرور و جستجوی هوشمند",
            body = "در صورت استفاده از تست اتصال به سرور www.mt-dev.ir یا بخش پرسش برخط، تنها عبارت جستجو یا درخواست همگام‌سازی ارسال می‌شود. هیچ داده بانکی، شماره کارت، CVV2 یا رمز پویایی در برنامه دریافت یا ذخیره نمی‌شود."
        )
        PolicyParagraph(
            heading = "۴. حذف حساب و ارتباط با سازنده",
            body = "شما می‌توانید در هر زمان از بخش «تنظیمات > حریم خصوصی و حذف داده‌ها» تمامی اطلاعات ثبت‌شده، حساب کاربری محلی و حافظه کش آفلاین خود را به صورت کامل و برگشت‌ناپذیر از دستگاه پاک نمایید.\nارتباط با سازنده و مسئول پاسخ‌گویی (علی اکبر کریمی): ایمیل alikarimi0174@gmail.com • شماره تماس 09016348994"
        )
    }
}

@Composable
fun MedicalDisclaimerDialog(
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    ComplianceInfoDialog(
        title = "سلب مسئولیت پزشکی و اطلاعیه رسمی",
        subtitle = "محدوده کاربرد آموزشی و فوریت‌های پزشکی",
        icon = Icons.Default.MedicalServices,
        iconTint = appColors.redText,
        iconBg = appColors.redSoftContainer,
        dialogTag = "medical_disclaimer_dialog",
        onDismiss = onDismiss
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = appColors.warningSoftContainer,
            border = BorderStroke(1.dp, appColors.warningAmber.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = appColors.warningAmber,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "این برنامه یک نرم‌افزار مستقل آموزشی و کمک‌امداد است و وابستگی رسمی یا نمایندگی اداری از سازمان‌ها و نهادهای دولتی ندارد.",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary,
                    lineHeight = 19.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        PolicyParagraph(
            heading = "جایگزین خدمات اورژانس و پزشک نیست",
            body = "مطالب آموزشی، مترونوم احیای قلبی (CPR)، راهنمای سوختگی، خفگی و آزمون‌ها صرفاً برای افزایش آگاهی و آمادگی اولیه تدوین شده‌اند و جایگزین تشخیص، تجویز یا درمان پزشک و تیم‌های حرفه‌ای اورژانس نیستند."
        )
        PolicyParagraph(
            heading = "اقدام فوری در شرایط بحرانی",
            body = "در تمامی حوادث واقعی و موارد تهدیدکننده حیات، پیش از هر اقدامی با شماره‌های اضطراری کشوری ۱۱۵ (اورژانس پزشکی)، ۱۱۲ (امداد و نجات) یا ۱۲۵ (آتش‌نشانی) تماس بگیرید."
        )
    }
}

@Composable
fun AboutAppDialog(
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    val context = LocalContext.current
    ComplianceInfoDialog(
        title = "درباره برنامه کمک‌های اولیه",
        subtitle = "نسخه ${BuildConfig.VERSION_NAME} • انتشار ویژه کافه‌بازار",
        icon = Icons.Default.Info,
        iconTint = appColors.textAccentNavy,
        iconBg = appColors.navySoftContainer,
        dialogTag = "about_app_dialog",
        onDismiss = onDismiss
    ) {
        PolicyParagraph(
            heading = "معرفی نرم‌افزار",
            body = "اپلیکیشن «کمک‌های اولیه» همراهی جامع برای یادگیری گام‌به‌گام مهارت‌های امدادی، دسترسی آفلاین به پروتکل‌های فوریت، مترونوم CPR، ارسال سریع پیامک موقعیت در شرایط اضطراری و برگزاری آزمون‌های تمرینی است."
        )
        PolicyParagraph(
            heading = "هویت مستقل سازنده",
            body = "این نرم‌افزار توسط علی اکبر کریمی طراحی و توسعه داده شده است و به عنوان یک ابزار آموزشی مستقل عرضه می‌شود. استفاده از تمامی دوره‌ها و ابزارهای کمک‌امداد برای کاربران آزاد است."
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("about_creator_info_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
            border = BorderStroke(1.dp, appColors.borderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "مشخصات کامل سازنده و پشتیبانی",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textAccentNavy
                )
                CreatorDetailRow(
                    icon = Icons.Default.Person,
                    label = "نام سازنده:",
                    value = "علی اکبر کریمی",
                    onClick = null
                )
                HorizontalDivider(color = appColors.borderSubtle)
                CreatorDetailRow(
                    icon = Icons.Default.Email,
                    label = "ایمیل پشتیبانی:",
                    value = "alikarimi0174@gmail.com",
                    onClick = {
                        try {
                            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = "mailto:alikarimi0174@gmail.com".toUri()
                                putExtra(Intent.EXTRA_SUBJECT, "پشتیبانی برنامه کمک‌های اولیه")
                            }
                            context.startActivity(emailIntent)
                        } catch (_: Exception) {
                        }
                    }
                )
                HorizontalDivider(color = appColors.borderSubtle)
                CreatorDetailRow(
                    icon = Icons.Default.Call,
                    label = "شماره تماس:",
                    value = "09016348994",
                    onClick = {
                        try {
                            val dialIntent = Intent(Intent.ACTION_DIAL, "tel:09016348994".toUri())
                            context.startActivity(dialIntent)
                        } catch (_: Exception) {
                        }
                    }
                )
            }
        }

        PolicyParagraph(
            heading = "راه‌های تکمیلی و شماره‌های اضطراری",
            body = "وب‌سایت: https://www.mt-dev.ir\nشماره امداد و نجات: ۱۱۲ • اورژانس پزشکی: ۱۱۵"
        )
    }
}

@Composable
private fun CreatorDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: (() -> Unit)?
) {
    val appColors = MaterialTheme.appColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClick)
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                } else {
                    Modifier.padding(vertical = 2.dp, horizontal = 2.dp)
                }
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (onClick != null) appColors.infoBlue else appColors.textAccentNavy,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                color = appColors.textMuted
            )
        }
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (onClick != null) appColors.infoBlue else appColors.textPrimary
        )
    }
}

@Composable
fun LocationRationaleDialog(
    onConfirmPermission: () -> Unit,
    onContinueWithoutGps: () -> Unit,
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("location_rationale_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = BorderStroke(1.dp, appColors.borderSubtle),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(appColors.infoSoftContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = appColors.infoBlue,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "دسترسی به موقعیت مکانی (GPS)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = "فقط در زمان استفاده فعال از ویژگی امدادی",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "دسترسی به موقعیت مکانی تنها برای دو هدف زیر و فقط هنگام استفاده مستقیم شما از برنامه به کار می‌رود:\n" +
                        "۱. محاسبه فاصله تا نزدیک‌ترین پایگاه امداد و مسیریابی روی نقشه.\n" +
                        "۲. درج مختصات دقیق شما درون متن پیامک اضطراری ۱۱۲ در زمان بروز حادثه.\n" +
                        "این برنامه در پس‌زمینه موقعیت شما را رصد یا ذخیره نمی‌کند.",
                    fontSize = 12.sp,
                    color = appColors.textSecondary,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onConfirmPermission,
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("location_rationale_allow_btn")
                ) {
                    Text(
                        text = "متوجه شدم، اعطای دسترسی موقعیت",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhitePure
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onContinueWithoutGps,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("location_rationale_skip_btn")
                ) {
                    Text(
                        text = "ادامه با مختصات پیش‌فرض بدون GPS",
                        fontSize = 12.sp,
                        color = appColors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun DeleteAccountConfirmDialog(
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("delete_account_confirm_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = BorderStroke(1.2.dp, appColors.redBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(appColors.redSoftContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = RedPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "حذف حساب و تمام داده‌های محلی",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.redText
                        )
                        Text(
                            text = "این عملیات غیرقابل بازگشت است",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "با تایید این مرحله، مشخصات کاربری (نام، کدملی، شماره تماس، گروه خونی)، تاریخچه امتیازها و آزمون‌ها، صندوق خروجی پیامک و محتوای ذخیره شده آفلاین به طور کامل از حافظه این دستگاه پاک شده و به صفحه ورود هدایت می‌شوید.",
                    fontSize = 12.sp,
                    color = appColors.textSecondary,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cancel_delete_account_btn")
                    ) {
                        Text("انصراف", fontSize = 13.sp, color = appColors.textSecondary)
                    }

                    Button(
                        onClick = onConfirmDelete,
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("confirm_delete_account_btn")
                    ) {
                        Text(
                            text = "تایید و حذف کامل",
                            fontSize = 12.sp,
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
private fun ComplianceInfoDialog(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    dialogTag: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .testTag(dialogTag),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = BorderStroke(1.dp, appColors.borderSubtle),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (appColors.isDark) NavyDark else NavyPrimary)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(iconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = WhitePure
                            )
                            Text(
                                text = subtitle,
                                fontSize = 11.sp,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن",
                            tint = WhitePure
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    content()
                }

                HorizontalDivider(color = appColors.borderSubtle)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "متوجه شدم و بستن",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicyParagraph(
    heading: String,
    body: String
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
        border = BorderStroke(1.dp, appColors.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = heading,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = appColors.textAccentNavy
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                fontSize = 12.sp,
                color = appColors.textSecondary,
                lineHeight = 19.sp
            )
        }
    }
}
