package dev.humphrey.pocketledger.ui.main

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.humphrey.pocketledger.R
import dev.humphrey.pocketledger.data.EntryType
import dev.humphrey.pocketledger.data.LedgerRepository
import dev.humphrey.pocketledger.ui.LedgerViewModel
import dev.humphrey.pocketledger.ui.budget.NewBudgetScreen
import dev.humphrey.pocketledger.ui.budgets.BudgetsTab
import dev.humphrey.pocketledger.ui.insights.InsightsTab
import dev.humphrey.pocketledger.ui.monthLabel
import dev.humphrey.pocketledger.ui.more.MoreTab
import dev.humphrey.pocketledger.ui.overview.OverviewTab
import dev.humphrey.pocketledger.ui.theme.Divider
import dev.humphrey.pocketledger.ui.theme.GreenAccent
import dev.humphrey.pocketledger.ui.theme.Lavender
import dev.humphrey.pocketledger.ui.theme.Navy
import dev.humphrey.pocketledger.ui.theme.NavyMuted
import dev.humphrey.pocketledger.ui.theme.Orange
import java.time.YearMonth
import kotlinx.coroutines.launch

enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    INSIGHT("Insight", Icons.Default.PieChart),
    BUDGETS("Budgets", Icons.Default.AccountBalance),
    MORE("More", Icons.Default.Tune),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    repository: LedgerRepository,
    onAddTransaction: (EntryType) -> Unit,
    onOpenTransactions: () -> Unit,
    onManageCategories: () -> Unit,
) {
    val viewModel: LedgerViewModel = viewModel(
        factory = viewModelFactory { initializer { LedgerViewModel(repository) } }
    )
    val data by viewModel.data.collectAsStateWithLifecycle()
    val ready by viewModel.ready.collectAsStateWithLifecycle()
    val month by viewModel.month.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showSheet by remember { mutableStateOf(false) }
    var showNewBudget by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val view = LocalView.current
    val activity = LocalContext.current as? Activity
    LaunchedEffect(drawerState.isOpen) {
        val window = activity?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
            drawerState.isOpen
    }

    BackHandler(enabled = showNewBudget) { showNewBudget = false }

    if (showNewBudget) {
        NewBudgetScreen(
            initialBalance = data.initialBalanceCents,
            onBack = { showNewBudget = false },
            onNext = { cents ->
                viewModel.setInitialBalance(cents)
                showNewBudget = false
                tab = MainTab.BUDGETS
            },
        )
        return
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerContent(
                month = month,
                onSelectMonth = { picked ->
                    viewModel.setMonth(picked)
                    tab = MainTab.HOME
                    scope.launch { drawerState.close() }
                },
                onCreateBudget = {
                    showNewBudget = true
                    scope.launch { drawerState.close() }
                },
                onOpenTransactions = {
                    scope.launch { drawerState.close() }
                    onOpenTransactions()
                },
                onManageCategories = {
                    scope.launch { drawerState.close() }
                    onManageCategories()
                },
                onOpenSettings = {
                    tab = MainTab.MORE
                    scope.launch { drawerState.close() }
                },
            )
        },
    ) {
        Scaffold(
            containerColor = Color.White,
            topBar = {
                OrangeTopBar(
                    title = monthLabel(month),
                    onMenu = { scope.launch { drawerState.open() } },
                    onSearch = { showSearch = true },
                )
            },
            bottomBar = {
                BottomBar(
                    selected = tab,
                    onSelect = { tab = it },
                    onFab = { showSheet = true },
                )
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                if (!ready) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Loading…", color = NavyMuted)
                    }
                } else {
                    when (tab) {
                        MainTab.HOME -> OverviewTab(
                            data = data,
                            month = month,
                            query = query,
                            onAdd = { type -> onAddTransaction(type) },
                            onOpenTransactions = onOpenTransactions,
                            onSetInitialBalance = viewModel::setInitialBalance,
                            modifier = Modifier.fillMaxSize(),
                        )
                        MainTab.INSIGHT -> InsightsTab(
                            data = data,
                            month = month,
                            modifier = Modifier.fillMaxSize(),
                        )
                        MainTab.BUDGETS -> BudgetsTab(
                            data = data,
                            month = month,
                            onSetBudget = viewModel::setBudget,
                            modifier = Modifier.fillMaxSize(),
                        )
                        MainTab.MORE -> MoreTab(
                            data = data,
                            month = month,
                            onClearAll = viewModel::clearAll,
                            onManageCategories = onManageCategories,
                            onSetInitialBalance = viewModel::setInitialBalance,
                            onSetFontScale = viewModel::setFontScale,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            containerColor = Color.White,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                SheetAction("New Expense", Icons.Default.List) {
                    showSheet = false
                    onAddTransaction(EntryType.EXPENSE)
                }
                SheetAction("New Income", Icons.Default.Star) {
                    showSheet = false
                    onAddTransaction(EntryType.INCOME)
                }
                SheetAction("New Category", Icons.Default.Add) {
                    showSheet = false
                    onManageCategories()
                }
            }
        }
    }

    if (showSearch) {
        AlertDialog(
            onDismissRequest = { showSearch = false },
            title = { Text("Search transactions") },
            text = {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Category, note or amount") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = { showSearch = false }) { Text("Done") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        query = ""
                        showSearch = false
                    },
                ) { Text("Clear") }
            },
        )
    }
}

