package dev.humphrey.pocketledger.ui.more

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerData
import dev.humphrey.pocketledger.ui.amountForInput
import dev.humphrey.pocketledger.ui.csvEscape
import dev.humphrey.pocketledger.ui.formatMoney
import dev.humphrey.pocketledger.ui.parseAmountToCents
import dev.humphrey.pocketledger.ui.theme.Lavender
import dev.humphrey.pocketledger.ui.theme.Navy
import dev.humphrey.pocketledger.ui.theme.NavyMuted
import dev.humphrey.pocketledger.ui.theme.Orange
import dev.humphrey.pocketledger.ui.theme.PinkAccent
import dev.humphrey.pocketledger.ui.theme.TrackGrey
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

@Composable
fun MoreTab(
    data: LedgerData,
    month: YearMonth,
    onClearAll: () -> Unit,
    onManageCategories: () -> Unit,
    onSetInitialBalance: (Long) -> Unit,
    onSetFontScale: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showInitial by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("More", color = Orange, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .border(1.dp, TrackGrey, RoundedCornerShape(12.dp)),
            ) {
                MenuRow(
                    icon = Icons.Default.Edit,
                    label = "Initial balance",
                    trailing = formatMoney(data.initialBalanceCents),
                ) { showInitial = true }
                Divider()
                MenuRow(
                    icon = Icons.Default.List,
                    label = "Manage categories",
                    trailing = "${data.categories.size}",
                    onClick = onManageCategories,
                )
                Divider()
                MenuRow(
                    icon = Icons.Default.Share,
                    label = "Export CSV",
                    onClick = { shareCsv(context, data) },
                )
                Divider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.FormatSize, contentDescription = null, tint = Navy, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(18.dp))
                    Text("Font size", color = Navy, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onSetFontScale(data.fontScale - 0.05f) }) {
                        Text("A−", color = Navy, fontSize = 15.sp)
                    }
                    Text(
                        "${(data.fontScale * 100).roundToInt()}%",
                        color = NavyMuted,
                        fontSize = 13.sp,
                    )
                    TextButton(onClick = { onSetFontScale(data.fontScale + 0.05f) }) {
                        Text("A+", color = Navy, fontSize = 15.sp)
                    }
                }
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .border(1.dp, TrackGrey, RoundedCornerShape(12.dp)),
            ) {
                MenuRow(
                    icon = Icons.Default.Delete,
                    label = "Delete all transactions",
                    tint = PinkAccent,
                    onClick = { confirmClear = true },
                )
            }
        }
        item {
            Column(Modifier.padding(top = 12.dp)) {
                Text(
                    "${data.transactions.size} transactions · ${month} · on this device only",
                    color = NavyMuted,
                    fontSize = 12.sp,
                )
                Text(
                    "Pocket Ledger 1.0 · offline, no ads, no accounts",
                    color = NavyMuted,
                    fontSize = 12.sp,
                )
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showInitial) {
        var text by remember {
            mutableStateOf(
                if (data.initialBalanceCents > 0) amountForInput(data.initialBalanceCents) else ""
            )
        }
        AlertDialog(
            onDismissRequest = { showInitial = false },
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
                TextButton(
                    onClick = {
                        onSetInitialBalance(parseAmountToCents(text) ?: 0L)
                        showInitial = false
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showInitial = false }) { Text("Cancel") } },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Delete all transactions?") },
            text = { Text("Every transaction and budget will be removed. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAll()
                        confirmClear = false
                    },
                ) { Text("Delete", color = PinkAccent) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    trailing: String? = null,
    tint: Color = Navy,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(18.dp))
        Text(label, color = tint, fontSize = 16.sp, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Text(trailing, color = NavyMuted, fontSize = 14.sp)
            Spacer(Modifier.width(6.dp))
        }
        Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = NavyMuted)
    }
}

@Composable
private fun Divider() {
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(TrackGrey))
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
