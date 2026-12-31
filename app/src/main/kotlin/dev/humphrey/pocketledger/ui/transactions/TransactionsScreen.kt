package dev.humphrey.pocketledger.ui.transactions

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerRepository
import dev.humphrey.pocketledger.ui.components.OrangeTopBar
import dev.humphrey.pocketledger.ui.components.TransactionRow
import dev.humphrey.pocketledger.ui.dayLabel
import dev.humphrey.pocketledger.ui.formatMoney
import dev.humphrey.pocketledger.ui.theme.Lavender
import dev.humphrey.pocketledger.ui.theme.Navy
import dev.humphrey.pocketledger.ui.theme.NavyMuted
import dev.humphrey.pocketledger.ui.theme.Orange

@Composable
fun TransactionsScreen(
    repository: LedgerRepository,
    onEdit: (Long) -> Unit,
    onAdd: (EntryType) -> Unit,
    onBack: () -> Unit,
) {
    val data by repository.data.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }

    val visible = remember(data.transactions, query) {
        data.transactions
            .filter { txn ->
                if (query.isBlank()) true
                else {
                    val category = data.category(txn.categoryId)?.name.orEmpty()
                    category.contains(query, ignoreCase = true) ||
                        txn.note.contains(query, ignoreCase = true) ||
                        formatMoney(txn.amountCents).contains(query, ignoreCase = true)
                }
            }
            .sortedWith(compareByDescending<dev.humphrey.pocketledger.data.Transaction> { it.epochDay }.thenByDescending { it.createdAt })
    }
    val grouped = remember(visible) { visible.groupBy { it.epochDay } }

    Scaffold(
        containerColor = Color.White,
        topBar = { OrangeTopBar(title = "Transactions", onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = { onAdd(EntryType.EXPENSE) }, containerColor = Orange) {
                Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White)
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search category, note or amount", color = NavyMuted) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Lavender,
                    unfocusedContainerColor = Lavender,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = Navy,
                    unfocusedTextColor = Navy,
                ),
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )

            if (grouped.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No transactions found", color = NavyMuted)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    grouped.forEach { (day, entries) ->
                        item(key = "day-$day") {
                            DayHeader(day, entries)
                        }
                        items(entries, key = { it.id }) { txn ->
                            TransactionRow(
                                txn = txn,
                                category = data.category(txn.categoryId),
                                onClick = { onEdit(txn.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHeader(epochDay: Long, entries: List<dev.humphrey.pocketledger.data.Transaction>) {
    val total = entries.sumOf { if (it.type == EntryType.INCOME) it.amountCents else -it.amountCents }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Lavender)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(dayLabel(epochDay), color = Orange, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(formatMoney(total), color = Orange, fontSize = 14.sp)
    }
    Spacer(Modifier.height(2.dp))
}
