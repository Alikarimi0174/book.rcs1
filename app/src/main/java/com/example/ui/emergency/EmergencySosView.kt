package com.example.ui.emergency

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.EmergencySmsTemplateEntity
import com.example.model.RedCrescentCenter
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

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

            // AI Search Grounding Button (Gemini 3.8 Flash + Google Search)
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NearestBaseRadarSection(
    userCoordinates: Pair<Double, Double>,
    centersWithDistance: List<Pair<RedCrescentCenter, Double>>,
    onDialCenter: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    val context = LocalContext.current
    val isInspectionOrTest = LocalInspectionMode.current ||
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
        Build.FINGERPRINT.isBlank()

    // Toggle between live Google Maps display and Google-Maps-aligned GPS Radar
    var showGoogleMapView by remember { mutableStateOf(true) }
    var useSatelliteLayer by remember { mutableStateOf(false) }
    var showInAppDirections by remember { mutableStateOf(false) }
    var selectedCenterId by remember(centersWithDistance) {
        mutableStateOf(centersWithDistance.firstOrNull()?.first?.id)
    }

    val focusedCenterPair = centersWithDistance.find { it.first.id == selectedCenterId }
        ?: centersWithDistance.firstOrNull()
    val targetLat = focusedCenterPair?.first?.latitude ?: userCoordinates.first
    val targetLng = focusedCenterPair?.first?.longitude ?: userCoordinates.second
    val targetTitle = focusedCenterPair?.first?.title ?: "موقعیت فعلی شما"

    val infiniteTransition = rememberInfiniteTransition(label = "radar_sweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )

    val googleBlue = Color(0xFF4285F4)
    val googleRed = Color(0xFFEA4335)
    val googleGreen = Color(0xFF34A853)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("nearest_stations_radar_section")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Default.Map,
                    contentDescription = null,
                    tint = googleBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "نقشه گوگل و رادار نزدیک‌ترین پایگاه",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textAccentNavy
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = appColors.successSoftContainer
            ) {
                Text(
                    text = "Google Maps",
                    fontSize = 11.sp,
                    color = googleGreen,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Switch between Google Maps and Google-Maps-style Radar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(appColors.cardSurfaceElevated)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (showGoogleMapView) googleBlue else Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showGoogleMapView = true }
                    .testTag("google_map_mode_tab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        tint = if (showGoogleMapView) WhitePure else appColors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "نمایش گوگل مپ",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (showGoogleMapView) WhitePure else appColors.textPrimary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (!showGoogleMapView) RedPrimary else Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showGoogleMapView = false }
                    .testTag("radar_mode_tab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = null,
                        tint = if (!showGoogleMapView) WhitePure else appColors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "رادار GPS گوگل",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!showGoogleMapView) WhitePure else appColors.textPrimary
                    )
                }
            }
        }

        if (centersWithDistance.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(centersWithDistance.take(5), key = { it.first.id }) { (center, dist) ->
                    val isFocused = focusedCenterPair?.first?.id == center.id
                    FilterChip(
                        selected = isFocused,
                        onClick = { selectedCenterId = center.id },
                        label = {
                            Text(
                                text = "${center.city} (${String.format(Locale.US, "%.1f", dist)} km)",
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = googleBlue,
                            selectedLabelColor = WhitePure,
                            containerColor = appColors.cardSurface,
                            labelColor = appColors.textPrimary
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (showGoogleMapView) {
            // Live Google Maps Embed Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .testTag("google_maps_embed_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
                border = BorderStroke(1.2.dp, googleBlue.copy(alpha = 0.45f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val mapLayerParam = if (useSatelliteLayer) "k" else "m"
                    val googleMapsEmbedUrl = if (showInAppDirections) {
                        "https://maps.google.com/maps?saddr=${userCoordinates.first},${userCoordinates.second}&daddr=$targetLat,$targetLng&hl=fa&t=$mapLayerParam&dirflg=d&output=embed"
                    } else {
                        "https://maps.google.com/maps?q=$targetLat,$targetLng&hl=fa&t=$mapLayerParam&z=13&output=embed"
                    }

                    if (!isInspectionOrTest) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val url = request?.url?.toString().orEmpty()
                                            return url.startsWith("geo:") ||
                                                url.startsWith("intent:") ||
                                                url.contains("earth.google", ignoreCase = true)
                                        }
                                    }
                                    loadUrl(googleMapsEmbedUrl)
                                }
                            },
                            update = { webView ->
                                if (webView.url != googleMapsEmbedUrl) {
                                    webView.loadUrl(googleMapsEmbedUrl)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        // Google-Maps-styled Vector Map Canvas for preview/offline test safety
                        GoogleMapStyledCanvas(
                            userCoordinates = userCoordinates,
                            centersWithDistance = centersWithDistance,
                            focusedCenterId = focusedCenterPair?.first?.id,
                            sweepAngle = sweepAngle,
                            isDark = appColors.isDark,
                            showSweep = false
                        )
                    }

                    // Top Google Maps Status & Layer Toggle Overlay
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = appColors.cardSurface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, appColors.borderSubtle),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = googleRed,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = targetTitle,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = appColors.cardSurface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, appColors.borderSubtle),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { useSatelliteLayer = !useSatelliteLayer }
                                .testTag("google_map_layer_toggle")
                        ) {
                            Text(
                                text = if (useSatelliteLayer) "نقشه معابر" else "ماهواره",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = googleBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Bottom Open in Google Maps CTA
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                launchGoogleMapsDirections(
                                    context = context,
                                    originLat = userCoordinates.first,
                                    originLng = userCoordinates.second,
                                    destLat = targetLat,
                                    destLng = targetLng,
                                    onFallbackInAppDirections = {
                                        showGoogleMapView = true
                                        showInAppDirections = true
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = googleBlue),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .testTag("open_google_maps_directions_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Directions,
                                contentDescription = null,
                                tint = WhitePure,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "مسیریابی با Google Maps",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = WhitePure,
                                maxLines = 1
                            )
                        }

                        if (showInAppDirections) {
                            OutlinedButton(
                                onClick = { showInAppDirections = false },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = appColors.cardSurface.copy(alpha = 0.94f)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("google_maps_pin_view_btn")
                            ) {
                                Text(
                                    text = "نمای پین",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = googleBlue,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Google-Maps-aligned Radar Canvas
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .testTag("google_maps_radar_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (appColors.isDark) Color(0xFF1D2C4D) else Color(0xFFE8EEF5)
                ),
                border = BorderStroke(1.2.dp, googleBlue.copy(alpha = 0.4f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    GoogleMapStyledCanvas(
                        userCoordinates = userCoordinates,
                        centersWithDistance = centersWithDistance,
                        focusedCenterId = focusedCenterPair?.first?.id,
                        sweepAngle = sweepAngle,
                        isDark = appColors.isDark,
                        showSweep = true
                    )

                    // Legend aligned with Google Maps pins
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = appColors.cardSurface.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(googleBlue)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "موقعیت GPS شما", color = appColors.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)

                            Spacer(modifier = Modifier.width(10.dp))

                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(googleRed)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "پین گوگل پایگاه امداد", color = appColors.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        val nearest = focusedCenterPair ?: centersWithDistance.firstOrNull()
        if (nearest != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (nearest.first.id == centersWithDistance.firstOrNull()?.first?.id) {
                    "نزدیک‌ترین پایگاه فعال به موقعیت فعلی شما:"
                } else {
                    "پایگاه انتخاب‌شده روی نقشه گوگل:"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = appColors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            val center = nearest.first
            StationItemCard(
                center = center,
                distanceKm = nearest.second,
                isNearest = nearest.first.id == centersWithDistance.firstOrNull()?.first?.id,
                onCall = { onDialCenter(center.phone) },
                onNavigate = {
                    launchGoogleMapsDirections(
                        context = context,
                        originLat = userCoordinates.first,
                        originLng = userCoordinates.second,
                        destLat = center.latitude,
                        destLng = center.longitude,
                        onFallbackInAppDirections = {
                            showGoogleMapView = true
                            showInAppDirections = true
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun GoogleMapStyledCanvas(
    userCoordinates: Pair<Double, Double>,
    centersWithDistance: List<Pair<RedCrescentCenter, Double>>,
    focusedCenterId: String?,
    sweepAngle: Float,
    isDark: Boolean,
    showSweep: Boolean
) {
    val bgColor = if (isDark) Color(0xFF1D2C4D) else Color(0xFFEDEFF2)
    val parkColor = if (isDark) Color(0xFF233B40) else Color(0xFFCDE9D4)
    val roadColor = if (isDark) Color(0xFF2E426B) else Color(0xFFFFFFFF)
    val highwayColor = if (isDark) Color(0xFF475E8C) else Color(0xFFFDE293)
    val googleBlue = Color(0xFF4285F4)
    val googleRed = Color(0xFFEA4335)

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(color = bgColor)

        // Google-Maps-like park & water zones
        drawCircle(
            color = parkColor,
            radius = minOf(size.width, size.height) * 0.24f,
            center = Offset(size.width * 0.22f, size.height * 0.28f)
        )
        drawCircle(
            color = parkColor,
            radius = minOf(size.width, size.height) * 0.18f,
            center = Offset(size.width * 0.78f, size.height * 0.72f)
        )

        // Road grid aligned like Google Maps tiles
        for (i in 1..4) {
            val y = size.height * (i / 5f)
            drawLine(
                color = if (i == 2) highwayColor else roadColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = if (i == 2) 5.dp.toPx() else 2.5.dp.toPx()
            )
        }
        for (i in 1..5) {
            val x = size.width * (i / 6f)
            drawLine(
                color = if (i == 3) highwayColor else roadColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = if (i == 3) 5.dp.toPx() else 2.5.dp.toPx()
            )
        }

        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = minOf(size.width, size.height) * 0.42f

        // Concentric distance rings
        listOf(0.33f, 0.66f, 1f).forEach { factor ->
            drawCircle(
                color = googleBlue.copy(alpha = if (factor == 1f) 0.35f else 0.18f),
                radius = maxRadius * factor,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        if (showSweep) {
            val angleRad = Math.toRadians(sweepAngle.toDouble())
            val sweepEnd = Offset(
                (center.x + maxRadius * cos(angleRad)).toFloat(),
                (center.y + maxRadius * sin(angleRad)).toFloat()
            )
            drawLine(
                brush = Brush.radialGradient(
                    listOf(googleBlue, Color.Transparent),
                    center = center,
                    radius = maxRadius
                ),
                start = center,
                end = sweepEnd,
                strokeWidth = 2.5.dp.toPx()
            )
        }

        // Google Maps Blue Accuracy Halo + User Dot
        drawCircle(
            color = googleBlue.copy(alpha = 0.22f),
            radius = 16.dp.toPx(),
            center = center
        )
        drawCircle(
            color = Color.White,
            radius = 7.5.dp.toPx(),
            center = center
        )
        drawCircle(
            color = googleBlue,
            radius = 5.5.dp.toPx(),
            center = center
        )

        // Google Maps Red Pin Markers for Red Crescent Stations
        centersWithDistance.take(6).forEach { pair ->
            val item = pair.first
            val distKm = pair.second
            val dLat = item.latitude - userCoordinates.first
            val dLon = item.longitude - userCoordinates.second
            val angle = Math.atan2(dLat, dLon)
            val normDist = (distKm.toFloat() / 800f).coerceIn(0.2f, 0.9f) * maxRadius
            val stationOffset = Offset(
                (center.x + normDist * cos(angle)).toFloat(),
                (center.y - normDist * sin(angle)).toFloat()
            )
            val isFocused = item.id == focusedCenterId

            if (isFocused) {
                drawCircle(
                    color = googleRed.copy(alpha = 0.28f),
                    radius = 13.dp.toPx(),
                    center = stationOffset
                )
            }
            drawCircle(
                color = Color.White,
                radius = if (isFocused) 7.dp.toPx() else 5.5.dp.toPx(),
                center = stationOffset
            )
            drawCircle(
                color = googleRed,
                radius = if (isFocused) 5.2.dp.toPx() else 4.dp.toPx(),
                center = stationOffset
            )
        }
    }
}

@Composable
fun StationsDistanceListSection(
    centersWithDistance: List<Pair<RedCrescentCenter, Double>>,
    onDialCenter: (String) -> Unit,
    userCoordinates: Pair<Double, Double>? = null,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    val context = LocalContext.current
    var inAppDirectionsCenter by remember { mutableStateOf<RedCrescentCenter?>(null) }

    if (inAppDirectionsCenter != null) {
        val targetCenter = inAppDirectionsCenter!!
        InAppGoogleMapsDirectionsDialog(
            center = targetCenter,
            originCoordinates = userCoordinates,
            onDismiss = { inAppDirectionsCenter = null }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stations_distance_list_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "لیست پایگاه‌ها به ترتیب فاصله از شما (${centersWithDistance.size} پایگاه):",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )

        centersWithDistance.forEachIndexed { idx, pair ->
            val center = pair.first
            val distKm = pair.second

            StationItemCard(
                center = center,
                distanceKm = distKm,
                isNearest = idx == 0,
                onCall = { onDialCenter(center.phone) },
                onNavigate = {
                    launchGoogleMapsDirections(
                        context = context,
                        originLat = userCoordinates?.first,
                        originLng = userCoordinates?.second,
                        destLat = center.latitude,
                        destLng = center.longitude,
                        onFallbackInAppDirections = {
                            inAppDirectionsCenter = center
                        }
                    )
                }
            )
        }
    }
}

@Composable
fun NearestStationsRadarView(
    userCoordinates: Pair<Double, Double>,
    centersWithDistance: List<Pair<RedCrescentCenter, Double>>,
    onDialCenter: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("nearest_stations_map_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NearestBaseRadarSection(
            userCoordinates = userCoordinates,
            centersWithDistance = centersWithDistance,
            onDialCenter = onDialCenter
        )
        StationsDistanceListSection(
            centersWithDistance = centersWithDistance,
            onDialCenter = onDialCenter,
            userCoordinates = userCoordinates
        )
    }
}

@Composable
private fun StationItemCard(
    center: RedCrescentCenter,
    distanceKm: Double,
    isNearest: Boolean,
    onCall: () -> Unit,
    onNavigate: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("station_card_${center.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isNearest) appColors.redSoftContainer else appColors.cardSurfaceElevated
        ),
        border = if (isNearest) BorderStroke(1.2.dp, RedPrimary) else BorderStroke(1.dp, appColors.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (isNearest) RedPrimary else NavyPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = WhitePure,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column {
                        Text(
                            text = center.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = center.emergencyType,
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isNearest) RedPrimary else appColors.borderSubtle,
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", distanceKm)} کیلومتر",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isNearest) WhitePure else appColors.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = center.address,
                fontSize = 11.sp,
                color = appColors.textSecondary.copy(alpha = 0.85f),
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onNavigate,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("navigate_button_${center.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Directions, contentDescription = null, tint = WhitePure, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "مسیریابی", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                    }
                }

                OutlinedButton(
                    onClick = onCall,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("call_station_button_${center.id}"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, RedPrimary)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Call, contentDescription = null, tint = appColors.redText, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = center.phone, fontSize = 11.sp, color = appColors.redText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"
const val GOOGLE_EARTH_PACKAGE = "com.google.earth"

fun buildGoogleMapsNavigationIntent(destLat: Double, destLng: Double): Intent {
    return Intent(
        Intent.ACTION_VIEW,
        Uri.parse("google.navigation:q=$destLat,$destLng&mode=d")
    ).apply {
        setPackage(GOOGLE_MAPS_PACKAGE)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
}

fun buildGoogleMapsDirectionsWebIntent(
    originLat: Double?,
    originLng: Double?,
    destLat: Double,
    destLng: Double
): Intent {
    val url = if (originLat != null && originLng != null) {
        "https://www.google.com/maps/dir/?api=1&origin=$originLat,$originLng&destination=$destLat,$destLng&travelmode=driving"
    } else {
        "https://www.google.com/maps/dir/?api=1&destination=$destLat,$destLng&travelmode=driving"
    }
    return Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        setPackage(GOOGLE_MAPS_PACKAGE)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
}

fun launchGoogleMapsDirections(
    context: Context,
    originLat: Double?,
    originLng: Double?,
    destLat: Double,
    destLng: Double,
    onFallbackInAppDirections: () -> Unit = {}
) {
    val pm = context.packageManager
    val navIntent = buildGoogleMapsNavigationIntent(destLat, destLng)
    if (navIntent.resolveActivity(pm) != null) {
        try {
            context.startActivity(navIntent)
            return
        } catch (_: Exception) {
        }
    }

    val mapsWebIntent = buildGoogleMapsDirectionsWebIntent(originLat, originLng, destLat, destLng)
    if (mapsWebIntent.resolveActivity(pm) != null) {
        try {
            context.startActivity(mapsWebIntent)
            return
        } catch (_: Exception) {
        }
    }

    // Never fire bare geo: or unpackaged URLs that could launch Google Earth;
    // render directions directly inside Google Maps WebView instead.
    onFallbackInAppDirections()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InAppGoogleMapsDirectionsDialog(
    center: RedCrescentCenter,
    originCoordinates: Pair<Double, Double>?,
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    val isInspectionOrTest = LocalInspectionMode.current ||
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
        Build.FINGERPRINT.isBlank()

    val embedUrl = if (originCoordinates != null) {
        "https://maps.google.com/maps?saddr=${originCoordinates.first},${originCoordinates.second}&daddr=${center.latitude},${center.longitude}&hl=fa&dirflg=d&output=embed"
    } else {
        "https://maps.google.com/maps?daddr=${center.latitude},${center.longitude}&hl=fa&dirflg=d&output=embed"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("in_app_google_maps_directions_dialog"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مسیریابی Google Maps",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = center.title,
                            fontSize = 11.sp,
                            color = appColors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن",
                            tint = appColors.textPrimary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                ) {
                    if (!isInspectionOrTest) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val url = request?.url?.toString().orEmpty()
                                            return url.startsWith("geo:") ||
                                                url.startsWith("intent:") ||
                                                url.contains("earth.google", ignoreCase = true)
                                        }
                                    }
                                    loadUrl(embedUrl)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(appColors.cardSurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "مسیر Google Maps به ${center.title}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
