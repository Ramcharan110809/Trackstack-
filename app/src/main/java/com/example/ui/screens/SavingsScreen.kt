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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.model.SavingsGoalRecord
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MonoMetricText
import com.example.ui.components.StatusBanner
import com.example.ui.components.TrackStackPageTopBar
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalTrackStackColors
import com.example.ui.viewmodel.TrackStackUiState
import kotlin.math.roundToInt

@Composable
fun SavingsScreen(
    state: TrackStackUiState,
    onBackToHome: () -> Unit,
    onCreateGoal: (title: String, targetAmount: Double, targetDate: String?) -> Unit,
    onUpdateGoal: (SavingsGoalRecord) -> Unit,
    onContribute: (SavingsGoalRecord, Double, String) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onClearBanner: () -> Unit
) {
    val goals = state.bundle?.savingsGoals.orEmpty()
    val symbol = state.bundle?.profile?.currencySymbol ?: "₹"
    val extra = LocalTrackStackColors.current

    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalRecord?>(null) }
    var contributingGoal by remember { mutableStateOf<SavingsGoalRecord?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TrackStackPageTopBar(title = "Savings Goals & Challenges", onBackToHome = onBackToHome) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingGoal = null
                    showGoalDialog = true
                },
                containerColor = EmeraldMint,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_savings_goal_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create savings goal")
            }
        }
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

            item {
                GlassCard(highlightGradient = true) {
                    Text("Student Savings Challenges", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Tap a quick challenge template to launch a goal:",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.subtleText
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = { onCreateGoal("Emergency Campus Fund", 5000.0, null) },
                            label = { Text("Emergency Fund (${formatCurrency(5000.0, symbol)})") }
                        )
                        AssistChip(
                            onClick = { onCreateGoal("Exam & Books Kit", 2000.0, null) },
                            label = { Text("Books Kit (${formatCurrency(2000.0, symbol)})") }
                        )
                        AssistChip(
                            onClick = { onCreateGoal("Skip-Coffee 30-Day Save", 1500.0, null) },
                            label = { Text("Skip-Coffee (${formatCurrency(1500.0, symbol)})") }
                        )
                    }
                }
            }

            if (goals.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Savings,
                        title = "No savings goals yet",
                        subtitle = "Create a goal or launch a challenge above to start earning achievement badges.",
                        actionLabel = "Create Goal",
                        onAction = {
                            editingGoal = null
                            showGoalDialog = true
                        }
                    )
                }
            } else {
                items(goals, key = { it.id }) { goal ->
                    val pct = if (goal.targetAmount > 0) ((goal.savedAmount / goal.targetAmount) * 100).roundToInt().coerceIn(0, 100) else 0
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = if (goal.isCompleted) AmberGold else ElectricPurple,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(goal.badgeName, style = MaterialTheme.typography.labelMedium, color = AmberGold)
                                }
                                Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                if (!goal.targetDate.isNullOrBlank()) {
                                    Text("Target date: ${goal.targetDate}", style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    editingGoal = goal
                                    showGoalDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit goal")
                                }
                                IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete goal", tint = CoralRed)
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MonoMetricText(
                                text = "${formatCurrency(goal.savedAmount, symbol)} / ${formatCurrency(goal.targetAmount, symbol)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text("$pct%", style = MaterialTheme.typography.labelLarge, color = EmeraldMint)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (goal.savedAmount / goal.targetAmount.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(9.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = if (goal.isCompleted) AmberGold else EmeraldMint,
                            trackColor = EmeraldMint.copy(alpha = 0.16f)
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { contributingGoal = goal },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (goal.isCompleted) "Completed! Add Bonus" else "Add Money to Goal")
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showGoalDialog) {
        var title by remember(editingGoal) { mutableStateOf(editingGoal?.title.orEmpty()) }
        var target by remember(editingGoal) { mutableStateOf(editingGoal?.targetAmount?.roundToInt()?.toString().orEmpty()) }
        var targetDate by remember(editingGoal) { mutableStateOf(editingGoal?.targetDate.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text(if (editingGoal == null) "New Savings Goal" else "Edit Savings Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal Title") }, singleLine = true)
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it },
                        label = { Text("Target Amount ($symbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = targetDate,
                        onValueChange = { targetDate = it },
                        label = { Text("Target Date (YYYY-MM-DD, optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = target.toDoubleOrNull() ?: 0.0
                    val existing = editingGoal
                    if (existing == null) {
                        onCreateGoal(title, amt, targetDate.ifBlank { null })
                    } else {
                        onUpdateGoal(existing.copy(title = title, targetAmount = amt, targetDate = targetDate.ifBlank { null }))
                    }
                    showGoalDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }) { Text("Cancel") }
            }
        )
    }

    contributingGoal?.let { goal ->
        var amountStr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { contributingGoal = null },
            title = { Text("Add to ${goal.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Deposit Amount ($symbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onContribute(goal, amountStr.toDoubleOrNull() ?: 0.0, note)
                    contributingGoal = null
                }) { Text("Deposit") }
            },
            dismissButton = {
                TextButton(onClick = { contributingGoal = null }) { Text("Cancel") }
            }
        )
    }
}
