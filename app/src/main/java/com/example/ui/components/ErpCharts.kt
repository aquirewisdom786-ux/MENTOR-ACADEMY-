package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.TealPrimary

@Composable
fun BarChartCard(
    title: String,
    subtitle: String,
    entries: List<Pair<String, Float>>,
    barColor: Color = TealPrimary,
    valueFormatter: (Float) -> String = { it.toInt().toString() }
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            if (entries.isEmpty()) {
                Text("No live data yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val maxVal = (entries.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                ) {
                    val slotW = size.width / entries.size
                    val barW = (slotW * 0.56f).coerceAtMost(48f)
                    entries.forEachIndexed { idx, (_, value) ->
                        val ratio = (value / maxVal).coerceIn(0f, 1f)
                        val h = (size.height - 10f) * ratio
                        val x = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = barColor.copy(alpha = 0.14f),
                            topLeft = Offset(x, 0f),
                            size = Size(barW, size.height - 4f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, size.height - 4f - h),
                            size = Size(barW, h.coerceAtLeast(4f)),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    entries.forEach { (label, valFloat) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(valueFormatter(valFloat), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NavyPrimary)
                            Text(label.take(8), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IncomeExpenseChartCard(
    income: Long,
    expense: Long,
    outstanding: Long,
    incomeLabel: String,
    expenseLabel: String,
    outstandingLabel: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("Monthly Financial Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Live Income vs Expenses vs Pending Dues (PKR)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            val items = listOf(
                Triple("Income", income.toFloat(), TealPrimary) to incomeLabel,
                Triple("Expenses", expense.toFloat(), StatusRejected) to expenseLabel,
                Triple("Due", outstanding.toFloat(), GoldAccent) to outstandingLabel
            )
            val maxVal = (items.maxOfOrNull { it.first.second } ?: 1f).coerceAtLeast(1f)
            items.forEach { (triple, formatted) ->
                val (label, amount, color) = triple
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                            Spacer(Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Text(formatted, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = color)
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((amount / maxVal).coerceIn(0.02f, 1f))
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrendLineChartCard(
    title: String,
    subtitle: String,
    points: List<Pair<String, Float>>,
    lineColor: Color = NavyPrimary
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            if (points.isEmpty()) {
                Text("Attendance trend will appear as daily rolls are saved.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                    val step = if (points.size == 1) 0f else size.width / (points.size - 1)
                    val path = Path()
                    points.forEachIndexed { idx, (_, pct) ->
                        val x = if (points.size == 1) size.width / 2f else idx * step
                        val y = size.height - ((pct.coerceIn(0f, 100f) / 100f) * (size.height - 16f)) - 8f
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    if (points.size > 1) {
                        drawPath(path, color = lineColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
                    }
                    points.forEachIndexed { idx, (_, pct) ->
                        val x = if (points.size == 1) size.width / 2f else idx * step
                        val y = size.height - ((pct.coerceIn(0f, 100f) / 100f) * (size.height - 16f)) - 8f
                        drawCircle(color = Color.White, radius = 8f, center = Offset(x, y))
                        drawCircle(color = TealPrimary, radius = 5f, center = Offset(x, y))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    points.forEach { (label, pct) ->
                        Text("${label.take(5)} (${pct.toInt()}%)", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
