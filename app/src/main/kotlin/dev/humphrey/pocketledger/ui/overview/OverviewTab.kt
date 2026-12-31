package dev.humphrey.pocketledger.ui.overview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.humphrey.pocketledger.data.Category
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerData
import dev.humphrey.pocketledger.data.Transaction
import dev.humphrey.pocketledger.ui.amountForInput
import dev.humphrey.pocketledger.ui.dayLabel
import dev.humphrey.pocketledger.ui.formatMoney
import dev.humphrey.pocketledger.ui.formatPercent
import dev.humphrey.pocketledger.ui.parseAmountToCents
import dev.humphrey.pocketledger.ui.theme.GreenAccent
import dev.humphrey.pocketledger.ui.theme.GreenBorder
import dev.humphrey.pocketledger.ui.theme.GreenTint
import dev.humphrey.pocketledger.ui.theme.Lavender
import dev.humphrey.pocketledger.ui.theme.Navy
import dev.humphrey.pocketledger.ui.theme.NavyMuted
import dev.humphrey.pocketledger.ui.theme.Orange
import dev.humphrey.pocketledger.ui.theme.PinkAccent
import dev.humphrey.pocketledger.ui.theme.PinkBorder
import dev.humphrey.pocketledger.ui.theme.PinkTint
import dev.humphrey.pocketledger.ui.theme.TrackGrey
import java.time.YearMonth

