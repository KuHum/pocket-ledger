package dev.humphrey.pocketledger.ui.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerRepository
import dev.humphrey.pocketledger.ui.amountForInput
import dev.humphrey.pocketledger.ui.currencySymbol
import dev.humphrey.pocketledger.ui.dateLabel
import dev.humphrey.pocketledger.ui.parseAmountToCents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val AmountPattern = Regex("^\\d{0,9}([.,]\\d{0,2})?$")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(
    repository: LedgerRepository,
    transactionId: Long?,
    onDone: () -> Unit,
) {
    val data by repository.data.collectAsStateWithLifecycle()
    val existing = remember(data.transactions, transactionId) {
        transactionId?.let { id -> data.transactions.firstOrNull { it.id == id } }
    }

    var type by remember(existing?.id) {
        mutableStateOf(existing?.type ?: EntryType.EXPENSE)
    }
    var amountText by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.let { amountForInput(it.amountCents) } ?: "")
    }
    var categoryId by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.categoryId)
    }
    var note by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.note ?: "")
    }
    var epochDay by rememberSaveable(existing?.id) {
        mutableLongStateOf(existing?.epochDay ?: LocalDate.now().toEpochDay())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val categories = remember(data.categories, type) {
        data.categories.filter { it.type == type }
    }
    val amountCents = parseAmountToCents(amountText)
    val canSave = amountCents != null && amountCents > 0 && categoryId != null

    LaunchedEffect(type, categories) {
        if (categories.none { it.id == categoryId }) {
            categoryId = categories.firstOrNull()?.id
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (existing == null) "New transaction" else "Edit transaction") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel")
                    }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(AmountPattern)) amountText = input
                },
                label = { Text("Amount") },
                prefix = { Text(currencySymbol()) },
                textStyle = MaterialTheme.typography.headlineMedium,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = type == EntryType.EXPENSE,
                    onClick = { type = EntryType.EXPENSE },
                    label = { Text("Expense") },
                )
                FilterChip(
                    selected = type == EntryType.INCOME,
                    onClick = { type = EntryType.INCOME },
                    label = { Text("Income") },
                )
            }

            Text("Category", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, key = { it.id }) { category ->
                    FilterChip(
                        selected = categoryId == category.id,
                        onClick = { categoryId = category.id },
                        label = { Text("${category.emoji} ${category.name}") },
                    )
                }
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.DateRange, contentDescription = null)
                Text(
                    dateLabel(LocalDate.ofEpochDay(epochDay)),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
            )

            Button(
                onClick = {
                    val cents = amountCents ?: return@Button
                    val selected = categoryId ?: return@Button
                    if (existing == null) {
                        repository.addTransaction(cents, type, selected, note, epochDay)
                    } else {
                        repository.updateTransaction(
                            existing.copy(
                                amountCents = cents,
                                type = type,
                                categoryId = selected,
                                note = note.trim(),
                                epochDay = epochDay,
                            )
                        )
                    }
                    onDone()
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (existing == null) "Add transaction" else "Save changes") }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(epochDay)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            epochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete transaction?") },
            text = { Text("This entry will be removed from your ledger.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        existing?.let { repository.deleteTransaction(it.id) }
                        confirmDelete = false
                        onDone()
                    }
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}
