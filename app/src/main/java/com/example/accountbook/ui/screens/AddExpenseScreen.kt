package com.example.accountbook.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.accountbook.recognition.ExpenseRecognizer
import com.example.accountbook.ui.components.CategoryPicker
import com.example.accountbook.viewmodel.ExpenseViewModel
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import android.net.Uri
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseScreen(
    viewModel: ExpenseViewModel,
    onNavigateBack: () -> Unit
) {
    val categories by viewModel.allCategories.collectAsState()
    val context = LocalContext.current

    // Form state
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull() ?: "其他") }
    var note by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    // Date/time state
    var selectedDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    // OCR state
    var isRecognizingImage by remember { mutableStateOf(false) }
    var ocrError by remember { mutableStateOf<String?>(null) }
    var ocrLines by remember { mutableStateOf<List<OcrTagLine>>(emptyList()) }
    var showOcrCard by remember { mutableStateOf(false) }

    // ---- OCR processing ----
    fun processOcrImage(inputImage: InputImage) {
        val recognizer = TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
        recognizer.process(inputImage)
            .addOnSuccessListener { visionText ->
                val fullText = visionText.text
                if (fullText.isNotBlank()) {
                    val lines = fullText.split("\n").map { it.trim() }.filter { it.isNotBlank() }
                    ocrLines = lines.map { OcrTagLine(it) }
                    showOcrCard = true
                } else {
                    ocrError = "未能从图片中识别到文字"
                }
                isRecognizingImage = false
            }
            .addOnFailureListener { e ->
                ocrError = "识别失败: ${e.localizedMessage ?: "未知错误"}"
                isRecognizingImage = false
            }
    }

    fun recognizeFromUri(imageUri: Uri) {
        isRecognizingImage = true; ocrError = null
        // Clear previous form data when re-selecting
        name = ""; amount = ""; note = ""; selectedDateMillis = System.currentTimeMillis()
        ocrLines = emptyList(); showOcrCard = false
        try { processOcrImage(InputImage.fromFilePath(context, imageUri)) }
        catch (e: Exception) { ocrError = "图片加载失败"; isRecognizingImage = false }
    }

    fun recognizeFromBitmap(bitmap: android.graphics.Bitmap) {
        isRecognizingImage = true; ocrError = null
        // Clear previous form data when re-selecting
        name = ""; amount = ""; note = ""; selectedDateMillis = System.currentTimeMillis()
        ocrLines = emptyList(); showOcrCard = false
        try { processOcrImage(InputImage.fromBitmap(bitmap, 0)) }
        catch (e: Exception) { ocrError = "图片加载失败"; isRecognizingImage = false }
    }

    // ---- Tag a line → immediately fill the form field ----
    fun updateTag(index: Int, tag: String) {
        val newList = ocrLines.toMutableList()
        val current = newList[index]
        val newTag = if (current.tag == tag) "" else tag  // toggle
        newList[index] = current.copy(tag = newTag)
        ocrLines = newList

        // Real-time fill: tag set → form field updates immediately
        when (newTag) {
            "名称" -> name = current.text
            "金额" -> {
                val num = Regex("""(\d+\.?\d{0,2})""").find(current.text)
                if (num != null) amount = num.groupValues[1]
            }
            "时间" -> {
                val parsed = ExpenseRecognizer.parseDateFromOcr(current.text)
                if (parsed > 0) selectedDateMillis = parsed
            }
            "备注" -> note = current.text
        }
    }

    fun resetForm() {
        name = ""; amount = ""; note = ""; selectedDateMillis = System.currentTimeMillis()
        ocrLines = emptyList(); showOcrCard = false; ocrError = null
        selectedCategory = categories.firstOrNull() ?: "其他"
    }

    LaunchedEffect(categories) {
        if (selectedCategory !in categories && categories.isNotEmpty())
            selectedCategory = categories.first()
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { recognizeFromUri(it) }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let { recognizeFromBitmap(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("记一笔") },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "返回") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // OCR buttons
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { cameraLauncher.launch(null) }, Modifier.weight(1f), enabled = !isRecognizingImage) {
                    Icon(Icons.Default.CameraAlt, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("拍照识别")
                }
                OutlinedButton(onClick = { imagePickerLauncher.launch("image/*") }, Modifier.weight(1f), enabled = !isRecognizingImage) {
                    Icon(Icons.Default.Image, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("相册识别")
                }
            }

            if (isRecognizingImage) { LinearProgressIndicator(Modifier.fillMaxWidth()) }

            ocrError?.let {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(it, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }

            // OCR Tag Card: real-time fill on tag selection
            if (showOcrCard && ocrLines.isNotEmpty()) {
                OcrTagCard(
                    lines = ocrLines,
                    onUpdateTag = { idx, tag -> updateTag(idx, tag) },
                    onDismiss = { showOcrCard = false }
                )
            }

            HorizontalDivider()

            // Date/time
            Text("记账时间", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showDatePicker = true }, Modifier.weight(1f)) {
                    Icon(Icons.Default.CalendarMonth, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                    Text(dateFormat.format(Date(selectedDateMillis)))
                }
                OutlinedButton(onClick = { showTimePicker = true }, Modifier.weight(1f)) {
                    Icon(Icons.Default.Schedule, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                    Text(timeFormat.format(Date(selectedDateMillis)))
                }
            }

            if (showDatePicker) {
                val dps = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            dps.selectedDateMillis?.let { m ->
                                val oc = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                                val nc = Calendar.getInstance().apply { timeInMillis = m; set(Calendar.HOUR_OF_DAY, oc.get(Calendar.HOUR_OF_DAY)); set(Calendar.MINUTE, oc.get(Calendar.MINUTE)) }
                                selectedDateMillis = nc.timeInMillis
                            }; showDatePicker = false
                        }) { Text("确定") }
                    },
                    dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("取消") } }
                ) { DatePicker(state = dps) }
            }

            if (showTimePicker) {
                val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                val tps = rememberTimePickerState(initialHour = cal.get(Calendar.HOUR_OF_DAY), initialMinute = cal.get(Calendar.MINUTE), is24Hour = true)
                AlertDialog(
                    onDismissRequest = { showTimePicker = false }, title = { Text("选择时间") },
                    text = { TimeInput(state = tps) },
                    confirmButton = { TextButton(onClick = {
                        val nc = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                        nc.set(Calendar.HOUR_OF_DAY, tps.hour); nc.set(Calendar.MINUTE, tps.minute)
                        nc.set(Calendar.SECOND, 0); nc.set(Calendar.MILLISECOND, 0)
                        selectedDateMillis = nc.timeInMillis; showTimePicker = false
                    }) { Text("确定") } },
                    dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("取消") } }
                )
            }

            // Form fields (updated in real-time by OCR tags)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("消费名称") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("金额") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                prefix = { Text("¥") },
                supportingText = { if (amount.isNotBlank() && amount.toDoubleOrNull() == null) Text("请输入有效数字", color = MaterialTheme.colorScheme.error) })

            CategoryPicker(categories = categories, selectedCategory = selectedCategory, onCategorySelected = { selectedCategory = it },
                onAddCategory = { viewModel.addCustomCategory(it) }, onDeleteCategory = { viewModel.removeCustomCategory(it) }, modifier = Modifier.fillMaxWidth())

            OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("备注（可选）") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)

            val isValid = name.isNotBlank() && amount.toDoubleOrNull() != null
            Button(onClick = {
                isSaving = true
                viewModel.addExpenseWithDate(name = name.trim(), amount = amount.toDouble(), category = selectedCategory,
                    date = selectedDateMillis, note = note.trim(), source = "manual")
                resetForm(); isSaving = false
            }, modifier = Modifier.fillMaxWidth().height(50.dp), enabled = isValid && !isSaving) {
                Text("保存记录", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

// ---- Data class ----
data class OcrTagLine(val text: String, val tag: String = "")

// ---- OCR Tag Card: real-time fill, no confirm button needed ----
@Composable
fun OcrTagCard(
    lines: List<OcrTagLine>,
    onUpdateTag: (Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    val tagOptions = listOf("名称", "金额", "时间", "备注", "忽略")
    val tagColors = mapOf(
        "名称" to MaterialTheme.colorScheme.primary,
        "金额" to Color(0xFFE91E63),
        "时间" to Color(0xFF2196F3),
        "备注" to Color(0xFF9C27B0),
        "忽略" to MaterialTheme.colorScheme.outline
    )

    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("点击标签自动填入下方", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer)
                TextButton(onClick = onDismiss) { Text("收起") }
            }
            Text("标注每行含义后立即填入编辑区，未标注的行默认忽略", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.height(8.dp))

            lines.forEachIndexed { index, line ->
                OcrTagLineRow(
                    text = line.text,
                    currentTag = line.tag,
                    tagOptions = tagOptions,
                    tagColors = tagColors,
                    onTagSelected = { onUpdateTag(index, it) }
                )
                if (index < lines.size - 1) HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("完成标注")
            }
        }
    }
}

@Composable
fun OcrTagLineRow(
    text: String,
    currentTag: String,
    tagOptions: List<String>,
    tagColors: Map<String, Color>,
    onTagSelected: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(text, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tagOptions.forEach { tag ->
                val isSelected = currentTag == tag
                val bgColor = if (isSelected) (tagColors[tag] ?: MaterialTheme.colorScheme.primary)
                              else (tagColors[tag] ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.15f)
                FilterChip(
                    selected = isSelected,
                    onClick = { onTagSelected(tag) },
                    label = {
                        Text(tag, style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) Color.White else (tagColors[tag] ?: MaterialTheme.colorScheme.onSurface))
                    },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = bgColor)
                )
            }
        }
    }
}
