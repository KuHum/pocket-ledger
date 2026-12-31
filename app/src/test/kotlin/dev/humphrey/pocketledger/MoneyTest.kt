package dev.humphrey.pocketledger

import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerData
import dev.humphrey.pocketledger.data.LedgerRepository
import dev.humphrey.pocketledger.data.Transaction
import dev.humphrey.pocketledger.ui.amountForInput
import dev.humphrey.pocketledger.ui.parseAmountToCents
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {

    @Test
    fun parsesPlainDecimals() {
        assertEquals(1234L, parseAmountToCents("12.34"))
        assertEquals(500L, parseAmountToCents("5"))
        assertEquals(50L, parseAmountToCents("0.5"))
    }

    @Test
    fun parsesCommaDecimalsAndThousands() {
        assertEquals(1234L, parseAmountToCents("12,34"))
        assertEquals(123400L, parseAmountToCents("1,234"))
        assertEquals(123456L, parseAmountToCents("1,234.56"))
    }

    @Test
    fun rejectsGarbage() {
        assertNull(parseAmountToCents(""))
        assertNull(parseAmountToCents("abc"))
    }

    @Test
    fun formatsWholeShillingsWithSignBeforeSymbol() {
        assertEquals("USh0", dev.humphrey.pocketledger.ui.formatMoney(0))
        assertEquals("USh13", dev.humphrey.pocketledger.ui.formatMoney(1250))
        assertEquals("-USh13", dev.humphrey.pocketledger.ui.formatMoney(-1250))
        assertEquals("USh1,216,000", dev.humphrey.pocketledger.ui.formatMoney(121_600_000))
    }

    @Test
    fun formatsForInput() {
        assertEquals("12", amountForInput(1200))
        assertEquals("12.34", amountForInput(1234))
    }
}

class LedgerDataTest {

    private fun txn(id: Long, epochDay: Long, cents: Long, type: EntryType) =
        Transaction(
            id = id,
            amountCents = cents,
            type = type,
            categoryId = 1,
            epochDay = epochDay,
        )

    @Test
    fun monthFilterIsHalfOpen() {
        val month = YearMonth.of(2026, 12)
        val data = LedgerData(
            transactions = listOf(
                txn(1, month.atDay(1).toEpochDay(), 100, EntryType.EXPENSE),
                txn(2, month.atEndOfMonth().toEpochDay(), 200, EntryType.EXPENSE),
                txn(3, month.plusMonths(1).atDay(1).toEpochDay(), 400, EntryType.EXPENSE),
                txn(4, month.minusMonths(1).atEndOfMonth().toEpochDay(), 800, EntryType.EXPENSE),
            )
        )
        val inMonth = data.transactionsIn(month)
        assertEquals(listOf(1L, 2L), inMonth.map { it.id })
    }

    @Test
    fun budgetLookupIgnoresOtherMonths() {
        val data = LedgerData(
            categories = LedgerRepository.defaultCategories(),
            budgets = listOf(dev.humphrey.pocketledger.data.Budget(1, "2026-12", 5000)),
        )
        assertEquals(5000L, data.budgetFor(1, "2026-12")?.limitCents)
        assertNull(data.budgetFor(1, "2026-11"))
    }

    @Test
    fun defaultCategoriesHaveUniqueIdsAndBothTypes() {
        val categories = LedgerRepository.defaultCategories()
        assertEquals(categories.size, categories.map { it.id }.distinct().size)
        org.junit.Assert.assertTrue(categories.any { it.type == EntryType.INCOME })
        org.junit.Assert.assertTrue(categories.any { it.type == EntryType.EXPENSE })
    }
}
