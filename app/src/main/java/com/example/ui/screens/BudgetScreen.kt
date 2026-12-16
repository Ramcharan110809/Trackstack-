package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ExpenseCategory
import com.example.domain.FinanceCalculators
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.MonoMetricText
import com.example.ui.components.StatusBanner
import com.example.ui.components.TrackStackPageTopBar
import com.example.ui.components.categoryColor
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRed
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalTrackStackColors
import com.example.ui.viewmodel.TrackStackUiState
import kotlin.math.roundToInt

@Composable
fun BudgetScreen(
    state: TrackStackUiState,
    onBackToHome: () -> Unit,
    onSaveMonthlyBudget: (pocketMoney: Double, totalBudget: Double) -> Unit,
    onSaveCategoryBudget: (ExpenseCategory, Double) -> Unit,
    onClearBanner: () -> Unit
) {
    val bundle = state.bundle
    val extra = LocalTrackStackColors.current
    val symbol = bundle?.profile?.currencySymbol ?: "₹"
    val period = FinanceCalculators.currentPeriod()

    var pocketInput by remember { mutableStateOf("") }
    var budgetInput by remember { mutableStateOf("") }
    var editingCategory by remember { mutableStateOf<ExpenseCategory?>(null) }

    LaunchedEffect(bundle?.budget, bundle?.profile) {
        val pm = bundle?.budget?.monthlyPocketMoney?.takeIf { it > 0 } ?: bundle?.profile?.monthlyPocketMoney ?: 0.0
        val tb = bundle?.budget?.totalBudget ?: 0.0
        if (pocketInput.isEmpty() && pm > 0) pocketInput = pm.roundToInt().toString()
        if (budgetInput.isEmpty() && tb > 0) budgetInput = tb.roundToInt().toString()
    }

    val periodTx = bundle?.transactions?.filter { it.transactionDate.startsWith(period) }.orEmpty()
    val totalSpent = periodTx.sumOf { it.amount }
    val activeBudget = bundle?.budget?.totalBudget ?: 0.0
    val remaining = (activeBudget - totalSpent)
    val usagePct = if (activeBudget > 0) ((totalSpent / activeBudget) * 100).roundToInt() else 0

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TrackStackPageTopBar(title = "Monthly Budget ($period)", onBackToHome = onBackToHome) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.bannerMessage != null) {
                item {
                    StatusBanner(
                        message = state.bannerMessage,
                        isError = state.bannerIsError,
                        onDismiss = onClearBanner
                    )
                }
            }

            if (activeBudget > 0 && totalSpent > activeBudget) {
                item {
                    GlassCard(highlightGradient = true) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = CoralRed)
                            Column {
                                Text("Budget Exceeded Warning", style = MaterialTheme.typography.titleSmall, color = CoralRed)
                                Text(
                                    text = "You exceeded your monthly cap by ${formatCurrency(totalSpent - activeBudget, symbol)}.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(highlightGradient = true) {
                    Text("Monthly Pocket Money & Cap", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Spent ($usagePct%)", style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                            MonoMetricText(text = formatCurrency(totalSpent, symbol), color = CoralRed)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Remaining", style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                            MonoMetricText(
                                text = formatCurrency(remaining, symbol),
                                color = if (remaining >= 0) EmeraldMint else CoralRed
                            )
                        }
                    }
                    if (activeBudget > 0) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (totalSpent / activeBudget).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = when {
                                usagePct >= 100 -> CoralRed
                                usagePct >= 75 -> AmberGold
                                else -> EmeraldMint
                            },
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = pocketInput,
                        onValueChange = { pocketInput = it },
                        label = { Text("Monthly Pocket Money ($symbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_pocket_money_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = budgetInput,
                        onValueChange = { budgetInput = it },
                        label = { Text("Monthly Spending Budget ($symbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_total_input")
                    )
                    Spacer(Modifier.height(14.dp))
                    GradientPrimaryButton(
                        text = "Save Monthly Budget",
                        icon = Icons.Rounded.Save,
                        enabled = !state.isActionBusy,
                        onClick = {
                            onSaveMonthlyBudget(
                                pocketInput.toDoubleOrNull() ?: 0.0,
                                budgetInput.toDoubleOrNull() ?: 0.0
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "save_monthly_budget_button"
                    )
                }
            }

            item {
                Text("Category-Wise Budgets", style = MaterialTheme.typography.titleMedium)
            }

            items(ExpenseCategory.entries) { cat ->
                val catLimit = bundle?.categoryBudgets?.firstOrNull {
                    it.category.equals(cat.label, ignoreCase = true)
                }?.limitAmount ?: 0.0
                val catSpent = periodTx.filter { it.category.equals(cat.label, ignoreCase = true) }.sumOf { it.amount }
                val catColor = categoryColor(cat.label)

                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.label, style = MaterialTheme.typography.titleSmall, color = catColor)
                            Text(
                                text = if (catLimit > 0) {
                                    "Spent ${formatCurrency(catSpent, symbol)} of ${formatCurrency(catLimit, symbol)}"
                                } else {
                                    "Spent ${formatCurrency(catSpent, symbol)} • No limit set"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.subtleText
                            )
                        }
                        IconButton(
                            onClick = { editingCategory = cat },
                            modifier = Modifier.testTag("edit_category_budget_${cat.label.lowercase()}")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit ${cat.label} budget")
                        }
                    }
                    if (catLimit > 0) {
                        Spacer(Modifier.height(8.dp))
                        val prog = (catSpent / catLimit).toFloat().coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { prog },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (catSpent > catLimit) CoralRed else catColor,
                            trackColor = catColor.copy(alpha = 0.16f)
                        )
                    }
                }
            }
        }
    }

    editingCategory?.let { cat ->
        val existing = bundle?.categoryBudgets?.firstOrNull { it.category.equals(cat.label, ignoreCase = true) }?.limitAmount
        var limitText by remember(cat) { mutableStateOf(existing?.takeIf { it > 0 }?.roundToInt()?.toString().orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingCategory = null },
            title = { Text("${cat.label} Budget Cap") },
            text = {
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text("Limit ($symbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveCategoryBudget(cat, limitText.toDoubleOrNull() ?: 0.0)
                    editingCategory = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingCategory = null }) { Text("Cancel") }
            }
        )
    }
}
