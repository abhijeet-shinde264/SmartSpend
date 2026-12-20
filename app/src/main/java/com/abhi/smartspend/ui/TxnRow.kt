package com.abhi.smartspend.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.abhi.smartspend.data.*
import com.abhi.smartspend.ui.theme.*
import java.time.LocalDate

@Composable
fun TxnRow(
    t: Txn,
    cat: Category?,
    today: LocalDate,
    onClick: () -> Unit
) {
    val isIncome = t.type == TxType.INCOME

    val tint = if (isIncome) Green
    else Color(cat?.colorHex ?: 0xFF8E8E93)

    val emoji = when {
        isIncome && t.incomeSource == IncomeSource.SIDE -> "✨"
        isIncome -> "💼"
        else -> categoryEmoji(cat?.iconKey ?: "more")
    }

    val kind = if (isIncome) {
        if (t.incomeSource == IncomeSource.SIDE)
            "Side income" else "Salary"
    } else {
        cat?.name ?: "Uncategorised"
    }

    val amount = if (isIncome)
        "+${Money.format(t.amountMinor)}"
    else Money.format(t.amountMinor)

    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = "Edit transaction",
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        val stacked = maxWidth < 320.dp * fontScale

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.15f))
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center
            ) {
                Text(emoji)
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    t.note.ifBlank { kind },
                    style = MaterialTheme.typography.bodyLarge
                )

                Text(
                    "${Calc.dateLabel(t.date, today)}, $kind",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft
                )

                if (stacked) {
                    Text(
                        amount,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isIncome) Green else Ink
                    )
                }
            }

            if (!stacked) {
                Spacer(Modifier.width(8.dp))

                Text(
                    amount,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isIncome) Green else Ink
                )
            }
        }
    }
}