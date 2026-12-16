package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.model.BudgetRecord
import com.example.data.model.CategoryBudgetRecord
import com.example.data.model.ExpenseCategory
import com.example.data.model.MoneyScoreRecord
import com.example.data.model.NoSpendDayRecord
import com.example.data.model.PaymentMethod
import com.example.data.model.Profile
import com.example.data.model.ReceiptRecord
import com.example.data.model.SavingsGoalRecord
import com.example.data.model.SpendingAlertRecord
import com.example.data.model.TransactionRecord
import com.example.data.model.TransactionUpsertPayload
import com.example.data.model.UserSettingsRecord
import com.example.data.remote.SupabaseClient
import com.example.data.repository.DashboardBundle
import com.example.data.repository.TrackStackRepository
import com.example.domain.FinanceCalculators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrackStackUiState(
    val isRestoringSession: Boolean = true,
    val isAuthenticated: Boolean = false,
    val isSupabaseConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val isActionBusy: Boolean = false,
    val darkMode: Boolean = true,
    val userEmail: String = "",
    val bundle: DashboardBundle? = null,
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false
)

class TrackStackViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = SessionPreferences(application.applicationContext)
    private val supabase = SupabaseClient()
    private val repo = TrackStackRepository(supabase, prefs, viewModelScope)

    private val _uiState = MutableStateFlow(
        TrackStackUiState(isSupabaseConfigured = repo.isSupabaseConfigured())
    )
    val uiState: StateFlow<TrackStackUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repo.darkModeFlow.collect { dark ->
                _uiState.update { it.copy(darkMode = dark) }
            }
        }
        viewModelScope.launch {
            repo.realtimeEvents.collect {
                if (_uiState.value.isAuthenticated) {
                    refreshSilently()
                }
            }
        }
        restoreSession()
    }

    private fun restoreSession() {
        viewModelScope.launch {
            val session = repo.restoreSession()
            if (session != null) {
                _uiState.update {
                    it.copy(
                        isRestoringSession = false,
                        isAuthenticated = true,
                        userEmail = session.user?.email.orEmpty()
                    )
                }
                refreshData()
            } else {
                _uiState.update {
                    it.copy(isRestoringSession = false, isAuthenticated = false)
                }
            }
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null, bannerIsError = false) }
    }

    private fun postSuccess(msg: String) {
        _uiState.update { it.copy(bannerMessage = msg, bannerIsError = false) }
    }

    private fun postError(err: Throwable) {
        _uiState.update {
            it.copy(
                bannerMessage = err.message ?: "Something went wrong. Please try again.",
                bannerIsError = true
            )
        }
    }

    // --- AUTH ---

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            postError(IllegalArgumentException("Enter both email and password."))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true, bannerMessage = null) }
            runCatching { repo.signIn(email.trim(), password) }
                .onSuccess { session ->
                    _uiState.update {
                        it.copy(
                            isActionBusy = false,
                            isAuthenticated = true,
                            userEmail = session.user?.email ?: email.trim()
                        )
                    }
                    refreshData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isActionBusy = false) }
                    postError(err)
                }
        }
    }

    fun signUp(fullName: String, email: String, password: String) {
        if (fullName.isBlank() || email.isBlank() || password.length < 6) {
            postError(IllegalArgumentException("Enter name, valid email, and a password of at least 6 characters."))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true, bannerMessage = null) }
            runCatching { repo.signUp(email.trim(), password, fullName.trim()) }
                .onSuccess { resp ->
                    _uiState.update { it.copy(isActionBusy = false) }
                    if (!resp.accessToken.isNullOrBlank()) {
                        _uiState.update {
                            it.copy(
                                isAuthenticated = true,
                                userEmail = resp.user?.email ?: email.trim()
                            )
                        }
                        refreshData()
                        postSuccess("Welcome to TrackStack, ${fullName.trim()}!")
                    } else {
                        postSuccess("Account created! Check your email to verify, then sign in.")
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isActionBusy = false) }
                    postError(err)
                }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            postError(IllegalArgumentException("Enter your registered email address."))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true, bannerMessage = null) }
            runCatching { repo.sendPasswordReset(email.trim()) }
                .onSuccess {
                    _uiState.update { it.copy(isActionBusy = false) }
                    postSuccess("Password reset link sent to ${email.trim()}.")
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isActionBusy = false) }
                    postError(err)
                }
        }
    }

    fun updatePassword(newPassword: String) {
        if (newPassword.length < 6) {
            postError(IllegalArgumentException("Password must be at least 6 characters."))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching { repo.updatePassword(newPassword) }
                .onSuccess {
                    _uiState.update { it.copy(isActionBusy = false) }
                    postSuccess("Password updated securely.")
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isActionBusy = false) }
                    postError(err)
                }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repo.signOut()
            _uiState.update {
                TrackStackUiState(
                    isRestoringSession = false,
                    isAuthenticated = false,
                    isSupabaseConfigured = repo.isSupabaseConfigured(),
                    darkMode = it.darkMode
                )
            }
        }
    }

    // --- SYNC ---

    fun refreshData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching { repo.fetchAllUserData() }
                .onSuccess { bundle ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            bundle = bundle,
                            darkMode = bundle.settings.darkMode
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false) }
                    postError(err)
                }
        }
    }

    private suspend fun refreshSilently() {
        runCatching { repo.fetchAllUserData() }
            .onSuccess { bundle ->
                _uiState.update { it.copy(bundle = bundle, darkMode = bundle.settings.darkMode) }
            }
    }

    // --- TRANSACTIONS & AUTO ALERTS / SCORE ---

    fun saveTransaction(
        existingId: String? = null,
        amount: Double,
        category: ExpenseCategory,
        description: String,
        merchant: String,
        paymentMethod: PaymentMethod,
        dateIso: String,
        source: String = "manual",
        isEssential: Boolean = category.isEssentialDefault
    ) {
        if (amount <= 0.0) {
            postError(IllegalArgumentException("Amount must be greater than zero."))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            val payload = TransactionUpsertPayload(
                userId = _uiState.value.bundle?.profile?.id.orEmpty(),
                amount = amount,
                category = category.label,
                description = description.ifBlank { category.label },
                merchant = merchant,
                paymentMethod = paymentMethod.label,
                transactionDate = dateIso.ifBlank { FinanceCalculators.todayIso() },
                source = source,
                isEssential = isEssential
            )
            runCatching {
                if (existingId.isNullOrBlank()) {
                    repo.addTransaction(payload)
                } else {
                    repo.updateTransaction(existingId, payload)
                }
                // Check if No-Spend Challenge marked today and transaction is non-essential
                val settings = _uiState.value.bundle?.settings
                val allowEssential = settings?.allowEssentialNoSpend ?: true
                val isMarkedSuccess = _uiState.value.bundle?.noSpendDays?.any {
                    it.challengeDate == payload.transactionDate && it.status == "success"
                } == true
                if (isMarkedSuccess && !(allowEssential && payload.isEssential)) {
                    repo.logNoSpendDay(
                        payload.transactionDate,
                        "failed",
                        "Non-essential expense logged (${payload.description})"
                    )
                }
                evaluateAlertsAndScoreInternal()
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess(if (existingId == null) "Expense saved to Supabase!" else "Expense updated!")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                repo.deleteTransaction(id)
                evaluateAlertsAndScoreInternal()
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess("Expense deleted.")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    private suspend fun evaluateAlertsAndScoreInternal() {
        val latest = repo.fetchAllUserData()
        val period = FinanceCalculators.currentPeriod()
        if (latest.settings.alertsEnabled) {
            val newAlerts = FinanceCalculators.evaluateNewAlerts(
                userId = latest.profile.id,
                period = period,
                budget = latest.budget,
                categoryBudgets = latest.categoryBudgets,
                transactions = latest.transactions,
                existingAlerts = latest.alerts,
                currencySymbol = latest.profile.currencySymbol
            )
            if (newAlerts.isNotEmpty()) {
                repo.createSpendingAlerts(newAlerts)
            }
        }
        val score = FinanceCalculators.calculateMoneyScore(
            userId = latest.profile.id,
            period = period,
            budget = latest.budget,
            transactions = latest.transactions,
            savingsGoals = latest.savingsGoals,
            noSpendDays = latest.noSpendDays
        )
        repo.syncMoneyScore(score)
    }

    // --- BUDGETS ---

    fun saveMonthlyBudget(pocketMoney: Double, totalBudget: Double) {
        if (pocketMoney < 0 || totalBudget < 0) {
            postError(IllegalArgumentException("Budget values cannot be negative."))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                repo.saveMonthlyBudget(FinanceCalculators.currentPeriod(), pocketMoney, totalBudget)
                evaluateAlertsAndScoreInternal()
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess("Monthly budget saved!")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    fun saveCategoryBudget(category: ExpenseCategory, limitAmount: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                val budgetId = _uiState.value.bundle?.budget?.id
                repo.saveCategoryBudget(
                    budgetId = budgetId,
                    period = FinanceCalculators.currentPeriod(),
                    category = category.label,
                    limitAmount = limitAmount
                )
                evaluateAlertsAndScoreInternal()
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess("${category.label} budget updated.")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    // --- ALERTS ---

    fun markAlertRead(alertId: String) {
        viewModelScope.launch {
            runCatching {
                repo.markAlertRead(alertId)
                refreshSilently()
            }.onFailure { postError(it) }
        }
    }

    fun deleteAlert(alertId: String) {
        viewModelScope.launch {
            runCatching {
                repo.deleteAlert(alertId)
                refreshSilently()
            }.onFailure { postError(it) }
        }
    }

    // --- SAVINGS GOALS ---

    fun createSavingsGoal(title: String, targetAmount: Double, targetDate: String?) {
        if (title.isBlank() || targetAmount <= 0.0) {
            postError(IllegalArgumentException("Enter a goal title and positive target amount."))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                repo.createSavingsGoal(title.trim(), targetAmount, targetDate, "Goal Starter")
                evaluateAlertsAndScoreInternal()
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess("Savings goal created!")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    fun updateSavingsGoal(goal: SavingsGoalRecord) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                repo.updateSavingsGoal(goal)
                evaluateAlertsAndScoreInternal()
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess("Goal updated!")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    fun contributeToGoal(goal: SavingsGoalRecord, amount: Double, note: String) {
        if (amount <= 0.0) {
            postError(IllegalArgumentException("Contribution amount must be positive."))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                repo.addSavingsContribution(goal, amount, note.ifBlank { "Savings deposit" })
                evaluateAlertsAndScoreInternal()
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess("Added savings to ${goal.title}!")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    fun deleteSavingsGoal(goalId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                repo.deleteSavingsGoal(goalId)
                evaluateAlertsAndScoreInternal()
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess("Savings goal removed.")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    // --- MONEY SCORE ---

    fun recalculateMoneyScore() {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                evaluateAlertsAndScoreInternal()
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess("Student Money Score updated!")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    // --- NO-SPEND CHALLENGE ---

    fun logNoSpendDay(dateIso: String = FinanceCalculators.todayIso(), status: String = "success", note: String = "") {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                repo.logNoSpendDay(dateIso, status, note)
                evaluateAlertsAndScoreInternal()
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess(if (status == "success") "No-Spend Day logged! Keep the streak alive." else "Day status updated.")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    // --- RECEIPTS ---

    fun uploadReceiptAndSaveExpense(
        imageBytes: ByteArray,
        merchant: String,
        amount: Double,
        dateIso: String,
        category: ExpenseCategory,
        paymentMethod: PaymentMethod,
        rawOcrText: String
    ) {
        if (amount <= 0.0) {
            postError(IllegalArgumentException("Please confirm a valid amount before saving."))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                repo.uploadReceiptAndSaveExpense(
                    imageBytes = imageBytes,
                    merchant = merchant.ifBlank { "Scanned Receipt" },
                    amount = amount,
                    dateIso = dateIso.ifBlank { FinanceCalculators.todayIso() },
                    category = category.label,
                    paymentMethod = paymentMethod.label,
                    rawOcrText = rawOcrText
                )
                evaluateAlertsAndScoreInternal()
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess("Receipt uploaded securely & expense saved!")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    fun deleteReceipt(receipt: ReceiptRecord) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                repo.deleteReceipt(receipt)
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess("Receipt deleted from private storage.")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    // --- AI ASSISTANT ---

    fun sendAssistantMessage(prompt: String) {
        val bundle = _uiState.value.bundle ?: return
        val convId = bundle.conversations.firstOrNull()?.id ?: return
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                repo.sendAssistantMessage(convId, prompt.trim(), bundle)
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    // --- PROFILE & SETTINGS ---

    fun updateProfile(
        fullName: String,
        university: String,
        course: String,
        currencySymbol: String,
        monthlyPocketMoney: Double
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                repo.updateProfile(fullName, university, course, currencySymbol, monthlyPocketMoney)
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess("Profile updated!")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }

    fun toggleDarkMode() {
        val nextDark = !_uiState.value.darkMode
        viewModelScope.launch {
            repo.setLocalDarkMode(nextDark)
            val currentSettings = _uiState.value.bundle?.settings
            if (currentSettings != null && _uiState.value.isAuthenticated) {
                runCatching {
                    repo.updateSettings(currentSettings.copy(darkMode = nextDark))
                    refreshSilently()
                }
            }
        }
    }

    fun updateSettings(settings: UserSettingsRecord) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionBusy = true) }
            runCatching {
                repo.updateSettings(settings)
                refreshSilently()
            }.onSuccess {
                _uiState.update { it.copy(isActionBusy = false) }
                postSuccess("Preferences saved.")
            }.onFailure { err ->
                _uiState.update { it.copy(isActionBusy = false) }
                postError(err)
            }
        }
    }
}
