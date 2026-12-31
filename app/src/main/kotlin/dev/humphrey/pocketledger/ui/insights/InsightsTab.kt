package dev.humphrey.pocketledger.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.humphrey.pocketledger.data.Category
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerData
import dev.humphrey.pocketledger.ui.formatMoney
import dev.humphrey.pocketledger.ui.monthLabel
import dev.humphrey.pocketledger.ui.shortMonthLabel
import java.time.YearMonth
import kotlin.math.roundToInt

private val IncomeGreen = Color(0xFF2E7D32)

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
            .sortedByDescending { it.second }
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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text(monthLabel(month), style = MaterialTheme.typography.titleMedium) }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                ),
            ) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (total == 0L) {
                        Text(
                            "No spending recorded this month",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 32.dp),
                        )
                    } else {
                        Donut(byCategory, total)
                        Spacer(Modifier.height(20.dp))
                        byCategory.forEach { (category, amount) ->
                            LegendRow(category, amount, total)
                        }
                    }
                }
            }
        }
        item {
            Text(
                "Last six months",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        item { TrendChart(trend, maxValue) }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                LegendDot(IncomeGreen)
                Text("Income", style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.width(16.dp))
                LegendDot(MaterialTheme.colorScheme.error)
                Text("Expenses", style = MaterialTheme.typography.labelSmall)
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun Donut(segments: List<Pair<Category, Long>>, total: Long) {
    Box(contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(180.dp)) {
            val strokeWidth = 26.dp.toPx()
            var startAngle = -90f
            segments.forEach { (category, amount) ->
                val sweep = 360f * amount.toFloat() / total.toFloat()
                drawArc(
                    color = Color(category.color.toInt()),
                    startAngle = startAngle,
                    sweepAngle = (sweep - 1.5f).coerceAtLeast(0.5f),
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                )
                startAngle += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Spent", style = MaterialTheme.typography.labelMedium)
            Text(
                formatMoney(total),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun LegendRow(category: Category, amount: Long, total: Long) {
    val percent = (amount * 100.0 / total).roundToInt()
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Color(category.color.toInt())),
        )
        Text(
            text = "${category.emoji}  ${category.name}",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 10.dp).weight(1f),
        )
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(formatMoney(amount), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun TrendChart(trend: List<Triple<YearMonth, Long, Long>>, maxValue: Long) {
    Row(
        modifier = Modifier.fillMaxWidth().height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    Bar(income.toFloat() / maxValue, IncomeGreen)
                    Bar(expense.toFloat() / maxValue, MaterialTheme.colorScheme.error)
                }
                Text(
                    shortMonthLabel(month),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun Bar(fraction: Float, color: Color) {
    if (fraction <= 0f) {
        // Nothing happened this month: leave the slot empty rather than
        // drawing a sliver that reads as a tiny amount.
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

@Composable
private fun LegendDot(color: Color) {
    Box(
        modifier = Modifier
            .padding(end = 6.dp)
            .size(10.dp)
            .clip(CircleShape)
            .background(color),
    )
}
