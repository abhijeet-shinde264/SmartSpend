package com.abhi.smartspend.ui.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.abhi.smartspend.data.*
import com.abhi.smartspend.ui.EmptyState
import com.abhi.smartspend.ui.SpendScreenTitle
import com.abhi.smartspend.ui.categoryEmoji
import com.abhi.smartspend.ui.theme.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private sealed interface PlanDialog {

    data object Budget : PlanDialog
    data object AddMoney : PlanDialog
    data object EditGoal : PlanDialog
    data object Salary : PlanDialog
    data object NewCategory : PlanDialog

    data class DeleteCategory(
        val c: Category
    ) : PlanDialog
}

private val emojiChoices = listOf(
    "☕", "🎁", "🐾", "💡",
    "🏋️", "📱", "🎮", "🧴",
    "👶", "🔧", "💰", "🎵"
)

private val colorChoices = listOf(
    0xFF007AFF,
    0xFF34C759,
    0xFFFF9500,
    0xFFFF2D55,
    0xFFAF52DE,
    0xFF5AC8FA,
    0xFFA2845E,
    0xFF30B0C7
)

private val dateFmt = DateTimeFormatter.ofPattern(
    "d MMM yyyy",
    Locale.ENGLISH
)

@Composable
fun PlanScreen(
    txns: List<Txn>,
    categories: List<Category>,
    budgetLimit: Long,
    goal: SavingsGoal?,
    salary: Long,
    padding: PaddingValues,
    onSetBudget: (Long) -> Unit,
    onSaveGoal: (SavingsGoal) -> Unit,
    onAddToGoal: (Long) -> Unit,
    onAddCategory: (String, String, Long) -> Unit,
    onDeleteCategory: (Category) -> Unit,
    onSetSalary: (Long) -> Unit,
    onLogSalary: () -> Unit,
    onExport: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    dashboardName: String,
    onDashboardNameChange: (String) -> Unit,
    extra: LazyListScope.() -> Unit = {}
) {
    val today = LocalDate.now()
    val month = YearMonth.from(today)

    val spent = remember(txns, month) {
        Calc.summary(txns, month).expenses
    }

    val hasSalary = remember(txns, month) {
        txns.any {
            it.incomeSource == IncomeSource.SALARY &&
                    Calc.inMonth(it, month)
        }
    }

    var dialog by remember {
        mutableStateOf<PlanDialog?>(null)
    }

    val top = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = top + 12.dp,
            end = 20.dp,
            bottom = padding.calculateBottomPadding() + 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SpendScreenTitle(
                title = "Plan",
                subtitle = "Budgets, goals and settings"
            )
        }

        item {
            BudgetCard(
                spent = spent,
                limit = budgetLimit,
                onEdit = {
                    dialog = PlanDialog.Budget
                }
            )
        }

        // EMI section supplied by AppRoot.
        extra()

        item {
            GoalCard(
                goal = goal,
                today = today,
                onAdd = {
                    dialog = PlanDialog.AddMoney
                },
                onEdit = {
                    dialog = PlanDialog.EditGoal
                }
            )
        }

        item {
            CategoriesCard(
                categories = categories,
                onNew = {
                    dialog = PlanDialog.NewCategory
                },
                onDelete = {
                    dialog = PlanDialog.DeleteCategory(it)
                }
            )
        }

        item {
            SettingsCard(
                salary = salary,
                hasSalary = hasSalary,
                onEditSalary = {
                    dialog = PlanDialog.Salary
                },
                onLogSalary = onLogSalary,
                onExport = onExport,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                dashboardName = dashboardName,
                onDashboardNameChange = onDashboardNameChange
            )
        }

        item {
            ReminderCard()
        }
    }

    when (val d = dialog) {

        null -> Unit

        PlanDialog.Budget -> AmountDialog(
            title = "Monthly budget",
            label = "Limit",
            initial = if (budgetLimit > 0)
                plainAmount(budgetLimit)
            else
                "",
            onConfirm = {
                onSetBudget(it)
                dialog = null
            },
            onDismiss = {
                dialog = null
            }
        )

        PlanDialog.Salary -> AmountDialog(
            title = "Monthly salary",
            label = "Amount",
            initial = plainAmount(salary),
            onConfirm = {
                onSetSalary(it)
                dialog = null
            },
            onDismiss = {
                dialog = null
            }
        )

        PlanDialog.AddMoney -> AmountDialog(
            title = "Add to savings goal",
            label = "Amount",
            initial = "",
            onConfirm = {
                onAddToGoal(it)
                dialog = null
            },
            onDismiss = {
                dialog = null
            }
        )

        PlanDialog.EditGoal -> GoalDialog(
            existing = goal,
            today = today,
            onConfirm = {
                onSaveGoal(it)
                dialog = null
            },
            onDismiss = {
                dialog = null
            }
        )

        PlanDialog.NewCategory -> CategoryDialog(
            existing = categories,
            onConfirm = { name, emoji, color ->
                onAddCategory(name, emoji, color)
                dialog = null
            },
            onDismiss = {
                dialog = null
            }
        )

        is PlanDialog.DeleteCategory -> {

            val count = txns.count {
                it.categoryId == d.c.id
            }

            AlertDialog(
                onDismissRequest = {
                    dialog = null
                },
                title = {
                    Text("Delete \"${d.c.name}\"?")
                },
                text = {
                    Text(
                        if (count == 0)
                            "No transactions use this category."
                        else
                            "$count transactions will move to Other."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteCategory(d.c)
                            dialog = null
                        }
                    ) {
                        Text("Delete", color = Red)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            dialog = null
                        }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun CardBox(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Sheet
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            content = content
        )
    }
}

@Composable
private fun BudgetCard(
    spent: Long,
    limit: Long,
    onEdit: () -> Unit
) {
    val fraction = if (limit > 0) {
        spent.toFloat() / limit
    } else {
        0f
    }

    val bar = when {
        fraction > 1f -> Red
        fraction > 0.85f -> Orange
        else -> Blue
    }

    CardBox {

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Monthly budget",
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium
            )

            if (limit > 0) {
                TextButton(onClick = onEdit) {
                    Text("Edit")
                }
            }
        }

        if (limit > 0) {

            Text(
                Money.format(limit),
                style = MaterialTheme.typography.displayMedium
            )

            Spacer(Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = {
                    fraction.coerceIn(0f, 1f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = bar,
                trackColor = Track
            )

            Spacer(Modifier.height(10.dp))

            Text(
                if (spent <= limit)
                    "${Money.format(limit - spent)} left · ${Money.format(spent)} spent"
                else
                    "${Money.format(spent - limit)} over · ${Money.format(spent)} spent",
                style = MaterialTheme.typography.bodyMedium,
                color = if (spent > limit) Red else InkSoft
            )

        } else {

            EmptyState(
                icon = "🎯",
                title = "Set your monthly budget",
                description = "Choose a spending limit to track your monthly expenses.",
                actionLabel = "Set budget",
                onAction = onEdit
            )
        }
    }
}

@Composable
private fun GoalCard(
    goal: SavingsGoal?,
    today: LocalDate,
    onAdd: () -> Unit,
    onEdit: () -> Unit
) {
    CardBox {

        if (goal == null) {

            Text(
                "Savings goal",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                "Pick something to save for and see how much to set aside each month.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkSoft,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Button(onClick = onEdit) {
                Text("Create goal")
            }

            return@CardBox
        }

        val pace = Plan.goalPace(goal, today)

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                goal.name,
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium
            )

            TextButton(onClick = onEdit) {
                Text("Edit")
            }
        }

        Text(
            Money.format(goal.savedMinor),
            style = MaterialTheme.typography.displayMedium
        )

        Text(
            "of ${Money.format(goal.targetMinor)}",
            style = MaterialTheme.typography.labelMedium,
            color = InkSoft
        )

        Spacer(Modifier.height(12.dp))

        LinearProgressIndicator(
            progress = {
                Plan.progress(goal)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = Green,
            trackColor = Track
        )

        Spacer(Modifier.height(10.dp))

        Text(
            when (pace.status) {

                Plan.Status.DONE ->
                    "Goal reached. Nicely done."

                Plan.Status.OVERDUE ->
                    "The deadline has passed. ${Money.format(pace.remaining)} still to go."

                Plan.Status.ACTIVE ->
                    "Save about ${Money.format(pace.perMonth ?: 0)} a month for " +
                            "${pace.monthsLeft} months to reach it by " +
                            LocalDate.ofEpochDay(goal.deadline).format(dateFmt) +
                            "."
            },
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onAdd,
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Add money")
        }

        Text(
            "Savings are tracked by hand. Adding money here doesn't change your balance.",
            style = MaterialTheme.typography.labelMedium,
            color = InkSoft,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun CategoriesCard(
    categories: List<Category>,
    onNew: () -> Unit,
    onDelete: (Category) -> Unit
) {
    val orderedCategories = categories.sortedBy { category ->

        when {
            category.name.trim().equals(
                "Other",
                ignoreCase = true
            ) -> 2

            category.name.trim().equals(
                "EMI",
                ignoreCase = true
            ) -> 1

            else -> 0
        }
    }

    CardBox {

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Categories",
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium
            )

            TextButton(onClick = onNew) {
                Text("+ New")
            }
        }

        orderedCategories.forEachIndexed { i, c ->

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            Color(c.colorHex).copy(alpha = 0.15f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(categoryEmoji(c.iconKey))
                }

                Spacer(Modifier.width(12.dp))

                Text(
                    c.name,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1
                )

                if (c.isCustom) {

                    TextButton(
                        onClick = {
                            onDelete(c)
                        }
                    ) {
                        Text("Delete", color = Red)
                    }

                } else {

                    Text(
                        "Built-in",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSoft
                    )
                }
            }

            if (i < orderedCategories.lastIndex) {
                HorizontalDivider(color = Hairline)
            }
        }
    }
}

