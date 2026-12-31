package dev.humphrey.pocketledger.ui.budget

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.humphrey.pocketledger.ui.amountForInput
import dev.humphrey.pocketledger.ui.components.OrangeTopBar
import dev.humphrey.pocketledger.ui.parseAmountToCents
import dev.humphrey.pocketledger.ui.theme.Lavender
import dev.humphrey.pocketledger.ui.theme.Navy
import dev.humphrey.pocketledger.ui.theme.NavyMuted
import dev.humphrey.pocketledger.ui.theme.Orange
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val NextBlue = Color(0xFF2196F3)

/** Mirrors the reference app's "New budget" step: dates, opening balance, next. */
@Composable
fun NewBudgetScreen(
    initialBalance: Long,
    onBack: () -> Unit,
    onNext: (Long) -> Unit,
) {
    val month = YearMonth.now()
    val dateFormat = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    var text by remember {
        mutableStateOf(if (initialBalance > 0) amountForInput(initialBalance) else "")
    }
    var advanced by remember { mutableStateOf(false) }
    val parsed = parseAmountToCents(text) ?: 0L

    Scaffold(
        containerColor = Color.White,
        topBar = {
            OrangeTopBar(
                title = "New budget",
                onBack = onBack,
                actions = {
                    TextButton(onClick = { onNext(parsed) }) {
                        Text("NEXT", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
        ) {
            FieldLabel("Start date")
            ReadOnlyField(month.atDay(1).format(dateFormat))
            Spacer(Modifier.height(14.dp))

            FieldLabel("End date")
            ReadOnlyField(month.atEndOfMonth().format(dateFormat))
            Spacer(Modifier.height(14.dp))

            FieldLabel("Initial balance")
            TextField(
                value = text,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d{0,12}([.,]\\d{0,2})?$"))) {
                        text = input
                    }
                },
                placeholder = { Text("0.0", color = NavyMuted) },
                trailingIcon = {
                    Icon(Icons.Default.Calculate, contentDescription = null, tint = Navy)
                },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Lavender,
                    unfocusedContainerColor = Lavender,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = Navy,
                    unfocusedTextColor = Navy,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clickable { advanced = !advanced },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).height(1.dp).background(Navy.copy(alpha = 0.3f)))
                Spacer(Modifier.width(10.dp))
                Text("Advanced", color = NavyMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Icon(
                    if (advanced) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = NavyMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (advanced) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Pocket Ledger budgets run for a calendar month: the 1st to the last day. " +
                        "Set per-category limits in Budgets after this step.",
                    color = NavyMuted,
                    fontSize = 12.sp,
                )
            }

            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Row(
                    modifier = Modifier
                        .background(NextBlue, RoundedCornerShape(6.dp))
                        .clickable { onNext(parsed) }
                        .padding(horizontal = 26.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("NEXT", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Text("›", color = Color.White, fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, color = Navy, fontSize = 16.sp, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun ReadOnlyField(value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Lavender, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.DateRange, contentDescription = null, tint = NavyMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(value, color = Navy, fontSize = 15.sp)
    }
}
