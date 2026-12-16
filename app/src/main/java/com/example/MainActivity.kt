package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.FinanceCalculators
import com.example.ui.components.TrackStackBackground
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
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.ExploreHubSheetContent
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoneyScoreScreen
import com.example.ui.screens.NoSpendScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReceiptScannerScreen
import com.example.ui.screens.SavingsScreen
import com.example.ui.screens.VoiceEntryScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.TrackStackTheme
import com.example.ui.viewmodel.TrackStackViewModel
import kotlinx.serialization.Serializable

@Serializable
private data object ExploreRoute

private data class NavTabItem(
    val label: String,
    val icon: ImageVector,
    val route: Any
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: TrackStackViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()

            TrackStackTheme(darkTheme = state.darkMode) {
                when {
                    state.isRestoringSession -> {
                        TrackStackBackground {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = ElectricBlue)
                            }
                        }
                    }

                    !state.isAuthenticated -> {
                        AuthScreen(
                            state = state,
                            onSignIn = vm::signIn,
                            onSignUp = { name, email, pass -> vm.signUp(name, email, pass) },
                            onForgotPassword = vm::sendPasswordReset,
                            onToggleTheme = vm::toggleDarkMode,
                            onClearBanner = vm::clearBanner
                        )
                    }

                    else -> {
                        TrackStackAuthenticatedShell(vm = vm, state = state)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackStackAuthenticatedShell(
    vm: TrackStackViewModel,
    state: com.example.ui.viewmodel.TrackStackUiState
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val navigateTo: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val backToHome: () -> Unit = {
        navController.navigate(HomeRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                inclusive = false
            }
            launchSingleTop = true
        }
    }

    val bottomTabs = listOf(
        NavTabItem("Home", Icons.Rounded.Home, HomeRoute),
        NavTabItem("Expenses", Icons.Rounded.ReceiptLong, ExpensesRoute),
        NavTabItem("Budget", Icons.Rounded.AccountBalanceWallet, BudgetRoute),
        NavTabItem("Analytics", Icons.Rounded.Analytics, AnalyticsRoute),
        NavTabItem("Explore", Icons.Rounded.Apps, ExploreRoute),
    )

    val railTabs = bottomTabs + NavTabItem("AI Coach", Icons.Rounded.AutoAwesome, AssistantRoute)

    TrackStackBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            bottomTabs.forEach { tab ->
                                val selected = when (tab.route) {
                                    is HomeRoute -> currentDest?.hasRoute<HomeRoute>() == true
                                    is ExpensesRoute -> currentDest?.hasRoute<ExpensesRoute>() == true
                                    is BudgetRoute -> currentDest?.hasRoute<BudgetRoute>() == true
                                    is AnalyticsRoute -> currentDest?.hasRoute<AnalyticsRoute>() == true
                                    is ExploreRoute -> currentDest?.hasRoute<ExploreRoute>() == true
                                    else -> false
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            railTabs.forEach { tab ->
                                val selected = when (tab.route) {
                                    is HomeRoute -> currentDest?.hasRoute<HomeRoute>() == true
                                    is ExpensesRoute -> currentDest?.hasRoute<ExpensesRoute>() == true
                                    is BudgetRoute -> currentDest?.hasRoute<BudgetRoute>() == true
                                    is AnalyticsRoute -> currentDest?.hasRoute<AnalyticsRoute>() == true
                                    is ExploreRoute -> currentDest?.hasRoute<ExploreRoute>() == true
                                    is AssistantRoute -> currentDest?.hasRoute<AssistantRoute>() == true
                                    else -> false
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                state = state,
                                onNavigate = navigateTo,
                                onRefresh = vm::refreshData,
                                onToggleTheme = vm::toggleDarkMode,
                                onClearBanner = vm::clearBanner
                            )
                        }
                        composable<ExpensesRoute> {
                            ExpensesScreen(
                                state = state,
                                onBackToHome = backToHome,
                                onSaveTransaction = { id, amt, cat, desc, merch, pm, date, ess ->
                                    vm.saveTransaction(id, amt, cat, desc, merch, pm, date, "manual", ess)
                                },
                                onDeleteTransaction = vm::deleteTransaction,
                                onClearBanner = vm::clearBanner
                            )
                        }
                        composable<BudgetRoute> {
                            BudgetScreen(
                                state = state,
                                onBackToHome = backToHome,
                                onSaveMonthlyBudget = vm::saveMonthlyBudget,
                                onSaveCategoryBudget = vm::saveCategoryBudget,
                                onClearBanner = vm::clearBanner
                            )
                        }
                        composable<AlertsRoute> {
                            AlertsScreen(
                                state = state,
                                onBackToHome = backToHome,
                                onMarkRead = vm::markAlertRead,
                                onDeleteAlert = vm::deleteAlert,
                                onClearBanner = vm::clearBanner
                            )
                        }
                        composable<SavingsRoute> {
                            SavingsScreen(
                                state = state,
                                onBackToHome = backToHome,
                                onCreateGoal = vm::createSavingsGoal,
                                onUpdateGoal = vm::updateSavingsGoal,
                                onContribute = vm::contributeToGoal,
                                onDeleteGoal = vm::deleteSavingsGoal,
                                onClearBanner = vm::clearBanner
                            )
                        }
                        composable<MoneyScoreRoute> {
                            MoneyScoreScreen(
                                state = state,
                                onBackToHome = backToHome,
                                onRecalculate = vm::recalculateMoneyScore,
                                onClearBanner = vm::clearBanner
                            )
                        }
                        composable<VoiceEntryRoute> {
                            VoiceEntryScreen(
                                state = state,
                                onBackToHome = backToHome,
                                onConfirmSave = { amt, cat, desc, pm ->
                                    vm.saveTransaction(
                                        existingId = null,
                                        amount = amt,
                                        category = cat,
                                        description = desc,
                                        merchant = "",
                                        paymentMethod = pm,
                                        dateIso = FinanceCalculators.todayIso(),
                                        source = "voice",
                                        isEssential = cat.isEssentialDefault
                                    )
                                },
                                onClearBanner = vm::clearBanner
                            )
                        }
                        composable<ReceiptScannerRoute> {
                            ReceiptScannerScreen(
                                state = state,
                                onBackToHome = backToHome,
                                onUploadAndSave = vm::uploadReceiptAndSaveExpense,
                                onDeleteReceipt = vm::deleteReceipt,
                                onClearBanner = vm::clearBanner
                            )
                        }
                        composable<NoSpendRoute> {
                            NoSpendScreen(
                                state = state,
                                onBackToHome = backToHome,
                                onLogNoSpendToday = { note ->
                                    vm.logNoSpendDay(FinanceCalculators.todayIso(), "success", note)
                                },
                                onToggleAllowEssential = vm::updateSettings,
                                onClearBanner = vm::clearBanner
                            )
                        }
                        composable<AssistantRoute> {
                            AssistantScreen(
                                state = state,
                                onBackToHome = backToHome,
                                onSendMessage = vm::sendAssistantMessage,
                                onClearBanner = vm::clearBanner
                            )
                        }
                        composable<AnalyticsRoute> {
                            AnalyticsScreen(
                                state = state,
                                onBackToHome = backToHome
                            )
                        }
                        composable<ProfileRoute> {
                            ProfileScreen(
                                state = state,
                                onBackToHome = backToHome,
                                onUpdateProfile = vm::updateProfile,
                                onToggleTheme = vm::toggleDarkMode,
                                onUpdateSettings = vm::updateSettings,
                                onUpdatePassword = vm::updatePassword,
                                onSignOut = vm::signOut,
                                onClearBanner = vm::clearBanner
                            )
                        }
                        composable<ExploreRoute> {
                            ExploreHubSheetContent(
                                onNavigate = navigateTo,
                                onBackToHome = backToHome
                            )
                        }
                    }
                }
            }
        }
    }
}