@Composable
private fun SettingsCard(
    salary: Long,
    hasSalary: Boolean,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onEditSalary: () -> Unit,
    onLogSalary: () -> Unit,
    onExport: () -> Unit,
    dashboardName: String,
    onDashboardNameChange: (String) -> Unit
) {
    CardBox {

        Text(
            "Settings",
            style = MaterialTheme.typography.titleMedium
        )

        DashboardNameSetting(
            name = dashboardName,
            onSave = onDashboardNameChange
        )

        HorizontalDivider(color = Hairline)

        Spacer(Modifier.height(12.dp))

        Text(
            "Appearance",
            style = MaterialTheme.typography.bodyLarge
        )

        Text(
            "Choose your app theme",
            style = MaterialTheme.typography.labelMedium,
            color = InkSoft
        )

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeMode.entries.forEach { mode ->

                FilterChip(
                    selected = themeMode == mode,
                    onClick = {
                        onThemeModeChange(mode)
                    },
                    label = {
                        Text(
                            when (mode) {
                                ThemeMode.SYSTEM -> "System"
                                ThemeMode.LIGHT -> "Light"
                                ThemeMode.DARK -> "Dark"
                            }
                        )
                    }
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = Hairline
        )

        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
        ) {
            Text(
                "Currency",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge
            )

            Text(
                "Indian Rupee (₹)",
                style = MaterialTheme.typography.bodyLarge,
                color = InkSoft
            )
        }

        HorizontalDivider(color = Hairline)

        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {

                Text(
                    "Monthly salary",
                    style = MaterialTheme.typography.bodyLarge
                )

                Text(
                    Money.format(salary),
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft
                )
            }

            TextButton(onClick = onEditSalary) {
                Text("Edit")
            }
        }

        HorizontalDivider(color = Hairline)

        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {

                Text(
                    "Log this month's salary",
                    style = MaterialTheme.typography.bodyLarge
                )

                Text(
                    if (hasSalary)
                        "Already logged this month"
                    else
                        "Adds ${Money.format(salary)} to income today",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft
                )
            }

            Button(
                onClick = onLogSalary,
                enabled = !hasSalary,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Log")
            }
        }

        HorizontalDivider(color = Hairline)

        TextButton(
            onClick = onExport,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Export transactions as CSV")
        }

        // No sample-data reset button in this version.
    }
}

