package com.example.ui.tabs

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.RedCrescentCenter
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.RedDark
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

@Composable
fun RedCrescentTab(
    centers: List<RedCrescentCenter>,
    onDialNumber: (String) -> Unit,
    onSubmitRating: (stars: Int, comment: String) -> Unit,
    onOpenProfile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    var searchCity by remember { mutableStateOf("") }
    var showRatingDialog by remember { mutableStateOf(false) }

    var disasterAlertsEnabled by remember { mutableStateOf(true) }
    var practiceRemindersEnabled by remember { mutableStateOf(true) }
    var newsAlertsEnabled by remember { mutableStateOf(false) }

    val filteredCenters = if (searchCity.isBlank()) {
        centers
    } else {
        centers.filter {
            it.city.contains(searchCity, ignoreCase = true) ||
                it.province.contains(searchCity, ignoreCase = true) ||
                it.title.contains(searchCity, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(appColors.backgroundSubtle)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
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
                        text = "تماس و مراکز هلال احمر",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = appColors.textPrimary
                    )
                    Text(
                        text = "تماس اضطراری ۱۱۲، شعب امدادی و ارتباط با جمعیت",
                        fontSize = 12.sp,
                        color = appColors.textMuted
                    )
                }

                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(appColors.navySoftContainer)
                        .testTag("contact_open_profile_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "پروفایل و کارت سلامت",
                        tint = appColors.navyOnSoftContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Main Red Crescent Emergency 112 Banner (brand red surface)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("red_crescent_emergency_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = RedPrimary)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "شماره ندای امداد: ۱۱۲",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = WhitePure
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "تماس ۲۴ ساعته رایگان در سراسر کشور",
                                fontSize = 12.sp,
                                color = WhitePure.copy(alpha = 0.9f)
                            )
                            Text(
                                text = "قابل شماره‌گیری حتی بدون سیم‌کارت و بدون پوشش شبکه",
                                fontSize = 11.sp,
                                color = GoldBadge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(WhitePure),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = RedPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { onDialNumber("112") },
                        colors = ButtonDefaults.buttonColors(containerColor = WhitePure),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dial_red_crescent_112_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            tint = RedPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تماس فوری با ندای امداد (۱۱۲)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = RedDark
                        )
                    }
                }
            }
        }

        // Quick Settings: Rating & Notifications
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showRatingDialog = true }
                        .testTag("rate_app_card"),
                    colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.RateReview,
                            contentDescription = null,
                            tint = GoldBadge,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "امتیاز به اپلیکیشن",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = "+۲۵ امتیاز جایزه",
                            fontSize = 10.sp,
                            color = appColors.redText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onDialNumber("112") }
                        .testTag("volunteer_info_card"),
                    colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Handshake,
                            contentDescription = null,
                            tint = appColors.redText,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "عضویت داوطلبان",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = "آشنایی با امدادگری داوطلبانه",
                            fontSize = 10.sp,
                            color = appColors.textMuted
                        )
                    }
                }
            }
        }

        // Notification Settings Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notification_settings_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = appColors.redText,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تنظیمات اعلان و هشدارها",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    NotificationRow(
                        title = "هشدارهای حوادث طبیعی و بحران (سیل، زلزله)",
                        checked = disasterAlertsEnabled,
                        onCheckedChange = { disasterAlertsEnabled = it }
                    )

                    NotificationRow(
                        title = "یادآور تمرین ماهانه احیای قلبی و کمک‌های اولیه",
                        checked = practiceRemindersEnabled,
                        onCheckedChange = { practiceRemindersEnabled = it }
                    )

                    NotificationRow(
                        title = "اخبار و دوره‌های آموزشی هلال احمر",
                        checked = newsAlertsEnabled,
                        onCheckedChange = { newsAlertsEnabled = it }
                    )
                }
            }
        }

        // Search Red Crescent Centers
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "آدرس هلال احمر در شهر شما",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "جستجوی شعب، پایگاه‌های امدادی و مراکز کنترل عملیات",
                    fontSize = 12.sp,
                    color = appColors.textMuted
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchCity,
                    onValueChange = { searchCity = it },
                    placeholder = {
                        Text(
                            text = "نام شهر، استان یا شعبه هلال احمر...",
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "جستجو",
                            tint = appColors.textPrimary
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_city_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RedPrimary,
                        unfocusedBorderColor = appColors.borderStrong,
                        focusedContainerColor = appColors.cardSurface,
                        unfocusedContainerColor = appColors.cardSurface,
                        focusedTextColor = appColors.textPrimary,
                        unfocusedTextColor = appColors.textPrimary,
                        focusedPlaceholderColor = appColors.textMuted,
                        unfocusedPlaceholderColor = appColors.textMuted
                    ),
                    singleLine = true
                )
            }
        }

        items(filteredCenters) { center ->
            CenterCard(
                center = center,
                onCall = { onDialNumber(center.phone) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }

    if (showRatingDialog) {
        RatingDialog(
            onDismiss = { showRatingDialog = false },
            onSubmit = { stars, comment ->
                onSubmitRating(stars, comment)
                showRatingDialog = false
            }
        )
    }
}

@Composable
fun NotificationRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val appColors = MaterialTheme.appColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            color = appColors.textSecondary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = WhitePure,
                checkedTrackColor = RedPrimary,
                uncheckedThumbColor = appColors.textMuted,
                uncheckedTrackColor = appColors.cardSurfaceElevated,
                uncheckedBorderColor = appColors.borderStrong
            )
        )
    }
}

@Composable
fun CenterCard(
    center: RedCrescentCenter,
    onCall: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("center_card_${center.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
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
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = appColors.redText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${center.province} - ${center.city}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = appColors.textPrimary
                    )
                }

                if (center.is24h) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(appColors.successSoftContainer)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "۲۴ ساعته فعال",
                            fontSize = 10.sp,
                            color = appColors.success,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = center.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = appColors.textAccentNavy
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = center.address,
                fontSize = 12.sp,
                color = appColors.textSecondary,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تلفن مستقیم: ${center.phone}",
                    fontSize = 12.sp,
                    color = appColors.textMuted
                )

                Button(
                    onClick = onCall,
                    colors = ButtonDefaults.buttonColors(containerColor = if (appColors.isDark) RedPrimary else NavyDark),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = WhitePure
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "تماس", fontSize = 11.sp, color = WhitePure)
                }
            }
        }
    }
}

@Composable
fun RatingDialog(
    onDismiss: () -> Unit,
    onSubmit: (stars: Int, comment: String) -> Unit
) {
    val appColors = MaterialTheme.appColors
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ثبت امتیاز به برنامه",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "بستن", tint = appColors.textPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "نظر شما در ارتقای سطح آموزش‌های امدادی هلال احمر بسیار موثر است.",
                    fontSize = 13.sp,
                    color = appColors.textMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..5).forEach { starIndex ->
                        IconButton(
                            onClick = { rating = starIndex },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (starIndex <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "$starIndex ستاره",
                                tint = GoldBadge,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("پیشنهاد یا نظر شما (اختیاری)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RedPrimary,
                        focusedLabelColor = RedPrimary,
                        unfocusedLabelColor = appColors.textMuted,
                        unfocusedBorderColor = appColors.borderStrong,
                        focusedTextColor = appColors.textPrimary,
                        unfocusedTextColor = appColors.textPrimary
                    )
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = { onSubmit(rating, comment) },
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("submit_rating_button")
                ) {
                    Text(
                        text = "ارسال امتیاز و دریافت ۲۵ امتیاز جایزه",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhitePure
                    )
                }
            }
        }
    }
}
