package dev.humphrey.pocketledger.data

import java.io.File
import java.time.YearMonth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/**
 * Single source of truth for the ledger.
 *
 * The whole ledger is small (a personal budget rarely exceeds a few thousand
 * entries), so it is held in memory and written to a single JSON document.
 * Writes go through a temp file and a rename so a crash mid-save cannot leave
 * a half-written ledger behind.
 */
class LedgerRepository(
    private val file: File,
    private val scope: CoroutineScope,
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val writeLock = Mutex()

    private val _data = MutableStateFlow(LedgerData())
    val data: StateFlow<LedgerData> = _data.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) {
            val loaded = runCatching { read() }.getOrNull()
            _data.value = loaded ?: LedgerData(categories = defaultCategories())
            _ready.value = true
            if (loaded == null) persist(_data.value)
        }
    }

    private fun read(): LedgerData? {
        if (!file.exists()) return null
        return json.decodeFromString(LedgerData.serializer(), file.readText())
    }

    private fun persist(data: LedgerData) {
        _data.value = data
        scope.launch(Dispatchers.IO) {
            writeLock.withLock {
                file.parentFile?.mkdirs()
                val tmp = File(file.parentFile, "${file.name}.tmp")
                tmp.writeText(json.encodeToString(LedgerData.serializer(), data))
                if (!tmp.renameTo(file)) {
                    file.delete()
                    tmp.renameTo(file)
                }
            }
        }
    }

    fun addTransaction(
        amountCents: Long,
        type: EntryType,
        categoryId: Long,
        note: String,
        epochDay: Long,
        timeMinutes: Int = 0,
        recurring: Boolean = false,
    ) {
        val data = _data.value
        val txn = Transaction(
            id = data.nextId,
            amountCents = amountCents,
            type = type,
            categoryId = categoryId,
            note = note.trim(),
            epochDay = epochDay,
            timeMinutes = timeMinutes,
            recurring = recurring,
        )
        persist(data.copy(transactions = data.transactions + txn, nextId = data.nextId + 1))
    }

    fun updateTransaction(txn: Transaction) {
        val data = _data.value
        persist(
            data.copy(transactions = data.transactions.map { if (it.id == txn.id) txn else it })
        )
    }

    fun deleteTransaction(id: Long) {
        val data = _data.value
        persist(data.copy(transactions = data.transactions.filterNot { it.id == id }))
    }

    fun setBudget(categoryId: Long, monthKey: String, limitCents: Long?) {
        val data = _data.value
        val without = data.budgets.filterNot {
            it.categoryId == categoryId && it.monthKey == monthKey
        }
        val updated = if (limitCents == null || limitCents <= 0L) {
            without
        } else {
            without + Budget(categoryId, monthKey, limitCents)
        }
        persist(data.copy(budgets = updated))
    }

    fun addCategory(name: String, emoji: String, color: Long, type: EntryType) {
        val data = _data.value
        val category = Category(data.nextId, name.trim(), emoji, color, type)
        persist(data.copy(categories = data.categories + category, nextId = data.nextId + 1))
    }

    /**
     * Renames/recolours a category. Changing its direction is refused while
     * transactions still point at it, since that would silently flip their meaning.
     */
    fun updateCategory(updated: Category): Boolean {
        val data = _data.value
        val existing = data.categories.firstOrNull { it.id == updated.id } ?: return false
        val used = data.transactions.any { it.categoryId == updated.id }
        if (used && updated.type != existing.type) return false
        persist(
            data.copy(categories = data.categories.map { if (it.id == updated.id) updated else it })
        )
        return true
    }

    /** Removes an unused category and any budgets attached to it. */
    fun deleteCategory(id: Long): Boolean {
        val data = _data.value
        if (data.transactions.any { it.categoryId == id }) return false
        persist(
            data.copy(
                categories = data.categories.filterNot { it.id == id },
                budgets = data.budgets.filterNot { it.categoryId == id },
            )
        )
        return true
    }

    fun transactionCountFor(categoryId: Long): Int =
        _data.value.transactions.count { it.categoryId == categoryId }

    fun setFontScale(scale: Float) {
        persist(_data.value.copy(fontScale = scale.coerceIn(0.8f, 1.4f)))
    }

    fun setInitialBalance(cents: Long) {
        persist(_data.value.copy(initialBalanceCents = cents.coerceAtLeast(0L)))
    }

    fun clearAll() {
        persist(LedgerData(categories = defaultCategories(), seeded = true))
    }

    /** Totals for one month, split by direction. */
    fun monthlyTotals(month: YearMonth): Pair<Long, Long> {
        val entries = _data.value.transactionsIn(month)
        val income = entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
        val expense = entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
        return income to expense
    }

    companion object {
        fun defaultCategories(): List<Category> {
            var id = 1L
            fun category(name: String, emoji: String, color: Long, type: EntryType) =
                Category(id++, name, emoji, color, type)

            return listOf(
                category("Food", "\uD83C\uDF54", 0xFFEF5350, EntryType.EXPENSE),
                category("Groceries", "\uD83D\uDED2", 0xFF66BB6A, EntryType.EXPENSE),
                category("Transport", "\uD83D\uDE8C", 0xFF42A5F5, EntryType.EXPENSE),
                category("Rent", "\uD83C\uDFE0", 0xFF8D6E63, EntryType.EXPENSE),
                category("Bills", "\uD83E\uDDFE", 0xFFFFA726, EntryType.EXPENSE),
                category("Shopping", "\uD83D\uDECD\uFE0F", 0xFFAB47BC, EntryType.EXPENSE),
                category("Health", "\uD83D\uDC8A", 0xFF26A69A, EntryType.EXPENSE),
                category("Fun", "\uD83C\uDFAC", 0xFFEC407A, EntryType.EXPENSE),
                category("Education", "\uD83D\uDCDA", 0xFF5C6BC0, EntryType.EXPENSE),
                category("Other", "\uD83D\uDCE6", 0xFF78909C, EntryType.EXPENSE),
                category("Salary", "\uD83D\uDCBC", 0xFF43A047, EntryType.INCOME),
                category("Gift", "\uD83C\uDF81", 0xFF7E57C2, EntryType.INCOME),
                category("Refund", "\u21A9\uFE0F", 0xFF29B6F6, EntryType.INCOME),
                category("Other income", "\uD83D\uDCB0", 0xFF9CCC65, EntryType.INCOME),
            )
        }
    }
}
