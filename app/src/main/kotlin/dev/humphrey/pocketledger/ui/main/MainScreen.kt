package dev.humphrey.pocketledger.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.humphrey.pocketledger.data.LedgerRepository
import dev.humphrey.pocketledger.ui.LedgerViewModel
import dev.humphrey.pocketledger.ui.budgets.BudgetsTab
import dev.humphrey.pocketledger.ui.insights.InsightsTab
import dev.humphrey.pocketledger.ui.overview.OverviewTab
import dev.humphrey.pocketledger.ui.settings.SettingsTab

enum class MainTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Home", Icons.Default.Home),
    BUDGETS("Budgets", Icons.Default.List),
    INSIGHTS("Insights", Icons.Default.Star),
    SETTINGS("Settings", Icons.Default.Settings),
}

@Composable
fun MainScreen(
    repository: LedgerRepository,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Long) -> Unit,
) {
    val viewModel: LedgerViewModel = viewModel(
        factory = viewModelFactory { initializer { LedgerViewModel(repository) } }
    )
    val data by viewModel.data.collectAsStateWithLifecycle()
    val ready by viewModel.ready.collectAsStateWithLifecycle()
    val month by viewModel.month.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(MainTab.OVERVIEW) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
        floatingActionButton = {
            if (tab == MainTab.OVERVIEW) {
                FloatingActionButton(onClick = onAddTransaction) {
                    Icon(Icons.Default.Add, contentDescription = "Add transaction")
                }
            }
        },
    ) { padding ->
        if (!ready) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            when (tab) {
                MainTab.OVERVIEW -> OverviewTab(
                    data = data,
                    month = month,
                    onShiftMonth = viewModel::shiftMonth,
                    onEdit = onEditTransaction,
                    modifier = Modifier.padding(padding),
                )
                MainTab.BUDGETS -> BudgetsTab(
                    data = data,
                    month = month,
                    onSetBudget = viewModel::setBudget,
                    modifier = Modifier.padding(padding),
                )
                MainTab.INSIGHTS -> InsightsTab(
                    data = data,
                    month = month,
                    modifier = Modifier.padding(padding),
                )
                MainTab.SETTINGS -> SettingsTab(
                    data = data,
                    onClearAll = viewModel::clearAll,
                    modifier = Modifier.padding(padding),
                )
            }
        }
    }
}
