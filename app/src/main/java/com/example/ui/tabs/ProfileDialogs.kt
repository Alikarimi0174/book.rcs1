package com.example.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.LivingArea
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileDialog(
    profile: UserProfile,
    allProvinces: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSaveFull: (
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
    ) -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var nationalCode by remember { mutableStateOf(profile.nationalCode) }
    var phoneNumber by remember { mutableStateOf(profile.phoneNumber) }
    var birthPlace by remember { mutableStateOf(profile.birthPlace) }
    var activityProvince by remember { mutableStateOf(profile.activityProvince) }
    var area by remember { mutableStateOf(profile.livingArea) }
    var blood by remember { mutableStateOf(profile.bloodGroup) }
    var contact by remember { mutableStateOf(profile.emergencyContact) }
    var notes by remember { mutableStateOf(profile.specialNotes) }
    var licenseId by remember { mutableStateOf(profile.instructorLicenseId) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val appColors = MaterialTheme.appColors
    val bloodGroups = listOf("O+", "A+", "B+", "AB+", "O-", "A-", "B-", "AB-", "نامشخص")
    val provinceOptions = remember(allProvinces, activityProvince) {
        (allProvinces + listOf("تهران", "اصفهان", "خراسان رضوی", "فارس", "آذربایجان شرقی", "البرز", "گیلان", activityProvince))
            .filter { it.isNotBlank() }
            .distinct()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RedPrimary,
        focusedLabelColor = RedPrimary,
        unfocusedLabelColor = appColors.textMuted,
        unfocusedBorderColor = appColors.borderStrong,
        focusedTextColor = appColors.textPrimary,
        unfocusedTextColor = appColors.textPrimary
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .imePadding()
                .testTag("edit_profile_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ویرایش کامل مشخصات پروفایل",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن",
                            tint = appColors.textPrimary
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("نام و نام خانوادگی") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = nationalCode,
                    onValueChange = { nationalCode = it; errorText = null },
                    label = { Text("کد ملی (۱۰ رقمی)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_national_code_input"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it; errorText = null },
                    label = { Text("شماره همراه") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_phone_input"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = birthPlace,
                    onValueChange = { birthPlace = it; errorText = null },
                    label = { Text("شهر / محل تولد") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_birthplace_input"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = activityProvince,
                    onValueChange = { activityProvince = it; errorText = null },
                    label = { Text("استان محل فعالیت") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_province_input"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(provinceOptions) { prov ->
                        val selected = activityProvince == prov
                        FilterChip(
                            selected = selected,
                            onClick = { activityProvince = prov },
                            label = { Text(prov, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RedPrimary,
                                selectedLabelColor = WhitePure,
                                containerColor = appColors.cardSurfaceElevated,
                                labelColor = appColors.textPrimary
                            )
                        )
                    }
                }

                Text(
                    text = "منطقه سکونت:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LivingArea.entries.forEach { option ->
                        val selected = area == option
                        FilterChip(
                            selected = selected,
                            onClick = { area = option },
                            label = { Text(option.title, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RedPrimary,
                                selectedLabelColor = WhitePure,
                                containerColor = appColors.cardSurfaceElevated,
                                labelColor = appColors.textPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_profile_area_${option.name.lowercase()}")
                        )
                    }
                }

                if (profile.role == UserRole.INSTRUCTOR) {
                    OutlinedTextField(
                        value = licenseId,
                        onValueChange = { licenseId = it },
                        label = { Text("شناسه مجوز مربیگری") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_license_input"),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        colors = fieldColors
                    )
                }

                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("شماره تماس اضطراری (بستگان)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_emergency_contact_input"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت حساسیت یا بیماری خاص") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_notes_input"),
                    shape = RoundedCornerShape(10.dp),
                    minLines = 2,
                    colors = fieldColors
                )

                Text(
                    text = "گروه خونی:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textSecondary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    bloodGroups.forEach { bg ->
                        val isSelected = blood == bg
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) RedPrimary else appColors.redSoftContainer)
                                .clickable { blood = bg }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = bg,
                                fontSize = 11.sp,
                                color = if (isSelected) WhitePure else appColors.redText,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                if (!errorText.isNullOrBlank()) {
                    Surface(
                        color = appColors.redSoftContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorText!!,
                            color = appColors.redText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        onSaveFull(
                            name,
                            nationalCode,
                            phoneNumber,
                            birthPlace,
                            activityProvince,
                            area,
                            blood,
                            contact,
                            notes,
                            licenseId
                        ) { ok, err ->
                            if (!ok) {
                                errorText = err ?: "خطا در ذخیره تغییرات"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_profile_button")
                ) {
                    Text("ذخیره تمام تغییرات", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                }
            }
        }
    }
}

@Composable
fun AddCityCenterDialog(
    existingProvinces: List<String>,
    defaultProvince: String,
    onDismiss: () -> Unit,
    onSubmit: (
        province: String,
        city: String,
        title: String,
        address: String,
        phone: String,
        emergencyType: String,
        is24h: Boolean,
        onResult: (Boolean, String?) -> Unit
    ) -> Unit
) {
    var province by remember { mutableStateOf(defaultProvince) }
    var city by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var emergencyType by remember { mutableStateOf("شعبه شهرستان و پایگاه امداد و نجات هلال احمر") }
    var is24h by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val appColors = MaterialTheme.appColors
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RedPrimary,
        focusedLabelColor = RedPrimary,
        unfocusedLabelColor = appColors.textMuted,
        unfocusedBorderColor = appColors.borderStrong,
        focusedTextColor = appColors.textPrimary,
        unfocusedTextColor = appColors.textPrimary
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            border = BorderStroke(1.dp, appColors.borderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .imePadding()
                .testTag("add_city_center_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.AddLocationAlt,
                            contentDescription = null,
                            tint = RedPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "افزودن شهر، استان و آدرس هلال احمر",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "بستن", tint = appColors.textPrimary)
                    }
                }

                Text(
                    text = "مربی گرامی، می‌توانید استان یا شهر جدیدی را به همراه آدرس و شماره تماس شعبه ثبت کنید.",
                    fontSize = 11.sp,
                    color = appColors.textMuted
                )

                OutlinedTextField(
                    value = province,
                    onValueChange = { province = it; errorMsg = null },
                    label = { Text("نام استان (موجود یا جدید)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_center_province_input"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                if (existingProvinces.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(existingProvinces) { prov ->
                            FilterChip(
                                selected = province == prov,
                                onClick = { province = prov },
                                label = { Text(prov, fontSize = 11.sp) },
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

                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; errorMsg = null },
                    label = { Text("نام شهر جدید (مثال: کاشان، ساری، کیش)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_center_city_input"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("نام شعبه یا پایگاه امدادی") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_center_title_input"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it; errorMsg = null },
                    label = { Text("آدرس دقیق پستی") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_center_address_input"),
                    shape = RoundedCornerShape(10.dp),
                    minLines = 2,
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text("شماره تماس مستقیم شعبه") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_center_phone_input"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = emergencyType,
                    onValueChange = { emergencyType = it },
                    label = { Text("نوع خدمات مرکز") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_center_type_input"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = fieldColors
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "فعالیت شبانه‌روزی (۲۴ ساعته)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = appColors.textPrimary
                    )
                    Switch(
                        checked = is24h,
                        onCheckedChange = { is24h = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = WhitePure,
                            checkedTrackColor = RedPrimary
                        )
                    )
                }

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = appColors.redSoftContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg!!,
                            color = appColors.redText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        onSubmit(province, city, title, address, phone, emergencyType, is24h) { ok, err ->
                            if (!ok) {
                                errorMsg = err ?: "خطا در ثبت اطلاعات"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_add_center_button")
                ) {
                    Text("ثبت شهر و آدرس هلال احمر", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                }
            }
        }
    }
}
