package com.abhi.smartspend.ui.home


import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.abhi.smartspend.data.*
import com.abhi.smartspend.ui.TxnRow
import com.abhi.smartspend.ui.SpendScreenTitle
import com.abhi.smartspend.ui.EmptyState
import com.abhi.smartspend.ui.theme.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

private data class Greeting(
    val text: String,
    val icon: ImageVector
)

private fun greetingFor(
    time: LocalTime = LocalTime.now()
): Greeting = when (time.hour) {

    in 5..11 -> Greeting(
        "Good morning",
        Icons.Outlined.WbSunny
    )

    in 12..16 -> Greeting(
        "Good afternoon",
        Icons.Outlined.WbSunny
    )

    in 17..20 -> Greeting(
        "Good evening",
        Icons.Outlined.WbTwilight
    )

    else -> Greeting(
        "Welcome back",
        Icons.Outlined.NightsStay
    )
}

@Composable
fun HomeScreen(
    txns: List<Txn>,
    categories: List<Category>,
    budgetLimit: Long,
    banner: Banner?,
    onBanner: () -> Unit,
    onTxnClick: (Txn) -> Unit,
    onSeeAll: () -> Unit,
    padding: PaddingValues,
    onAddTxn: () -> Unit,
    dashboardName: String
) {

    // Refresh the greeting periodically while this screen is displayed.
    val currentTime by produceState(
        initialValue = LocalTime.now()
    ) {
        while (true) {
            value = LocalTime.now()
            delay(60_000L)
        }
    }

    val today = LocalDate.now()

    val greeting = remember(currentTime) {
        greetingFor(currentTime)
    }

    val summary = remember(txns, today) {
        Calc.summary(
            txns,
            YearMonth.from(today)
        )
    }

    val catById = remember(categories) {
        categories.associateBy { it.id }
    }

    val top = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding()

    val contentPadding = PaddingValues(
        start = 20.dp,
        top = top + 12.dp,
        end = 20.dp,
        bottom = padding.calculateBottomPadding() + 96.dp
    )

    val displayName = dashboardName
        .trim()
        .ifBlank { "SmartSpend" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // Greeting and monthly overview
        item {

            Column {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        text = "${greeting.text}, $displayName",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        color = Blue
                    )

                    Spacer(Modifier.width(8.dp))

                    Icon(
                        imageVector = greeting.icon,
                        contentDescription = null,
                        tint = Blue,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(Modifier.height(6.dp))

                SpendScreenTitle(
                    title = "Monthly overview",
                    subtitle = Calc.monthTitle(today)
                )
            }
        }

        // EMI reminder banner
        if (banner != null) {

            item {
                BannerCard(
                    b = banner,
                    onClick = onBanner
                )
            }
        }

        // Monthly net balance
        item {
            BalanceCard(summary)
        }

        // Income remaining after expenses
        item {
            SavingsSnapshot(summary)
        }

        // Monthly budget progress
        item {

            BudgetCard(
                spent = summary.expenses,
                limit = budgetLimit,
                today = today
            )
        }

        // Recent transactions heading
        item {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "Recent transactions",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineMedium
                )

                if (txns.isNotEmpty()) {

                    TextButton(
                        onClick = onSeeAll
                    ) {
                        Text("View all")
                    }
                }
            }
        }

        // Recent transactions list
        item {

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Sheet
                )
            ) {

                if (txns.isEmpty()) {

                    EmptyState(
                        icon = "🧾",
                        title = "No transactions yet",
                        description = "Add your first income or expense to start tracking your money.",
                        actionLabel = "Add transaction",
                        onAction = onAddTxn
                    )

                } else {

                    val recent = txns.take(5)

                    recent.forEachIndexed { i, t ->

                        TxnRow(
                            t,
                            catById[t.categoryId],
                            today
                        ) {

                            onTxnClick(t)
                        }

                        if (i < recent.lastIndex) {

                            HorizontalDivider(
                                modifier = Modifier.padding(
                                    start = 68.dp
                                ),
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
private fun BannerCard(
    b: Banner,
    onClick: () -> Unit
) {

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = WarningSurface
        ),
        border = BorderStroke(
            1.dp,
            Red
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = 12.dp
                )
        ) {

            Text(
                text = b.notice.title,
                style = MaterialTheme.typography.titleMedium,
                color = Red
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = b.notice.body,
                style = MaterialTheme.typography.labelMedium,
                color = InkSoft
            )
        }
    }
}

@Composable
private fun BalanceCard(
    s: Calc.Summary
) {

    val gradient = Brush.linearGradient(
        listOf(
            Color(0xFF39249A),
            Color(0xFF7042C0),
            Color(0xFF9A408F)
        )
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF39249A)
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(22.dp)
        ) {

            Text(
                text = "Monthly net balance",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFE5DCFF)
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = Money.format(s.balance),
                style = MaterialTheme.typography.displayMedium,
                color = if (s.balance < 0) {
                    Color(0xFFFFB8C2)
                } else {
                    Color.White
                }
            )

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Stat(
                    label = "Income",
                    value = Money.format(s.income),
                    color = Color(0xFFA5F4CF),
                    modifier = Modifier.weight(1f)
                )

                Stat(
                    label = "Expenses",
                    value = Money.format(s.expenses),
                    color = Color(0xFFFFD0E7),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun Stat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier
) {

    Column(
        modifier = modifier
            .background(
                Color.White.copy(alpha = 0.12f),
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
    ) {

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFE5DCFF)
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = color
        )
    }
}

@Composable
private fun SavingsSnapshot(
    s: Calc.Summary
) {

    // Allow negative rates when expenses exceed income.
    val savingsRate = if (s.income > 0) {

        (
                s.balance.toDouble() /
                        s.income.toDouble() * 100
                ).toInt()

    } else {
        0
    }

    // Progress indicators must stay between 0 and 1.
    val progress = (savingsRate / 100f)
        .coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.secondaryContainer
        )
    ) {

        Column(
            modifier = Modifier.padding(20.dp)
        ) {

            Text(
                text = "Income left this month",
                style = MaterialTheme.typography.titleMedium,
                color =
                    MaterialTheme.colorScheme.onSecondaryContainer
            )

            Spacer(Modifier.height(8.dp))

            if (s.income <= 0) {

                Text(
                    text = "Add income to calculate your savings rate.",
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        MaterialTheme.colorScheme.onSecondaryContainer
                )

            } else {

                Text(
                    text = "$savingsRate%",
                    style = MaterialTheme.typography.displayMedium,
                    color = if (savingsRate < 0) {
                        Red
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    }
                )

                Spacer(Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(
                            RoundedCornerShape(4.dp)
                        ),
                    color = if (savingsRate < 0) {
                        Red
                    } else {
                        Green
                    },
                    trackColor = Track
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = when {

                        s.balance < 0 ->
                            "Expenses exceed this month's income."

                        s.balance == 0L ->
                            "Your expenses equal this month's income."

                        else ->
                            "Percentage of income remaining after expenses this month."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun BudgetCard(
    spent: Long,
    limit: Long,
    today: LocalDate
) {

    val fraction = if (limit > 0) {
        spent.toFloat() / limit.toFloat()
    } else {
        0f
    }

    val bar = when {

        fraction > 1f -> Red

        fraction > 0.85f -> Orange

        else -> Blue
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Sheet
        )
    ) {

        Column(
            modifier = Modifier.padding(20.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "Monthly budget",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )

                if (limit > 0) {

                    Text(
                        text = "${Money.format(spent)} of ${Money.format(limit)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSoft
                    )
                }
            }

            if (limit > 0) {

                Spacer(Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = {
                        fraction.coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(
                            RoundedCornerShape(4.dp)
                        ),
                    color = bar,
                    trackColor = Track
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = Calc.headline(
                        spent,
                        limit,
                        today
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )

            } else {

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Set a monthly budget in Plan to track your progress.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft
                )
            }
        }
    }
}