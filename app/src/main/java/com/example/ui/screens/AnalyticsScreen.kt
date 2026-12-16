package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.domain.FinanceCalculators
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MonoMetricText
import com.example.ui.components.TrackStackPageTopBar
import com.example.ui.components.categoryColor
import com.example.ui.components.formatCurrency
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalTrackStackColors
import com.example.ui.viewmodel.TrackStackUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class AnalyticsRange(val label: String, val days: Int?) {
    Days7("7 Days", 7),
    Days30("30 Days", 30),
    ThisMonth("This Month", null),
    Months3("3 Months", 90)
}

@Composable
fun AnalyticsScreen(
    state: TrackStackUiState,
    onBackToHome: () -> Unit
) {
    val bundle = state.bundle
    val extra = LocalTrackStackColors.current
    val symbol = bundle?.profile?.currencySymbol ?: "₹"
    var range by rememberSaveable { mutableStateOf(AnalyticsRange.Days30) }

    val cutoffDate = remember(range) {
        if (range == AnalyticsRange.ThisMonth) {
            FinanceCalculators.currentPeriod() + "-01"
        } else {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -(range.days ?: 30))
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }
    }

    val filteredTx = remember(bundle?.transactions, cutoffDate) {
        bundle?.transactions.orEmpty().filter { it.transactionDate >= cutoffDate }
    }

    val totalSpent = filteredTx.sumOf { it.amount }
    val pocketMoney = bundle?.budget?.monthlyPocketMoney?.takeIf { it > 0 }
        ?: bundle?.profile?.monthlyPocketMoney ?: 0.0

    val categorySlices = remember(filteredTx) {
        filteredTx.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
    }

    val dailySeries = remember(filteredTx) {
        filteredTx.groupBy { it.transactionDate }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedBy { it.key }
            .takeLast(10)
    }

    val monthlySeries = remember(bundle?.transactions) {
        bundle?.transactions.orEmpty()
            .groupBy { it.transactionDate.take(7) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedBy { it.key }
            .takeLast(6)
    }

    val weeklySeries = remember(filteredTx) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        filteredTx.groupBy { tx ->
            val cal = Calendar.getInstance()
            runCatching { cal.time = sdf.parse(tx.transactionDate)!! }
            "W${cal.get(Calendar.WEEK_OF_YEAR)}"
        }.mapValues { (_, list) -> list.sumOf { it.amount } }.entries.toList().takeLast(6)
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TrackStackPageTopBar(title = "Analytics & Reports", onBackToHome = onBackToHome) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsRange.entries.forEach { r ->
                        FilterChip(
                            selected = range == r,
                            onClick = { range = r },
                            label = { Text(r.label) }
                        )
                    }
                }
            }

            // Income vs Expense
            item {
                GlassCard(highlightGradient = true) {
                    Text("Pocket Money vs Expense", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Pocket Money", style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                            MonoMetricText(text = formatCurrency(pocketMoney, symbol), color = EmeraldMint)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Expenses (${range.label})", style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                            MonoMetricText(text = formatCurrency(totalSpent, symbol), color = CoralRed)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val ratio = if (pocketMoney > 0) (totalSpent / pocketMoney).toFloat().coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(5.dp)),
                        color = if (totalSpent > pocketMoney && pocketMoney > 0) CoralRed else ElectricBlue
                    )
                }
            }

            if (filteredTx.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Analytics,
                        title = "No spending data in ${range.label}",
                        subtitle = "Log expenses or choose a wider date range to inspect trends and category charts."
                    )
                }
            } else {
                // Category Donut Chart
                item {
                    GlassCard {
                        Text("Category-Wise Breakdown", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(modifier = Modifier.size(136.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Butt)
                                    var start = -90f
                                    val sum = totalSpent.coerceAtLeast(1.0)
                                    categorySlices.forEach { (cat, amt) ->
                                        val sweep = ((amt / sum) * 360.0).toFloat()
                                        drawArc(
                                            color = categoryColor(cat),
                                            startAngle = start,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            style = stroke
                                        )
                                        start += sweep
                                    }
                                }
                                MonoMetricText(
                                    text = formatCurrency(totalSpent, symbol),
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                categorySlices.take(5).forEach { (cat, amt) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(categoryColor(cat)))
                                            Text(cat, style = MaterialTheme.typography.bodySmall)
                                        }
                                        MonoMetricText(text = formatCurrency(amt, symbol), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                // Daily Spending Bar Chart
                item {
                    GlassCard {
                        Text("Daily Spending Chart", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        val maxDaily = dailySeries.maxOfOrNull { it.value }?.coerceAtLeast(1.0) ?: 1.0
                        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                            val barCount = dailySeries.size.coerceAtLeast(1)
                            val slotW = size.width / barCount
                            val barW = (slotW * 0.55f).coerceAtMost(36.dp.toPx())
                            dailySeries.forEachIndexed { idx, entry ->
                                val barH = ((entry.value / maxDaily) * (size.height - 16f)).toFloat()
                                val left = idx * slotW + (slotW - barW) / 2f
                                drawRoundRect(
                                    brush = Brush.verticalGradient(listOf(ElectricBlue, ElectricPurple)),
                                    topLeft = Offset(left, size.height - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            dailySeries.take(5).forEach {
                                Text(it.key.takeLast(5), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                            }
                        }
                    }
                }

                // Weekly Spending Chart
                if (weeklySeries.isNotEmpty()) {
                    item {
                        GlassCard {
                            Text("Weekly Spending", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            val maxW = weeklySeries.maxOf { it.value }.coerceAtLeast(1.0)
                            weeklySeries.forEach { (wk, amt) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(wk, style = MaterialTheme.typography.labelMedium, modifier = Modifier.size(width = 38.dp, height = 20.dp))
                                    LinearProgressIndicator(
                                        progress = { (amt / maxW).toFloat().coerceIn(0f, 1f) },
                                        modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                                        color = ElectricPurple
                                    )
                                    MonoMetricText(text = formatCurrency(amt, symbol), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // Monthly Trend & Comparison
                if (monthlySeries.isNotEmpty()) {
                    item {
                        GlassCard {
                            Text("Monthly Spending Trend", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(12.dp))
                            val maxM = monthlySeries.maxOf { it.value }.coerceAtLeast(1.0)
                            Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                                if (monthlySeries.size == 1) {
                                    drawCircle(ElectricBlue, radius = 10f, center = Offset(size.width / 2f, size.height / 2f))
                                } else {
                                    val stepX = size.width / (monthlySeries.size - 1).coerceAtLeast(1)
                                    val path = Path()
                                    monthlySeries.forEachIndexed { idx, entry ->
                                        val x = idx * stepX
                                        val y = size.height - ((entry.value / maxM) * (size.height - 20f)).toFloat() - 10f
                                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                        drawCircle(ElectricPurple, radius = 8f, center = Offset(x, y))
                                    }
                                    drawPath(path, brush = Brush.horizontalGradient(listOf(ElectricBlue, ElectricPurple)), style = Stroke(width = 5f))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                monthlySeries.forEach { (month, amt) ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(month, style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                                        MonoMetricText(text = formatCurrency(amt, symbol), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Savings Progress Summary
            item {
                val goals = bundle?.savingsGoals.orEmpty()
                val totalSaved = goals.sumOf { it.savedAmount }
                val totalTarget = goals.sumOf { it.targetAmount }
                GlassCard {
                    Text("Savings Progress", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    MonoMetricText(
                        text = "${formatCurrency(totalSaved, symbol)} / ${formatCurrency(totalTarget, symbol)}",
                        color = EmeraldMint
                    )
                    Spacer(Modifier.height(8.dp))
                    val prog = if (totalTarget > 0) (totalSaved / totalTarget).toFloat().coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(
                        progress = { prog },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = EmeraldMint
                    )
                }
            }
        }
    }
}
