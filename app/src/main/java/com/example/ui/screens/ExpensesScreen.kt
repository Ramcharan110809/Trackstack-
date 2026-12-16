package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ExpenseCategory
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionRecord
import com.example.domain.FinanceCalculators
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.MonoMetricText
import com.example.ui.components.StatusBanner
import com.example.ui.components.TrackStackPageTopBar
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.formatCurrency
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalTrackStackColors
import com.example.ui.viewmodel.TrackStackUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class ExpenseDateFilter(val label: String) {
    All("All Dates"),
    Today("Today"),
    Week("Last 7 Days"),
    Month("This Month")
}

@Composable
fun ExpensesScreen(
    state: TrackStackUiState,
    onBackToHome: () -> Unit,
    onSaveTransaction: (
        existingId: String?,
        amount: Double,
        category: ExpenseCategory,
        description: String,
        merchant: String,
        paymentMethod: PaymentMethod,
        dateIso: String,
        isEssential: Boolean
    ) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onClearBanner: () -> Unit
) {
    val bundle = state.bundle
    val symbol = bundle?.profile?.currencySymbol ?: "₹"
    val extra = LocalTrackStackColors.current

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var dateFilter by rememberSaveable { mutableStateOf(ExpenseDateFilter.All) }
    var editingTx by remember { mutableStateOf<TransactionRecord?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }

    val todayIso = remember { FinanceCalculators.todayIso() }
    val currentMonth = remember { FinanceCalculators.currentPeriod() }
    val weekAgoIso = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -7)
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    val filtered = remember(bundle?.transactions, searchQuery, selectedCategory, dateFilter) {
        bundle?.transactions.orEmpty().filter { tx ->
            val matchesQuery = searchQuery.isBlank() ||
                tx.description.contains(searchQuery, ignoreCase = true) ||
                tx.merchant.contains(searchQuery, ignoreCase = true) ||
                tx.category.contains(searchQuery, ignoreCase = true)
            val matchesCat = selectedCategory == "All" || tx.category.equals(selectedCategory, ignoreCase = true)
            val matchesDate = when (dateFilter) {
                ExpenseDateFilter.All -> true
                ExpenseDateFilter.Today -> tx.transactionDate == todayIso
                ExpenseDateFilter.Week -> tx.transactionDate >= weekAgoIso
                ExpenseDateFilter.Month -> tx.transactionDate.startsWith(currentMonth)
            }
            matchesQuery && matchesCat && matchesDate
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TrackStackPageTopBar(title = "Expense Tracker", onBackToHome = onBackToHome) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTx = null
                    showFormDialog = true
                },
                containerColor = ElectricBlue,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_expense_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add expense")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search expenses, merchant, category...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseDateFilter.entries.forEach { df ->
                        FilterChip(
                            selected = dateFilter == df,
                            onClick = { dateFilter = df },
                            label = { Text(df.label) }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == "All",
                        onClick = { selectedCategory = "All" },
                        label = { Text("All") }
                    )
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.label,
                            onClick = { selectedCategory = cat.label },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Filtered Total (${filtered.size} items)", style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                            MonoMetricText(
                                text = formatCurrency(filtered.sumOf { it.amount }, symbol),
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                        GradientPrimaryButton(
                            text = "Add Expense",
                            icon = Icons.Rounded.Add,
                            onClick = {
                                editingTx = null
                                showFormDialog = true
                            },
                            testTag = "add_expense_top_button"
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "No matching expenses",
                        subtitle = "Try clearing your filters or tap Add Expense to record a new transaction.",
                        actionLabel = "Add Expense",
                        onAction = {
                            editingTx = null
                            showFormDialog = true
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { tx ->
                    GlassCard(modifier = Modifier.testTag("expense_card_${tx.id}")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val accent = categoryColor(tx.category)
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(categoryIcon(tx.category), contentDescription = tx.category, tint = accent)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.description.ifBlank { tx.category },
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(tx.category)
                                        if (tx.merchant.isNotBlank()) append(" • ${tx.merchant}")
                                        append(" • ${tx.paymentMethod}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${tx.transactionDate} • ${tx.source.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.subtleText
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MonoMetricText(
                                    text = "-${formatCurrency(tx.amount, symbol)}",
                                    color = CoralRed,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingTx = tx
                                            showFormDialog = true
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit expense", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onDeleteTransaction(tx.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete expense", tint = CoralRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showFormDialog) {
        ExpenseFormDialog(
            initial = editingTx,
            currencySymbol = symbol,
            onDismiss = { showFormDialog = false },
            onConfirm = { amount, cat, desc, merchant, pm, dateIso, essential ->
                onSaveTransaction(editingTx?.id, amount, cat, desc, merchant, pm, dateIso, essential)
                showFormDialog = false
            }
        )
    }
}

@Composable
private fun ExpenseFormDialog(
    initial: TransactionRecord?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (Double, ExpenseCategory, String, String, PaymentMethod, String, Boolean) -> Unit
) {
    var amountStr by remember { mutableStateOf(initial?.amount?.takeIf { it > 0 }?.toString().orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var merchant by remember { mutableStateOf(initial?.merchant.orEmpty()) }
    var dateIso by remember { mutableStateOf(initial?.transactionDate ?: FinanceCalculators.todayIso()) }
    var category by remember { mutableStateOf(ExpenseCategory.fromLabel(initial?.category ?: "Food")) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.fromLabel(initial?.paymentMethod ?: "UPI")) }
    var isEssential by remember { mutableStateOf(initial?.isEssential ?: category.isEssentialDefault) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add New Expense" else "Edit Expense") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_expense_amount")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_expense_description")
                )
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Merchant / Place (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (initial == null) isEssential = cat.isEssentialDefault
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Text("Payment Method", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = paymentMethod == pm,
                            onClick = { paymentMethod = pm },
                            label = { Text(pm.label) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isEssential, onCheckedChange = { isEssential = it })
                    Spacer(Modifier.width(4.dp))
                    Text("Mark as essential expense", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    onConfirm(amt, category, description, merchant, paymentMethod, dateIso, isEssential)
                },
                modifier = Modifier.testTag("dialog_save_expense")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
