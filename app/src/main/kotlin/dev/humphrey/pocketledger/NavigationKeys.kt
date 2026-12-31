package dev.humphrey.pocketledger

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Main : NavKey

/** Add a new transaction, or edit one when [transactionId] is set. */
@Serializable data class AddEdit(val transactionId: Long? = null) : NavKey
