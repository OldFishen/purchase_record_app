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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.accountbook.data.database.CategorySummary
import com.example.accountbook.ui.theme.CategoryColors

@Composable
fun PieChart(
    data: List<CategorySummary>,
    modifier: Modifier = Modifier
) {
    if (data.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().height(200.dp)) {
            Text("暂无数据", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    val total = data.sumOf { it.total }
    val chartSize = 200.dp
    val sortedData = data.sortedByDescending { it.total }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        // Pie chart
        Canvas(modifier = Modifier.size(chartSize)) {
            drawPie(sortedData, total)
        }

        // Legend
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            sortedData.take(8).forEachIndexed { index, item ->
                val color = CategoryColors[index % CategoryColors.size]
                val percentage = if (total > 0) (item.total / total * 100).toInt() else 0
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Canvas(modifier = Modifier.size(10.dp)) {
                        drawCircle(color)
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${item.category} ¥%.2f (%d%%)".format(item.total, percentage),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawPie(data: List<CategorySummary>, total: Double) {
    val canvasWidth = size.width
    val canvasHeight = size.height
    val radius = minOf(canvasWidth, canvasHeight) / 2 * 0.85f
    val center = Offset(canvasWidth / 2, canvasHeight / 2)
    var startAngle = -90f

    data.forEachIndexed { index, item ->
        val sweepAngle = ((item.total / total) * 360).toFloat()
        val color = CategoryColors[index % CategoryColors.size]
        drawArc(
            color = color,
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2)
        )
        startAngle += sweepAngle
    }
}
