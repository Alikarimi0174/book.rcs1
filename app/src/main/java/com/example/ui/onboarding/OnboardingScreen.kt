package com.example.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LivingArea
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import com.example.ui.theme.isDarkTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    isDarkMode: Boolean = MaterialTheme.isDarkTheme,
    onToggleTheme: () -> Unit = {},
    onContinue: (name: String, area: LivingArea, bloodGroup: String, contact: String) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    var selectedArea by remember { mutableStateOf(LivingArea.URBAN) }
    var userName by remember { mutableStateOf("") }
    var emergencyContact by remember { mutableStateOf("") }
    var selectedBloodGroup by remember { mutableStateOf("O+") }

    val bloodGroups = listOf("O+", "A+", "B+", "AB+", "O-", "A-", "B-", "AB-", "نامشخص")

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onSkip,
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = appColors.textPrimary
                        )
                    }

                    Text(
                        text = "در مورد خودتان بگوئید.",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = appColors.textPrimary
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isDarkMode) NavyDark else appColors.redSoftContainer)
                                .testTag("onboarding_theme_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (isDarkMode) "تغییر به حالت روشن" else "تغییر به حالت تیره",
                                tint = if (isDarkMode) GoldBadge else RedPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.testTag("onboarding_skip_button")
                        ) {
                            Text(
                                text = "رد شوید",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = appColors.textPrimary
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { 0.75f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = RedPrimary,
                    trackColor = appColors.redSoftContainer
                )
            }
        },
        bottomBar = {
            SurfaceBottomBar(
                onContinue = {
                    onContinue(
                        userName.ifBlank { "امدادگر گرامی" },
                        selectedArea,
                        selectedBloodGroup,
                        emergencyContact
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            HeroIllustrationSection()

            Spacer(modifier = Modifier.height(18.dp))

            // Text Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "در مورد خودتان بگوئید.",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = appColors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "این به این دلیل است که بتوانیم به شما کمک کنیم تا مهارت‌هایی که برایتان مهمند را بیاموزید.",
                    fontSize = 14.sp,
                    color = appColors.textAccentNavy,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Living Area Selection
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "من در منطقه ای زندگی می کنم که...",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "لطفا یکی از موارد زیر را انتخاب کنید:",
                    fontSize = 13.sp,
                    color = appColors.textMuted
                )

                Spacer(modifier = Modifier.height(14.dp))

                LivingAreaChoiceCard(
                    title = "شهری",
                    description = "دسترسی فوری به اورژانس، دسترسی لازم به اطرافیان که می‌توانند کمک کنند.",
                    isSelected = selectedArea == LivingArea.URBAN,
                    onClick = { selectedArea = LivingArea.URBAN },
                    testTag = "area_urban_choice"
                )

                Spacer(modifier = Modifier.height(10.dp))

                LivingAreaChoiceCard(
                    title = "روستایی",
                    description = "دسترسی به اورژانس، ورود اورژانس و دسترسی به اطرافیان که می‌توانند کمک کنند با تأخیر مواجه می‌شود.",
                    isSelected = selectedArea == LivingArea.RURAL,
                    onClick = { selectedArea = LivingArea.RURAL },
                    testTag = "area_rural_choice"
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Personal Information Fields (Optional personalization)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "اطلاعات تکمیلی کارت سلامت (اختیاری)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("نام و نام خانوادگی") },
                    placeholder = { Text("مثال: علی رضایی") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_name_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RedPrimary,
                        focusedLabelColor = RedPrimary,
                        unfocusedLabelColor = appColors.textMuted,
                        unfocusedBorderColor = appColors.borderStrong,
                        focusedTextColor = appColors.textPrimary,
                        unfocusedTextColor = appColors.textPrimary,
                        focusedPlaceholderColor = appColors.textMuted,
                        unfocusedPlaceholderColor = appColors.textMuted,
                        focusedContainerColor = appColors.cardSurface,
                        unfocusedContainerColor = appColors.cardSurface
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = emergencyContact,
                    onValueChange = { emergencyContact = it },
                    label = { Text("شماره تماس اضطراری یکی از نزدیکان") },
                    placeholder = { Text("۰۹۱۲۰۰۰۰۰۰۰") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_contact_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RedPrimary,
                        focusedLabelColor = RedPrimary,
                        unfocusedLabelColor = appColors.textMuted,
                        unfocusedBorderColor = appColors.borderStrong,
                        focusedTextColor = appColors.textPrimary,
                        unfocusedTextColor = appColors.textPrimary,
                        focusedPlaceholderColor = appColors.textMuted,
                        unfocusedPlaceholderColor = appColors.textMuted,
                        focusedContainerColor = appColors.cardSurface,
                        unfocusedContainerColor = appColors.cardSurface
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "گروه خونی:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = appColors.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    bloodGroups.forEach { bg ->
                        val isSelected = selectedBloodGroup == bg
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) RedPrimary else appColors.redSoftContainer)
                                .clickable { selectedBloodGroup = bg }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = bg,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) WhitePure else appColors.redText
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun HeroIllustrationSection() {
    val appColors = MaterialTheme.appColors
    val centralCircleColor = if (appColors.isDark) Color(0xFF1E324D) else Color(0xFFD4E7F5)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .background(appColors.heroIllustrationBg),
        contentAlignment = Alignment.Center
    ) {
        // Medical cross bubble
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 60.dp, top = 20.dp)
                .size(56.dp)
                .clip(CircleShape)
                .background(appColors.heroBubbleSurface)
                .border(2.dp, appColors.borderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.LocalHospital,
                contentDescription = null,
                tint = appColors.redText,
                modifier = Modifier.size(34.dp)
            )
        }

        // Hospital/City building bubble
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 65.dp, top = 25.dp)
                .size(52.dp)
                .clip(CircleShape)
                .background(appColors.heroBubbleSurface)
                .border(2.dp, appColors.borderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Apartment,
                contentDescription = null,
                tint = appColors.infoBlue,
                modifier = Modifier.size(30.dp)
            )
        }

        // House bubble
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp)
                .size(52.dp)
                .clip(CircleShape)
                .background(appColors.heroBubbleSurface)
                .border(2.dp, appColors.borderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Home,
                contentDescription = null,
                tint = appColors.infoBlue,
                modifier = Modifier.size(28.dp)
            )
        }

        // Heart bubble
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp, top = 20.dp)
                .size(64.dp)
                .clip(CircleShape)
                .background(appColors.heroBubbleSurface)
                .border(2.dp, appColors.borderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = appColors.redText,
                modifier = Modifier.size(36.dp)
            )
        }

        // Sun bubble
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 65.dp, bottom = 12.dp)
                .size(42.dp)
                .clip(CircleShape)
                .background(appColors.heroBubbleSurface)
                .border(2.dp, appColors.borderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.WbSunny,
                contentDescription = null,
                tint = appColors.redText,
                modifier = Modifier.size(24.dp)
            )
        }

        // Central Family Circle
        Box(
            modifier = Modifier
                .size(110.dp)
                .clip(CircleShape)
                .background(centralCircleColor),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = appColors.textPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = appColors.redText,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = appColors.infoBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun LivingAreaChoiceCard(
    title: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val appColors = MaterialTheme.appColors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) RedPrimary else appColors.borderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) appColors.redSoftContainer else appColors.cardSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 2.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onClick() },
                colors = CheckboxDefaults.colors(
                    checkedColor = RedPrimary,
                    uncheckedColor = appColors.textMuted
                )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isSelected) appColors.redText else appColors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    fontSize = 13.sp,
                    color = appColors.textSecondary,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
private fun SurfaceBottomBar(
    onContinue: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("onboarding_continue_button")
        ) {
            Text(
                text = "ادامه",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = WhitePure
            )
        }
    }
}
