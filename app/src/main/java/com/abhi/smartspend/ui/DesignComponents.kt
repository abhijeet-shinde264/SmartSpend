package com.abhi.smartspend.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.abhi.smartspend.ui.theme.Blue
import com.abhi.smartspend.ui.theme.InkSoft

@Composable
fun SpendScreenTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(
            title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.displayLarge,
            color = Blue
        )

        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))

            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = InkSoft
            )
        }
    }
}

@Composable
fun SpendSectionHeading(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        title,
        modifier = modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineMedium
    )
}