package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.MonoMetricText
import com.example.ui.components.StatusBanner
import com.example.ui.components.TrackStackPageTopBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalTrackStackColors
import com.example.ui.viewmodel.TrackStackUiState

@Composable
fun MoneyScoreScreen(
    state: TrackStackUiState,
    onBackToHome: () -> Unit,
    onRecalculate: () -> Unit,
    onClearBanner: () -> Unit
) {
    val score = state.bundle?.moneyScore
    val history = state.bundle?.scoreHistory.orEmpty()
    val extra = LocalTrackStackColors.current
    val currentVal = score?.score ?: 0

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TrackStackPageTopBar(title = "Student Money Score", onBackToHome = onBackToHome) }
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
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.size(160.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(
                                    color = ElectricBlue.copy(alpha = 0.16f),
                                    startAngle = 135f,
                                    sweepAngle = 270f,
                                    useCenter = false,
                                    style = stroke
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(ElectricBlue, ElectricPurple, EmeraldMint)),
                                    startAngle = 135f,
                                    sweepAngle = (currentVal / 100f) * 270f,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                MonoMetricText(
                                    text = "$currentVal",
                                    style = MaterialTheme.typography.displayLarge
                                )
                                Text("of 100", style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                            }
                        }

                        Text(
                            text = score?.categoryLabel ?: "Steady Student",
                            style = MaterialTheme.typography.headlineSmall,
                            color = EmeraldMint
                        )
                        GradientPrimaryButton(
                            text = "Recalculate Score",
                            icon = Icons.Rounded.Refresh,
                            enabled = !state.isActionBusy,
                            onClick = onRecalculate,
                            modifier = Modifier.fillMaxWidth(0.7f),
                            testTag = "recalculate_score_button"
                        )
                    }
                }
            }

            item {
                GlassCard {
                    Text("How Your Score Is Calculated", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    ScoreFactorRow("Budget Management", score?.budgetScore ?: 0, 30, ElectricBlue, "Staying within monthly cap")
                    Spacer(Modifier.height(8.dp))
                    ScoreFactorRow("Spending Consistency", score?.consistencyScore ?: 0, 20, ElectricPurple, "Low daily spending spikes")
                    Spacer(Modifier.height(8.dp))
                    ScoreFactorRow("Savings Progress", score?.savingsScore ?: 0, 20, EmeraldMint, "Active savings goal growth")
                    Spacer(Modifier.height(8.dp))
                    ScoreFactorRow("Tracking Consistency", score?.trackingScore ?: 0, 15, AmberGold, "Days logged this month")
                    Spacer(Modifier.height(8.dp))
                    ScoreFactorRow("No-Spend Challenge", score?.noSpendScore ?: 0, 15, Color(0xFF38BDF8), "Successful no-spend days")
                }
            }

            item {
                GlassCard {
                    Text("Personalized Suggestions", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    val tips = score?.suggestions.orEmpty().ifEmpty {
                        listOf("Log your expenses and set a monthly budget to unlock tailored tips.")
                    }
                    tips.forEach { tip ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                            Text(tip, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                item {
                    Text("Score History", style = MaterialTheme.typography.titleMedium)
                }
                items(history, key = { "${it.id}_${it.period}" }) { item ->
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(item.period, style = MaterialTheme.typography.titleSmall)
                                Text(item.categoryLabel, style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                            }
                            MonoMetricText(text = "${item.score}/100", style = MaterialTheme.typography.titleLarge, color = ElectricBlue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreFactorRow(
    title: String,
    points: Int,
    maxPoints: Int,
    color: Color,
    hint: String
) {
    val extra = LocalTrackStackColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$title ($hint)", style = MaterialTheme.typography.bodySmall)
            MonoMetricText(text = "$points/$maxPoints", style = MaterialTheme.typography.labelLarge, color = color)
        }
        LinearProgressIndicator(
            progress = { (points.toFloat() / maxPoints.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.16f)
        )
    }
}
