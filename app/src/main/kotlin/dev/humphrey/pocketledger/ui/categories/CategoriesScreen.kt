package dev.humphrey.pocketledger.ui.categories

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.humphrey.pocketledger.data.Category
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerRepository
import dev.humphrey.pocketledger.ui.components.OrangeTopBar
import dev.humphrey.pocketledger.ui.theme.GreenAccent
import dev.humphrey.pocketledger.ui.theme.Lavender
import dev.humphrey.pocketledger.ui.theme.Navy
import dev.humphrey.pocketledger.ui.theme.Orange

private val EmojiChoices = listOf(
    "\uD83C\uDF54", "\uD83D\uDED2", "\uD83D\uDE8C", "\uD83C\uDFE0", "\uD83E\uDDFE",
    "\uD83D\uDECD\uFE0F", "\uD83D\uDC8A", "\uD83C\uDFAC", "\uD83D\uDCDA", "\uD83D\uDCE6",
    "\u2615", "\uD83C\uDF7A", "\u2708\uFE0F", "\uD83C\uDFAE", "\uD83D\uDC3E",
    "\uD83D\uDC76", "\uD83D\uDE97", "\u26FD", "\uD83D\uDCA1", "\uD83D\uDCF1",
    "\uD83C\uDFCB\uFE0F", "\uD83C\uDF93", "\uD83D\uDCB8", "\uD83D\uDCB0",
    "\uD83C\uDFE6", "\uD83D\uDCBC", "\uD83C\uDF81", "\u21A9\uFE0F",
)

private val ColorChoices = listOf(
    0xFFEF5350, 0xFFFF7043, 0xFFFFA726, 0xFFFFCA28, 0xFF9CCC65, 0xFF66BB6A,
    0xFF26A69A, 0xFF29B6F6, 0xFF42A5F5, 0xFF5C6BC0, 0xFF7E57C2, 0xFFAB47BC,
    0xFFEC407A, 0xFF8D6E63, 0xFF78909C,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    repository: LedgerRepository,
    onDone: () -> Unit,
) {
    val data by repository.data.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Category?>(null) }
    var creating by remember { mutableStateOf(false) }

    val expense = data.categories.filter { it.type == EntryType.EXPENSE }
    val income = data.categories.filter { it.type == EntryType.INCOME }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.White,
        topBar = { OrangeTopBar(title = "Categories", onBack = onDone) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { creating = true },
                containerColor = GreenAccent,
                contentColor = androidx.compose.ui.graphics.Color.White,
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add category")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SectionHeader("Expense categories") }
            items(expense, key = { it.id }) { category ->
                CategoryRow(category, onClick = { editing = category })
            }
            item {
                Column {
                    Spacer(Modifier.height(8.dp))
                    SectionHeader("Income categories")
                }
            }
            items(income, key = { it.id }) { category ->
                CategoryRow(category, onClick = { editing = category })
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (creating || editing != null) {
        val initial = editing
        CategoryDialog(
            initial = initial,
            usedCount = initial?.let { repository.transactionCountFor(it.id) } ?: 0,
            onDismiss = {
                creating = false
                editing = null
            },
            onSave = { name, emoji, color, type ->
                if (initial == null) {
                    repository.addCategory(name, emoji, color, type)
                    true
                } else {
                    repository.updateCategory(
                        initial.copy(name = name.trim(), emoji = emoji, color = color, type = type)
                    )
                }
            },
            onDelete = initial?.let { category ->
                { repository.deleteCategory(category.id) }
            },
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = Navy,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    )
}

@Composable
private fun CategoryRow(category: Category, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        color = Lavender,
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(category.color.toInt()).copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) { Text(category.emoji, fontSize = 20.sp) }
            Text(
                text = category.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(start = 12.dp).weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Edit",
                style = MaterialTheme.typography.labelMedium,
                color = Orange,
            )
        }
    }
}

@Composable
private fun CategoryDialog(
    initial: Category?,
    usedCount: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, emoji: String, color: Long, type: EntryType) -> Boolean,
    onDelete: (() -> Boolean)?,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var emoji by remember { mutableStateOf(initial?.emoji ?: EmojiChoices.first()) }
    var color by remember { mutableStateOf(initial?.color ?: ColorChoices.first()) }
    var type by remember { mutableStateOf(initial?.type ?: EntryType.EXPENSE) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val typeLocked = usedCount > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New category" else "Edit category") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(24) },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Icon", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EmojiChoices) { choice ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (choice == emoji) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable { emoji = choice },
                            contentAlignment = Alignment.Center,
                        ) { Text(choice, fontSize = 20.sp) }
                    }
                }

                Text("Colour", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ColorChoices) { choice ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(choice.toInt()))
                                .then(
                                    if (choice == color) {
                                        Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else Modifier
                                )
                                .clickable { color = choice },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == EntryType.EXPENSE,
                        onClick = { if (!typeLocked) type = EntryType.EXPENSE },
                        enabled = !typeLocked,
                        label = { Text("Expense") },
                    )
                    FilterChip(
                        selected = type == EntryType.INCOME,
                        onClick = { if (!typeLocked) type = EntryType.INCOME },
                        enabled = !typeLocked,
                        label = { Text("Income") },
                    )
                }
                if (typeLocked) {
                    Text(
                        "Used by $usedCount transaction${if (usedCount == 1) "" else "s"}, so its type can't change.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                if (onDelete != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Delete category", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isBlank()) {
                        error = "Give the category a name."
                    } else if (onSave(name, emoji, color, type)) {
                        onDismiss()
                    } else {
                        error = "Couldn't save: the category is in use."
                    }
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete \"${initial?.name}\"?") },
            text = {
                Text(
                    if (usedCount > 0) {
                        "This category is used by $usedCount transaction${if (usedCount == 1) "" else "s"}. " +
                            "Delete or re-categorise them first."
                    } else {
                        "Any budget set for it will be removed too."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (onDelete()) {
                            confirmDelete = false
                            onDismiss()
                        } else {
                            confirmDelete = false
                            error = "Can't delete a category that has transactions."
                        }
                    },
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}