@Composable
fun OverviewTab(
    data: LedgerData,
    month: YearMonth,
    query: String,
    onEdit: (Long) -> Unit,
    onAdd: () -> Unit,
    onSetInitialBalance: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val monthEntries = remember(data.transactions, month) { data.transactionsIn(month) }
    val income = monthEntries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
    val expense = monthEntries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
    val initial = data.initialBalanceCents
    val monthKey = month.toString()
    val budgeted = data.categories
        .filter { it.type == EntryType.EXPENSE }
        .sumOf { data.budgetFor(it.id, monthKey)?.limitCents ?: 0L }

    val netDisposable = initial + income
    val saving = netDisposable - expense
    val remaining = budgeted - expense
    val provisional = saving - remaining
    val incomeSpent = if (netDisposable > 0) expense.toDouble() / netDisposable else 0.0
    val budgetSpent = if (budgeted > 0) expense.toDouble() / budgeted else 0.0

    var sortDescending by rememberSaveable { mutableStateOf(true) }
    var filter by rememberSaveable { mutableStateOf(0) } // 0 all, 1 expenses, 2 income
    var collapsed by rememberSaveable { mutableStateOf(false) }
    var groupByCategory by rememberSaveable { mutableStateOf(false) }
    var editingInitial by remember { mutableStateOf(false) }

    val visible = remember(monthEntries, query, filter, sortDescending) {
        monthEntries
            .filter { txn ->
                when (filter) {
                    1 -> txn.type == EntryType.EXPENSE
                    2 -> txn.type == EntryType.INCOME
                    else -> true
                }
            }
            .filter { txn ->
                if (query.isBlank()) true
                else {
                    val category = data.category(txn.categoryId)?.name.orEmpty()
                    category.contains(query, ignoreCase = true) ||
                        txn.note.contains(query, ignoreCase = true) ||
                        formatMoney(txn.amountCents).contains(query, ignoreCase = true)
                }
            }
            .sortedWith(
                if (sortDescending) {
                    compareByDescending<Transaction> { it.epochDay }.thenByDescending { it.createdAt }
                } else {
                    compareBy<Transaction> { it.epochDay }.thenBy { it.createdAt }
                }
            )
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            InitialBalanceStrip(initial) { editingInitial = true }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Gauge(
                    label = "Saving",
                    value = (if (saving >= 0) "+" else "−") + formatMoney(kotlin.math.abs(saving)),
                    fraction = if (netDisposable > 0) (saving.toDouble() / netDisposable) else 0.0,
                    color = GreenAccent,
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.width(1.dp).height(160.dp).background(TrackGrey))
                Gauge(
                    label = "Budget spent",
                    value = formatPercent(budgetSpent),
                    fraction = budgetSpent,
                    color = PinkAccent,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Income spent", formatPercent(incomeSpent), GreenBorder, GreenTint, Modifier.weight(1f))
                    StatCard("Remaining to spend", formatMoney(remaining), PinkBorder, PinkTint, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Net Disposable Income", formatMoney(netDisposable), GreenBorder, GreenTint, Modifier.weight(1f))
                    StatCard("Provisional balance", formatMoney(provisional), PinkBorder, PinkTint, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Total Expenditure", formatMoney(expense), GreenBorder, GreenTint, Modifier.weight(1f))
                    StatCard("Total budgeted", formatMoney(budgeted), PinkBorder, PinkTint, Modifier.weight(1f))
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SquareAction(Icons.Default.List) { sortDescending = !sortDescending }
                SquareAction(if (collapsed) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp) {
                    collapsed = !collapsed
                }
                OutlinedButton(
                    onClick = { filter = (filter + 1) % 3 },
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = when (filter) {
                            1 -> "Expenses"
                            2 -> "Income"
                            else -> "Filter"
                        },
                        color = Navy,
                    )
                }
                SquareAction(Icons.Default.Star, tint = if (groupByCategory) Orange else Navy) {
                    groupByCategory = !groupByCategory
                }
            }
        }

        if (!collapsed) {
            if (visible.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("\uD83D\uDCB8", fontSize = 40.sp)
                        Text("Nothing recorded yet", color = Navy, fontWeight = FontWeight.Medium)
                        Text("Tap + to add your first entry", color = NavyMuted, fontSize = 13.sp)
                    }
                }
            } else {
                val groups: Map<String, List<Transaction>> = if (groupByCategory) {
                    visible.groupBy { data.category(it.categoryId)?.name ?: "Other" }
                } else {
                    visible.groupBy { it.epochDay.toString() }
                }
                groups.forEach { (key, entries) ->
                    item(key = "header-$key") {
                        SectionHeader(
                            title = if (groupByCategory) key else dayLabel(key.toLong()),
                            total = entries.sumOf { if (it.type == EntryType.INCOME) it.amountCents else -it.amountCents },
                            onAdd = onAdd,
                        )
                    }
                    items(entries, key = { it.id }) { txn ->
                        TransactionRow(txn, data.category(txn.categoryId), onClick = { onEdit(txn.id) })
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    if (editingInitial) {
        InitialBalanceDialog(
            current = initial,
            onDismiss = { editingInitial = false },
            onSave = {
                onSetInitialBalance(it)
                editingInitial = false
            },
        )
    }
}

@Composable
private fun InitialBalanceStrip(initial: Long, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, GreenBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Initial balance", color = NavyMuted, fontSize = 15.sp)
        Spacer(Modifier.width(14.dp))
        Text(formatMoney(initial), color = Navy, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Gauge(
    label: String,
    value: String,
    fraction: Double,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(150.dp)) {
                val stroke = 13.dp.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = TrackGrey,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = (360.0 * fraction.coerceIn(0.0, 1.0)).toFloat(),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, color = Navy, fontSize = 13.sp)
                Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    border: Color,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(tint)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            label,
            color = NavyMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(value, color = Navy, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun SquareAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = Navy,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Lavender)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint)
    }
}

@Composable
private fun SectionHeader(title: String, total: Long, onAdd: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Lavender)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Orange)
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Orange, fontSize = 15.sp)
            Text(formatMoney(kotlin.math.abs(total)), color = Orange, fontSize = 16.sp)
        }
        IconButton(onClick = onAdd) {
            Icon(Icons.Default.Add, contentDescription = "Add", tint = GreenAccent)
        }
    }
}

@Composable
private fun TransactionRow(txn: Transaction, category: Category?, onClick: () -> Unit) {
    val resolved = category ?: Category(0, "Unknown", "\u2753", 0xFF78909C, txn.type)
    val accent = Color(resolved.color.toInt())
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).background(accent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                resolved.name.take(1).uppercase(),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(resolved.name, color = Navy, fontSize = 16.sp)
            Text(
                text = txn.note.ifBlank { if (txn.type == EntryType.INCOME) "Income" else "Expense" },
                color = NavyMuted,
                fontSize = 13.sp,
            )
        }
        Text(
            text = (if (txn.type == EntryType.INCOME) "+" else "") + formatMoney(txn.amountCents),
            color = Navy,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun InitialBalanceDialog(
    current: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
) {
    var text by remember { mutableStateOf(if (current > 0) amountForInput(current) else "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Initial balance") },
        text = {
            Column {
                Text(
                    "Money already in the wallet before this ledger starts.",
                    color = NavyMuted,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d{0,12}([.,]\\d{0,2})?$"))) {
                            text = input
                        }
                    },
                    label = { Text("Amount (USh)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(parseAmountToCents(text) ?: 0L) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
