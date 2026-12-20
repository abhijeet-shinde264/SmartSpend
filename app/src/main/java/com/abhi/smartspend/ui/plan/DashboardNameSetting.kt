package com.abhi.smartspend.ui.plan

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abhi.smartspend.ui.theme.InkSoft

@Composable
fun DashboardNameSetting(
    name: String,
    onSave: (String) -> Unit
) {
    var showDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var draft by rememberSaveable {
        mutableStateOf(name)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "Dashboard name",
                style = MaterialTheme.typography.bodyLarge
            )

            Text(
                name,
                style = MaterialTheme.typography.labelMedium,
                color = InkSoft
            )
        }

        TextButton(
            onClick = {
                draft = name
                showDialog = true
            }
        ) {
            Text("Edit")
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                showDialog = false
            },
            title = {
                Text("Edit dashboard name")
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = {
                            draft = it.take(30)
                        },
                        label = {
                            Text("Dashboard name")
                        },
                        supportingText = {
                            Text("${draft.length}/30")
                        },
                        singleLine = true
                    )

                    TextButton(
                        onClick = {
                            draft = "SmartSpend"
                        }
                    ) {
                        Text("Restore default")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSave(draft.trim())
                        showDialog = false
                    },
                    enabled = draft.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}