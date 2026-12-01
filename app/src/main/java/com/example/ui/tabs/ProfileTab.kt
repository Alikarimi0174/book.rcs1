package com.example.ui.tabs

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Badge
import com.example.model.LivingArea
import com.example.model.RedCrescentCenter
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.BadgeItem
import com.example.ui.emergency.NearestBaseRadarSection
import com.example.ui.emergency.StationsDistanceListSection
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import kotlinx.coroutines.launch

enum class ProfileSectionSubTab(
    val title: String,
    val icon: ImageVector,
    val testTag: String
) {
    OVERVIEW(
        title = "مشخصات",
        icon = Icons.Default.Person,
        testTag = "profile_subtab_overview"
    ),
    BASES_AND_CITIES(
        title = "پایگاه‌ها و آدرس‌های شهر شما",
        icon = Icons.Default.LocationCity,
        testTag = "profile_subtab_bases_cities"
    ),
    NEAREST_RADAR(
        title = "رادار و نقشه گوگل",
        icon = Icons.Default.Map,
        testTag = "profile_subtab_nearest_radar"
    )
}

@Composable
fun ProfileTab(
    profile: UserProfile,
    allBadges: List<Badge>,
    onUpdateProfile: (name: String, area: LivingArea, blood: String, contact: String, notes: String) -> Unit,
    onSyncClick: () -> Unit,
    redCrescentCenters: List<RedCrescentCenter> = emptyList(),
    nearestCentersWithDistance: List<Pair<RedCrescentCenter, Double>> = emptyList(),
    userCoordinates: Pair<Double, Double> = Pair(35.6892, 51.3890),
    isLocating: Boolean = false,
    allProvinces: List<String> = emptyList(),
    onRefreshGps: () -> Unit = {},
    onDialNumber: (String) -> Unit = {},
    onSubmitRating: (stars: Int, comment: String) -> Unit = { _, _ -> },
    onUpdateFullProfile: ((
        name: String,
        nationalCode: String,
        phoneNumber: String,
        birthPlace: String,
        activityProvince: String,
        area: LivingArea,
        blood: String,
        contact: String,
        notes: String,
        instructorLicenseId: String,
        onResult: (Boolean, String?) -> Unit
    ) -> Unit)? = null,
    onAddRedCrescentCenter: (
        province: String,
        city: String,
        title: String,
        address: String,
        phone: String,
        emergencyType: String,
        is24h: Boolean,
        onResult: (Boolean, String?) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, cb -> cb(true, null) },
    initialSubTab: ProfileSectionSubTab = ProfileSectionSubTab.OVERVIEW,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember(initialSubTab) { mutableStateOf(initialSubTab) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }
    var showAddCenterDialog by remember { mutableStateOf(false) }

    var citySearchQuery by remember { mutableStateOf("") }
    var filterMyProvinceOnly by remember { mutableStateOf(false) }
    var sortByDistanceMode by remember { mutableStateOf(true) }

    val appColors = MaterialTheme.appColors

    val levelName = when {
        profile.totalPoints >= 400 -> "مربی ارشد نجات (سطح ۵)"
        profile.totalPoints >= 250 -> "نجاتگر متخصص (سطح ۴)"
        profile.totalPoints >= 150 -> "امدادگر ماهر (سطح ۳)"
        profile.totalPoints >= 60 -> "امدادگر پایه (سطح ۲)"
        else -> "داوطلب تازه‌کار (سطح ۱)"
    }
    val nextLevelTarget = when {
        profile.totalPoints >= 400 -> 600
        profile.totalPoints >= 250 -> 400
        profile.totalPoints >= 150 -> 250
        profile.totalPoints >= 60 -> 150
        else -> 60
    }
    val progress = (profile.totalPoints.toFloat() / nextLevelTarget).coerceIn(0f, 1f)

    val filteredCentersWithDistance = remember(
        nearestCentersWithDistance,
        redCrescentCenters,
        citySearchQuery,
        filterMyProvinceOnly,
        profile.activityProvince
    ) {
        val basePairs = if (nearestCentersWithDistance.isNotEmpty()) {
            nearestCentersWithDistance
        } else {
            redCrescentCenters.map { it to 0.0 }
        }
        val missingCenters = redCrescentCenters
            .filter { rc -> basePairs.none { it.first.id == rc.id } }
            .map { it to 0.0 }
        (basePairs + missingCenters).filter { (center, _) ->
            val matchesProvince = !filterMyProvinceOnly || center.province == profile.activityProvince
            val q = citySearchQuery.trim()
            val matchesQuery = q.isBlank() ||
                center.city.contains(q, ignoreCase = true) ||
                center.province.contains(q, ignoreCase = true) ||
                center.title.contains(q, ignoreCase = true) ||
                center.address.contains(q, ignoreCase = true)
            matchesProvince && matchesQuery
        }
    }

    val subTabRowState = rememberLazyListState()
    val subTabCoroutineScope = rememberCoroutineScope()
    val subTabScrollMetrics by remember {
        derivedStateOf {
            val layoutInfo = subTabRowState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val visibleItems = layoutInfo.visibleItemsInfo
            if (totalItems == 0 || visibleItems.isEmpty()) {
                0f to 0.4f
            } else {
                val viewportWidth = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1)
                val avgItemSize = visibleItems.sumOf { it.size }.toFloat() / visibleItems.size
                val estimatedTotal = (avgItemSize * totalItems).coerceAtLeast(viewportWidth.toFloat())
                val thumbFraction = (viewportWidth / estimatedTotal).coerceIn(0.28f, 1f)
                val scrolledPx = subTabRowState.firstVisibleItemIndex * avgItemSize + subTabRowState.firstVisibleItemScrollOffset
                val maxScrollPx = (estimatedTotal - viewportWidth).coerceAtLeast(1f)
                val offsetFraction = (scrolledPx / maxScrollPx).coerceIn(0f, 1f) * (1f - thumbFraction)
                offsetFraction to thumbFraction
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(appColors.backgroundSubtle)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Continuous outer framed panel wrapping the top sub-tabs + the entire active section to its end
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_subtab_frame"),
            shape = RoundedCornerShape(18.dp),
            color = appColors.cardSurface,
            border = BorderStroke(1.2.dp, appColors.borderStrong),
            shadowElevation = 2.dp
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. TOP: Selectable Profile Sub-Tabs + Left/Right Scrollbar
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "بخش‌های پروفایل",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = appColors.textPrimary
                            )
                            Text(
                                text = "اسکرول چپ و راست ◀ ▶",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = appColors.textMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        LazyRow(
                            state = subTabRowState,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_subtab_row")
                        ) {
                            items(ProfileSectionSubTab.entries) { subTab ->
                                val isSelected = selectedSubTab == subTab
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedSubTab = subTab
                                        val idx = ProfileSectionSubTab.entries.indexOf(subTab)
                                        if (idx >= 0) {
                                            subTabCoroutineScope.launch {
                                                subTabRowState.animateScrollToItem(idx)
                                            }
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = subTab.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = subTab.title,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RedPrimary,
                                        selectedLabelColor = WhitePure,
                                        selectedLeadingIconColor = WhitePure,
                                        containerColor = appColors.cardSurfaceElevated,
                                        labelColor = appColors.textPrimary,
                                        iconColor = appColors.redText
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = appColors.borderSubtle,
                                        selectedBorderColor = RedPrimary
                                    ),
                                    modifier = Modifier.testTag(subTab.testTag)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_subtab_scrollbar"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = appColors.cardSurfaceElevated,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val prevIdx = (subTabRowState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                                        subTabCoroutineScope.launch {
                                            subTabRowState.animateScrollToItem(prevIdx)
                                        }
                                    }
                                    .testTag("profile_subtab_scroll_prev")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "اسکرول به راست",
                                        tint = if (subTabRowState.canScrollBackward) RedPrimary else appColors.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(appColors.cardSurfaceElevated)
                                    .border(0.8.dp, appColors.borderSubtle, RoundedCornerShape(4.dp))
                            ) {
                                val totalTrackWidth = maxWidth
                                val (offsetFraction, thumbFraction) = subTabScrollMetrics
                                val animatedOffset by animateDpAsState(
                                    targetValue = totalTrackWidth * offsetFraction,
                                    label = "subtab_thumb_offset"
                                )
                                val thumbWidth = (totalTrackWidth * thumbFraction).coerceAtLeast(36.dp)
                                val isScrolling = subTabRowState.isScrollInProgress

                                Box(
                                    modifier = Modifier
                                        .padding(start = animatedOffset.coerceAtMost((totalTrackWidth - thumbWidth).coerceAtLeast(0.dp)))
                                        .width(thumbWidth)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isScrolling) RedPrimary else RedPrimary.copy(alpha = 0.85f))
                                        .testTag("profile_subtab_scroll_thumb")
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = appColors.cardSurfaceElevated,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val maxIdx = (ProfileSectionSubTab.entries.size - 1).coerceAtLeast(0)
                                        val nextIdx = (subTabRowState.firstVisibleItemIndex + 1).coerceAtMost(maxIdx)
                                        subTabCoroutineScope.launch {
                                            subTabRowState.animateScrollToItem(nextIdx)
                                        }
                                    }
                                    .testTag("profile_subtab_scroll_next")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "اسکرول به چپ",
                                        tint = if (subTabRowState.canScrollForward) RedPrimary else appColors.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(thickness = 1.dp, color = appColors.borderSubtle)
                    }
                }

                when (selectedSubTab) {
                    ProfileSectionSubTab.OVERVIEW -> {
                        // 1. مدال‌ها و دستاوردها
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("badges_shelf_card"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
                                border = BorderStroke(1.dp, appColors.borderSubtle),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GoldBadge, modifier = Modifier.size(22.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("مدال‌ها و دستاوردها", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                                        }
                                        Text("${profile.unlockedBadgeIds.size} از ${allBadges.size}", fontSize = 12.sp, color = appColors.redText, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        items(allBadges) { badge ->
                                            BadgeItem(badge = badge, isUnlocked = profile.unlockedBadgeIds.contains(badge.id))
                                        }
                                    }
                                }
                            }
                        }

                        // 2. امدادگر پایه سطح دو (کارت سطح و امتیاز با دکمه ویرایش اطلاعات)
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (appColors.isDark) {
                                            Modifier.border(1.dp, appColors.borderSubtle, RoundedCornerShape(20.dp))
                                        } else Modifier
                                    )
                                    .testTag("profile_header_card"),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = NavyDark)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(CircleShape)
                                                    .background(RedPrimary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = WhitePure,
                                                    modifier = Modifier.size(32.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = profile.name.ifBlank { "امدادگر هلال احمر" },
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 18.sp,
                                                    color = WhitePure
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = levelName,
                                                    fontSize = 12.sp,
                                                    color = GoldBadge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "استان: ${profile.activityProvince} • ${profile.role.title}",
                                                    fontSize = 11.sp,
                                                    color = Color(0xFFCBD5E1)
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = { showEditDialog = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            modifier = Modifier.testTag("edit_profile_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "ویرایش اطلاعات",
                                                tint = WhitePure,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "ویرایش اطلاعات",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = WhitePure,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = GoldBadge,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "${profile.totalPoints} امتیاز کسب شده",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = WhitePure
                                            )
                                        }

                                        Text(
                                            text = "هدف بعدی: $nextLevelTarget",
                                            fontSize = 11.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = GoldBadge,
                                        trackColor = Color(0xFF1E3A5F)
                                    )
                                }
                            }
                        }

                        // 3. مشخصات فردی
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("identity_card"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
                                border = BorderStroke(1.dp, appColors.borderSubtle),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "مشخصات فردی و ویرایش پروفایل",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = appColors.textPrimary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (profile.role == UserRole.INSTRUCTOR) appColors.redSoftContainer else appColors.navySoftContainer)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = if (profile.role == UserRole.INSTRUCTOR) "مربی رسمی" else "فراگیر هلال احمر",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (profile.role == UserRole.INSTRUCTOR) appColors.redOnSoftContainer else appColors.navyOnSoftContainer
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    ProfileInfoRow("نام و نام خانوادگی:", profile.name.ifBlank { "ثبت نشده" })
                                    ProfileInfoRow("کد ملی:", profile.nationalCode.ifBlank { "ثبت نشده" })
                                    ProfileInfoRow("شماره همراه:", profile.phoneNumber.ifBlank { "ثبت نشده" })
                                    ProfileInfoRow("استان محل فعالیت:", profile.activityProvince, highlight = true)
                                    ProfileInfoRow("محل تولد:", profile.birthPlace)
                                    if (profile.instructorLicenseId.isNotBlank()) {
                                        ProfileInfoRow("شناسه مجوز مربیگری:", profile.instructorLicenseId)
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Button(
                                        onClick = { showEditDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .testTag("profile_edit_full_btn")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, tint = WhitePure, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "ویرایش پروفایل و اطلاعات سلامت",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = WhitePure
                                        )
                                    }
                                }
                            }
                        }

                        // 4. کارت اطلاعات اضطراری
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("emergency_health_card"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
                                border = BorderStroke(1.dp, appColors.borderSubtle),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.MedicalInformation,
                                                contentDescription = null,
                                                tint = appColors.redText,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "کارت اطلاعات اضطراری سلامت",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = appColors.textPrimary
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { showEditDialog = true },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("ویرایش", fontSize = 11.sp, color = appColors.redText, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Card(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = CardDefaults.cardColors(containerColor = appColors.redSoftContainer)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("گروه خونی", fontSize = 11.sp, color = appColors.redOnSoftContainer)
                                                Text(
                                                    text = profile.bloodGroup,
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = appColors.redText
                                                )
                                            }
                                        }

                                        Card(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = CardDefaults.cardColors(containerColor = appColors.infoSoftContainer)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("منطقه سکونت", fontSize = 11.sp, color = appColors.infoBlue)
                                                Text(
                                                    text = profile.livingArea.title,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = appColors.infoBlue
                                                )
                                            }
                                        }
                                    }

                                    if (profile.emergencyContact.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(appColors.cardSurface)
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Call,
                                                contentDescription = null,
                                                tint = appColors.redText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "شماره تماس همراه اضطراری: ${profile.emergencyContact}",
                                                fontSize = 12.sp,
                                                color = appColors.textPrimary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }

                                    if (profile.specialNotes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "یادداشت بیماری/حساسیت: ${profile.specialNotes}",
                                            fontSize = 12.sp,
                                            color = appColors.textMuted
                                        )
                                    }
                                }
                            }
                        }

                        // 5. امتیاز به برنامه
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showRatingDialog = true }
                                    .testTag("rate_app_card"),
                                colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
                                border = BorderStroke(1.dp, appColors.borderSubtle),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.RateReview,
                                            contentDescription = null,
                                            tint = GoldBadge,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "امتیاز به اپلیکیشن",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = appColors.textPrimary
                                            )
                                            Text(
                                                text = "+۲۵ امتیاز جایزه",
                                                fontSize = 11.sp,
                                                color = appColors.redText,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Text(
                                        text = "ثبت امتیاز",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = appColors.redText
                                    )
                                }
                            }
                        }
                    }

                    ProfileSectionSubTab.BASES_AND_CITIES -> {
                        // Merged Bases by Distance + City Red Crescent Addresses + Instructor Add Base (visible to all users)
                        item {
                            GpsLocationBannerCard(
                                userCoordinates = userCoordinates,
                                isLocating = isLocating,
                                onRefreshGps = onRefreshGps
                            )
                        }

                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bases_and_cities_header"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "پایگاه‌های امدادی و آدرس‌های هلال احمر در شهر شما",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.textPrimary
                                )
                                Text(
                                    text = "پایگاه‌های ثبت‌شده توسط مربیان در پایگاه‌داده ذخیره و برای همه کاربران نمایش داده می‌شوند.",
                                    fontSize = 11.sp,
                                    color = appColors.textMuted
                                )

                                if (profile.role == UserRole.INSTRUCTOR) {
                                    Button(
                                        onClick = { showAddCenterDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("instructor_add_center_btn")
                                    ) {
                                        Icon(Icons.Default.AddLocationAlt, contentDescription = null, tint = WhitePure, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "افزودن پایگاه، شهر و استان جدید",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = WhitePure
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = citySearchQuery,
                                    onValueChange = { citySearchQuery = it },
                                    placeholder = {
                                        Text(
                                            text = "نام شهر، استان یا پایگاه هلال احمر...",
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.Search, contentDescription = "جستجو", tint = appColors.textPrimary)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("search_city_input"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = RedPrimary,
                                        unfocusedBorderColor = appColors.borderStrong,
                                        focusedContainerColor = appColors.cardSurfaceElevated,
                                        unfocusedContainerColor = appColors.cardSurfaceElevated,
                                        focusedTextColor = appColors.textPrimary,
                                        unfocusedTextColor = appColors.textPrimary,
                                        focusedPlaceholderColor = appColors.textMuted,
                                        unfocusedPlaceholderColor = appColors.textMuted
                                    ),
                                    singleLine = true
                                )

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    item {
                                        FilterChip(
                                            selected = sortByDistanceMode,
                                            onClick = { sortByDistanceMode = !sortByDistanceMode },
                                            label = { Text("مرتب‌سازی بر اساس فاصله", fontSize = 11.sp) },
                                            leadingIcon = {
                                                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(15.dp))
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NavyPrimary,
                                                selectedLabelColor = WhitePure,
                                                selectedLeadingIconColor = WhitePure,
                                                containerColor = appColors.cardSurfaceElevated,
                                                labelColor = appColors.textPrimary
                                            ),
                                            modifier = Modifier.testTag("bases_sort_distance_chip")
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = !filterMyProvinceOnly,
                                            onClick = { filterMyProvinceOnly = false },
                                            label = { Text("همه شهرها (${filteredCentersWithDistance.size})", fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RedPrimary,
                                                selectedLabelColor = WhitePure,
                                                containerColor = appColors.cardSurfaceElevated,
                                                labelColor = appColors.textPrimary
                                            )
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = filterMyProvinceOnly,
                                            onClick = { filterMyProvinceOnly = true },
                                            label = { Text("استان من (${profile.activityProvince})", fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RedPrimary,
                                                selectedLabelColor = WhitePure,
                                                containerColor = appColors.cardSurfaceElevated,
                                                labelColor = appColors.textPrimary
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        if (filteredCentersWithDistance.isEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("پایگاه یا شعبه‌ای برای این شهر یا استان ثبت نشده است.", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = appColors.textPrimary)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedButton(onClick = {
                                            citySearchQuery = ""
                                            filterMyProvinceOnly = false
                                        }) {
                                            Text("نمایش همه مراکز", fontSize = 12.sp, color = appColors.redText)
                                        }
                                    }
                                }
                            }
                        } else if (sortByDistanceMode) {
                            item {
                                StationsDistanceListSection(
                                    centersWithDistance = filteredCentersWithDistance,
                                    onDialCenter = onDialNumber,
                                    userCoordinates = userCoordinates
                                )
                            }
                        } else {
                            items(filteredCentersWithDistance, key = { it.first.id }) { (center, _) ->
                                CenterCard(
                                    center = center,
                                    onCall = { onDialNumber(center.phone) }
                                )
                            }
                        }
                    }

                    ProfileSectionSubTab.NEAREST_RADAR -> {
                        item {
                            GpsLocationBannerCard(
                                userCoordinates = userCoordinates,
                                isLocating = isLocating,
                                onRefreshGps = onRefreshGps
                            )
                        }
                        item {
                            NearestBaseRadarSection(
                                userCoordinates = userCoordinates,
                                centersWithDistance = nearestCentersWithDistance,
                                onDialCenter = onDialNumber
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = profile,
            allProvinces = allProvinces,
            onDismiss = { showEditDialog = false },
            onSaveFull = { name, nationalCode, phoneNumber, birthPlace, activityProvince, area, blood, contact, notes, licenseId, onResult ->
                if (onUpdateFullProfile != null) {
                    onUpdateFullProfile(
                        name, nationalCode, phoneNumber, birthPlace, activityProvince,
                        area, blood, contact, notes, licenseId
                    ) { ok, err ->
                        if (ok) showEditDialog = false
                        onResult(ok, err)
                    }
                } else {
                    onUpdateProfile(name, area, blood, contact, notes)
                    showEditDialog = false
                    onResult(true, null)
                }
            }
        )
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

    if (showAddCenterDialog) {
        AddCityCenterDialog(
            existingProvinces = (allProvinces + redCrescentCenters.map { it.province }).distinct(),
            defaultProvince = profile.activityProvince,
            onDismiss = { showAddCenterDialog = false },
            onSubmit = { province, city, title, address, phone, emergencyType, is24h, onResult ->
                onAddRedCrescentCenter(province, city, title, address, phone, emergencyType, is24h) { ok, err ->
                    if (ok) showAddCenterDialog = false
                    onResult(ok, err)
                }
            }
        )
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String, highlight: Boolean = false) {
    val appColors = MaterialTheme.appColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 12.sp, color = appColors.textMuted)
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) appColors.redText else appColors.textPrimary
        )
    }
}

@Composable
private fun GpsLocationBannerCard(
    userCoordinates: Pair<Double, Double>,
    isLocating: Boolean,
    onRefreshGps: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
        border = BorderStroke(1.dp, appColors.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "موقعیت GPS شما:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Text(
                    text = "${String.format(java.util.Locale.US, "%.4f", userCoordinates.first)}° N , ${String.format(java.util.Locale.US, "%.4f", userCoordinates.second)}° E",
                    fontSize = 11.sp,
                    color = appColors.textAccentNavy
                )
            }

            OutlinedButton(
                onClick = onRefreshGps,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                if (isLocating) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = RedPrimary)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = appColors.redText, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("بروزرسانی GPS", fontSize = 11.sp, color = appColors.redText, fontWeight = FontWeight.Bold)
            }
        }
    }
}

