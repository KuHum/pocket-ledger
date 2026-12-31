package dev.humphrey.pocketledger

import androidx.navigation3.runtime.NavKey
import dev.humphrey.pocketledger.data.EntryType
import kotlinx.serialization.Serializable

@Serializable data object Main : NavKey

/** Add a new transaction, or edit one when [transactionId] is set. */
@Serializable data class AddEdit(
    val transactionId: Long? = null,
    val initialType: EntryType? = null,
) : NavKey

/** Manage the category list. */
@Serializable data object Categories : NavKey

/** The full transaction list, grouped by day. */
@Serializable data object Transactions : NavKey
