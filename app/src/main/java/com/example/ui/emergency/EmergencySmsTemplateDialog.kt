package com.example.ui.emergency

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.EmergencySmsTemplateEntity
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors
import java.util.Locale

@Composable
fun EmergencySmsTemplatePickerDialog(
    templates: List<EmergencySmsTemplateEntity>,
    categories: List<String>,
    selectedCategory: String,
    searchQuery: String,
    userCoordinates: Pair<Double, Double>,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onSendWithTemplate: (EmergencySmsTemplateEntity, String?, List<String>) -> Unit,
    onSendGeneralSos: () -> Unit,
    onSaveCustomTemplate: (
        title: String,
        category: String,
        severity: String,
        messageBody: String,
        victimStatusHint: String,
        existingId: String?,
        onResult: (Boolean, String?) -> Unit
    ) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    var selectedVictimCount by remember { mutableStateOf<String?>(null) }
    val selectedQuickTags = remember { mutableStateListOf<String>() }
    var editingTemplate by remember { mutableStateOf<EmergencySmsTemplateEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val victimCountOptions = listOf("۱ مصدوم", "۲ تا ۳ مصدوم", "بیش از ۳ مصدوم")
    val quickTagOptions = listOf(
        "مصدوم بیهوش است",
        "خونریزی شدید",
        "نیاز فوری به آمبولانس",
        "مسیر صعب‌العبور"
    )

    if (showCreateDialog || editingTemplate != null) {
        CreateOrEditSmsTemplateDialog(
            initialTemplate = editingTemplate,
            onSave = { title, category, severity, body, hint ->
                onSaveCustomTemplate(
                    title,
                    category,
                    severity,
                    body,
                    hint,
                    editingTemplate?.id
                ) { success, _ ->
                    if (success) {
                        showCreateDialog = false
                        editingTemplate = null
                    }
                }
            },
            onDismiss = {
                showCreateDialog = false
                editingTemplate = null
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("sms_template_picker_dialog"),
            containerColor = appColors.backgroundSubtle,
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                        .background(RedPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Sms,
                                        contentDescription = null,
                                        tint = WhitePure,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "الگوهای آماده پیامک ۱۱۲",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = appColors.textPrimary
                                    )
                                    Text(
                                        text = "انتخاب سریع نوع حادثه و ارسال با موقعیت GPS بدون تایپ",
                                        fontSize = 11.sp,
                                        color = appColors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("close_sms_templates_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "بستن",
                                    tint = appColors.textPrimary
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("add_sms_template_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, appColors.textAccentNavy)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = appColors.textAccentNavy,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "الگوی سفارشی",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.textAccentNavy,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = {
                                onSendGeneralSos()
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("general_sos_from_picker_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RedPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = WhitePure,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ارسال SOS عمومی",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = WhitePure,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
                    .testTag("sms_template_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))

                    // Search Templates stored in Room
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = "جستجوی الگو (تصادف، خونریزی، کوهستان...)",
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "جستجوی الگو",
                                tint = appColors.textPrimary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("clear_sms_template_search_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "پاک کردن جستجو",
                                        tint = appColors.textMuted
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sms_template_search_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RedPrimary,
                            unfocusedBorderColor = appColors.borderStrong,
                            focusedContainerColor = appColors.cardSurface,
                            unfocusedContainerColor = appColors.cardSurface
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Category filter chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categories) { category ->
                            val isSelected = selectedCategory == category
                            FilterChip(
                                selected = isSelected,
                                onClick = { onCategorySelected(category) },
                                label = {
                                    Text(
                                        text = category,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RedPrimary,
                                    selectedLabelColor = WhitePure,
                                    containerColor = appColors.cardSurface,
                                    labelColor = appColors.textPrimary
                                ),
                                modifier = Modifier.testTag("sms_template_cat_$category")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Compact 1-tap zero-typing modifiers
                    Text(
                        text = "جزئیات سریع بدون تایپ (GPS: ${String.format(Locale.US, "%.3f", userCoordinates.first)}, ${String.format(Locale.US, "%.3f", userCoordinates.second)}):",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textAccentNavy
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sms_quick_modifiers_row")
                    ) {
                        items(victimCountOptions) { option ->
                            val active = selectedVictimCount == option
                            FilterChip(
                                selected = active,
                                onClick = {
                                    selectedVictimCount = if (active) null else option
                                },
                                label = { Text(option, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = appColors.navySoftContainer,
                                    selectedLabelColor = appColors.textAccentNavy
                                ),
                                modifier = Modifier.testTag("victim_count_chip_$option")
                            )
                        }
                        items(quickTagOptions) { tag ->
                            val active = selectedQuickTags.contains(tag)
                            FilterChip(
                                selected = active,
                                onClick = {
                                    if (active) selectedQuickTags.remove(tag) else selectedQuickTags.add(tag)
                                },
                                label = { Text(tag, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = appColors.redSoftContainer,
                                    selectedLabelColor = appColors.redText
                                ),
                                modifier = Modifier.testTag("quick_tag_chip_$tag")
                            )
                        }
                    }
                }

                if (templates.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "الگویی برای این جستجو یافت نشد.",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        onSearchQueryChange("")
                                        onCategorySelected("همه")
                                    }
                                ) {
                                    Text("نمایش همه الگوها", color = appColors.redText, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                } else {
                    items(templates, key = { it.id }) { template ->
                        SmsTemplateItemCard(
                            template = template,
                            onSend = {
                                onSendWithTemplate(
                                    template,
                                    selectedVictimCount,
                                    selectedQuickTags.toList()
                                )
                                onDismiss()
                            },
                            onEdit = { editingTemplate = template },
                            onDelete = { onDeleteTemplate(template.id) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SmsTemplateItemCard(
    template: EmergencySmsTemplateEntity,
    onSend: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sms_template_card_${template.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
        border = BorderStroke(
            width = 1.dp,
            color = if (template.severity == "CRITICAL") appColors.redBorder else appColors.borderSubtle
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (template.severity == "CRITICAL") RedPrimary else appColors.warningAmber
                    ) {
                        Text(
                            text = if (template.severity == "CRITICAL") "فوری" else "مهم",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhitePure,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = appColors.navySoftContainer
                    ) {
                        Text(
                            text = template.category,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textAccentNavy,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (template.isCustom) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = appColors.successSoftContainer
                        ) {
                            Text(
                                text = "سفارشی",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.success,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (template.isCustom) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("edit_sms_template_${template.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "ویرایش الگو",
                                tint = appColors.textAccentNavy,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("delete_sms_template_${template.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "حذف الگو",
                                tint = RedPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = template.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = appColors.textPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = template.messageBody,
                fontSize = 12.sp,
                color = appColors.textSecondary,
                lineHeight = 19.sp,
                maxLines = if (expanded) 10 else 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "بستن متن کامل" else "مشاهده متن کامل",
                    tint = appColors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (expanded) "نمایش خلاصه" else "مشاهده متن کامل الگو (${template.victimStatusHint})",
                    fontSize = 11.sp,
                    color = appColors.textMuted
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    HorizontalDivider(color = appColors.borderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                    Text(
                        text = "به همراه مختصات GPS و مشخصات هویتی پروفایل شما به سرشماره ۱۱۲ ارسال می‌شود.",
                        fontSize = 11.sp,
                        color = appColors.success,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onSend,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("send_template_btn_${template.id}"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    tint = WhitePure,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ارسال فوری به ۱۱۲",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = WhitePure,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun CreateOrEditSmsTemplateDialog(
    initialTemplate: EmergencySmsTemplateEntity? = null,
    onSave: (title: String, category: String, severity: String, messageBody: String, victimStatusHint: String) -> Unit,
    onDismiss: () -> Unit
) {
    val appColors = MaterialTheme.appColors
    var title by remember { mutableStateOf(initialTemplate?.title ?: "") }
    var category by remember { mutableStateOf(initialTemplate?.category ?: "سفارشی") }
    var severity by remember { mutableStateOf(initialTemplate?.severity ?: "CRITICAL") }
    var messageBody by remember { mutableStateOf(initialTemplate?.messageBody ?: "") }
    var victimHint by remember { mutableStateOf(initialTemplate?.victimStatusHint ?: "۱ مصدوم") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val categoryOptions = listOf("سفارشی", "پزشکی", "ترافیکی", "کوهستان", "حوادث", "حوادث طبیعی")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_sms_template_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialTemplate == null) "افزودن الگوی پیامک ۱۱۲" else "ویرایش الگوی پیامک",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = appColors.textPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن",
                            tint = appColors.textMuted
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("عنوان حادثه (مثلاً: حمله آسم یا دیابت)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_template_title_input")
                )

                Text(
                    text = "دسته‌بندی:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categoryOptions) { opt ->
                        FilterChip(
                            selected = category == opt,
                            onClick = { category = opt },
                            label = { Text(opt, fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = severity == "CRITICAL",
                        onClick = { severity = "CRITICAL" },
                        label = { Text("وضعیت بحرانی (فوری)", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = severity == "HIGH",
                        onClick = { severity = "HIGH" },
                        label = { Text("اورژانسی مهم", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = victimHint,
                    onValueChange = { victimHint = it },
                    label = { Text("وضعیت مصدوم پیش‌فرض", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_template_hint_input")
                )

                OutlinedTextField(
                    value = messageBody,
                    onValueChange = {
                        messageBody = it
                        validationError = null
                    },
                    label = { Text("متن شرح حادثه برای ارسال به ۱۱۲", fontSize = 12.sp) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_template_body_input")
                )

                validationError?.let { err ->
                    Text(
                        text = err,
                        fontSize = 11.sp,
                        color = RedPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("انصراف", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            if (title.isBlank() || messageBody.isBlank()) {
                                validationError = "لطفاً عنوان و متن شرح حادثه را وارد نمایید."
                            } else {
                                onSave(title, category, severity, messageBody, victimHint)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("save_custom_template_btn")
                    ) {
                        Text("ذخیره در پایگاه داده", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                    }
                }
            }
        }
    }
}
