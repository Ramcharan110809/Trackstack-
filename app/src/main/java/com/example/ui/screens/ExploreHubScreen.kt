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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.components.TrackStackPageTopBar
import com.example.ui.navigation.AlertsRoute
import com.example.ui.navigation.AnalyticsRoute
import com.example.ui.navigation.AssistantRoute
import com.example.ui.navigation.BudgetRoute
import com.example.ui.navigation.ExpensesRoute
import com.example.ui.navigation.HomeRoute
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

private data class HubDestination(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val route: Any
)

@Composable
fun ExploreHubSheetContent(
    onNavigate: (Any) -> Unit,
    onBackToHome: () -> Unit
) {
    val extra = LocalTrackStackColors.current
    val itemsList = listOf(
        HubDestination("Home Dashboard", "Overview & quick stats", Icons.Rounded.Home, ElectricBlue, HomeRoute),
        HubDestination("Expense Tracker", "Search, filter, add & edit", Icons.Rounded.ReceiptLong, CoralRed, ExpensesRoute),
        HubDestination("Monthly Budget", "Pocket money & category caps", Icons.Rounded.AccountBalanceWallet, ElectricBlue, BudgetRoute),
        HubDestination("Smart Alerts", "50/75/90/100% threshold warnings", Icons.Rounded.NotificationsActive, CoralRed, AlertsRoute),
        HubDestination("Savings Goals", "Targets, deposits & badges", Icons.Rounded.Savings, EmeraldMint, SavingsRoute),
        HubDestination("Student Money Score", "0–100 financial rating & tips", Icons.Rounded.Stars, AmberGold, MoneyScoreRoute),
        HubDestination("Voice Expense Entry", "Speak to log an expense", Icons.Rounded.Mic, ElectricBlue, VoiceEntryRoute),
        HubDestination("Receipt Scanner", "Camera/Gallery OCR + Private storage", Icons.Rounded.DocumentScanner, ElectricPurple, ReceiptScannerRoute),
        HubDestination("No-Spend Challenge", "Daily streak & challenge history", Icons.Rounded.EventBusy, EmeraldMint, NoSpendRoute),
        HubDestination("AI Budget Assistant", "Personalized student money coach", Icons.Rounded.AutoAwesome, Color(0xFF38BDF8), AssistantRoute),
        HubDestination("Analytics & Reports", "Daily, weekly, monthly charts", Icons.Rounded.Analytics, ElectricPurple, AnalyticsRoute),
        HubDestination("Profile & Settings", "Account, theme & preferences", Icons.Rounded.Person, Color(0xFF94A3C8), ProfileRoute),
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TrackStackPageTopBar(title = "All TrackStack Pages", onBackToHome = onBackToHome) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(itemsList) { item ->
                GlassCard(onClick = { onNavigate(item.route) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(item.color.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(item.icon, contentDescription = item.title, tint = item.color)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = extra.subtleText)
                    }
                }
            }
        }
    }
}