@Composable
private fun OrangeTopBar(
    title: String,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
) {
    Surface(color = Orange) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().height(50.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onMenu) {
                Icon(
                    Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onSearch) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = "Search",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun BottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    onFab: () -> Unit,
) {
    Box {
        Column(Modifier.background(Color.White).navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Divider))
            Row(
                modifier = Modifier.fillMaxWidth().height(58.dp).background(Color.White),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainTab.entries.forEach { item ->
                    val isSelected = selected == item
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelect(item) }
                            .padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            item.icon,
                            contentDescription = item.label,
                            tint = if (isSelected) Navy else NavyMuted,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            item.label,
                            fontSize = 9.sp,
                            color = if (isSelected) Navy else NavyMuted,
                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                        )
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onFab,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-18).dp).size(48.dp),
            containerColor = Orange,
            contentColor = Color.White,
            shape = CircleShape,
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add", modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun SheetAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(
            modifier = Modifier.size(48.dp).clip(CircleShape).background(Lavender),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Navy, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Navy, fontSize = 12.sp)
    }
}

@Composable
private fun DrawerContent(
    month: YearMonth,
    onSelectMonth: (YearMonth) -> Unit,
    onCreateBudget: () -> Unit,
    onOpenTransactions: () -> Unit,
    onManageCategories: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier.background(Lavender).fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = "Pocket Ledger logo",
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Pocket Ledger", color = Orange, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("Monthly Budget Planner", color = Navy, fontSize = 12.sp)
            }
        }

        Box(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(GreenAccent)
                .clickable(onClick = onCreateBudget)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Create a budget", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }

        val current = YearMonth.now()
        (0..5).forEach { back ->
            val item = current.minusMonths(back.toLong())
            DrawerRow(
                label = if (back == 0) "This month · ${monthLabel(item)}" else monthLabel(item),
                icon = Icons.Default.DateRange,
                highlighted = item == month,
                onClick = { onSelectMonth(item) },
            )
        }

        Spacer(Modifier.height(6.dp))
        DrawerSection("Manage")
        DrawerRow("My transactions", Icons.Default.List, onClick = onOpenTransactions)
        DrawerRow("Categories", Icons.Default.List, onClick = onManageCategories)
        DrawerRow("Settings", Icons.Default.Settings, onClick = onOpenSettings)

        Spacer(Modifier.height(20.dp))
        Text(
            "Pocket Ledger 1.0 · offline, no ads",
            color = NavyMuted,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun DrawerRow(
    label: String,
    icon: ImageVector,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (highlighted) Orange else Navy,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            color = if (highlighted) Orange else Navy,
            fontSize = 14.sp,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = NavyMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun DrawerSection(title: String) {
    Text(
        text = title,
        color = Orange.copy(alpha = 0.6f),
        fontSize = 11.sp,
        modifier = Modifier.padding(start = 18.dp, top = 12.dp, bottom = 2.dp),
    )
}
