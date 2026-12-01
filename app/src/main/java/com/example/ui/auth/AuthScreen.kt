package com.example.ui.auth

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ThemeMode
import com.example.model.UserRole
import com.example.ui.components.MedicalDisclaimerDialog
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import com.example.ui.theme.isDarkTheme
import com.example.ui.theme.themeMode

@Composable
fun AuthScreen(
    allProvinces: List<String>,
    externalErrorMessage: String? = null,
    isLoading: Boolean = false,
    isDarkMode: Boolean = MaterialTheme.isDarkTheme,
    themeMode: ThemeMode = MaterialTheme.themeMode,
    onToggleTheme: () -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onRegister: (name: String, nationalCode: String, mobile: String, birthPlace: String, province: String, role: UserRole, licenseId: String) -> Unit,
    onLogin: (nationalCode: String, mobile: String, role: UserRole) -> Unit,
    onClearError: () -> Unit = {},
    onOpenServerGuide: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors

    // Default to Register tab (1) so new users create their account first without skip
    var mainAuthTab by remember { mutableIntStateOf(1) } // 0: Login, 1: Register
    var loginRoleTab by remember { mutableIntStateOf(0) } // 0: Student, 1: Instructor

    // Form inputs
    var fullName by remember { mutableStateOf("") }
    var nationalCode by remember { mutableStateOf("") }
    var mobileNumber by remember { mutableStateOf("") }
    var birthPlace by remember { mutableStateOf("تهران") }
    var activityProvince by remember { mutableStateOf("تهران") }
    var instructorLicense by remember { mutableStateOf("") }
    var selectedRegisterRole by remember { mutableStateOf(UserRole.STUDENT) }

    var localErrorMessage by remember { mutableStateOf<String?>(null) }
    var showProvinceDropdown by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDisclaimerDialog by remember { mutableStateOf(false) }

    val activeError = externalErrorMessage ?: localErrorMessage

    LaunchedEffect(mainAuthTab) {
        localErrorMessage = null
        onClearError()
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RedPrimary,
        unfocusedBorderColor = appColors.borderStrong,
        focusedContainerColor = appColors.cardSurface,
        unfocusedContainerColor = appColors.cardSurface,
        focusedTextColor = appColors.textPrimary,
        unfocusedTextColor = appColors.textPrimary
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = appColors.backgroundSubtle,
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(RedPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalHospital,
                                contentDescription = "هلال احمر",
                                tint = WhitePure,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "آموزش کمک‌های اولیه و امداد",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = appColors.textPrimary
                            )
                            Text(
                                text = "ثبت‌نام محلی و همگام‌سازی اختیاری با www.mt-dev.ir",
                                fontSize = 11.sp,
                                color = appColors.textMuted
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isDarkMode) NavyDark else appColors.redSoftContainer)
                                .border(1.dp, appColors.borderSubtle, CircleShape)
                                .testTag("auth_theme_toggle_btn")
                        ) {
                            Icon(
                                imageVector = when (themeMode) {
                                    ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                    ThemeMode.DARK -> Icons.Default.LightMode
                                    ThemeMode.LIGHT -> Icons.Default.DarkMode
                                },
                                contentDescription = if (isDarkMode) "تغییر به حالت روشن" else "تغییر به حالت تیره",
                                tint = if (isDarkMode) GoldBadge else RedPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Server Connection Guide Trigger
                        OutlinedButton(
                            onClick = onOpenServerGuide,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.textPrimary),
                            modifier = Modifier.testTag("auth_server_guide_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cloud,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = appColors.redText
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "راهنمای سرور", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Notice: Registration is required before app entry
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.infoSoftContainer)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = appColors.infoBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "توجه: هر فراگیر و مربی تنها با یک کدملی و شماره همراه یکتا می‌تواند پروفایل خود را ایجاد کند. اطلاعات پروفایل به‌صورت محلی در دستگاه ذخیره می‌شود و در صورت نیاز به سرویس آنلاین، با سرور www.mt-dev.ir همگام‌سازی می‌گردد.",
                        fontSize = 11.sp,
                        color = appColors.textPrimary,
                        lineHeight = 17.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Auth Selector: ورود / ثبت نام
            TabRow(
                selectedTabIndex = mainAuthTab,
                containerColor = appColors.cardSurface,
                contentColor = appColors.redText,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, appColors.borderSubtle, RoundedCornerShape(12.dp)),
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[mainAuthTab]),
                        color = RedPrimary
                    )
                }
            ) {
                Tab(
                    selected = mainAuthTab == 1,
                    onClick = {
                        mainAuthTab = 1
                        localErrorMessage = null
                        onClearError()
                    },
                    text = {
                        Text(
                            text = "ثبت‌نام جدید (الزامی)",
                            fontSize = 13.sp,
                            fontWeight = if (mainAuthTab == 1) FontWeight.Bold else FontWeight.Normal,
                            color = if (mainAuthTab == 1) appColors.redText else appColors.textMuted
                        )
                    },
                    modifier = Modifier.testTag("tab_register")
                )
                Tab(
                    selected = mainAuthTab == 0,
                    onClick = {
                        mainAuthTab = 0
                        localErrorMessage = null
                        onClearError()
                    },
                    text = {
                        Text(
                            text = "ورود قبلی به حساب",
                            fontSize = 13.sp,
                            fontWeight = if (mainAuthTab == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (mainAuthTab == 0) appColors.redText else appColors.textMuted
                        )
                    },
                    modifier = Modifier.testTag("tab_login")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Prominent Error Banner (Duplicates or Invalid Input)
            if (activeError != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_error_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = appColors.redSoftContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = appColors.redOnSoftContainer,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = activeError,
                            fontSize = 12.sp,
                            color = appColors.redOnSoftContainer,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 18.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (mainAuthTab == 0) {
                // ==================== LOGIN FORM ====================
                Text(
                    text = "انتخاب نقش جهت ورود به سامانه:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Role selector in Login: فراگیر / کاربر vs مربی
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (loginRoleTab == 0) 2.dp else 1.dp,
                                color = if (loginRoleTab == 0) RedPrimary else appColors.borderStrong,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { loginRoleTab = 0 }
                            .testTag("login_role_student"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (loginRoleTab == 0) appColors.redSoftContainer else appColors.cardSurface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = if (loginRoleTab == 0) appColors.redText else appColors.textMuted,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "ورود کاربر / فراگیر",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (loginRoleTab == 0) appColors.redOnSoftContainer else appColors.textSecondary
                            )
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (loginRoleTab == 1) 2.dp else 1.dp,
                                color = if (loginRoleTab == 1) RedPrimary else appColors.borderStrong,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { loginRoleTab = 1 }
                            .testTag("login_role_instructor"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (loginRoleTab == 1) appColors.redSoftContainer else appColors.cardSurface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = if (loginRoleTab == 1) appColors.redText else appColors.textMuted,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "ورود مربی رسمی",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (loginRoleTab == 1) appColors.redOnSoftContainer else appColors.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // National code field
                OutlinedTextField(
                    value = nationalCode,
                    onValueChange = { if (it.length <= 10) nationalCode = it },
                    label = { Text("کد ملی (۱۰ رقمی) *") },
                    placeholder = { Text("مثال: ۰۰۱۷۴۲۸۹۱۵") },
                    leadingIcon = { Icon(Icons.Default.CreditCard, contentDescription = null, tint = appColors.textPrimary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_national_code_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = textFieldColors,
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Mobile number field
                OutlinedTextField(
                    value = mobileNumber,
                    onValueChange = { if (it.length <= 11) mobileNumber = it },
                    label = { Text("شماره موبایل (۰۹...) *") },
                    placeholder = { Text("مثال: ۰۹۱۲۳۴۵۶۷۸۹") },
                    leadingIcon = { Icon(Icons.Default.Call, contentDescription = null, tint = appColors.textPrimary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_phone_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = textFieldColors,
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        val cleanNat = normalizeAuthDigits(nationalCode)
                        val cleanMob = normalizeAuthDigits(mobileNumber)
                        if (cleanNat.length != 10) {
                            localErrorMessage = "کد ملی باید دقیقاً ۱۰ رقمی باشد."
                        } else if (!cleanMob.startsWith("09") || cleanMob.length != 11) {
                            localErrorMessage = "شماره همراه باید ۱۱ رقم بوده و با ۰۹ آغاز شود."
                        } else {
                            localErrorMessage = null
                            val role = if (loginRoleTab == 1) UserRole.INSTRUCTOR else UserRole.STUDENT
                            onLogin(cleanNat, cleanMob, role)
                        }
                    },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("login_submit_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = WhitePure, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = if (loginRoleTab == 1) "ورود به پنل کلاسی مربیان" else "ورود به سامانه یادگیری",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Switch to register suggestion
                TextButton(
                    onClick = { mainAuthTab = 1 },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "هنوز حساب کاربری ایجاد نکرده‌اید؟ ثبت‌نام جدید",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                }

            } else {
                // ==================== REGISTER FORM ====================
                Text(
                    text = "مشخصات هویتی و محل فعالیت (کدملی و موبایل الزامی):",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Role selection for registration
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selectedRegisterRole == UserRole.STUDENT) RedPrimary else appColors.cardSurface)
                            .border(1.dp, if (selectedRegisterRole == UserRole.STUDENT) RedPrimary else appColors.borderStrong, RoundedCornerShape(10.dp))
                            .clickable { selectedRegisterRole = UserRole.STUDENT }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ثبت‌نام فراگیر / کاربر",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedRegisterRole == UserRole.STUDENT) WhitePure else appColors.textPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selectedRegisterRole == UserRole.INSTRUCTOR) RedPrimary else appColors.cardSurface)
                            .border(1.dp, if (selectedRegisterRole == UserRole.INSTRUCTOR) RedPrimary else appColors.borderStrong, RoundedCornerShape(10.dp))
                            .clickable { selectedRegisterRole = UserRole.INSTRUCTOR }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ثبت‌نام مربی هلال احمر",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedRegisterRole == UserRole.INSTRUCTOR) WhitePure else appColors.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Full name
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("نام و نام خانوادگی *") },
                    placeholder = { Text("مثال: علی احمدی") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = appColors.textPrimary) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_name_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = textFieldColors,
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // National code (Mandatory & Unique)
                OutlinedTextField(
                    value = nationalCode,
                    onValueChange = { if (it.length <= 10) nationalCode = it },
                    label = { Text("کد ملی ۱۰ رقمی (یکتا و الزامی) *") },
                    placeholder = { Text("مثال: ۰۰۱۷۴۲۸۹۱۵") },
                    leadingIcon = { Icon(Icons.Default.CreditCard, contentDescription = null, tint = appColors.textPrimary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_national_code_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = textFieldColors,
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Mobile number (Mandatory & Unique)
                OutlinedTextField(
                    value = mobileNumber,
                    onValueChange = { if (it.length <= 11) mobileNumber = it },
                    label = { Text("شماره همراه (یکتا و الزامی با ۰۹) *") },
                    placeholder = { Text("مثال: ۰۹۱۲۳۴۵۶۷۸۹") },
                    leadingIcon = { Icon(Icons.Default.Call, contentDescription = null, tint = appColors.textPrimary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_phone_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = textFieldColors,
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Birth place
                OutlinedTextField(
                    value = birthPlace,
                    onValueChange = { birthPlace = it },
                    label = { Text("محل تولد (شهرستان/استان) *") },
                    leadingIcon = { Icon(Icons.Default.LocationCity, contentDescription = null, tint = appColors.textPrimary) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_birthplace_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = textFieldColors,
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Activity Province (Selector for 31 provinces)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = "استان محل فعالیت: $activityProvince",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = {
                            IconButton(onClick = { showProvinceDropdown = true }) {
                                Icon(Icons.Default.ExpandMore, contentDescription = "انتخاب استان", tint = appColors.textPrimary)
                            }
                        },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = appColors.redText) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showProvinceDropdown = true }
                            .testTag("reg_province_picker"),
                        shape = RoundedCornerShape(12.dp),
                        colors = textFieldColors
                    )

                    DropdownMenu(
                        expanded = showProvinceDropdown,
                        onDismissRequest = { showProvinceDropdown = false },
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        allProvinces.forEach { prov ->
                            DropdownMenuItem(
                                text = { Text(prov, fontSize = 13.sp, fontWeight = if (activityProvince == prov) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    activityProvince = prov
                                    showProvinceDropdown = false
                                }
                            )
                        }
                    }
                }

                // Instructor code field if role is Instructor
                if (selectedRegisterRole == UserRole.INSTRUCTOR) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = instructorLicense,
                        onValueChange = { instructorLicense = it },
                        label = { Text("شناسه / کد مدرسی هلال احمر") },
                        placeholder = { Text("مثال: IRCS-TRN-9842") },
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = GoldBadge) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_license_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = textFieldColors,
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        val cleanNat = normalizeAuthDigits(nationalCode)
                        val cleanMob = normalizeAuthDigits(mobileNumber)

                        if (fullName.isBlank()) {
                            localErrorMessage = "لطفاً نام و نام خانوادگی را وارد کنید."
                        } else if (cleanNat.length != 10) {
                            localErrorMessage = "ثبت کد ملی معتبر ۱۰ رقمی الزامی است."
                        } else if (!cleanMob.startsWith("09") || cleanMob.length != 11) {
                            localErrorMessage = "شماره همراه باید ۱۱ رقم بوده و با ۰۹ آغاز شود."
                        } else if (birthPlace.isBlank()) {
                            localErrorMessage = "لطفاً محل تولد را وارد کنید."
                        } else {
                            localErrorMessage = null
                            onRegister(
                                fullName,
                                cleanNat,
                                cleanMob,
                                birthPlace,
                                activityProvince,
                                selectedRegisterRole,
                                instructorLicense
                            )
                        }
                    },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("reg_submit_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = WhitePure, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = "تایید قوانین و ورود به برنامه",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Switch to login suggestion
                TextButton(
                    onClick = { mainAuthTab = 0 },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "قبلاً ثبت‌نام کرده‌اید؟ ورود به حساب",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier.testTag("auth_privacy_policy_link")
                ) {
                    Text(
                        text = "مطالعه حریم خصوصی",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.infoBlue
                    )
                }
                Text(text = "•", color = appColors.textMuted, fontSize = 12.sp)
                TextButton(
                    onClick = { showDisclaimerDialog = true },
                    modifier = Modifier.testTag("auth_medical_disclaimer_link")
                ) {
                    Text(
                        text = "سلب مسئولیت پزشکی",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.redText
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }
    if (showDisclaimerDialog) {
        MedicalDisclaimerDialog(onDismiss = { showDisclaimerDialog = false })
    }
}

private fun normalizeAuthDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
            in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
            in '0'..'9' -> sb.append(ch)
        }
    }
    return sb.toString()
}
