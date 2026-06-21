package com.example.accountbook.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.accountbook.ui.components.BarChart
import com.example.accountbook.ui.components.PieChart
import com.example.accountbook.ui.components.TimeRangeSelector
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
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Time range
            TimeRangeSelector(
                selectedRange = selectedRange,
                onRangeSelected = { viewModel.setTimeRange(it) }
            )

            // Overview card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("总支出", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "¥%.2f".format(totalExpense ?: 0.0),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Category pie chart
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("分类支出分布", style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    PieChart(data = categorySummary)
                }
            }

            // Category breakdown table
            if (categorySummary.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("分类明细", style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))

                        val total = categorySummary.sumOf { it.total }
                        categorySummary
                            .sortedByDescending { it.total }
                            .forEachIndexed { index, item ->
                                val percentage = if (total > 0)
                                    (item.total / total * 100) else 0.0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Canvas(modifier = Modifier.size(12.dp)) {
                                            drawCircle(
                                                CategoryColors[index % CategoryColors.size]
                                            )
                                        }
                                        Text(item.category,
                                            style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Text(
                                        "¥%.2f (%.1f%%)".format(item.total, percentage),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                // Progress bar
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

            // Daily bar chart
            if (rangeExpenses.isNotEmpty()) {
                val dayTotals = buildDayTotals(rangeExpenses)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        BarChart(dayTotals = dayTotals)
                    }
                }
            }

            // Statistics summary
            if (categorySummary.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("统计摘要", style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))

                        val total = totalExpense ?: 0.0
                        val maxCategory = categorySummary.maxByOrNull { it.total }
                        val dayCount = when (selectedRange) {
                            TimeRange.TODAY -> 1
                            TimeRange.THIS_WEEK -> 7
                            TimeRange.THIS_MONTH -> 30
                            TimeRange.THIS_YEAR -> 365
                            TimeRange.ALL -> 1
                        }

                        Text("日均支出: ¥%.2f".format(total / dayCount))
                        maxCategory?.let {
                            Text("最大支出类别: ${it.category} (¥${"%.2f".format(it.total)})")
                        }
                        Text("记录数量: ${rangeExpenses.size} 笔")
                    }
                }
            }

            if (categorySummary.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("该时段暂无数据",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}
