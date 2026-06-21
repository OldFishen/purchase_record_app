package com.example.accountbook.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.accountbook.data.database.entity.ExpenseEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DayTotal(val label: String, val total: Double)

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

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            drawBars(dayTotals, maxTotal, textMeasurer)
        }
    }
}

private fun DrawScope.drawBars(
    data: List<DayTotal>,
    maxTotal: Double,
    textMeasurer: TextMeasurer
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

        val color = Color(0xFF1565C0)
        drawRect(
            color = color,
            topLeft = Offset(x, y),
            size = Size(barWidth, barHeight)
        )

        // Label
        val labelResult = textMeasurer.measure(
            text = dayTotal.label,
            style = TextStyle(fontSize = 9.sp, color = Color.Gray)
        )
        drawText(
            textLayoutResult = labelResult,
            topLeft = Offset(
                x + barWidth / 2 - labelResult.size.width / 2,
                size.height - padding + 4
            )
        )
    }
}

fun buildDayTotals(expenses: List<ExpenseEntity>): List<DayTotal> {
    if (expenses.isEmpty()) return emptyList()
    val dateFormat = SimpleDateFormat("MM/dd", Locale.getDefault())
    val map = mutableMapOf<String, Double>()
    for (e in expenses) {
        val key = dateFormat.format(Date(e.date))
        map[key] = (map[key] ?: 0.0) + e.amount
    }
    return map.entries.map { DayTotal(it.key, it.value) }
        .sortedBy { it.label }
}
