package com.abhi.smartspend.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.abhi.smartspend.data.*
import com.abhi.smartspend.ui.EmptyState
import com.abhi.smartspend.ui.SpendScreenTitle
import com.abhi.smartspend.ui.SpendSectionHeading
import com.abhi.smartspend.ui.categoryEmoji
import com.abhi.smartspend.ui.theme.*
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

@Composable
fun InsightsScreen(
    txns: List<Txn>,
    categories: List<Category>,
    budgetLimit: Long,
    padding: PaddingValues
) {
    val today = LocalDate.now()

    val catById = remember(categories) {
        categories.associateBy { it.id }
    }

    val mi = remember(txns, catById, today) {
        Insights.monthInsights(txns, catById, today)
    }

    val cats = remember(txns, catById, today) {
        Insights.categoryTotals(
            txns,
            catById,
            YearMonth.from(today)
        )
    }

    var mode by rememberSaveable {
        mutableIntStateOf(0)
    }

    val bars = remember(txns, mode, today) {
        if (mode == 0) {
            Insights.weekBars(txns, today)
        } else {
            Insights.monthBars(txns, today)
        }
    }

    var sel by remember(mode) {
        mutableIntStateOf(-1)
    }

    val selected = if (sel in bars.indices) {
        sel
    } else {
        bars.lastIndex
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
            Column {
                SpendScreenTitle(
                    title = "Insights",
                    subtitle = Insights.headline(mi)
                )

                Text(
                    Insights.headline(mi),
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkSoft,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Sheet
                )
            ) {
                Column(
                    Modifier.padding(20.dp)
                ) {
                    SingleChoiceSegmentedButtonRow(
                        Modifier.fillMaxWidth()
                    ) {
                        listOf("Week", "Month").forEachIndexed { i, label ->
                            SegmentedButton(
                                selected = mode == i,
                                onClick = { mode = i },
                                shape = SegmentedButtonDefaults.itemShape(i, 2)
                            ) {
                                Text(label)
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        "Spent",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSoft
                    )

                    val selectedBar = bars.getOrNull(selected)

                    Text(
                        Money.format(selectedBar?.valueMinor ?: 0L),
                        style = MaterialTheme.typography.displayMedium,
                        color = Blue
                    )

                    selectedBar?.let {
                        Text(
                            it.detail,
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSoft
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    BarChart(
                        bars = bars,
                        selected = selected,
                        onSelect = { sel = it }
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        if (mode == 0) {
                            "Last 7 days: ${Money.format(bars.sumOf { it.valueMinor })} in total. Tap a bar for that day."
                        } else {
                            "Last 6 months. The current month is still in progress. Tap a bar for that month."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSoft
                    )
                }
            }
        }

        item {
            SectionTitle("This month")
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Sheet
                )
            ) {
                Column {
                    InsightRow(
                        "Spent so far",
                        Money.format(mi.spent),
                        Ink
                    )

                    Divider2()

                    InsightRow(
                        "Daily average",
                        Money.format(mi.dailyAvg),
                        Ink
                    )

                    Divider2()

                    InsightRow(
                        label = "Projected month-end",
                        value = mi.projected?.let {
                            Money.format(it)
                        } ?: "n/a",
                        valueColor = if (
                            mi.projected != null &&
                            budgetLimit > 0 &&
                            mi.projected > budgetLimit
                        ) {
                            Red
                        } else {
                            Ink
                        },
                        hint = if (budgetLimit > 0) {
                            "Budget ${Money.format(budgetLimit)}"
                        } else {
                            null
                        }
                    )

                    Divider2()

                    val change = mi.changePct

                    InsightRow(
                        label = "Vs last month",
                        value = when {
                            change == null -> "n/a"
                            change > 0 -> "▲ $change%"
                            change < 0 -> "▼ ${-change}%"
                            else -> "0%"
                        },
                        valueColor = when {
                            change == null || change == 0 -> Ink
                            change > 0 -> Red
                            else -> Green
                        },
                        hint = if (change == null) {
                            "No spending to compare yet"
                        } else {
                            "Same days last month: ${Money.format(mi.lastMonthToDate)}"
                        }
                    )

                    Divider2()

                    val savingsRate = mi.savingsRatePct

                    InsightRow(
                        label = "Savings rate",
                        value = savingsRate?.let {
                            "$it%"
                        } ?: "n/a",
                        valueColor = if (
                            savingsRate != null && savingsRate < 0
                        ) {
                            Red
                        } else {
                            Green
                        },
                        hint = "Share of this month's income you haven't spent"
                    )
                }
            }
        }

        item {
            SectionTitle("Where it went")
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Sheet
                )
            ) {
                if (cats.isEmpty()) {
                    EmptyState(
                        icon = "📊",
                        title = "No spending breakdown yet",
                        description = "Your category insights will appear after you record expenses this month."
                    )
                } else {
                    cats.forEachIndexed { i, ct ->
                        CategoryRow(
                            ct = ct,
                            spent = mi.spent
                        )

                        if (i < cats.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                color = Hairline
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    SpendSectionHeading(
        title = text,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun Divider2() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp),
        color = Hairline
    )
}

@Composable
private fun InsightRow(
    label: String,
    value: String,
    valueColor: Color,
    hint: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = 16.dp,
                vertical = 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.weight(1f)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge
            )

            if (hint != null) {
                Text(
                    hint,
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor
        )
    }
}

@Composable
private fun CategoryRow(
    ct: CatTotal,
    spent: Long
) {
    val color = Color(
        ct.category?.colorHex ?: 0xFF8E8E93
    )

    val pct = if (spent > 0) {
        (ct.totalMinor * 100.0 / spent).roundToInt()
    } else {
        0
    }

    val fraction = if (spent > 0) {
        (ct.totalMinor.toFloat() / spent)
            .coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier.padding(
            horizontal = 16.dp,
            vertical = 12.dp
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                categoryEmoji(
                    ct.category?.iconKey ?: "more"
                )
            )

            Spacer(Modifier.width(10.dp))

            Text(
                ct.category?.name ?: "Uncategorised",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge
            )

            Text(
                Money.format(ct.totalMinor),
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                "$pct%",
                modifier = Modifier.width(44.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelMedium,
                color = InkSoft
            )
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Track)
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun BarChart(
    bars: List<Bar>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    if (bars.isEmpty()) {
        Text(
            "No spending data available.",
            style = MaterialTheme.typography.bodyMedium,
            color = InkSoft
        )
        return
    }

    val max = (bars.maxOfOrNull { it.valueMinor } ?: 0L)
        .coerceAtLeast(1L)

    val track = Track
    val selectedColor = Blue

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .semantics {
                    stateDescription = bars.getOrNull(selected)?.let {
                        "${it.detail}, ${Money.format(it.valueMinor)}"
                    } ?: "No selected period"

                    customActions = bars.mapIndexed { index, bar ->
                        CustomAccessibilityAction(
                            label = "${bar.detail}, ${Money.format(bar.valueMinor)}"
                        ) {
                            onSelect(index)
                            true
                        }
                    }
                }
                .pointerInput(bars, onSelect) {
                    detectTapGestures { offset ->
                        if (size.width > 0) {
                            val index = (
                                    offset.x / size.width * bars.size
                                    ).toInt().coerceIn(
                                    0,
                                    bars.lastIndex
                                )

                            onSelect(index)
                        }
                    }
                }
        ) {
            val slot = size.width / bars.size
            val barW = slot * 0.5f

            bars.forEachIndexed { i, bar ->
                val h = if (bar.valueMinor == 0L) {
                    3.dp.toPx()
                } else {
                    (bar.valueMinor.toFloat() / max * size.height)
                        .coerceAtLeast(4.dp.toPx())
                }

                drawRoundRect(
                    color = when {
                        i == selected -> selectedColor
                        bar.valueMinor == 0L -> track
                        else -> selectedColor.copy(alpha = 0.40f)
                    },
                    topLeft = Offset(
                        x = i * slot + (slot - barW) / 2f,
                        y = size.height - h
                    ),
                    size = Size(
                        width = barW,
                        height = h
                    ),
                    cornerRadius = CornerRadius(
                        6.dp.toPx()
                    )
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            Modifier.fillMaxWidth()
        ) {
            bars.forEachIndexed { i, bar ->
                Text(
                    bar.label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (i == selected) Ink else InkSoft
                )
            }
        }
    }
}