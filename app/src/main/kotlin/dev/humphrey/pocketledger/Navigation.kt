package dev.humphrey.pocketledger

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import dev.humphrey.pocketledger.data.LedgerRepository
import dev.humphrey.pocketledger.ui.categories.CategoriesScreen
import dev.humphrey.pocketledger.ui.entry.AddEditScreen
import dev.humphrey.pocketledger.ui.main.MainScreen
import dev.humphrey.pocketledger.ui.transactions.TransactionsScreen

@Composable
fun MainNavigation(repository: LedgerRepository) {
  val backStack = rememberNavBackStack(Main)

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider =
      entryProvider {
        entry<Main> {
          MainScreen(
            repository = repository,
            onAddTransaction = { type -> backStack.add(AddEdit(initialType = type)) },
            onOpenTransactions = { backStack.add(Transactions) },
            onManageCategories = { backStack.add(Categories) },
          )
        }
        entry<AddEdit> { key ->
          AddEditScreen(
            repository = repository,
            transactionId = key.transactionId,
            initialType = key.initialType,
            onManageCategories = { backStack.add(Categories) },
            onDone = { backStack.removeLastOrNull() },
          )
        }
        entry<Transactions> {
          TransactionsScreen(
            repository = repository,
            onEdit = { id -> backStack.add(AddEdit(transactionId = id)) },
            onAdd = { type -> backStack.add(AddEdit(initialType = type)) },
            onBack = { backStack.removeLastOrNull() },
          )
        }
        entry<Categories> {
          CategoriesScreen(
            repository = repository,
            onDone = { backStack.removeLastOrNull() },
          )
        }
      },
  )
}
