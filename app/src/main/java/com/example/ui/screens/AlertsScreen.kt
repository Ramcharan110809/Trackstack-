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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusBanner
import com.example.ui.components.TrackStackPageTopBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalTrackStackColors
import com.example.ui.viewmodel.TrackStackUiState

@Composable
fun AlertsScreen(
    state: TrackStackUiState,
    onBackToHome: () -> Unit,
    onMarkRead: (String) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onClearBanner: () -> Unit
) {
    val alerts = state.bundle?.alerts.orEmpty()
    val extra = LocalTrackStackColors.current

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TrackStackPageTopBar(title = "Smart Spending Alerts", onBackToHome = onBackToHome) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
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
                GlassCard {
                    Text("Automatic Threshold Guardrails", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "TrackStack automatically triggers personalized alerts at 50%, 75%, 90%, and 100%+ of your monthly or category budget — with zero duplicate notifications per period.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.subtleText
                    )
                }
            }

            if (alerts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "All clear! No spending alerts",
                        subtitle = "Set a monthly budget and TrackStack will notify you automatically when thresholds are crossed."
                    )
                }
            } else {
                items(alerts, key = { it.id }) { alert ->
                    val accent = when {
                        alert.thresholdPercentage >= 100 -> CoralRed
                        alert.thresholdPercentage >= 75 -> AmberGold
                        else -> ElectricBlue
                    }
                    GlassCard(highlightGradient = !alert.isRead) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${alert.thresholdPercentage}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alert.title, style = MaterialTheme.typography.titleSmall, color = accent)
                                Text(alert.message, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "Period: ${alert.budgetPeriod} • Scope: ${alert.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.subtleText
                                )
                                if (!alert.isRead) {
                                    TextButton(onClick = { onMarkRead(alert.id) }) {
                                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Mark Read")
                                    }
                                }
                            }
                            IconButton(onClick = { onDeleteAlert(alert.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete alert", tint = CoralRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
