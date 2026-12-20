package com.abhi.smartspend.ui


import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.abhi.smartspend.data.*
import com.abhi.smartspend.ui.theme.*
import java.time.LocalDate

private fun plain(minor: Long) =
    if (minor % 100 == 0L) (minor / 100).toString() else "%d.%02d".format(minor / 100, minor % 100)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TxnSheet(
    existing: Txn?,
    categories: List<Category>,
    onSave: (Txn) -> Unit,
    onDelete: (Txn) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focus = remember { FocusRequester() }
    var type by remember { mutableStateOf(existing?.type ?: TxType.EXPENSE) }
    var amountText by remember { mutableStateOf(existing?.let { plain(it.amountMinor) } ?: "") }
    var categoryId by remember { mutableStateOf(existing?.categoryId) }
    var source by remember { mutableStateOf(existing?.incomeSource ?: IncomeSource.SALARY) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var date by remember { mutableLongStateOf(existing?.date ?: LocalDate.now().toEpochDay()) }
    var showPicker by remember { mutableStateOf(false) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }

    val amount = Money.parse(amountText)
    val amountError = amountText.isNotBlank() && (amount == null || amount <= 0L)
    val selectedCategory = categories.firstOrNull { it.id == categoryId }
    val canSave = amount != null && amount > 0L &&
            (type != TxType.EXPENSE || categoryId != null)

    LaunchedEffect(Unit) { if (existing == null) runCatching { focus.requestFocus() } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding()
                .padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(if (existing == null) "New Transaction" else "Edit Transaction",
                style = MaterialTheme.typography.headlineMedium)

            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(TxType.EXPENSE to "Expense", TxType.INCOME to "Income").forEachIndexed { i, (t, label) ->
                    SegmentedButton(
                        selected = type == t, onClick = { type = t },
                        shape = SegmentedButtonDefaults.itemShape(i, 2)
                    ) { Text(label) }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { v -> amountText = v.filter { it.isDigit() || it == '.' } },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                label = { Text("Amount") },
                prefix = { Text("₹") },
                textStyle = MaterialTheme.typography.headlineMedium,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = amountError,
                supportingText = { if (amountError) Text("Enter an amount above ₹0, with up to 2 decimals.") },
                shape = RoundedCornerShape(14.dp)
            )

            if (type == TxType.EXPENSE) {
                Text("Category", style = MaterialTheme.typography.labelMedium, color = InkSoft)

                ExposedDropdownMenuBox(
                    expanded = categoryMenuExpanded,
                    onExpandedChange = { categoryMenuExpanded = !categoryMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCategory?.let {
                            "${categoryEmoji(it.iconKey)} ${it.name}"
                        } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        label = { Text("Select category") },
                        placeholder = { Text("Choose an expense category") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded)
                        },
                        isError = categoryId == null,
                        supportingText = {
                            if (categoryId == null) Text("Please select a category.")
                        },
                        shape = RoundedCornerShape(14.dp)
                    )

                    ExposedDropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        categories.sortedBy { category ->
                            when {
                                category.name.trim().equals("Other", ignoreCase = true) -> 2
                                category.name.trim().equals("EMI", ignoreCase = true) -> 1
                                else -> 0
                            }
                        }.forEach { category ->
                            DropdownMenuItem(
                                text = { Text("${categoryEmoji(category.iconKey)} ${category.name}") },
                                onClick = {
                                    categoryId = category.id
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            } else {
                Text("Source", style = MaterialTheme.typography.labelMedium, color = InkSoft)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = source == IncomeSource.SALARY, onClick = { source = IncomeSource.SALARY },
                        label = { Text("💼 Salary") })
                    FilterChip(selected = source == IncomeSource.SIDE, onClick = { source = IncomeSource.SIDE },
                        label = { Text("✨ Side income") })
                }
            }

            OutlinedTextField(
                value = note, onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Note (optional)") },
                singleLine = true, shape = RoundedCornerShape(14.dp)
            )

            OutlinedButton(onClick = { showPicker = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Text("Date: ${Calc.dateLabel(date, LocalDate.now())}")
            }

            Button(
                onClick = {
                    amount?.takeIf { it > 0L }?.let { validAmount ->
                        onSave(
                            Txn(
                                id = existing?.id ?: 0,
                                type = type,
                                amountMinor = validAmount,
                                categoryId = if (type == TxType.EXPENSE) categoryId else null,
                                incomeSource = if (type == TxType.INCOME) source else null,
                                note = note.trim(),
                                date = date
                            )
                        )
                    }
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(when {
                    existing != null -> "Save changes"
                    type == TxType.EXPENSE -> "Add expense"
                    else -> "Add income"
                })
            }

            if (existing != null) {
                TextButton(onClick = { onDelete(existing) }, Modifier.fillMaxWidth()) {
                    Text("Delete transaction", color = Red)
                }
            }
        }
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = date * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { date = Math.floorDiv(it, 86_400_000L) }
                    showPicker = false
                }) { Text("Done") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }
}