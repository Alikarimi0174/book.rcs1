package com.example.ui.splash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.RedDark
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    autoDismissMillis: Long = 2600L,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors

    LaunchedEffect(autoDismissMillis) {
        if (autoDismissMillis > 0L) {
            delay(autoDismissMillis)
            onFinished()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_crest_pulse")
    val crestScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crest_scale"
    )

    val bgBrush = if (appColors.isDark) {
        Brush.verticalGradient(listOf(NavyDark, Color(0xFF161E31), Color(0xFF2B1014)))
    } else {
        Brush.verticalGradient(listOf(RedDark, RedPrimary, Color(0xFFB91C1C)))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Animated Red Crescent Crest
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .scale(crestScale)
                    .clip(CircleShape)
                    .background(WhitePure.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = WhitePure,
                    shadowElevation = 8.dp,
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.LocalHospital,
                            contentDescription = "نشان جمعیت هلال احمر",
                            tint = RedPrimary,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "کمک‌های اولیه و آمادگی امداد",
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                color = WhitePure,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "راهنمای آموزشی مستقل کمک‌های اولیه و آمادگی در حوادث",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = WhitePure.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Seven Principles & Mission Statement Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("splash_principles_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (appColors.isDark) appColors.cardSurface else WhitePure.copy(alpha = 0.96f)
                ),
                border = BorderStroke(1.2.dp, GoldBadge.copy(alpha = 0.65f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = RedPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "اصول هفت‌گانه و ماموریت جمعیت هلال احمر :",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (appColors.isDark) appColors.redText else RedDark,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "انسانیت، بی‌غرضی، بی‌طرفی، استقلال، خدمات داوطلبانه، یگانگی و جهان‌شمولی اصول بنیادین امدادرسانی در بحران‌ها و سوانح",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 23.sp,
                        color = if (appColors.isDark) appColors.textPrimary else NavyDark,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("splash_principles_text")
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = GoldBadge,
                trackColor = WhitePure.copy(alpha = 0.25f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onFinished,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhitePure,
                    contentColor = RedDark
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("splash_continue_btn")
            ) {
                Text(
                    text = "ورود به برنامه",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
