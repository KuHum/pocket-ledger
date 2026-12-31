package dev.humphrey.pocketledger.ui

import androidx.lifecycle.ViewModel
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerRepository
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Shared state for the four tabs: the ledger itself and the visible month. */
class LedgerViewModel(private val repository: LedgerRepository) : ViewModel() {

    val data = repository.data
    val ready = repository.ready

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    fun shiftMonth(months: Long) {
        _month.value = _month.value.plusMonths(months)
    }

    fun setMonth(month: YearMonth) {
        _month.value = month
    }

    fun setInitialBalance(cents: Long) = repository.setInitialBalance(cents)

    fun setFontScale(scale: Float) = repository.setFontScale(scale)

    fun saveTransaction(
        existingId: Long?,
        amountCents: Long,
        type: EntryType,
        categoryId: Long,
        note: String,
        date: LocalDate,
        timeMinutes: Int = 0,
        recurring: Boolean = false,
    ) {
        if (existingId == null) {
            repository.addTransaction(amountCents, type, categoryId, note, date.toEpochDay(), timeMinutes, recurring)
        } else {
            val existing = data.value.transactions.firstOrNull { it.id == existingId } ?: return
            repository.updateTransaction(
                existing.copy(
                    amountCents = amountCents,
                    type = type,
                    categoryId = categoryId,
                    note = note.trim(),
                    epochDay = date.toEpochDay(),
                    timeMinutes = timeMinutes,
                    recurring = recurring,
                )
            )
        }
    }

    fun deleteTransaction(id: Long) = repository.deleteTransaction(id)

    fun setBudget(categoryId: Long, limitCents: Long?) =
        repository.setBudget(categoryId, _month.value.toString(), limitCents)

    fun clearAll() = repository.clearAll()
}
