package dev.humphrey.pocketledger.ui.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.humphrey.pocketledger.data.Category
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerRepository
import dev.humphrey.pocketledger.ui.amountForInput
import dev.humphrey.pocketledger.ui.components.OrangeTopBar
import dev.humphrey.pocketledger.ui.dateLabel
import dev.humphrey.pocketledger.ui.parseAmountToCents
import dev.humphrey.pocketledger.ui.theme.GreenAccent
import dev.humphrey.pocketledger.ui.theme.Lavender
import dev.humphrey.pocketledger.ui.theme.Navy
import dev.humphrey.pocketledger.ui.theme.NavyMuted
import dev.humphrey.pocketledger.ui.theme.PinkAccent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val AmountPattern = Regex("^\\d{0,12}([.,]\\d{0,2})?$")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(
    repository: LedgerRepository,
    transactionId: Long?,
    initialType: EntryType? = null,
    onManageCategories: () -> Unit = {},
    onDone: () -> Unit,
) {
    val data by repository.data.collectAsStateWithLifecycle()
    val existing = remember(data.transactions, transactionId) {
        transactionId?.let { id -> data.transactions.firstOrNull { it.id == id } }
    }

    var type by remember(existing?.id) {
        mutableStateOf(existing?.type ?: initialType ?: EntryType.EXPENSE)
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
    var showCategoryPicker by remember { mutableStateOf(false) }

    val categories = remember(data.categories, type) {
        data.categories.filter { it.type == type }
    }
    val selected = categories.firstOrNull { it.id == categoryId }
    val amountCents = parseAmountToCents(amountText)
    val canSave = amountCents != null && amountCents > 0 && categoryId != null

    LaunchedEffect(type, categories) {
        if (categories.none { it.id == categoryId }) {
            categoryId = categories.firstOrNull()?.id
        }
    }

    fun save() {
        val cents = amountCents ?: return
        val chosen = categoryId ?: return
        if (existing == null) {
            repository.addTransaction(cents, type, chosen, note, epochDay)
        } else {
            repository.updateTransaction(
                existing.copy(
                    amountCents = cents,
                    type = type,
                    categoryId = chosen,
                    note = note.trim(),
                    epochDay = epochDay,
                )
            )
        }
        onDone()
    }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            OrangeTopBar(
                title = when {
                    existing != null -> "Edit ${if (type == EntryType.INCOME) "Income" else "Expense"}"
                    type == EntryType.INCOME -> "Add Income"
                    else -> "Add Expense"
                },
                onBack = onDone,
                actions = {
                    TextButton(onClick = { save() }, enabled = canSave) {
                        Text(
                            "SAVE",
                            color = if (canSave) Color.White else Color.White.copy(alpha = 0.5f),
                            fontWeight = FontWeight.SemiBold,
                        )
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FieldLabel("Pick a category")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Lavender)
                        .clickable { showCategoryPicker = true }
                        .padding(horizontal = 14.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selected?.let { "${it.emoji}  ${it.name}" } ?: "Select",
                        color = if (selected == null) NavyMuted else Navy,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = Navy)
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Lavender)
                        .clickable(onClick = onManageCategories),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New category", tint = GreenAccent)
                }
            }

            Spacer(Modifier.height(6.dp))
            FieldLabel("Description")
            TextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Type here…", color = NavyMuted) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(6.dp))
            FieldLabel("Amount")
            TextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(AmountPattern)) amountText = input
                },
                placeholder = { Text("0.0 (UGX)", color = NavyMuted) },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 20.sp, color = Navy),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(10.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(6.dp))
            FieldLabel("Transaction date")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Lavender)
                    .clickable { showDatePicker = true }
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.DateRange, contentDescription = null, tint = NavyMuted)
                Spacer(Modifier.width(12.dp))
                Text(dateLabel(LocalDate.ofEpochDay(epochDay)), color = Navy, fontSize = 16.sp)
            }

            if (existing != null) {
                Spacer(Modifier.height(16.dp))
                TextButton(
                    onClick = {
                        repository.deleteTransaction(existing.id)
                        onDone()
                    },
                ) {
                    Text("Delete transaction", color = PinkAccent)
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCategoryPicker) {
        AlertDialog(
            onDismissRequest = { showCategoryPicker = false },
            title = { Text("Pick a category") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    categories.forEach { category ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    categoryId = category.id
                                    showCategoryPicker = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(category.emoji, fontSize = 20.sp)
                            Text(
                                category.name,
                                color = Navy,
                                fontSize = 16.sp,
                                modifier = Modifier.padding(start = 12.dp).weight(1f),
                            )
                            if (category.id == categoryId) {
                                Text("Selected", color = GreenAccent, fontSize = 13.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryPicker = false }) { Text("Close") }
            },
        )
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
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, color = Navy, fontSize = 16.sp, modifier = Modifier.padding(bottom = 4.dp))
}

@Composable
private fun fieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Lavender,
    unfocusedContainerColor = Lavender,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    cursorColor = Navy,
    focusedTextColor = Navy,
    unfocusedTextColor = Navy,
)
