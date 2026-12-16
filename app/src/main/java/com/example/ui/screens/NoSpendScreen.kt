package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.model.UserSettingsRecord
import com.example.domain.FinanceCalculators
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.MonoMetricText
import com.example.ui.components.StatusBanner
import com.example.ui.components.TrackStackPageTopBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalTrackStackColors
import com.example.ui.viewmodel.TrackStackUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun NoSpendScreen(
    state: TrackStackUiState,
    onBackToHome: () -> Unit,
    onLogNoSpendToday: (note: String) -> Unit,
    onToggleAllowEssential: (UserSettingsRecord) -> Unit,
    onClearBanner: () -> Unit
) {
    val bundle = state.bundle
    val days = bundle?.noSpendDays.orEmpty()
    val extra = LocalTrackStackColors.current
    val today = FinanceCalculators.todayIso()
    val period = FinanceCalculators.currentPeriod()
    val (currentStreak, longestStreak) = remember(days) { FinanceCalculators.calculateNoSpendStreak(days) }

    val weekAgoIso = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
    val weeklySuccess = days.count { it.status == "success" && it.challengeDate >= weekAgoIso }
    val monthlySuccess = days.count { it.status == "success" && it.challengeDate.startsWith(period) }
    val todayMarked = days.any { it.challengeDate == today && it.status == "success" }

    var note by remember { mutableStateOf("") }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TrackStackPageTopBar(title = "No-Spend Challenge", onBackToHome = onBackToHome) }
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Current Streak", style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = AmberGold)
                                MonoMetricText(text = "$currentStreak Days", style = MaterialTheme.typography.displaySmall)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Best Streak", style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                            MonoMetricText(text = "$longestStreak Days", style = MaterialTheme.typography.titleLarge, color = EmeraldMint)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Today's reflection (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    GradientPrimaryButton(
                        text = if (todayMarked) "Today Marked as No-Spend!" else "Mark Today ($today) No-Spend",
                        icon = Icons.Rounded.CheckCircle,
                        enabled = !state.isActionBusy,
                        onClick = { onLogNoSpendToday(note) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "mark_no_spend_today_button"
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Text("Weekly Progress", style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                        MonoMetricText(text = "$weeklySuccess / 7", color = ElectricBlue)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (weeklySuccess / 7f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                            color = ElectricBlue
                        )
                    }
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Text("Monthly Goal", style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                        MonoMetricText(text = "$monthlySuccess / 15", color = EmeraldMint)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (monthlySuccess / 15f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                            color = EmeraldMint
                        )
                    }
                }
            }

            bundle?.settings?.let { settings ->
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Allow Essential Expenses", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Education, Bills, and Health expenses will not break your No-Spend streak.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.subtleText
                                )
                            }
                            Switch(
                                checked = settings.allowEssentialNoSpend,
                                onCheckedChange = { checked ->
                                    onToggleAllowEssential(settings.copy(allowEssentialNoSpend = checked))
                                }
                            )
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Text("Achievement Badges", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    val badges = listOf(
                        "3-Day Spark" to (longestStreak >= 3),
                        "7-Day Warrior" to (longestStreak >= 7),
                        "14-Day Monk" to (longestStreak >= 14),
                        "30-Day Legend" to (longestStreak >= 30)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        badges.forEach { (label, unlocked) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (unlocked) AmberGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.EmojiEvents,
                                        contentDescription = label,
                                        tint = if (unlocked) AmberGold else extra.subtleText
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            item {
                Text("Challenge History", style = MaterialTheme.typography.titleMedium)
            }

            if (days.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.EventBusy,
                        title = "Start your first No-Spend Day",
                        subtitle = "Mark today as no-spend above to start building your streak!"
                    )
                }
            } else {
                items(days, key = { it.id }) { day ->
                    val ok = day.status == "success"
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(day.challengeDate, style = MaterialTheme.typography.titleSmall)
                                if (day.note.isNotBlank()) {
                                    Text(day.note, style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                                }
                            }
                            Text(
                                text = if (ok) "SUCCESS" else "BROKEN",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (ok) EmeraldMint else CoralRed
                            )
                        }
                    }
                }
            }
        }
    }
}
