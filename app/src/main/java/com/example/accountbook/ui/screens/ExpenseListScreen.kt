package com.example.accountbook.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.accountbook.data.database.entity.ExpenseEntity
import com.example.accountbook.ui.components.CategoryPicker
import com.example.accountbook.viewmodel.ExpenseViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseListScreen(
    viewModel: ExpenseViewModel,
    onNavigateBack: () -> Unit
) {
    val allExpenses by viewModel.allExpenses.collectAsState(initial = emptyList())
    val totalAll by viewModel.totalAll.collectAsState(initial = null)
    val categories by viewModel.allCategories.collectAsState()

    // Edit state
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("账单明细") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Total summary
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("累计支出", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "¥%.2f".format(totalAll ?: 0.0),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            if (allExpenses.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("暂无记账记录", style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(allExpenses, key = { it.id }) { expense ->
                        SwipeToDeleteExpenseItem(
                            expense = expense,
                            onDelete = { viewModel.deleteExpense(expense) },
                            onEdit = { editingExpense = expense }
                        )
                    }
                }
            }
        }
    }

    // Edit dialog
    editingExpense?.let { expense ->
        EditExpenseDialog(
            expense = expense,
            categories = categories,
            onSave = { updated ->
                viewModel.updateExpense(updated)
                editingExpense = null
            },
            onDismiss = { editingExpense = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToDeleteExpenseItem(
    expense: ExpenseEntity,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("确认删除") },
            text = { Text("确定要删除「${expense.name}」这笔记录吗？") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete()
                    showDialog = false
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (it == SwipeToDismissBoxValue.EndToStart) {
                showDialog = true
                false
            } else if (it == SwipeToDismissBoxValue.StartToEnd) {
                onEdit()
                false
            } else false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f)
                        .background(Color(0xFF4CAF50), shape = MaterialTheme.shapes.medium),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "编辑", tint = Color.White)
                }
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f)
                        .background(Color(0xFFFF5252), shape = MaterialTheme.shapes.medium),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "删除", tint = Color.White)
                }
            }
        }
    ) {
        ExpenseItem(expense = expense, onClick = onEdit)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditExpenseDialog(
    expense: ExpenseEntity,
    categories: List<String>,
    onSave: (ExpenseEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var editName by remember { mutableStateOf(expense.name) }
    var editAmount by remember { mutableStateOf("%.2f".format(expense.amount)) }
    var editCategory by remember { mutableStateOf(expense.category) }
    var editNote by remember { mutableStateOf(expense.note) }
    var editDateMillis by remember { mutableStateOf(expense.date) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val isValid = editName.isNotBlank() && editAmount.toDoubleOrNull() != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑记录") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(dateFormat.format(Date(editDateMillis)), style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { showTimePicker = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Schedule, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(timeFormat.format(Date(editDateMillis)), style = MaterialTheme.typography.labelSmall)
                    }
                }
                OutlinedTextField(value = editName, onValueChange = { editName = it },
                    label = { Text("消费名称") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = editAmount, onValueChange = { editAmount = it },
                    label = { Text("金额") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    prefix = { Text("¥") },
                    isError = editAmount.isNotBlank() && editAmount.toDoubleOrNull() == null)
                CategoryPicker(categories = categories, selectedCategory = editCategory,
                    onCategorySelected = { editCategory = it }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = editNote, onValueChange = { editNote = it },
                    label = { Text("备注") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = editAmount.toDoubleOrNull() ?: return@TextButton
                onSave(expense.copy(
                    name = editName.trim(), amount = amt, category = editCategory,
                    date = editDateMillis, note = editNote.trim()
                ))
            }, enabled = isValid) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )

    // DatePicker dialog (sibling to main dialog)
    if (showDatePicker) {
        val dpState = rememberDatePickerState(initialSelectedDateMillis = editDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { millis ->
                        val oldCal = Calendar.getInstance().apply { timeInMillis = editDateMillis }
                        val newCal = Calendar.getInstance().apply {
                            timeInMillis = millis
                            set(Calendar.HOUR_OF_DAY, oldCal.get(Calendar.HOUR_OF_DAY))
                            set(Calendar.MINUTE, oldCal.get(Calendar.MINUTE))
                        }
                        editDateMillis = newCal.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("取消") } }
        ) { DatePicker(state = dpState) }
    }

    // TimePicker dialog (sibling to main dialog)
    if (showTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = editDateMillis }
        val tpState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY), initialMinute = cal.get(Calendar.MINUTE), is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("选择时间") },
            text = { TimeInput(state = tpState) },
            confirmButton = {
                TextButton(onClick = {
                    val newCal = Calendar.getInstance().apply { timeInMillis = editDateMillis }
                    newCal.set(Calendar.HOUR_OF_DAY, tpState.hour)
                    newCal.set(Calendar.MINUTE, tpState.minute)
                    newCal.set(Calendar.SECOND, 0); newCal.set(Calendar.MILLISECOND, 0)
                    editDateMillis = newCal.timeInMillis
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("取消") } }
        )
    }
}
