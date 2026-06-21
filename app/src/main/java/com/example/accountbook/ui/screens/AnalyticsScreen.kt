package com.example.accountbook.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.accountbook.data.database.CategorySummary
import com.example.accountbook.ui.components.BarChart
import com.example.accountbook.ui.components.PieChart
import com.example.accountbook.ui.components.StackedBarChart
import com.example.accountbook.ui.components.TimeRangeSelector
import com.example.accountbook.ui.components.buildDayCategories
import com.example.accountbook.ui.components.buildDayTotals
import com.example.accountbook.ui.theme.CategoryColors
import com.example.accountbook.viewmodel.ExpenseViewModel
import com.example.accountbook.viewmodel.TimeRange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    viewModel: ExpenseViewModel,
    onNavigateBack: () -> Unit
) {
    val selectedRange by viewModel.selectedRange.collectAsState()
    val categorySummary by viewModel.categorySummary.collectAsState(initial = emptyList())
    val totalExpense by viewModel.totalExpense.collectAsState(initial = null)
    val rangeExpenses by viewModel.expensesInRange.collectAsState(initial = emptyList())
    val allCategories by viewModel.allCategories.collectAsState()

    // Category filter state
    var enabledCategories by remember { mutableStateOf<Set<String>>(emptySet()) }
    var filterExpanded by remember { mutableStateOf(false) }

    // Filter expenses by selected categories
    val filteredExpenses = remember(rangeExpenses, enabledCategories) {
        if (enabledCategories.isEmpty()) rangeExpenses
        else rangeExpenses.filter { it.category in enabledCategories }
    }

    val filteredSummary = remember(filteredExpenses) {
        filteredExpenses.groupBy { it.category }
            .map { (cat, list) -> CategorySummary(cat, list.sumOf { it.amount }) }
    }

    val filteredTotal = filteredSummary.sumOf { it.total }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("数据分析") },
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
            modifier = Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Time range with prev/next
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.shiftRange(-1) }) {
                    Icon(Icons.Default.ChevronLeft, "上期")
                }
                TimeRangeSelector(
                    selectedRange = selectedRange,
                    onRangeSelected = { viewModel.setTimeRange(it) },
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { viewModel.shiftRange(1) }) {
                    Icon(Icons.Default.ChevronRight, "下期")
                }
            }

            // Overview card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(if (enabledCategories.isEmpty()) "总支出" else "筛选支出",
                        style = MaterialTheme.typography.titleMedium)
                    Text("¥%.2f".format(filteredTotal),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                    if (enabledCategories.isNotEmpty()) {
                        Text("已筛选 ${enabledCategories.size} 个分类",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                    }
                }
            }

            // Category filter
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("筛选分类", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { filterExpanded = !filterExpanded }) {
                            Text(if (filterExpanded) "收起" else "展开")
                        }
                    }
                    if (filterExpanded) {
                        Spacer(Modifier.height(4.dp))
                        // Select all / none
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = enabledCategories.isEmpty(),
                                onClick = { enabledCategories = emptySet() },
                                label = { Text("全部", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = enabledCategories.size == allCategories.size,
                                onClick = { enabledCategories = allCategories.toSet() },
                                label = { Text("全选", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        // Per-category chips
                        Column {
                            allCategories.chunked(4).forEach { row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                ) {
                                    row.forEach { cat ->
                                        val isSel = enabledCategories.isEmpty() || cat in enabledCategories
                                        FilterChip(
                                            selected = cat in enabledCategories,
                                            onClick = {
                                                enabledCategories = if (cat in enabledCategories)
                                                    enabledCategories - cat
                                                else enabledCategories + cat
                                            },
                                            label = {
                                                Text(cat, style = MaterialTheme.typography.labelSmall,
                                                    color = if (cat in enabledCategories || enabledCategories.isEmpty())
                                                        MaterialTheme.colorScheme.onSurface
                                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Category pie chart
            if (filteredSummary.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("分类支出分布", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        PieChart(data = filteredSummary)
                    }
                }
            }

            // Category breakdown table
            if (filteredSummary.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("分类明细", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        val total = filteredSummary.sumOf { it.total }
                        filteredSummary.sortedByDescending { it.total }.forEachIndexed { index, item ->
                            val pct = if (total > 0) (item.total / total * 100) else 0.0
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Canvas(Modifier.size(12.dp)) {
                                        drawCircle(CategoryColors[index % CategoryColors.size])
                                    }
                                    Text(item.category, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text("¥%.2f (%.1f%%)".format(item.total, pct),
                                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                            LinearProgressIndicator(
                                progress = { (item.total / total).toFloat() },
                                modifier = Modifier.fillMaxWidth().height(4.dp),
                                color = CategoryColors[index % CategoryColors.size],
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }

            // Daily stacked bar chart
            if (filteredExpenses.isNotEmpty()) {
                val dayBreakdowns = buildDayCategories(filteredExpenses, allCategories)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        StackedBarChart(dayBreakdowns = dayBreakdowns)
                    }
                }
                // Simple total bar chart as well
                val dayTotals = buildDayTotals(filteredExpenses)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        BarChart(dayTotals = dayTotals)
                    }
                }
            }

            // Statistics summary
            if (filteredSummary.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("统计摘要", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        val maxCat = filteredSummary.maxByOrNull { it.total }
                        val dayCount = when (selectedRange) {
                            TimeRange.TODAY -> 1
                            TimeRange.THIS_WEEK -> 7
                            TimeRange.THIS_MONTH -> 30
                            TimeRange.THIS_YEAR -> 365
                            TimeRange.ALL -> 1
                        }
                        Text("日均支出: ¥%.2f".format(filteredTotal / dayCount))
                        maxCat?.let { Text("最大支出类别: ${it.category} (¥${"%.2f".format(it.total)})") }
                        Text("记录数量: ${filteredExpenses.size} 笔")
                    }
                }
            }

            if (filteredSummary.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("该时段暂无数据", style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}
