package dev.humphrey.pocketledger.ui.insights

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.humphrey.pocketledger.data.Category
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerData
import dev.humphrey.pocketledger.ui.formatMoney
import dev.humphrey.pocketledger.ui.monthLabel
import dev.humphrey.pocketledger.ui.shortMonthLabel
import dev.humphrey.pocketledger.ui.theme.GreenAccent
import dev.humphrey.pocketledger.ui.theme.Lavender
import dev.humphrey.pocketledger.ui.theme.Navy
import dev.humphrey.pocketledger.ui.theme.NavyMuted
import dev.humphrey.pocketledger.ui.theme.PinkAccent
import dev.humphrey.pocketledger.ui.theme.TrackGrey
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun InsightsTab(
    data: LedgerData,
    month: YearMonth,
    modifier: Modifier = Modifier,
) {
    val expenses = remember(data.transactions, month) {
        data.transactionsIn(month).filter { it.type == EntryType.EXPENSE }
    }
    val byCategory = remember(expenses, data.categories) {
        expenses.groupBy { it.categoryId }
            .mapNotNull { (id, entries) ->
                val category = data.category(id) ?: return@mapNotNull null
                category to entries.sumOf { it.amountCents }
            }
            .sortedBy { it.first.name.lowercase() }
    }
    val total = byCategory.sumOf { it.second }

    val months = remember(month) { (5 downTo 0).map { month.minusMonths(it.toLong()) } }
    val trend = remember(months, data.transactions) {
        months.map { m ->
            val entries = data.transactionsIn(m)
            val income = entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
            val expense = entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
            Triple(m, income, expense)
        }
    }
    val maxValue = trend.maxOfOrNull { maxOf(it.second, it.third) }?.coerceAtLeast(1L) ?: 1L

    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DateChip(month.atDay(1).format(dateFormatter), Modifier.weight(1f))
                DateChip(month.atEndOfMonth().format(dateFormatter), Modifier.weight(1f))
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, TrackGrey, RoundedCornerShape(12.dp))
                    .padding(16.dp),
            ) {
                Text("Expenditures", color = Color.Black, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                if (total == 0L) {
                    Text(
                        "No spending this month",
                        color = NavyMuted,
                        modifier = Modifier.padding(vertical = 48.dp),
                    )
                } else {
                    PieWithLabels(byCategory, total)
                    Spacer(Modifier.height(24.dp))
                    byCategory.forEach { (category, amount) ->
                        LegendRow(category, amount)
                    }
                }
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, TrackGrey, RoundedCornerShape(12.dp))
                    .padding(16.dp),
            ) {
                Text("Progression", color = Color.Black, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(monthLabel(month), color = NavyMuted, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                TrendChart(trend, maxValue)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Dot(GreenAccent)
                    Text("Income", color = Navy, fontSize = 12.sp)
                    Spacer(Modifier.width(18.dp))
                    Dot(PinkAccent)
                    Text("Expenses", color = Navy, fontSize = 12.sp)
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun DateChip(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Lavender)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.DateRange, contentDescription = null, tint = NavyMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = Navy, fontSize = 15.sp)
    }
}

@Composable
private fun PieWithLabels(segments: List<Pair<Category, Long>>, total: Long) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(280.dp)) {
            val stroke = size.minDimension * 0.26f
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val radius = size.minDimension / 2 - inset

            val paint = Paint().apply {
                isAntiAlias = true
                textSize = 12.sp.toPx()
                textAlign = Paint.Align.CENTER
                color = Navy.toArgb()
            }

            var start = -90f
            segments.forEach { (category, amount) ->
                val sweep = 360f * amount.toFloat() / total.toFloat()
                drawArc(
                    color = Color(category.color.toInt()),
                    startAngle = start,
                    sweepAngle = (sweep - 2f).coerceAtLeast(0.8f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt),
                )
                if (sweep >= 12f) {
                    val mid = Math.toRadians((start + sweep / 2).toDouble())
                    val x = center.x + (radius * Math.cos(mid)).toFloat()
                    val y = center.y + (radius * Math.sin(mid)).toFloat() + paint.textSize / 3
                    drawContext.canvas.nativeCanvas.drawText(
                        String.format(java.util.Locale.US, "%.2f%%", 100.0 * amount / total),
                        x,
                        y,
                        paint,
                    )
                }
                start += sweep
            }
        }
    }
}

@Composable
private fun LegendRow(category: Category, amount: Long) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Dot(Color(category.color.toInt()))
        Text(
            text = "${category.name} (${formatMoney(amount)})",
            color = Navy,
            fontSize = 15.sp,
        )
    }
}

@Composable
private fun Dot(color: Color) {
    Box(
        modifier = Modifier
            .padding(end = 10.dp)
            .size(13.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
private fun TrendChart(trend: List<Triple<YearMonth, Long, Long>>, maxValue: Long) {
    Row(
        modifier = Modifier.fillMaxWidth().height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        trend.forEach { (month, income, expense) ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Row(
                    modifier = Modifier.height(110.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Bar(income.toFloat() / maxValue, GreenAccent)
                    Bar(expense.toFloat() / maxValue, PinkAccent)
                }
                Text(
                    shortMonthLabel(month),
                    color = NavyMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun Bar(fraction: Float, color: Color) {
    if (fraction <= 0f) {
        Spacer(Modifier.width(9.dp))
    } else {
        Box(
            modifier = Modifier
                .width(9.dp)
                .fillMaxHeight(fraction.coerceIn(0.02f, 1f))
                .clip(RoundedCornerShape(4.dp))
                .background(color),
        )
    }
}
