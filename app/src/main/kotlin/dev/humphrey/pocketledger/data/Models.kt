package dev.humphrey.pocketledger.data

import kotlinx.serialization.Serializable

/** Whether a transaction or category moves money in or out. */
@Serializable
enum class EntryType { EXPENSE, INCOME }

@Serializable
data class Category(
    val id: Long,
    val name: String,
    val emoji: String,
    /** ARGB colour used for the icon chip and charts. */
    val color: Long,
    val type: EntryType,
)

@Serializable
data class Transaction(
    val id: Long,
    val amountCents: Long,
    val type: EntryType,
    val categoryId: Long,
    val note: String = "",
    /** Days since 1970-01-01, so the value is timezone independent. */
    val epochDay: Long,
    /** Minutes since midnight, for the time shown on the entry form. */
    val timeMinutes: Int = 0,
    /** Marks the entry as a repeating one (stored for now, not yet scheduled). */
    val recurring: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

/** A monthly spending limit for one expense category. */
@Serializable
data class Budget(
    val categoryId: Long,
    /** "2026-12" */
    val monthKey: String,
    val limitCents: Long,
)

@Serializable
data class LedgerData(
    val transactions: List<Transaction> = emptyList(),
    val categories: List<Category> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val nextId: Long = 1L,
    val seeded: Boolean = false,
    /** Money already in the wallet before this ledger started. */
    val initialBalanceCents: Long = 0L,
    /** User text-size multiplier (1.0 = default). */
    val fontScale: Float = 1f,
) {
    fun category(id: Long): Category? = categories.firstOrNull { it.id == id }

    fun budgetFor(categoryId: Long, monthKey: String): Budget? =
        budgets.firstOrNull { it.categoryId == categoryId && it.monthKey == monthKey }

    fun transactionsIn(month: java.time.YearMonth): List<Transaction> {
        val start = month.atDay(1).toEpochDay()
        val end = month.plusMonths(1).atDay(1).toEpochDay()
        return transactions.filter { it.epochDay in start until end }
    }
}
