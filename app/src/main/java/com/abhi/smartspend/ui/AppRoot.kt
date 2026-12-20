package com.abhi.smartspend.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abhi.smartspend.data.*
import com.abhi.smartspend.reminders.Notifier
import com.abhi.smartspend.ui.activity.ActivityScreen
import com.abhi.smartspend.ui.emi.EmiSection
import com.abhi.smartspend.ui.emi.EmiSheet
import com.abhi.smartspend.ui.home.HomeScreen
import com.abhi.smartspend.ui.insights.InsightsScreen
import com.abhi.smartspend.ui.plan.PlanScreen
import com.abhi.smartspend.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

private data class TabItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val tabs = listOf(
    TabItem(
        "Home",
        Icons.Filled.Home,
        Icons.Outlined.Home
    ),
    TabItem(
        "Activity",
        Icons.Filled.Receipt,
        Icons.Outlined.Receipt
    ),
    TabItem(
        "Insights",
        Icons.Filled.BarChart,
        Icons.Outlined.BarChart
    ),
    TabItem(
        "Plan",
        Icons.Outlined.TrackChanges,
        Icons.Outlined.TrackChanges
    )
)

@Composable
fun AppRoot(vm: MainViewModel) {

    val txns by vm.txns.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val budget by vm.budget.collectAsStateWithLifecycle()
    val goal by vm.goal.collectAsStateWithLifecycle()
    val salary by vm.salary.collectAsStateWithLifecycle()
    val emis by vm.emis.collectAsStateWithLifecycle()
    val paid by vm.paidMonths.collectAsStateWithLifecycle()

    val themeMode by vm.themeMode.collectAsStateWithLifecycle()

    val dashboardName by
    vm.dashboardName.collectAsStateWithLifecycle()

    val context = LocalContext.current

    // ---- Navigation ----

    var tab by rememberSaveable {
        mutableIntStateOf(0)
    }

    // ---- Transaction sheet ----

    var sheetOpen by rememberSaveable {
        mutableStateOf(false)
    }

    var editingId by rememberSaveable {
        mutableStateOf<Long?>(null)
    }

    val editing = txns.firstOrNull {
        it.id == editingId
    }

    // ---- EMI sheet ----

    var emiSheetOpen by rememberSaveable {
        mutableStateOf(false)
    }

    var emiEditingId by rememberSaveable {
        mutableStateOf<Long?>(null)
    }

    val emiEditing = emis.firstOrNull {
        it.id == emiEditingId
    }

    var askNotify by remember {
        mutableStateOf(false)
    }

    // ---- Snackbar ----

    val snack = remember {
        SnackbarHostState()
    }

    val scope = rememberCoroutineScope()

    fun toast(message: String) =
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            snack.showSnackbar(message)
        }

    // ---- Dashboard information ----

    val balance = remember(txns) {
        Calc.summary(
            txns,
            YearMonth.now()
        ).balance
    }

    val banner = remember(
        emis,
        paid,
        balance
    ) {
        EmiBanner.pick(
            emis,
            LocalDate.now(),
            paid,
            balance
        )
    }

    val emiCategory = categories.firstOrNull {
        it.name.equals(
            "EMI",
            ignoreCase = true
        )
    }

    // ---- Delete transaction with undo ----

    fun deleteWithUndo(t: Txn) {

        vm.delete(t)

        scope.launch {

            snack.currentSnackbarData?.dismiss()

            val result = snack.showSnackbar(
                message = "Transaction deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Long
            )

            if (result == SnackbarResult.ActionPerformed) {
                vm.save(t)
            }
        }
    }

    // ---- Mark EMI as paid ----

    fun markPaid(d: EmiDue) {

        vm.markEmiPaid(d)

        scope.launch {

            snack.currentSnackbarData?.dismiss()

            val result = snack.showSnackbar(
                message = "${d.emi.name} marked as paid",
                actionLabel = "Undo",
                duration = SnackbarDuration.Long
            )

            if (result == SnackbarResult.ActionPerformed) {

                vm.undoEmiPaid(
                    d.emi.id,
                    YearMonth.from(d.due).toString()
                )
            }
        }
    }

    // ---- CSV export ----

    val exporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->

        if (uri != null) {

            scope.launch {

                val csv = Csv.build(
                    txns,
                    categories.associateBy { it.id }
                )

                val success = withContext(Dispatchers.IO) {

                    runCatching {

                        context.contentResolver
                            .openOutputStream(uri)
                            ?.use {
                                it.write(
                                    csv.toByteArray(
                                        Charsets.UTF_8
                                    )
                                )
                            }
                            ?: error("Could not open file")

                    }.isSuccess
                }

                toast(
                    if (success)
                        "Exported ${txns.size} transactions"
                    else
                        "Export failed"
                )
            }
        }
    }

    // ---- Notification permission ----

    val notifyPermission =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }

    // ---- Main screen ----

    Scaffold(

        containerColor = Canvas,

        snackbarHost = {
            SnackbarHost(snack)
        },

        // Standard bottom navigation

        bottomBar = {

            NavigationBar(
                containerColor = Sheet
            ) {

                tabs.forEachIndexed { index, item ->

                    NavigationBarItem(

                        selected = tab == index,

                        onClick = {
                            tab = index
                        },

                        icon = {

                            Icon(
                                imageVector =
                                    if (tab == index)
                                        item.selectedIcon
                                    else
                                        item.unselectedIcon,

                                contentDescription = null
                            )
                        },

                        label = {
                            Text(item.label)
                        },

                        colors =
                            NavigationBarItemDefaults.colors(

                                indicatorColor =
                                    MaterialTheme
                                        .colorScheme
                                        .primaryContainer,

                                selectedIconColor = Blue,

                                unselectedIconColor = InkSoft,

                                selectedTextColor = Blue,

                                unselectedTextColor = InkSoft
                            )
                    )
                }
            }
        },

        // Add transaction button

        floatingActionButton = {

            if (tab == 0) {

                FloatingActionButton(

                    onClick = {
                        editingId = null
                        sheetOpen = true
                    },

                    containerColor =
                        MaterialTheme.colorScheme.primary,

                    contentColor =
                        MaterialTheme.colorScheme.onPrimary,

                    shape = CircleShape

                ) {

                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add transaction"
                    )
                }
            }
        }

    ) { padding ->

        Box(
            Modifier.fillMaxSize()
        ) {

            when (tab) {

                // ---- Home ----

                0 -> HomeScreen(

                    txns = txns,

                    categories = categories,

                    budgetLimit =
                        budget?.limitMinor ?: 0L,

                    banner = banner,

                    onBanner = {
                        tab = 3
                    },

                    onTxnClick = {
                        editingId = it.id
                        sheetOpen = true
                    },

                    onSeeAll = {
                        tab = 1
                    },

                    padding = padding,

                    dashboardName = dashboardName,

                    onAddTxn = {
                        editingId = null
                        sheetOpen = true
                    }
                )

                // ---- Activity ----

                1 -> ActivityScreen(

                    txns = txns,

                    categories = categories,

                    filter = vm.filter,

                    onFilterChange = {
                        vm.setFilter(it)
                    },

                    onTxnClick = {
                        editingId = it.id
                        sheetOpen = true
                    },

                    onDelete = {
                        deleteWithUndo(it)
                    },

                    onAddTxn = {
                        editingId = null
                        sheetOpen = true
                    },

                    padding = padding
                )

                // ---- Insights ----

                2 -> InsightsScreen(

                    txns = txns,

                    categories = categories,

                    budgetLimit =
                        budget?.limitMinor ?: 0L,

                    padding = padding
                )

                // ---- Plan ----

                else -> PlanScreen(

                    txns = txns,

                    categories = categories,

                    budgetLimit =
                        budget?.limitMinor ?: 0L,

                    goal = goal,

                    salary = salary,

                    padding = padding,

                    onSetBudget = {
                        vm.setBudget(it)
                        toast("Budget updated")
                    },

                    onSaveGoal = {
                        vm.saveGoal(it)
                        toast("Goal saved")
                    },

                    onAddToGoal = {
                        vm.addToGoal(it)
                        toast("Added to your goal")
                    },

                    onAddCategory = { name, emoji, color ->

                        vm.addCategory(
                            name,
                            emoji,
                            color
                        )

                        toast("Category added")
                    },

                    onDeleteCategory = {
                        vm.deleteCategory(it)
                        toast("Category deleted")
                    },

                    onSetSalary = {
                        vm.setSalary(it)
                        toast("Salary updated")
                    },

                    onLogSalary = {
                        vm.logSalary()
                        toast("Salary logged")
                    },

                    onExport = {

                        exporter.launch(
                            "smartspend-${LocalDate.now()}.csv"
                        )
                    },

                    themeMode = themeMode,

                    dashboardName = dashboardName,

                    onDashboardNameChange = {
                        vm.setDashboardName(it)
                    },

                    onThemeModeChange = {
                        vm.setThemeMode(it)
                    },

                    // EMI section inside Plan

                    extra = {

                        item {

                            EmiSection(

                                emis = emis,

                                paid = paid,

                                onNew = {
                                    emiEditingId = null
                                    emiSheetOpen = true
                                },

                                onEdit = {
                                    emiEditingId = it.id
                                    emiSheetOpen = true
                                },

                                onMarkPaid = {
                                    markPaid(it)
                                }
                            )
                        }
                    }
                )
            }
        }
    }

    // ---- Transaction form ----

    if (sheetOpen) {

        TxnSheet(

            existing = editing,

            categories = categories,

            onSave = { transaction ->

                vm.save(transaction)

                toast(
                    if (transaction.id == 0L)
                        "Added"
                    else
                        "Changes saved"
                )

                sheetOpen = false
                editingId = null
            },

            onDelete = { transaction ->

                deleteWithUndo(transaction)

                sheetOpen = false
                editingId = null
            },

            onDismiss = {
                sheetOpen = false
                editingId = null
            }
        )
    }

    // ---- EMI form ----

    if (emiSheetOpen) {

        EmiSheet(

            existing = emiEditing,

            emiCategory = emiCategory,

            onSave = { emi ->

                val isNew = emi.id == 0L

                vm.saveEmi(emi)

                toast(
                    if (isNew)
                        "EMI added"
                    else
                        "EMI saved"
                )

                emiSheetOpen = false
                emiEditingId = null

                if (
                    isNew &&
                    !Notifier.canPost(context)
                ) {
                    askNotify = true
                }
            },

            onDelete = { emi ->

                vm.deleteEmi(emi)

                toast("EMI deleted")

                emiSheetOpen = false
                emiEditingId = null
            },

            onDismiss = {
                emiSheetOpen = false
                emiEditingId = null
            }
        )
    }

    // ---- Reminder permission ----

    if (askNotify) {

        AlertDialog(

            onDismissRequest = {
                askNotify = false
            },

            title = {
                Text("Get a reminder the day before?")
            },

            text = {
                Text(
                    "Allow notifications so SmartSpend can " +
                            "remind you before each EMI is debited."
                )
            },

            confirmButton = {

                TextButton(

                    onClick = {

                        askNotify = false

                        if (Build.VERSION.SDK_INT >= 33) {

                            notifyPermission.launch(
                                Manifest.permission.POST_NOTIFICATIONS
                            )

                        } else {

                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APP_NOTIFICATION_SETTINGS
                                ).putExtra(
                                    Settings.EXTRA_APP_PACKAGE,
                                    context.packageName
                                )
                            )
                        }
                    }

                ) {
                    Text("Allow")
                }
            },

            dismissButton = {

                TextButton(

                    onClick = {
                        askNotify = false
                    }

                ) {
                    Text("Not now")
                }
            }
        )
    }
}