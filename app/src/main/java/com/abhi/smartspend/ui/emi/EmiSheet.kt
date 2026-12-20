package com.abhi.smartspend.ui.emi

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.abhi.smartspend.data.*
import com.abhi.smartspend.ui.categoryEmoji
import com.abhi.smartspend.ui.theme.*
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EmiSheet(
    existing: Emi?,
    emiCategory: Category?,
    onSave: (Emi) -> Unit,
    onDelete: (Emi) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var amount by remember { mutableStateOf(existing?.let { plainAmount(it.amountMinor) } ?: "") }
    var dueDay by remember { mutableStateOf(existing?.dueDay?.toString() ?: "") }
    var total by remember { mutableStateOf(existing?.totalInstallments?.toString() ?: "") }
    var nextNo by remember { mutableStateOf(existing?.let { EmiForm.nextInstallmentNo(it, today).toString() } ?: "1") }
    //var categoryId by remember { mutableStateOf(existing?.categoryId ?: defaultCategoryId) }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var errors by remember { mutableStateOf<Map<EmiField, String>>(emptyMap()) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding()
                .padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (existing == null) "New EMI" else "Edit EMI", style = MaterialTheme.typography.headlineMedium)

            Field("Name", name, { name = it }, errors[EmiField.NAME], hint = "For example, Phone EMI")
            Field("Amount per month", amount, { amount = it.filter { c -> c.isDigit() || c == '.' } },
                errors[EmiField.AMOUNT], number = true, prefix = "₹")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Field("Due day", dueDay, { dueDay = it.filter(Char::isDigit) }, errors[EmiField.DUE_DAY],
                    Modifier.weight(1f), number = true, hint = "Day of month")
                Field("Total installments", total, { total = it.filter(Char::isDigit) }, errors[EmiField.TOTAL],
                    Modifier.weight(1f), number = true, hint = "Empty if no end")
            }
            Field("Next installment number", nextNo, { nextNo = it.filter(Char::isDigit) }, errors[EmiField.NEXT_NO],
                number = true, hint = "Use 1 if the first debit is still to come")

            Text("Category", style = MaterialTheme.typography.labelMedium, color = InkSoft)
            FilterChip(
                selected = true, onClick = {},
                label = { Text("${categoryEmoji(emiCategory?.iconKey ?: "emi")} ${emiCategory?.name ?: "EMI"}") }
            )

            if (existing != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Active", style = MaterialTheme.typography.bodyLarge)
                        Text("Turn off to pause tracking and reminders", style = MaterialTheme.typography.labelMedium, color = InkSoft)
                    }
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }

            if (errors.isNotEmpty()) {
                Text(
                    "Please correct the highlighted fields before saving.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(
                onClick = {
                    val result = EmiForm.validate(
                        existing?.id ?: 0,
                        name,
                        amount,
                        dueDay,
                        total,
                        nextNo,
                        emiCategory?.id,
                        active,
                        today
                    )

                    errors = result.errors
                    result.emi?.let(onSave)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (existing == null) "Add EMI" else "Save changes")
            }
        }
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete \"${existing.name}\"?") },
            text = { Text("Expenses you already logged for it stay in your Ledger. Reminders for it stop.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete(existing) }) { Text("Delete", color = Red) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Field(
    label: String, value: String, onChange: (String) -> Unit, error: String?,
    modifier: Modifier = Modifier.fillMaxWidth(), number: Boolean = false, prefix: String? = null, hint: String? = null
) {
    val message = error ?: hint
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = modifier,
        label = { Text(label) }, singleLine = true, isError = error != null,
        prefix = prefix?.let { { Text(it) } },
        supportingText = message?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = when {
                prefix == "₹" -> KeyboardType.Decimal
                number -> KeyboardType.Number
                else -> KeyboardType.Text
            }
        ),
        shape = RoundedCornerShape(14.dp)
    )
}