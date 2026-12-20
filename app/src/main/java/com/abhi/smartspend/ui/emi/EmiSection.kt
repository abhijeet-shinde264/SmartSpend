package com.abhi.smartspend.ui.emi


import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abhi.smartspend.data.*
import com.abhi.smartspend.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.draw.clip
import com.abhi.smartspend.ui.EmptyState

@Composable
fun EmiSection(
    emis: List<Emi>,
    paid: Map<Long, Set<String>>,
    onNew: () -> Unit,
    onEdit: (Emi) -> Unit,
    onMarkPaid: (EmiDue) -> Unit
) {
    val today = LocalDate.now()
    val summaries = remember(emis, paid) { emis.map { EmiPlan.summarize(it, today, paid[it.id].orEmpty()) } }
    val monthly = remember(summaries) { EmiPlan.monthlyTotal(summaries) }
    val toPay = remember(emis, paid) { EmiLogic.stillToPay(emis, today, paid) }

    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Sheet)) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("EMIs", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onNew) { Text("+ New") }
            }
            if (summaries.isEmpty()) {
                EmptyState(
                    icon = "📅",
                    title = "No EMIs added",
                    description = "Track monthly installments and receive reminders before each debit.",
                    actionLabel = "Add EMI",
                    onAction = onNew
                )
            } else {
                Text("${Money.format(monthly)} a month · ${Money.format(toPay)} still to pay this month",
                    style = MaterialTheme.typography.labelMedium, color = InkSoft)
                Spacer(Modifier.height(4.dp))
                summaries.forEachIndexed { i, s ->
                    EmiRow(s, today, onEdit = { onEdit(s.emi) }, onMarkPaid = onMarkPaid)
                    if (i < summaries.lastIndex) HorizontalDivider(color = Hairline)
                }
            }
        }
    }
}

@Composable
private fun EmiRow(
    s: EmiSummary,
    today: LocalDate,
    onEdit: () -> Unit,
    onMarkPaid: (EmiDue) -> Unit
) {
    val current = s.overdue
        ?: s.thisMonth?.takeIf { it.paid }
        ?: s.next
        ?: s.thisMonth

    val total = s.emi.totalInstallments

    val dateFormat = DateTimeFormatter.ofPattern(
        "d MMM yyyy",
        Locale.ENGLISH
    )

    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    s.emi.name,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    Money.format(s.emi.amountMinor),
                    color = Blue,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(Modifier.height(6.dp))

            Text(
                EmiPlan.status(s, today),
                color = if (s.overdue != null) Red else InkSoft,
                style = MaterialTheme.typography.bodyMedium
            )

            s.next?.takeIf { s.emi.active }?.let { next ->
                Text(
                    "Next debit: ${next.due.format(dateFormat)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft
                )
            }

            if (current != null && total != null && total > 0) {
                Spacer(Modifier.height(12.dp))

                Text(
                    "Installment ${current.installmentNo} of $total",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft
                )

                Spacer(Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = {
                        (current.installmentNo.toFloat() / total)
                            .coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Green,
                    trackColor = Track
                )
            }
        }

        if (s.canMarkPaid) {
            val due = s.overdue ?: s.thisMonth

            if (due != null) {
                TextButton(
                    onClick = { onMarkPaid(due) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Mark paid")
                }
            }
        }
    }
}