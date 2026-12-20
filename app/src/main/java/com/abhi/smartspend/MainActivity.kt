package com.abhi.smartspend

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.abhi.smartspend.ui.theme.SmartSpendTheme
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abhi.smartspend.data.Money
import com.abhi.smartspend.data.Repo
import com.abhi.smartspend.data.TxType
import com.abhi.smartspend.ui.theme.Canvas
import java.time.LocalDate
import android.graphics.Color
import androidx.activity.viewModels
import com.abhi.smartspend.ui.AppRoot
import com.abhi.smartspend.ui.MainViewModel
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowCompat
import com.abhi.smartspend.data.ThemeMode
import com.abhi.smartspend.ui.onboarding.OnboardingScreen
import androidx.compose.foundation.background


class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            )
        )

        setContent {
            val mode by vm.themeMode.collectAsStateWithLifecycle()

            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            SideEffect {
                WindowCompat.getInsetsController(
                    window, window.decorView
                ).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }

            val onboardingComplete by
            vm.onboardingComplete.collectAsStateWithLifecycle()

            SmartSpendTheme(darkTheme = dark) {
                when (onboardingComplete) {
                    null -> {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    MaterialTheme.colorScheme.background
                                )
                        )
                    }

                    false -> {
                        OnboardingScreen(
                            onFinish = vm::finishOnboarding
                        )
                    }

                    true -> {
                        AppRoot(vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun DataCheck(repo: Repo) {
    val txns by repo.txns.collectAsStateWithLifecycle(emptyList())
    val first = LocalDate.now().withDayOfMonth(1).toEpochDay()
    val month = txns.filter { it.date >= first }
    val income = month.filter { it.type == TxType.INCOME }.sumOf { it.amountMinor }
    val spent = month.filter { it.type == TxType.EXPENSE }.sumOf { it.amountMinor }

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text("SmartSpend", style = MaterialTheme.typography.displayLarge)
        Text("Data layer ready. Dashboard arrives in Step 2.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row2("Income this month", Money.format(income))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row2("Spent this month", Money.format(spent))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row2("Balance", Money.format(income - spent, showSign = true))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row2("Transactions stored", txns.size.toString())
            }
        }
    }
}

@Composable
private fun Row2(label: String, value: String) =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }