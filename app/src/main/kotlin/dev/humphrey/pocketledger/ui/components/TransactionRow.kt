package dev.humphrey.pocketledger.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.humphrey.pocketledger.data.Category
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.Transaction
import dev.humphrey.pocketledger.ui.formatMoney
import dev.humphrey.pocketledger.ui.theme.Navy
import dev.humphrey.pocketledger.ui.theme.NavyMuted

/** One transaction, styled like the reference planner's list rows. */
@Composable
fun TransactionRow(
    txn: Transaction,
    category: Category?,
    onClick: () -> Unit,
) {
    val resolved = category ?: Category(0, "Unknown", "\u2753", 0xFF78909C, txn.type)
    val accent = Color(resolved.color.toInt())
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
