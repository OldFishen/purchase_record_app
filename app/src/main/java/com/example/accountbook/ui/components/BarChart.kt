package com.example.accountbook.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.accountbook.data.database.entity.ExpenseEntity
import com.example.accountbook.ui.theme.CategoryColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DayTotal(val label: String, val total: Double)

data class DayBreakdown(
    val label: String,
    val categories: Map<String, Double>,
    val total: Double
)

private val categoryColorMap = mutableMapOf<String, Color>()
private var nextColorIdx = 0

private fun getCategoryColor(category: String): Color {
    return categoryColorMap.getOrPut(category) {
        CategoryColors[nextColorIdx % CategoryColors.size].also { nextColorIdx++ }
    }
}

fun buildDayCategories(
    expenses: List<ExpenseEntity>,
    allCategories: List<String>
): List<DayBreakdown> {
    if (expenses.isEmpty()) return emptyList()
    val dateFormat = SimpleDateFormat("MM/dd", Locale.getDefault())
    val dayMap = mutableMapOf<String, MutableMap<String, Double>>()
    for (e in expenses) {
        val key = dateFormat.format(Date(e.date))
        val catMap = dayMap.getOrPut(key) { mutableMapOf() }
        catMap[e.category] = (catMap[e.category] ?: 0.0) + e.amount
    }
    return dayMap.entries
        .map { (label, cats) -> DayBreakdown(label, cats.toMap(), cats.values.sum()) }
        .sortedBy { it.label }
}

fun buildDayTotals(expenses: List<ExpenseEntity>): List<DayTotal> {
    if (expenses.isEmpty()) return emptyList()
    val dateFormat = SimpleDateFormat("MM/dd", Locale.getDefault())
    val map = mutableMapOf<String, Double>()
    for (e in expenses) {
        val key = dateFormat.format(Date(e.date))
        map[key] = (map[key] ?: 0.0) + e.amount
    }
    return map.entries.map { DayTotal(it.key, it.value) }.sortedBy { it.label }
}

@Composable
fun BarChart(
    dayTotals: List<DayTotal>,
    modifier: Modifier = Modifier
) {
    if (dayTotals.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().height(200.dp)) {
            Text("暂无数据", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }
    val maxTotal = dayTotals.maxOf { it.total }
    val textMeasurer = rememberTextMeasurer()

    Column(modifier = modifier.fillMaxWidth()) {
        Text("每日支出趋势", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        Canvas(Modifier.fillMaxWidth().height(200.dp)) {
            drawBars(dayTotals, maxTotal, textMeasurer)
        }
    }
}

@Composable
fun StackedBarChart(
    dayBreakdowns: List<DayBreakdown>,
    modifier: Modifier = Modifier
) {
    if (dayBreakdowns.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().height(200.dp)) {
            Text("暂无数据", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }
    val maxTotal = dayBreakdowns.maxOf { it.total }
    val textMeasurer = rememberTextMeasurer()

    Column(modifier = modifier.fillMaxWidth()) {
        Text("每日支出趋势（按分类）", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        Canvas(Modifier.fillMaxWidth().height(240.dp)) {
            drawStackedBars(dayBreakdowns, maxTotal, textMeasurer)
        }
    }
}

private fun DrawScope.drawBars(
    data: List<DayTotal>, maxTotal: Double, textMeasurer: TextMeasurer
) {
    val padding = 40f
    val chartWidth = size.width - padding * 2
    val chartHeight = size.height - padding * 2
    if (data.isEmpty() || maxTotal <= 0) return

    val barWidth = chartWidth / data.size * 0.6f
    val gap = chartWidth / data.size * 0.4f

    data.forEachIndexed { index, dayTotal ->
        val barHeight = ((dayTotal.total / maxTotal) * chartHeight).toFloat()
        val x = padding + index * (barWidth + gap) + gap / 2
        val y = size.height - padding - barHeight
        drawRect(Color(0xFF1565C0), Offset(x, y), Size(barWidth, barHeight))
        val labelResult = textMeasurer.measure(dayTotal.label, TextStyle(fontSize = 9.sp, color = Color.Gray))
        drawText(textLayoutResult = labelResult, topLeft = Offset(x + barWidth / 2 - labelResult.size.width / 2, size.height - padding + 4))
    }
}

private fun DrawScope.drawStackedBars(
    data: List<DayBreakdown>, maxTotal: Double, textMeasurer: TextMeasurer
) {
    val legendHeight = 20f   // space for legend at top
    val bottomPad = 30f      // space for date labels at bottom
    val sidePad = 40f
    val chartHeight = size.height - sidePad - bottomPad - legendHeight
    val chartWidth = size.width - sidePad * 2
    if (data.isEmpty() || maxTotal <= 0) return

    // ---- Legend at top ----
    val legendCats = categoryColorMap.entries.toList()
    var legendX = sidePad
    for ((cat, color) in legendCats.take(6)) {
        drawRect(color, Offset(legendX, 4f), Size(8f, 8f))
        val t = textMeasurer.measure(cat, TextStyle(fontSize = 7.sp, color = Color.DarkGray))
        drawText(textLayoutResult = t, topLeft = Offset(legendX + 10f, 2f))
        legendX += t.size.width + 22f
        if (legendX > size.width - sidePad) break
    }

    // ---- Bars ----
    val barWidth = chartWidth / data.size * 0.65f
    val gap = chartWidth / data.size * 0.35f
    val barBaseY = size.height - bottomPad  // bottom of bars

    data.forEachIndexed { index, breakdown ->
        val barTotalHeight = ((breakdown.total / maxTotal) * chartHeight).toFloat()
        val x = sidePad + index * (barWidth + gap) + gap / 2
        var yOffset = barBaseY

        val sortedCats = breakdown.categories.entries.sortedByDescending { it.value }
        for ((category, amount) in sortedCats) {
            val segHeight = ((amount / maxTotal) * chartHeight).toFloat().coerceAtLeast(1f)
            val color = getCategoryColor(category)
            drawRect(color, Offset(x, yOffset - segHeight), Size(barWidth, segHeight))
            yOffset -= segHeight
        }

        // Day label below bar
        val labelResult = textMeasurer.measure(breakdown.label, TextStyle(fontSize = 9.sp, color = Color.DarkGray))
        drawText(textLayoutResult = labelResult, topLeft = Offset(x + barWidth / 2 - labelResult.size.width / 2, barBaseY + 4))
    }
}
