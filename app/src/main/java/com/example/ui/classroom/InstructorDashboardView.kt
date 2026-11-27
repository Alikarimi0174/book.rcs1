package com.example.ui.classroom

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.StudentExamSubmission
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

data class ProvinceStat(
    val province: String,
    val studentCount: Int,
    val averageScore: Float,
    val passCount: Int
)

@Composable
fun InstructorDashboardView(
    submissions: List<StudentExamSubmission>,
    allProvinces: List<String>,
    examsCount: Int = 0,
    resourcesCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    var selectedProvinceFilter by remember { mutableStateOf("همه استان‌ها") }
    var chartAnimationProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(submissions.size) {
        chartAnimationProgress = 1f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = chartAnimationProgress,
        animationSpec = tween(durationMillis = 800),
        label = "chart_anim"
    )

    val totalStudents = remember(submissions) {
        submissions.map { it.studentNationalCode.ifBlank { it.id } }.distinct().size
    }
    val averageScore = remember(submissions) {
        if (submissions.isEmpty()) 0f
        else submissions.map { it.scorePercentage }.average().toFloat()
    }
    val passedCount = remember(submissions) {
        submissions.count { it.scorePercentage >= 60 }
    }
    val pendingGradeCount = remember(submissions) {
        submissions.count { !it.isGraded }
    }
    val retakeCount = remember(submissions) {
        submissions.count { it.isGraded && it.scorePercentage < 60 }
    }
    val passRate = remember(submissions, passedCount) {
        if (submissions.isEmpty()) 0f
        else (passedCount * 100f) / submissions.size
    }

    // Province performance data computed strictly from real submissions
    val provinceStats = remember(submissions) {
        submissions
            .groupBy { it.studentProvince.ifBlank { "نامشخص" } }
            .map { (province, items) ->
                ProvinceStat(
                    province = province,
                    studentCount = items.size,
                    averageScore = items.map { it.scorePercentage }.average().toFloat(),
                    passCount = items.count { it.scorePercentage >= 60 }
                )
            }
            .sortedByDescending { it.averageScore }
            .take(8)
    }

    val filteredStudents = remember(submissions, selectedProvinceFilter) {
        if (selectedProvinceFilter == "همه استان‌ها") submissions
        else submissions.filter { it.studentProvince == selectedProvinceFilter }
    }

    val filterOptions = remember(allProvinces, submissions) {
        val activeProvinces = submissions.map { it.studentProvince }.filter { it.isNotBlank() }.distinct()
        listOf("همه استان‌ها") + (activeProvinces + allProvinces.take(8)).distinct()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .testTag("instructor_dashboard_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Dashboard Title
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                    contentDescription = null,
                    tint = RedPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "داشبورد تحلیلی و آماری عملکرد فراگیران",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = appColors.navySoftContainer
            ) {
                Text(
                    text = "آمار واقعی کلاس",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textAccentNavy,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Summary Metric Cards (4 Grid - 100% live computed values)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricCard(
                title = "فراگیران شرکت‌کننده",
                value = "$totalStudents نفر",
                subtitle = "${provinceStats.size} استان فعال",
                icon = Icons.Default.Group,
                color = appColors.textAccentNavy,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "میانگین نمرات",
                value = if (submissions.isEmpty()) "—" else "${String.format(java.util.Locale.US, "%.1f", averageScore)}٪",
                subtitle = if (submissions.isEmpty()) "بدون آزمون ثبت‌شده" else "بر اساس ${submissions.size} کارنامه",
                icon = Icons.Default.Grade,
                color = appColors.redText,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricCard(
                title = "آزمون‌ها و منابع",
                value = "$examsCount آزمون",
                subtitle = "$resourcesCount فایل آموزشی ثبت‌شده",
                icon = Icons.Default.School,
                color = GoldBadge,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "نرخ قبولی نهایی",
                value = if (submissions.isEmpty()) "—" else "${String.format(java.util.Locale.US, "%.1f", passRate)}٪",
                subtitle = "نمره ۶۰ و بالاتر",
                icon = Icons.Default.AssignmentTurnedIn,
                color = appColors.success,
                modifier = Modifier.weight(1f)
            )
        }

        // Native Bar Chart: Average Scores per Province
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = if (appColors.isDark) BorderStroke(1.dp, appColors.borderSubtle) else null,
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = appColors.textAccentNavy,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "نمودار میانگین نمرات آزمون‌ها بر حسب استان",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textAccentNavy
                        )
                    }
                    Text(text = "مقیاس ۰-۱۰۰", fontSize = 10.sp, color = appColors.textMuted)
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (provinceStats.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "هنوز آزمونی توسط فراگیران ثبت نشده است؛ پس از شرکت فراگیران در آزمون‌ها، نمودار میانگین استان‌ها اینجا نمایش داده می‌شود.",
                            fontSize = 12.sp,
                            color = appColors.textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                } else {
                    val baselineColor = appColors.borderSubtle
                    val barBottomColor = if (appColors.isDark) Color(0xFF3B82F6) else Color(0xFF0F172A)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .padding(horizontal = 4.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val barCount = provinceStats.size
                            val availableWidth = size.width
                            val availableHeight = size.height - 30.dp.toPx()
                            val barWidth = (availableWidth / (barCount * 1.5f)).coerceAtLeast(16.dp.toPx()).coerceAtMost(44.dp.toPx())
                            val space = (availableWidth - (barCount * barWidth)) / (barCount + 1)

                            // Baseline
                            drawLine(
                                color = baselineColor,
                                start = Offset(0f, availableHeight),
                                end = Offset(availableWidth, availableHeight),
                                strokeWidth = 1.dp.toPx()
                            )

                            // 80% Benchmark Line
                            val line80Y = availableHeight * (1f - 0.8f)
                            drawLine(
                                color = Color(0xFF22C55E).copy(alpha = 0.5f),
                                start = Offset(0f, line80Y),
                                end = Offset(availableWidth, line80Y),
                                strokeWidth = 1.dp.toPx()
                            )

                            provinceStats.forEachIndexed { index, stat ->
                                val x = space + index * (barWidth + space)
                                val barHeight = (availableHeight * (stat.averageScore / 100f)) * animatedProgress
                                val y = availableHeight - barHeight

                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(Color(0xFFDC2626), barBottomColor),
                                        startY = y,
                                        endY = availableHeight
                                    ),
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            provinceStats.forEach { stat ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(44.dp)
                                ) {
                                    Text(
                                        text = "${stat.averageScore.toInt()}٪",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = appColors.redText
                                    )
                                    Text(
                                        text = stat.province,
                                        fontSize = 9.sp,
                                        color = appColors.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Donut / Circular Gauge Chart: Pass Rate vs In-Progress
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = if (appColors.isDark) BorderStroke(1.dp, appColors.borderSubtle) else null,
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.PieChart, contentDescription = null, tint = RedPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "نسبت قبولی و وضعیت کارنامه‌های داوطلبان",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textAccentNavy
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    val trackBg = appColors.borderSubtle
                    Box(
                        modifier = Modifier.size(110.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 12.dp.toPx()
                            val arcSize = Size(size.width - stroke, size.height - stroke)
                            val topLeft = Offset(stroke / 2, stroke / 2)

                            drawArc(
                                color = trackBg,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )

                            val sweepRatio = (passRate / 100f).coerceIn(0f, 1f)
                            if (sweepRatio > 0f) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(Color(0xFF16A34A), Color(0xFF22C55E), Color(0xFF16A34A))
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = (360f * sweepRatio) * animatedProgress,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (submissions.isEmpty()) "۰٪" else "${passRate.toInt()}٪",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                                color = appColors.success
                            )
                            Text(text = "قبولی نهایی", fontSize = 9.sp, color = appColors.textMuted)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChartLegendRow(color = appColors.success, label = "قبول شده (نمره ۶۰+)", count = "$passedCount مورد")
                        ChartLegendRow(color = GoldBadge, label = "در انتظار نمره‌دهی مربی", count = "$pendingGradeCount مورد")
                        ChartLegendRow(color = appColors.redText, label = "نیازمند آزمون مجدد", count = "$retakeCount مورد")
                    }
                }
            }
        }

        // Student Registry Table with Province Filter
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = if (appColors.isDark) BorderStroke(1.dp, appColors.borderSubtle) else null,
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.FilterList, contentDescription = null, tint = appColors.textAccentNavy, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "لیست فراگیران به تفکیک استان",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                    }
                    Text(
                        text = "${filteredStudents.size} مورد",
                        fontSize = 11.sp,
                        color = appColors.redText,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filterOptions) { prov ->
                        val isSelected = selectedProvinceFilter == prov
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedProvinceFilter = prov },
                            label = { Text(text = prov, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RedPrimary,
                                selectedLabelColor = WhitePure,
                                containerColor = appColors.cardSurface,
                                labelColor = appColors.textPrimary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (filteredStudents.isEmpty()) {
                    Text(
                        text = "فراگیری با فیلتر استان انتخاب‌شده هنوز آزمونی ثبت نکرده است.",
                        fontSize = 12.sp,
                        color = appColors.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredStudents.forEach { student ->
                            StudentItemRow(student = student)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = if (appColors.isDark) 0.14f else 0.08f)),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, fontSize = 11.sp, color = appColors.textMuted)
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
            Text(text = subtitle, fontSize = 10.sp, color = appColors.textMuted)
        }
    }
}

@Composable
private fun ChartLegendRow(color: Color, label: String, count: String) {
    val appColors = MaterialTheme.appColors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, fontSize = 11.sp, color = appColors.textSecondary)
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "($count)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun StudentItemRow(student: StudentExamSubmission) {
    val appColors = MaterialTheme.appColors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = appColors.cardSurfaceElevated,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.studentName,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Text(
                    text = "کد ملی: ${student.studentNationalCode} • استان ${student.studentProvince}",
                    fontSize = 10.sp,
                    color = appColors.textMuted
                )
                Text(
                    text = student.examTitle,
                    fontSize = 10.sp,
                    color = appColors.textAccentNavy
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (student.scorePercentage >= 80) appColors.successSoftContainer else appColors.warningSoftContainer
                ) {
                    Text(
                        text = "نمره: ${student.scorePercentage}٪",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (student.scorePercentage >= 80) appColors.success else appColors.redText,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (student.isGraded) "ثبت نهایی" else "در انتظار بررسی",
                    fontSize = 9.sp,
                    color = appColors.textMuted
                )
            }
        }
    }
}
