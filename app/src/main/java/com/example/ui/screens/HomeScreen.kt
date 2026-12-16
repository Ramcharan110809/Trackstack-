package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.FinanceCalculators
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MonoMetricText
import com.example.ui.components.ShimmerLoadingCard
import com.example.ui.components.StatusBanner
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.formatCurrency
import com.example.ui.navigation.AlertsRoute
import com.example.ui.navigation.AnalyticsRoute
import com.example.ui.navigation.AssistantRoute
import com.example.ui.navigation.BudgetRoute
import com.example.ui.navigation.ExpensesRoute
import com.example.ui.navigation.MoneyScoreRoute
import com.example.ui.navigation.NoSpendRoute
import com.example.ui.navigation.ProfileRoute
import com.example.ui.navigation.ReceiptScannerRoute
import com.example.ui.navigation.SavingsRoute
import com.example.ui.navigation.VoiceEntryRoute
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalTrackStackColors
import com.example.ui.viewmodel.TrackStackUiState
import kotlin.math.roundToInt

private data class FeatureTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val route: Any
)

@Composable
fun HomeScreen(
    state: TrackStackUiState,
    onNavigate: (Any) -> Unit,
    onRefresh: () -> Unit,
    onToggleTheme: () -> Unit,
    onClearBanner: () -> Unit
) {
    val bundle = state.bundle
    val extra = LocalTrackStackColors.current
    val period = FinanceCalculators.currentPeriod()
    val symbol = bundle?.profile?.currencySymbol ?: "₹"

    val periodTransactions = bundle?.transactions?.filter { it.transactionDate.startsWith(period) }.orEmpty()
    val totalExpenses = periodTransactions.sumOf { it.amount }
    val pocketMoney = bundle?.budget?.monthlyPocketMoney?.takeIf { it > 0.0 }
        ?: bundle?.profile?.monthlyPocketMoney ?: 0.0
    val monthlyBudget = bundle?.budget?.totalBudget ?: 0.0
    val availableBalance = (pocketMoney - totalExpenses).coerceAtLeast(0.0)
    val budgetProgress = if (monthlyBudget > 0.0) (totalExpenses / monthlyBudget).toFloat().coerceIn(0f, 1.25f) else 0f

    val totalSavingsSaved = bundle?.savingsGoals?.sumOf { it.savedAmount } ?: 0.0
    val totalSavingsTarget = bundle?.savingsGoals?.sumOf { it.targetAmount } ?: 0.0
    val unreadAlerts = bundle?.alerts?.count { !it.isRead } ?: 0
    val moneyScore = bundle?.moneyScore?.score ?: 0
    val scoreLabel = bundle?.moneyScore?.categoryLabel ?: "Calculate Score"

    val featureTiles = listOf(
        FeatureTile("Voice Entry", "Speak expense", Icons.Rounded.Mic, ElectricBlue, VoiceEntryRoute),
        FeatureTile("Scan Receipt", "OCR + Storage", Icons.Rounded.DocumentScanner, ElectricPurple, ReceiptScannerRoute),
        FeatureTile("AI Assistant", "Smart coach", Icons.Rounded.AutoAwesome, Color(0xFF38BDF8), AssistantRoute),
        FeatureTile("No-Spend Day", "Streak challenge", Icons.Rounded.EventBusy, EmeraldMint, NoSpendRoute),
        FeatureTile("Savings Goals", "Badges & targets", Icons.Rounded.Savings, AmberGold, SavingsRoute),
        FeatureTile("Money Score", "0–100 rating", Icons.Rounded.Stars, Color(0xFFEC4899), MoneyScoreRoute),
        FeatureTile("Monthly Budget", "Limits & caps", Icons.Rounded.AccountBalanceWallet, ElectricBlue, BudgetRoute),
        FeatureTile("Analytics", "Charts & trends", Icons.Rounded.Analytics, ElectricPurple, AnalyticsRoute),
        FeatureTile("Smart Alerts", "$unreadAlerts unread", Icons.Rounded.NotificationsActive, CoralRed, AlertsRoute),
        FeatureTile("Profile", "Settings & theme", Icons.Rounded.Person, Color(0xFF94A3C8), ProfileRoute),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TRACKSTACK",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Welcome, ${bundle?.profile?.fullName ?: "Student"}",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("dashboard_refresh_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh dashboard")
                    }
                    IconButton(onClick = { onNavigate(AlertsRoute) }, modifier = Modifier.testTag("dashboard_alerts_button")) {
                        BadgedBox(
                            badge = {
                                if (unreadAlerts > 0) {
                                    Badge { Text(unreadAlerts.toString()) }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = "Smart alerts")
                        }
                    }
                    IconButton(onClick = onToggleTheme, modifier = Modifier.testTag("dashboard_theme_button")) {
                        Icon(
                            imageVector = if (state.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle theme"
                        )
                    }
                }
            }
        }

        if (state.bannerMessage != null) {
            item {
                StatusBanner(
                    message = state.bannerMessage,
                    isError = state.bannerIsError,
                    onDismiss = onClearBanner
                )
            }
        }

        if (state.isLoading && bundle == null) {
            item { ShimmerLoadingCard(heightDp = 180) }
            item { ShimmerLoadingCard(heightDp = 120) }
            item { ShimmerLoadingCard(heightDp = 160) }
        } else {
            // Hero Financial Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1D4ED8), Color(0xFF6D28D9), Color(0xFF1E1B4B))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Available Balance ($period)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFD6E4FF)
                                )
                                MonoMetricText(
                                    text = formatCurrency(availableBalance, symbol),
                                    color = Color.White,
                                    style = MaterialTheme.typography.displaySmall
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .clickable { onNavigate(ExpensesRoute) }
                                    .testTag("quick_add_expense_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Expense", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Pocket Money", style = MaterialTheme.typography.bodySmall, color = Color(0xFFBFD4FF))
                                MonoMetricText(
                                    text = formatCurrency(pocketMoney, symbol),
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Column {
                                Text("Total Expenses", style = MaterialTheme.typography.bodySmall, color = Color(0xFFBFD4FF))
                                MonoMetricText(
                                    text = formatCurrency(totalExpenses, symbol),
                                    color = Color(0xFFFCA5A5),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Monthly Budget", style = MaterialTheme.typography.bodySmall, color = Color(0xFFBFD4FF))
                                MonoMetricText(
                                    text = if (monthlyBudget > 0) formatCurrency(monthlyBudget, symbol) else "Not set",
                                    color = Color(0xFFA7F3D0),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }

                        if (monthlyBudget > 0.0) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val pct = ((totalExpenses / monthlyBudget) * 100).roundToInt()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Budget usage", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD6E4FF))
                                    Text(
                                        text = "$pct% used",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (pct >= 100) Color(0xFFFCA5A5) else Color.White
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { budgetProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = when {
                                        pct >= 100 -> CoralRed
                                        pct >= 75 -> AmberGold
                                        else -> Color(0xFF38BDF8)
                                    },
                                    trackColor = Color.White.copy(alpha = 0.2f)
                                )
                            }
                        }
                    }
                }
            }

            // Smart Alert Banner if unread
            val latestAlert = bundle?.alerts?.firstOrNull { !it.isRead }
            if (latestAlert != null) {
                item {
                    GlassCard(
                        onClick = { onNavigate(AlertsRoute) },
                        highlightGradient = true
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CoralRed.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = CoralRed)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(latestAlert.title, style = MaterialTheme.typography.titleSmall, color = CoralRed)
                                Text(latestAlert.message, style = MaterialTheme.typography.bodySmall, color = extra.subtleText, maxLines = 2)
                            }
                        }
                    }
                }
            }

            // Money Score & Savings Progress Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard(
                        onClick = { onNavigate(MoneyScoreRoute) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_money_score_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                    drawArc(
                                        color = ElectricBlue.copy(alpha = 0.18f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                    drawArc(
                                        brush = Brush.sweepGradient(listOf(ElectricBlue, ElectricPurple, EmeraldMint)),
                                        startAngle = -90f,
                                        sweepAngle = (moneyScore / 100f) * 360f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                                MonoMetricText(
                                    text = "$moneyScore",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Column {
                                Text("Money Score", style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                                Text(scoreLabel, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    GlassCard(
                        onClick = { onNavigate(SavingsRoute) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_savings_card")
                    ) {
                        Text("Savings Progress", style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                        Spacer(Modifier.height(4.dp))
                        MonoMetricText(
                            text = formatCurrency(totalSavingsSaved, symbol),
                            style = MaterialTheme.typography.titleLarge,
                            color = EmeraldMint
                        )
                        Spacer(Modifier.height(6.dp))
                        val savProg = if (totalSavingsTarget > 0) (totalSavingsSaved / totalSavingsTarget).toFloat().coerceIn(0f, 1f) else 0f
                        LinearProgressIndicator(
                            progress = { savProg },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = EmeraldMint,
                            trackColor = EmeraldMint.copy(alpha = 0.18f)
                        )
                    }
                }
            }

            // Quick Feature Cards Carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("TrackStack Tools", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(featureTiles) { tile ->
                            GlassCard(
                                onClick = { onNavigate(tile.route) },
                                modifier = Modifier
                                    .width(138.dp)
                                    .testTag("feature_card_${tile.title.lowercase().replace(" ", "_")}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tile.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(tile.icon, contentDescription = tile.title, tint = tile.accent, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(tile.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(tile.subtitle, style = MaterialTheme.typography.bodySmall, color = extra.subtleText, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Spending Overview Mini-Chart
            item {
                GlassCard(onClick = { onNavigate(AnalyticsRoute) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Spending Overview", style = MaterialTheme.typography.titleMedium)
                        Text("View Analytics", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                    }
                    Spacer(Modifier.height(12.dp))
                    val categoryTotals = periodTransactions
                        .groupBy { it.category }
                        .mapValues { (_, list) -> list.sumOf { it.amount } }
                        .entries
                        .sortedByDescending { it.value }
                        .take(4)

                    if (categoryTotals.isEmpty()) {
                        Text(
                            text = "Log your first expense to see live category breakdowns.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.subtleText
                        )
                    } else {
                        val maxVal = categoryTotals.maxOf { it.value }.coerceAtLeast(1.0)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            categoryTotals.forEach { (cat, amt) ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cat, style = MaterialTheme.typography.bodyMedium)
                                        MonoMetricText(
                                            text = formatCurrency(amt, symbol),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (amt / maxVal).toFloat().coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = categoryColor(cat),
                                        trackColor = categoryColor(cat).copy(alpha = 0.16f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Transactions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Transactions", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onNavigate(ExpensesRoute) }) {
                        Text("See all")
                    }
                }
            }

            val recent = bundle?.transactions?.take(5).orEmpty()
            if (recent.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "No expenses logged yet",
                        subtitle = "Add an expense manually, use Voice Entry, or scan a receipt.",
                        actionLabel = "Add First Expense",
                        onAction = { onNavigate(ExpensesRoute) }
                    )
                }
            } else {
                items(recent, key = { it.id }) { tx ->
                    GlassCard(onClick = { onNavigate(ExpensesRoute) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val accent = categoryColor(tx.category)
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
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
                                    text = "${tx.category} • ${tx.paymentMethod} • ${tx.transactionDate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.subtleText
                                )
                            }
                            MonoMetricText(
                                text = "-${formatCurrency(tx.amount, symbol)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = CoralRed
                            )
                        }
                    }
                }
            }
        }
    }
}
