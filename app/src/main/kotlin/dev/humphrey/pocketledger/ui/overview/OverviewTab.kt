package dev.humphrey.pocketledger.ui.overview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.humphrey.pocketledger.data.Category
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerData
import dev.humphrey.pocketledger.ui.amountForInput
import dev.humphrey.pocketledger.ui.formatMoney
import dev.humphrey.pocketledger.ui.formatPercent
import dev.humphrey.pocketledger.ui.parseAmountToCents
import dev.humphrey.pocketledger.ui.theme.DangerRed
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
import dev.humphrey.pocketledger.ui.theme.WarningYellow
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun OverviewTab(
    data: LedgerData,
    month: YearMonth,
    query: String,
    onAdd: (EntryType) -> Unit,
    onOpenTransactions: () -> Unit,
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
    var onlyActive by rememberSaveable { mutableStateOf(true) }
    var showIncome by rememberSaveable { mutableStateOf(true) }
    var showExpense by rememberSaveable { mutableStateOf(true) }
    var editingInitial by remember { mutableStateOf(false) }

    val incomeByCategory = remember(monthEntries, data.categories, query, sortDescending) {
        monthEntries
            .filter { it.type == EntryType.INCOME }
            .groupBy { it.categoryId }
            .mapNotNull { (id, entries) ->
                val category = data.category(id) ?: return@mapNotNull null
                if (query.isNotBlank() && !category.name.contains(query, ignoreCase = true)) {
                    return@mapNotNull null
                }
                category to entries.sumOf { it.amountCents }
            }
            .let { list -> if (sortDescending) list.sortedByDescending { it.second } else list.sortedBy { it.second } }
    }

    val expenseBlocks = remember(monthEntries, data.categories, data.budgets, query, sortDescending, onlyActive) {
        data.categories
            .filter { it.type == EntryType.EXPENSE }
            .mapNotNull { category ->
                val spent = monthEntries
                    .filter { it.categoryId == category.id && it.type == EntryType.EXPENSE }
                    .sumOf { it.amountCents }
                val planned = data.budgetFor(category.id, monthKey)?.limitCents ?: 0L
                if (query.isNotBlank() && !category.name.contains(query, ignoreCase = true)) {
                    return@mapNotNull null
                }
                if (onlyActive && spent == 0L && planned == 0L) return@mapNotNull null
                Triple(category, spent, planned)
            }
            .let { list ->
                if (sortDescending) list.sortedByDescending { it.third } else list.sortedBy { it.third }
            }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { InitialBalanceStrip(initial) { editingInitial = true } }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Gauge(
                    label = "Saving",
                    value = (if (saving >= 0) "+" else "−") + formatMoney(abs(saving)),
                    fraction = if (netDisposable > 0) saving.toDouble() / netDisposable else 0.0,
                    color = GreenAccent,
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.width(1.dp).height(140.dp).background(TrackGrey))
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
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatCard("Income spent", formatPercent(incomeSpent), GreenBorder, GreenTint, Modifier.weight(1f))
                    StatCard("Remaining to spend", formatMoney(remaining), PinkBorder, PinkTint, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatCard("Net Disposable Income", formatMoney(netDisposable), GreenBorder, GreenTint, Modifier.weight(1f))
                    StatCard("Provisional balance", formatMoney(provisional), PinkBorder, PinkTint, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatCard("Total Expenditure", formatMoney(expense), GreenBorder, GreenTint, Modifier.weight(1f))
                    StatCard("Total budgeted", formatMoney(budgeted), PinkBorder, PinkTint, Modifier.weight(1f))
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SquareAction(Icons.Default.SwapVert) { sortDescending = !sortDescending }
                SquareAction(Icons.Default.UnfoldLess) {
                    val next = !(showIncome && showExpense)
                    showIncome = next
                    showExpense = next
                }
                OutlinedButton(
                    onClick = { filter = (filter + 1) % 3 },
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    border = BorderStroke(1.dp, Navy.copy(alpha = 0.35f)),
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = Navy, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = when (filter) {
                            1 -> "Expenses"
                            2 -> "Income"
                            else -> "Filter"
                        },
                        color = Navy,
                        fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.weight(1f))
                SquareAction(
                    Icons.Outlined.Sell,
                    tint = if (onlyActive) GreenAccent else Navy,
                    background = if (onlyActive) GreenTint else Lavender,
                ) { onlyActive = !onlyActive }
            }
        }

        if (filter != 1) {
            item {
                SectionHeader(
                    title = "Net Disposable Income",
                    total = income,
                    expanded = showIncome,
                    onToggle = { showIncome = !showIncome },
                    onAdd = { onAdd(EntryType.INCOME) },
                )
            }
            if (showIncome) {
                if (incomeByCategory.isEmpty()) {
                    item {
                        Text(
                            "No income this month",
                            color = NavyMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        )
                    }
                } else {
                    items(incomeByCategory, key = { it.first.id }) { (category, amount) ->
                        IncomeRow(category, amount, onClick = onOpenTransactions)
                    }
                }
            }
        }

        if (filter != 2) {
            item {
                SectionHeader(
                    title = "Total Expenditure",
                    total = expense,
                    expanded = showExpense,
                    onToggle = { showExpense = !showExpense },
                    onAdd = { onAdd(EntryType.EXPENSE) },
                )
            }
            if (showExpense) {
                if (expenseBlocks.isEmpty()) {
                    item {
                        Text(
                            "No budgeted or spent categories this month",
                            color = NavyMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        )
                    }
                } else {
                    items(expenseBlocks, key = { it.first.id }) { (category, spent, planned) ->
                        BudgetBlock(
                            category = category,
                            spent = spent,
                            planned = planned,
                            onAdd = { onAdd(EntryType.EXPENSE) },
                            onOpen = onOpenTransactions,
                        )
                    }
                }
            }
        }

        item {
            TextButton(onClick = onOpenTransactions, modifier = Modifier.fillMaxWidth()) {
                Text("View all transactions", color = Orange, fontSize = 12.sp)
            }
        }
        item { Spacer(Modifier.height(64.dp)) }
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
            .clip(RoundedCornerShape(5.dp))
            .border(1.dp, GreenBorder, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Initial balance", color = NavyMuted, fontSize = 13.sp)
        Spacer(Modifier.width(12.dp))
        Text(formatMoney(initial), color = Navy, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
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
            Canvas(modifier = Modifier.size(132.dp)) {
                val stroke = 12.dp.toPx()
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
                Text(label, color = Navy, fontSize = 9.sp)
                Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
            .clip(RoundedCornerShape(5.dp))
            .background(tint)
            .border(1.dp, border, RoundedCornerShape(5.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
    ) {
        Text(
            label,
            color = NavyMuted,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(value, color = Navy, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun SquareAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = Navy,
    background: Color = Lavender,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun SectionHeader(
    title: String,
    total: Long,
    expanded: Boolean,
    onToggle: () -> Unit,
    onAdd: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Lavender)
            .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = Orange,
            modifier = Modifier.size(18.dp).clickable(onClick = onToggle),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Orange, fontSize = 10.sp)
            Text(formatMoney(total), color = Orange, fontSize = 12.sp)
        }
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(5.dp))
                .border(1.5.dp, GreenAccent, RoundedCornerShape(5.dp))
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add", tint = GreenAccent, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun IncomeRow(category: Category, amount: Long, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(category.color.toInt())),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                category.name.take(1).uppercase(),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(category.name, color = Navy, fontSize = 13.sp)
            Text("Income", color = NavyMuted, fontSize = 10.sp)
        }
        Text(formatMoney(amount), color = Navy, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BudgetBlock(
    category: Category,
    spent: Long,
    planned: Long,
    onAdd: () -> Unit,
    onOpen: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 6.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                category.name,
                color = Navy,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .border(1.5.dp, GreenAccent, RoundedCornerShape(5.dp))
                    .clickable(onClick = onAdd),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add", tint = GreenAccent, modifier = Modifier.size(15.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MiniStat("Budget Spent", formatMoney(spent))
            MiniStat("Budget Planned", formatMoney(planned), bold = true)
            MiniStat("Remaining", formatMoney(planned - spent))
        }
        Spacer(Modifier.height(7.dp))
        if (planned > 0) {
            BudgetBar(spent = spent, planned = planned)
        } else {
            Text(
                "No budget set — add one in Budgets",
                color = NavyMuted,
                fontSize = 10.sp,
                modifier = Modifier.padding(vertical = 2.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(TrackGrey))
    }
}

@Composable
private fun MiniStat(label: String, value: String, bold: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = NavyMuted, fontSize = 9.sp)
        Text(
            value,
            color = Navy,
            fontSize = 12.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun BudgetBar(spent: Long, planned: Long) {
    val fraction = if (planned > 0) spent.toDouble() / planned else 0.0
    val color = when {
        fraction > 1.0 -> DangerRed
        fraction >= 0.999 -> WarningYellow
        else -> GreenAccent
    }
    val textColor = if (fraction > 1.0) Color.White else Navy
    val percent = fraction * 100.0
    val label = if (abs(percent - percent.roundToInt()) < 0.005) {
        "${percent.roundToInt()} %"
    } else {
        String.format(java.util.Locale.US, "%.2f %%", percent)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .background(TrackGrey, RoundedCornerShape(6.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0.0, 1.0).toFloat())
                .height(12.dp)
                .background(color, RoundedCornerShape(6.dp)),
        )
        Text(
            text = label,
            color = textColor,
            style = TextStyle(
                fontSize = 8.sp,
                lineHeight = 8.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            modifier = Modifier.align(Alignment.Center),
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
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(10.dp))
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
