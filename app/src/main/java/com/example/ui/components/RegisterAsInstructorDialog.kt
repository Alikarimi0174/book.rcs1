package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.UserProfile
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyDark
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

@Composable
fun RegisterAsInstructorDialog(
    currentProfile: UserProfile,
    allProvinces: List<String>,
    externalErrorMessage: String? = null,
    isLoading: Boolean = false,
    onUpgradeCurrentToInstructor: (licenseId: String, province: String, birthPlace: String) -> Unit,
    onRegisterNewInstructor: (name: String, nationalCode: String, mobile: String, birthPlace: String, province: String, licenseId: String) -> Unit,
    onClearError: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    // Mode 0: ارتقای همین حساب فراگیر به مربی | Mode 1: ثبت‌نام مربی جدید
    val hasValidCurrentIdentity = currentProfile.nationalCode.isNotBlank() && currentProfile.phoneNumber.isNotBlank()
    var registrationMode by remember { mutableIntStateOf(if (hasValidCurrentIdentity) 0 else 1) }

    var fullName by remember { mutableStateOf("") }
    var nationalCode by remember { mutableStateOf("") }
    var mobileNumber by remember { mutableStateOf("") }
    var birthPlace by remember { mutableStateOf(currentProfile.birthPlace.ifBlank { "تهران" }) }
    var activityProvince by remember { mutableStateOf(currentProfile.activityProvince.ifBlank { "تهران" }) }
    var licenseId by remember { mutableStateOf(currentProfile.instructorLicenseId) }

    var showProvinceDropdown by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val activeError = externalErrorMessage ?: localError

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .heightIn(max = 680.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, appColors.borderSubtle, RoundedCornerShape(20.dp))
                .testTag("register_instructor_dialog"),
            color = appColors.backgroundSubtle
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(RedPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    tint = WhitePure,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "ثبت‌نام مربی رسمی هلال احمر",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WhitePure
                                )
                                Text(
                                    text = "دسترسی به انتشار فایل PDF، طراحی آزمون و کارنامه",
                                    fontSize = 10.sp,
                                    color = Color(0xFFCBD5E1)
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

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp)
                ) {
                    // Mode Switcher if current student has valid identity
                    if (hasValidCurrentIdentity) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (registrationMode == 0) RedPrimary else appColors.cardSurface)
                                    .border(
                                        1.dp,
                                        if (registrationMode == 0) RedPrimary else appColors.borderStrong,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        registrationMode = 0
                                        localError = null
                                        onClearError()
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp)
                                    .testTag("mode_upgrade_instructor"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "ارتقای حساب فعلی",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (registrationMode == 0) WhitePure else appColors.textPrimary
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (registrationMode == 1) RedPrimary else appColors.cardSurface)
                                    .border(
                                        1.dp,
                                        if (registrationMode == 1) RedPrimary else appColors.borderStrong,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        registrationMode = 1
                                        localError = null
                                        onClearError()
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp)
                                    .testTag("mode_new_instructor"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "ثبت‌نام مربی جدید",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (registrationMode == 1) WhitePure else appColors.textPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    if (activeError != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("instructor_reg_error_card"),
                            shape = RoundedCornerShape(10.dp),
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
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = activeError,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.redOnSoftContainer
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RedPrimary,
                        focusedLabelColor = RedPrimary,
                        unfocusedLabelColor = appColors.textMuted,
                        unfocusedBorderColor = appColors.borderStrong,
                        focusedContainerColor = appColors.cardSurface,
                        unfocusedContainerColor = appColors.cardSurface,
                        focusedTextColor = appColors.textPrimary,
                        unfocusedTextColor = appColors.textPrimary,
                        focusedPlaceholderColor = appColors.textMuted,
                        unfocusedPlaceholderColor = appColors.textMuted
                    )

                    if (registrationMode == 0 && hasValidCurrentIdentity) {
                        // Verified Current User Summary
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = appColors.infoSoftContainer)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = appColors.infoBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "اطلاعات هویتی تأیید شده حساب شما:",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = appColors.textPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "نام: ${currentProfile.name.ifBlank { "فراگیر هلال احمر" }}",
                                    fontSize = 11.sp,
                                    color = appColors.textPrimary
                                )
                                Text(
                                    text = "کد ملی: ${currentProfile.nationalCode}  |  همراه: ${currentProfile.phoneNumber}",
                                    fontSize = 11.sp,
                                    color = appColors.textMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                    } else {
                        // Full Identity Fields for New Instructor
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("نام و نام خانوادگی مربی *") },
                            placeholder = { Text("مثال: دکتر مریم محمدی") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = appColors.textPrimary) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dialog_inst_name_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = nationalCode,
                            onValueChange = { if (it.length <= 10) nationalCode = it },
                            label = { Text("کد ملی ۱۰ رقمی (یکتا و الزامی) *") },
                            leadingIcon = { Icon(Icons.Default.CreditCard, contentDescription = null, tint = appColors.textPrimary) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dialog_inst_national_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = { if (it.length <= 11) mobileNumber = it },
                            label = { Text("شماره همراه (با ۰۹ - یکتا و الزامی) *") },
                            leadingIcon = { Icon(Icons.Default.Call, contentDescription = null, tint = appColors.textPrimary) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dialog_inst_mobile_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Instructor License ID (Mandatory in both modes)
                    OutlinedTextField(
                        value = licenseId,
                        onValueChange = { licenseId = it },
                        label = { Text("شناسه / کد مدرسی هلال احمر *") },
                        placeholder = { Text("مثال: IRCS-TRN-9842") },
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = GoldBadge) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_inst_license_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Birthplace
                    OutlinedTextField(
                        value = birthPlace,
                        onValueChange = { birthPlace = it },
                        label = { Text("محل تولد (شهرستان/استان) *") },
                        leadingIcon = { Icon(Icons.Default.LocationCity, contentDescription = null, tint = appColors.textPrimary) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_inst_birthplace_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Province Selector
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = "استان محل تدریس: $activityProvince",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = {
                                IconButton(onClick = { showProvinceDropdown = true }) {
                                    Icon(Icons.Default.ExpandMore, contentDescription = "انتخاب استان", tint = appColors.textPrimary)
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = RedPrimary) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showProvinceDropdown = true }
                                .testTag("dialog_inst_province_picker"),
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors
                        )

                        DropdownMenu(
                            expanded = showProvinceDropdown,
                            onDismissRequest = { showProvinceDropdown = false },
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            allProvinces.forEach { prov ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = prov,
                                            fontSize = 13.sp,
                                            fontWeight = if (activityProvince == prov) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        activityProvince = prov
                                        showProvinceDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            val cleanLicense = licenseId.trim()
                            if (cleanLicense.length < 4) {
                                localError = "لطفاً شناسه / کد مدرسی معتبر (حداقل ۴ کاراکتر) را وارد کنید."
                                return@Button
                            }
                            if (birthPlace.isBlank()) {
                                localError = "لطفاً محل تولد را وارد کنید."
                                return@Button
                            }

                            if (registrationMode == 0 && hasValidCurrentIdentity) {
                                localError = null
                                onUpgradeCurrentToInstructor(cleanLicense, activityProvince, birthPlace)
                            } else {
                                val cleanNat = normalizeInstructorDigits(nationalCode)
                                val cleanMob = normalizeInstructorDigits(mobileNumber)
                                if (fullName.isBlank()) {
                                    localError = "لطفاً نام و نام خانوادگی مربی را وارد کنید."
                                } else if (cleanNat.length != 10) {
                                    localError = "کد ملی باید دقیقاً ۱۰ رقمی باشد."
                                } else if (!cleanMob.startsWith("09") || cleanMob.length != 11) {
                                    localError = "شماره همراه باید ۱۱ رقم بوده و با ۰۹ آغاز شود."
                                } else {
                                    localError = null
                                    onRegisterNewInstructor(
                                        fullName.trim(),
                                        cleanNat,
                                        cleanMob,
                                        birthPlace.trim(),
                                        activityProvince,
                                        cleanLicense
                                    )
                                }
                            }
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("dialog_inst_submit_btn")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = WhitePure,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (registrationMode == 0 && hasValidCurrentIdentity)
                                    "تأیید و فعال‌سازی پنل مربیگری"
                                else
                                    "ثبت‌نام مربی و ورود به پنل",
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
}

private fun normalizeInstructorDigits(input: String): String {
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