@Composable
private fun AmountDialog(
    title: String,
    label: String,
    initial: String,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember {
        mutableStateOf(initial)
    }

    var tried by remember {
        mutableStateOf(false)
    }

    val value = Money.parse(text)

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text(title)
        },

        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { s ->
                    text = s.filter {
                        it.isDigit() || it == '.'
                    }
                },
                label = {
                    Text(label)
                },
                prefix = {
                    Text("₹")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                isError = tried && value == null,
                supportingText = {
                    if (tried && value == null) {
                        Text("Enter an amount above ₹0, up to 2 decimals.")
                    }
                }
            )
        },

        confirmButton = {
            TextButton(
                onClick = {
                    if (value == null) {
                        tried = true
                    } else {
                        onConfirm(value)
                    }
                }
            ) {
                Text("Save")
            }
        },

        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalDialog(
    existing: SavingsGoal?,
    today: LocalDate,
    onConfirm: (SavingsGoal) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember {
        mutableStateOf(existing?.name ?: "")
    }

    var target by remember {
        mutableStateOf(
            existing?.let {
                plainAmount(it.targetMinor)
            } ?: ""
        )
    }

    var saved by remember {
        mutableStateOf(
            existing?.let {
                plainAmount(it.savedMinor)
            } ?: ""
        )
    }

    var deadline by remember {
        mutableLongStateOf(
            existing?.deadline
                ?: today.plusMonths(6).toEpochDay()
        )
    }

    var showPicker by remember {
        mutableStateOf(false)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    val keyboard = KeyboardOptions(
        keyboardType = KeyboardType.Decimal
    )

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text(
                if (existing == null)
                    "New savings goal"
                else
                    "Edit savings goal"
            )
        },

        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                    },
                    label = {
                        Text("Goal name")
                    },
                    singleLine = true
                )

                OutlinedTextField(
                    value = target,
                    onValueChange = { s ->
                        target = s.filter {
                            it.isDigit() || it == '.'
                        }
                    },
                    label = {
                        Text("Target")
                    },
                    prefix = {
                        Text("₹")
                    },
                    singleLine = true,
                    keyboardOptions = keyboard
                )

                OutlinedTextField(
                    value = saved,
                    onValueChange = { s ->
                        saved = s.filter {
                            it.isDigit() || it == '.'
                        }
                    },
                    label = {
                        Text("Saved so far")
                    },
                    prefix = {
                        Text("₹")
                    },
                    singleLine = true,
                    keyboardOptions = keyboard
                )

                OutlinedButton(
                    onClick = {
                        showPicker = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Deadline: " +
                                LocalDate.ofEpochDay(deadline).format(dateFmt)
                    )
                }

                error?.let {
                    Text(
                        it,
                        color = Red,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        },

        confirmButton = {
            TextButton(
                onClick = {

                    val targetAmount = Money.parse(target)
                    val savedAmount = Plan.parseAmountOrZero(saved)

                    error = when {
                        name.isBlank() ->
                            "Give your goal a name."

                        targetAmount == null ->
                            "Enter a target above ₹0."

                        savedAmount == null ->
                            "Saved amount must be 0 or more."

                        deadline <= today.toEpochDay() ->
                            "Pick a deadline in the future."

                        else -> null
                    }

                    if (error == null) {

                        onConfirm(
                            SavingsGoal(
                                name = name.trim(),
                                targetMinor = targetAmount!!,
                                savedMinor = savedAmount!!,
                                deadline = deadline
                            )
                        )
                    }
                }
            ) {
                Text("Save")
            }
        },

        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showPicker) {

        val state = rememberDatePickerState(
            initialSelectedDateMillis =
                deadline * 86_400_000L
        )

        DatePickerDialog(
            onDismissRequest = {
                showPicker = false
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            deadline = Math.floorDiv(
                                it,
                                86_400_000L
                            )
                        }

                        showPicker = false
                    }
                ) {
                    Text("Done")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = {
                        showPicker = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryDialog(
    existing: List<Category>,
    onConfirm: (String, String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember {
        mutableStateOf("")
    }

    var emoji by remember {
        mutableStateOf(emojiChoices.first())
    }

    var color by remember {
        mutableLongStateOf(colorChoices.first())
    }

    var tried by remember {
        mutableStateOf(false)
    }

    val error = Plan.categoryNameError(name, existing)

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text("New category")
        },

        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                    },
                    label = {
                        Text("Name")
                    },
                    singleLine = true,
                    isError = tried && error != null,
                    supportingText = {
                        if (tried && error != null) {
                            Text(error)
                        }
                    }
                )

                Text(
                    "Icon",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    emojiChoices.forEach { e ->

                        FilterChip(
                            selected = emoji == e,
                            onClick = {
                                emoji = e
                            },
                            label = {
                                Text(e)
                            }
                        )
                    }
                }

                Text(
                    "Color",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    colorChoices.forEach { c ->

                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .then(
                                    if (color == c)
                                        Modifier.border(
                                            3.dp,
                                            Ink,
                                            CircleShape
                                        )
                                    else
                                        Modifier
                                )
                                .clickable {
                                    color = c
                                }
                        )
                    }
                }
            }
        },

        confirmButton = {
            TextButton(
                onClick = {
                    if (error != null) {
                        tried = true
                    } else {
                        onConfirm(
                            name.trim(),
                            emoji,
                            color
                        )
                    }
                }
            ) {
                Text("Add")
            }
        },

        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}