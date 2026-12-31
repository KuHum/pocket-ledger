package dev.humphrey.pocketledger.ui.settings

import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerData
import dev.humphrey.pocketledger.ui.csvEscape
import java.time.LocalDate

@Composable
fun SettingsTab(
    data: LedgerData,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                ),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("Your data", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    StatRow("Transactions", data.transactions.size.toString())
                    StatRow("Categories", data.categories.size.toString())
                    StatRow(
                        "Stored",
                        "On this device only",
                    )
                }
            }
        }
        item {
            Text(
                "Everything lives in a single file inside the app's private storage. " +
                    "Nothing is uploaded, and there are no ads or trackers.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Button(
                onClick = { shareCsv(context, data) },
                modifier = Modifier.fillMaxWidth(),
                enabled = data.transactions.isNotEmpty(),
            ) { Text("Export CSV") }
        }
        item {
            OutlinedButton(
                onClick = { confirmClear = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Clear all data", color = MaterialTheme.colorScheme.error) }
        }
        item {
            Column(Modifier.padding(top = 24.dp)) {
                Text(
                    "Pocket Ledger 1.0",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    "An offline budget tracker. No accounts, no ads.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all data?") },
            text = { Text("Every transaction and budget will be deleted. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAll()
                        confirmClear = false
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun shareCsv(context: android.content.Context, data: LedgerData) {
    val csv = buildString {
        appendLine("date,type,category,note,amount")
        data.transactions
            .sortedWith(compareBy({ it.epochDay }, { it.createdAt }))
            .forEach { txn ->
                val category = data.category(txn.categoryId)?.name ?: "Unknown"
                val type = if (txn.type == EntryType.INCOME) "income" else "expense"
                val amount = "%.2f".format(txn.amountCents / 100.0)
                appendLine(
                    listOf(
                        LocalDate.ofEpochDay(txn.epochDay).toString(),
                        type,
                        csvEscape(category),
                        csvEscape(txn.note),
                        amount,
                    ).joinToString(",")
                )
            }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, "Pocket Ledger export")
        putExtra(Intent.EXTRA_TEXT, csv)
    }
    context.startActivity(Intent.createChooser(intent, "Export CSV"))
}
