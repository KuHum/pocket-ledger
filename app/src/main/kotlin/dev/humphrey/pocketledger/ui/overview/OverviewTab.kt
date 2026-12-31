package dev.humphrey.pocketledger.ui.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.humphrey.pocketledger.data.Category
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerData
import dev.humphrey.pocketledger.data.Transaction
import dev.humphrey.pocketledger.ui.dayLabel
import dev.humphrey.pocketledger.ui.formatMoney
import dev.humphrey.pocketledger.ui.monthLabel
import java.time.YearMonth

private val IncomeGreen = Color(0xFF2E7D32)

@Composable
fun OverviewTab(
    data: LedgerData,
    month: YearMonth,
    onShiftMonth: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = remember(data.transactions, month) {
        data.transactionsIn(month).sortedWith(
            compareByDescending<Transaction> { it.epochDay }.thenByDescending { it.createdAt }
        )
    }
    val income = entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
    val expense = entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
    val grouped = remember(entries) { entries.groupBy { it.epochDay } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { MonthSelector(month, onShiftMonth) }
        item { SummaryCard(income, expense) }
        if (entries.isEmpty()) {
            item { EmptyState() }
        }
        grouped.forEach { (day, dayEntries) ->
            item(key = "day-$day") { DayHeader(day, dayEntries) }
            items(dayEntries, key = { it.id }) { txn ->
                TransactionRow(txn, data.category(txn.categoryId), onClick = { onEdit(txn.id) })
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun MonthSelector(month: YearMonth, onShiftMonth: (Long) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onShiftMonth(-1) }) {
            Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Previous month")
        }
        Text(
            text = monthLabel(month),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onShiftMonth(1) }) {
            Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next month")
        }
    }
}

@Composable
private fun SummaryCard(income: Long, expense: Long) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Balance", style = MaterialTheme.typography.labelLarge)
            Text(
                text = formatMoney(income - expense),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                LabeledAmount("Income", formatMoney(income), IncomeGreen)
                LabeledAmount("Expenses", formatMoney(expense), MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun LabeledAmount(label: String, amount: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(
            amount,
            style = MaterialTheme.typography.titleMedium,
            color = color,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun DayHeader(epochDay: Long, entries: List<Transaction>) {
    val total = entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = dayLabel(epochDay),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (total > 0) {
            Text(
                text = formatMoney(total),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TransactionRow(txn: Transaction, category: Category?, onClick: () -> Unit) {
    val resolved = category ?: Category(0, "Unknown", "\u2753", 0xFF78909C, txn.type)
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(resolved.color.toInt()).copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(resolved.emoji, fontSize = 20.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(resolved.name, style = MaterialTheme.typography.bodyLarge)
                if (txn.note.isNotBlank()) {
                    Text(
                        text = txn.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = (if (txn.type == EntryType.INCOME) "+" else "\u2212") + formatMoney(txn.amountCents),
                style = MaterialTheme.typography.titleMedium,
                color = if (txn.type == EntryType.INCOME) IncomeGreen else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("\uD83D\uDCB8", fontSize = 40.sp)
        Text(
            "No transactions yet",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "Tap + to add your first one",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
