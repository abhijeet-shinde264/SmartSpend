package com.abhi.smartspend.ui.activity


import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.abhi.smartspend.data.*
import com.abhi.smartspend.ui.EmptyState
import com.abhi.smartspend.ui.SpendScreenTitle
import com.abhi.smartspend.ui.TxnRow
import com.abhi.smartspend.ui.categoryEmoji
import com.abhi.smartspend.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityScreen(
    txns: List<Txn>,
    categories: List<Category>,
    filter: TxnFilter,
    onFilterChange: (TxnFilter) -> Unit,
    onTxnClick: (Txn) -> Unit,
    onDelete: (Txn) -> Unit,
    onAddTxn: () -> Unit,
    padding: PaddingValues
) {
    val today = LocalDate.now()
    val catById = remember(categories) { categories.associateBy { it.id } }
    val filtered = remember(txns, filter, catById) { filter.apply(txns, catById, today) }
    val spent = remember(filtered) { filtered.filter { it.type == TxType.EXPENSE }.sumOf { it.amountMinor } }
    val income = remember(filtered) { filtered.filter { it.type == TxType.INCOME }.sumOf { it.amountMinor } }
    val grouped = remember(filtered) { filtered.groupBy { it.date } } // already newest first

    var showFilters by rememberSaveable { mutableStateOf(false) }
    var minText by rememberSaveable { mutableStateOf(filter.minMinor?.let { plainAmount(it) } ?: "") }
    var maxText by rememberSaveable { mutableStateOf(filter.maxMinor?.let { plainAmount(it) } ?: "") }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    fun clearAll() { minText = ""; maxText = ""; onFilterChange(TxnFilter()) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, top + 12.dp, 20.dp, padding.calculateBottomPadding() + 96.dp)
    ) {
        item {
            SpendScreenTitle(
            title = "Activity",
            subtitle = "Your transactions"
        ) }

        item {
            Spacer(Modifier.height(12.dp))
            TextField(
                value = filter.query,
                onValueChange = { onFilterChange(filter.copy(query = it)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                placeholder = { Text("Search notes, categories, amounts") },
                trailingIcon = {
                    if (filter.query.isNotEmpty())
                        TextButton(onClick = { onFilterChange(filter.copy(query = "")) }) { Text("Clear") }
                },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Track, unfocusedContainerColor = Track,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent
                )
            )
        }

        item {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showFilters = !showFilters }) {
                    Text(if (filter.activeCount > 0) "Filters (${filter.activeCount})" else "Filters")
                }
                Spacer(Modifier.weight(1f))
                if (filter.isActive) TextButton(onClick = { clearAll() }) { Text("Clear all") }
            }
        }

        item {
            AnimatedVisibility(showFilters) {
                Card(Modifier.padding(bottom = 8.dp), shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Sheet)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Type", style = MaterialTheme.typography.labelMedium, color = InkSoft)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf<Pair<TxType?, String>>(null to "All", TxType.EXPENSE to "Expenses", TxType.INCOME to "Income")
                                .forEach { (t, label) ->
                                    FilterChip(selected = filter.type == t,
                                        onClick = { onFilterChange(filter.copy(type = t)) },
                                        label = { Text(label) })
                                }
                        }
                        Text("Period", style = MaterialTheme.typography.labelMedium, color = InkSoft)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Period.entries.forEach { p ->
                                FilterChip(selected = filter.period == p,
                                    onClick = { onFilterChange(filter.copy(period = p)) },
                                    label = { Text(p.label) })
                            }
                        }
                        Text("Category", style = MaterialTheme.typography.labelMedium, color = InkSoft)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            categories.forEach { c ->
                                val on = c.id in filter.categoryIds
                                FilterChip(selected = on,
                                    onClick = {
                                        val next = if (on) filter.categoryIds - c.id else filter.categoryIds + c.id
                                        onFilterChange(filter.copy(categoryIds = next))
                                    },
                                    label = { Text("${categoryEmoji(c.iconKey)} ${c.name}") })
                            }
                        }
                        Text("Amount", style = MaterialTheme.typography.labelMedium, color = InkSoft)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = minText,
                                onValueChange = { v ->
                                    val s = v.filter { it.isDigit() || it == '.' }
                                    minText = s
                                    onFilterChange(filter.copy(minMinor = Money.parse(s)))
                                },
                                modifier = Modifier.weight(1f), singleLine = true,
                                label = { Text("Min") }, prefix = { Text("₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = maxText,
                                onValueChange = { v ->
                                    val s = v.filter { it.isDigit() || it == '.' }
                                    maxText = s
                                    onFilterChange(filter.copy(maxMinor = Money.parse(s)))
                                },
                                modifier = Modifier.weight(1f), singleLine = true,
                                label = { Text("Max") }, prefix = { Text("₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (txns.isNotEmpty()) item {
            Text(
                "${filtered.size} transactions · Spent ${Money.format(spent)} · Income ${Money.format(income)}",
                style = MaterialTheme.typography.labelMedium, color = InkSoft,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }

        if (txns.isEmpty()) item {
            EmptyState(
                icon = "🧾",
                title = "Your ledger is empty",
                description = "Record a transaction to start your activity history.",
                actionLabel = "Add transaction",
                onAction = onAddTxn
            )
        } else if (filtered.isEmpty()) item {
            EmptyState(
                icon = "🔍",
                title = "No matching transactions",
                description = "Try changing your filters or clearing your search.",
                actionLabel = "Clear filters",
                onAction = { clearAll() }
            )
        }

        grouped.forEach { (day, list) ->
            item(key = "h$day") {
                Text(dayHeader(day, today), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 6.dp))
            }
            itemsIndexed(list, key = { _, t -> t.id }) { i, t ->
                SwipeRow(
                    t = t, cat = catById[t.categoryId], today = today,
                    first = i == 0, last = i == list.lastIndex,
                    onClick = { onTxnClick(t) }, onDelete = { onDelete(t) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeRow(
    t: Txn, cat: Category?, today: LocalDate,
    first: Boolean, last: Boolean,
    onClick: () -> Unit, onDelete: () -> Unit
) {
    val r = 16.dp
    val shape = RoundedCornerShape(
        topStart = if (first) r else 0.dp, topEnd = if (first) r else 0.dp,
        bottomStart = if (last) r else 0.dp, bottomEnd = if (last) r else 0.dp
    )
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { v ->
            if (v == SwipeToDismissBoxValue.EndToStart) { onDelete(); true } else false
        }
    )
    SwipeToDismissBox(
        state = state,
        modifier = Modifier.clip(shape),
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(Modifier.fillMaxSize().background(Red).padding(end = 24.dp), contentAlignment = Alignment.CenterEnd) {
                Text("Delete", color = Color.White, style = MaterialTheme.typography.titleMedium)
            }
        }
    ) {
        Column(Modifier.background(Sheet)) {
            TxnRow(t, cat, today, onClick)
            if (!last) HorizontalDivider(Modifier.padding(start = 68.dp), color = Hairline)
        }
    }
}

private fun dayHeader(epoch: Long, today: LocalDate): String = when (today.toEpochDay() - epoch) {
    0L -> "Today"
    1L -> "Yesterday"
    else -> LocalDate.ofEpochDay(epoch).format(DateTimeFormatter.ofPattern("EEE, d MMM"))
}