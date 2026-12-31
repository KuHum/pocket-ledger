package dev.humphrey.pocketledger.ui.budgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.humphrey.pocketledger.data.Category
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerData
import dev.humphrey.pocketledger.ui.amountForInput
import dev.humphrey.pocketledger.ui.formatMoney
import dev.humphrey.pocketledger.ui.monthLabel
import dev.humphrey.pocketledger.ui.parseAmountToCents
import java.time.YearMonth

@Composable
fun BudgetsTab(
    data: LedgerData,
    month: YearMonth,
    onSetBudget: (Long, Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val monthKey = month.toString()
    val categories = data.categories.filter { it.type == EntryType.EXPENSE }
    val spent = remember(data.transactions, month) {
        data.transactionsIn(month)
            .filter { it.type == EntryType.EXPENSE }
            .groupBy { it.categoryId }
            .mapValues { (_, entries) -> entries.sumOf { it.amountCents } }
    }
    val totalBudget = categories.sumOf { data.budgetFor(it.id, monthKey)?.limitCents ?: 0L }
    val totalSpent = spent.values.sum()
    var editing by remember { mutableStateOf<Category?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(Modifier.padding(bottom = 4.dp)) {
                Text(monthLabel(month), style = MaterialTheme.typography.titleMedium)
                Text(
                    "Monthly limits",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { OverallCard(totalSpent, totalBudget) }
        items(categories, key = { it.id }) { category ->
            BudgetRow(
                category = category,
                spentCents = spent[category.id] ?: 0L,
                limitCents = data.budgetFor(category.id, monthKey)?.limitCents,
                onClick = { editing = category },
            )
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    editing?.let { category ->
        BudgetDialog(
            category = category,
            currentLimit = data.budgetFor(category.id, monthKey)?.limitCents,
            onDismiss = { editing = null },
            onSave = { limit ->
                onSetBudget(category.id, limit)
                editing = null
            },
        )
    }
}

@Composable
private fun OverallCard(spent: Long, budget: Long) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Spent this month", style = MaterialTheme.typography.labelLarge)
            Text(
                formatMoney(spent),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (budget > 0) {
                LinearProgressIndicator(
                    progress = { (spent.toFloat() / budget.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(8.dp),
                )
                Text(
                    text = if (spent > budget) {
                        "Over by ${formatMoney(spent - budget)} of ${formatMoney(budget)}"
                    } else {
                        "${formatMoney(budget - spent)} left of ${formatMoney(budget)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (spent > budget) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                Text(
                    "Set limits per category below",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun BudgetRow(
    category: Category,
    spentCents: Long,
    limitCents: Long?,
    onClick: () -> Unit,
) {
    val over = limitCents != null && spentCents > limitCents
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        ),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(category.emoji, fontSize = 18.sp)
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 10.dp).weight(1f),
                )
                Text(
                    text = if (limitCents != null) {
                        "${formatMoney(spentCents)} / ${formatMoney(limitCents)}"
                    } else {
                        formatMoney(spentCents)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (over) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (limitCents != null && limitCents > 0) {
                LinearProgressIndicator(
                    progress = { (spentCents.toFloat() / limitCents.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(6.dp),
                )
            } else {
                Text(
                    "No limit set — tap to add one",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun BudgetDialog(
    category: Category,
    currentLimit: Long?,
    onDismiss: () -> Unit,
    onSave: (Long?) -> Unit,
) {
    var text by remember { mutableStateOf(currentLimit?.let(::amountForInput) ?: "") }
    val parsed = parseAmountToCents(text)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${category.emoji}  ${category.name}") },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d{0,9}([.,]\\d{0,2})?$"))) {
                            text = input
                        }
                    },
                    label = { Text("Monthly limit") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                if (currentLimit != null) {
                    TextButton(onClick = { onSave(null) }) { Text("Remove limit") }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(parsed) },
                enabled = parsed != null && parsed > 0,
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
