package dev.humphrey.pocketledger.ui.entry

import android.widget.Toast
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
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import java.time.LocalTime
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
    val context = LocalContext.current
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
    var timeMinutes by rememberSaveable(existing?.id) {
        mutableIntStateOf(
            existing?.timeMinutes?.takeIf { it > 0 } ?: (LocalTime.now().hour * 60 + LocalTime.now().minute)
        )
    }
    var recurring by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.recurring ?: false)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }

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
            repository.addTransaction(
                amountCents = cents,
                type = type,
                categoryId = chosen,
                note = note,
                epochDay = epochDay,
                timeMinutes = timeMinutes,
                recurring = recurring,
            )
        } else {
            repository.updateTransaction(
                existing.copy(
                    amountCents = cents,
                    type = type,
                    categoryId = chosen,
                    note = note.trim(),
                    epochDay = epochDay,
                    timeMinutes = timeMinutes,
                    recurring = recurring,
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
                            fontSize = 13.sp,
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
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FieldLabel("Pick a category")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Lavender)
                        .clickable { showCategoryPicker = true }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selected?.name ?: "Select",
                        color = if (selected == null) NavyMuted else Navy,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = Navy)
                }
                Spacer(Modifier.width(8.dp))
                AddCircle(onClick = onManageCategories, description = "New category")
                Spacer(Modifier.width(8.dp))
                AddCircle(onClick = onManageCategories, description = "New subcategory")
            }

            Spacer(Modifier.height(8.dp))
            FieldLabel("Description")
            TextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Type here…", color = NavyMuted) },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                trailingIcon = {
                    Row {
                        IconButton(onClick = { note = "" }) {
                            Icon(Icons.Default.ContentCut, contentDescription = "Clear", tint = Navy)
                        }
                        IconButton(
                            onClick = {
                                Toast.makeText(context, "Voice input isn't available yet", Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Voice", tint = Navy)
                        }
                    }
                },
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))
            FieldLabel("Amount")
            TextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(AmountPattern)) amountText = input
                },
                placeholder = { Text("0.0 (UGX)", color = NavyMuted) },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, color = Navy),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(8.dp),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            Toast.makeText(context, "Calculator isn't available yet", Toast.LENGTH_SHORT).show()
                        },
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = "Calculator", tint = Navy)
                    }
                },
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = recurring, onCheckedChange = { recurring = it })
                Text("This transaction is recurring", color = Navy, fontSize = 14.sp)
            }

            FieldLabel("Transaction date")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1.2f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Lavender)
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null, tint = NavyMuted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(dateLabel(LocalDate.ofEpochDay(epochDay)), color = Navy, fontSize = 14.sp)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Lavender)
                        .clickable { showTimePicker = true }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = NavyMuted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(timeLabel(timeMinutes), color = Navy, fontSize = 14.sp)
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clickable { showHelp = true },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(GreenAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("?", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text("Need help?", color = Navy, fontSize = 14.sp)
            }

            if (existing != null) {
                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = {
                        repository.deleteTransaction(existing.id)
                        onDone()
                    },
                ) {
                    Text("Delete transaction", color = PinkAccent, fontSize = 13.sp)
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
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(category.emoji, fontSize = 18.sp)
                            Text(
                                category.name,
                                color = Navy,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(start = 10.dp).weight(1f),
                            )
                            if (category.id == categoryId) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(18.dp))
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

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = timeMinutes / 60,
            initialMinute = timeMinutes % 60,
            is24Hour = false,
        )
        TimePickerDialog(
            title = { Text("Select time") },
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        timeMinutes = timeState.hour * 60 + timeState.minute
                        showTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
        ) {
            TimePicker(state = timeState)
        }
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text("Adding an expense") },
            text = {
                Text(
                    "Pick a category (optional — the first one is chosen for you), type what it was for, " +
                        "then the amount. SAVE stores it on this device only.",
                    color = Navy,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelp = false }) { Text("Got it") }
            },
        )
    }
}

@Composable
private fun AddCircle(onClick: () -> Unit, description: String) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Lavender)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Default.Add, contentDescription = description, tint = GreenAccent, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, color = Navy, fontSize = 15.sp, modifier = Modifier.padding(bottom = 4.dp))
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

private fun timeLabel(minutes: Int): String {
    val hour = (minutes / 60) % 24
    val minute = minutes % 60
    val suffix = if (hour < 12) "AM" else "PM"
    val display = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(java.util.Locale.US, "%d:%02d %s", display, minute, suffix)
}
