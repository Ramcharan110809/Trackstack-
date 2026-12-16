package com.example.data.repository

import com.example.data.local.SessionPreferences
import com.example.data.model.AssistantConversationRecord
import com.example.data.model.AssistantMessageRecord
import com.example.data.model.BudgetRecord
import com.example.data.model.CategoryBudgetRecord
import com.example.data.model.MoneyScoreRecord
import com.example.data.model.NoSpendDayRecord
import com.example.data.model.Profile
import com.example.data.model.ReceiptRecord
import com.example.data.model.ReceiptWithSignedUrl
import com.example.data.model.SavingsContributionRecord
import com.example.data.model.SavingsGoalRecord
import com.example.data.model.SpendingAlertRecord
import com.example.data.model.SupabaseSession
import com.example.data.model.TransactionRecord
import com.example.data.model.TransactionUpsertPayload
import com.example.data.model.UserSettingsRecord
import com.example.data.remote.SignUpResponse
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseException
import com.example.data.remote.SupabaseRealtimeClient
import com.example.domain.FinanceCalculators
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

@Serializable
private data class ProfileUpdatePayload(
    @SerialName("full_name") val fullName: String,
    val university: String,
    val course: String,
    @SerialName("currency_symbol") val currencySymbol: String,
    @SerialName("monthly_pocket_money") val monthlyPocketMoney: Double
)

@Serializable
private data class BudgetUpsertPayload(
    @SerialName("user_id") val userId: String,
    val period: String,
    @SerialName("monthly_pocket_money") val monthlyPocketMoney: Double,
    @SerialName("total_budget") val totalBudget: Double
)

@Serializable
private data class CategoryBudgetUpsertPayload(
    @SerialName("user_id") val userId: String,
    @SerialName("budget_id") val budgetId: String?,
    val period: String,
    val category: String,
    @SerialName("limit_amount") val limitAmount: Double
)

@Serializable
private data class SavingsGoalCreatePayload(
    @SerialName("user_id") val userId: String,
    val title: String,
    @SerialName("target_amount") val targetAmount: Double,
    @SerialName("saved_amount") val savedAmount: Double = 0.0,
    @SerialName("target_date") val targetDate: String? = null,
    @SerialName("badge_name") val badgeName: String = "Goal Starter",
    @SerialName("is_completed") val isCompleted: Boolean = false
)

@Serializable
private data class SavingsGoalUpdatePayload(
    val title: String,
    @SerialName("target_amount") val targetAmount: Double,
    @SerialName("saved_amount") val savedAmount: Double,
    @SerialName("target_date") val targetDate: String?,
    @SerialName("badge_name") val badgeName: String,
    @SerialName("is_completed") val isCompleted: Boolean
)

@Serializable
private data class SavingsContributionCreatePayload(
    @SerialName("user_id") val userId: String,
    @SerialName("goal_id") val goalId: String,
    val amount: Double,
    val note: String
)

@Serializable
private data class AlertCreatePayload(
    @SerialName("user_id") val userId: String,
    @SerialName("budget_period") val budgetPeriod: String,
    @SerialName("threshold_percentage") val thresholdPercentage: Int,
    val category: String,
    @SerialName("spent_amount") val spentAmount: Double,
    @SerialName("budget_amount") val budgetAmount: Double,
    val title: String,
    val message: String,
    @SerialName("is_read") val isRead: Boolean = false
)

@Serializable
private data class AlertReadUpdatePayload(@SerialName("is_read") val isRead: Boolean)

@Serializable
private data class MoneyScoreUpsertPayload(
    @SerialName("user_id") val userId: String,
    val period: String,
    val score: Int,
    @SerialName("category_label") val categoryLabel: String,
    @SerialName("budget_score") val budgetScore: Int,
    @SerialName("consistency_score") val consistencyScore: Int,
    @SerialName("savings_score") val savingsScore: Int,
    @SerialName("tracking_score") val trackingScore: Int,
    @SerialName("no_spend_score") val noSpendScore: Int,
    val suggestions: List<String>
)

@Serializable
private data class NoSpendUpsertPayload(
    @SerialName("user_id") val userId: String,
    @SerialName("challenge_date") val challengeDate: String,
    val status: String,
    val note: String
)

@Serializable
private data class ReceiptCreatePayload(
    @SerialName("user_id") val userId: String,
    @SerialName("storage_path") val storagePath: String,
    val merchant: String?,
    @SerialName("extracted_amount") val extractedAmount: Double?,
    @SerialName("extracted_date") val extractedDate: String?,
    @SerialName("raw_ocr_text") val rawOcrText: String?,
    @SerialName("transaction_id") val transactionId: String?
)

@Serializable
private data class ConversationCreatePayload(
    @SerialName("user_id") val userId: String,
    val title: String
)

@Serializable
private data class MessageCreatePayload(
    @SerialName("user_id") val userId: String,
    @SerialName("conversation_id") val conversationId: String,
    val role: String,
    val content: String
)

@Serializable
private data class SettingsUpsertPayload(
    @SerialName("user_id") val userId: String,
    @SerialName("dark_mode") val darkMode: Boolean,
    @SerialName("allow_essential_no_spend") val allowEssentialNoSpend: Boolean,
    @SerialName("alerts_enabled") val alertsEnabled: Boolean,
    @SerialName("weekly_digest_enabled") val weeklyDigestEnabled: Boolean
)

data class DashboardBundle(
    val profile: Profile,
    val settings: UserSettingsRecord,
    val transactions: List<TransactionRecord>,
    val budget: BudgetRecord?,
    val categoryBudgets: List<CategoryBudgetRecord>,
    val savingsGoals: List<SavingsGoalRecord>,
    val alerts: List<SpendingAlertRecord>,
    val moneyScore: MoneyScoreRecord?,
    val scoreHistory: List<MoneyScoreRecord>,
    val noSpendDays: List<NoSpendDayRecord>,
    val receipts: List<ReceiptWithSignedUrl>,
    val conversations: List<AssistantConversationRecord>,
    val messages: List<AssistantMessageRecord>
)

class TrackStackRepository(
    val supabase: SupabaseClient,
    private val prefs: SessionPreferences,
    scope: CoroutineScope
) {
    private val realtime = SupabaseRealtimeClient(supabase, scope)
    val realtimeEvents: SharedFlow<Unit> = realtime.changes
    val darkModeFlow: Flow<Boolean> = prefs.darkModeFlow

    private var currentSession: SupabaseSession? = null

    fun isSupabaseConfigured(): Boolean = supabase.isConfigured()

    suspend fun restoreSession(): SupabaseSession? {
        val saved = prefs.loadSession() ?: return null
        val nowSec = System.currentTimeMillis() / 1000L
        if (saved.expiresAt > 0L && nowSec >= saved.expiresAt - 60L && saved.refreshToken.isNotBlank()) {
            val refreshed = runCatching { supabase.refreshSession(saved.refreshToken) }.getOrNull()
            if (refreshed != null) {
                prefs.saveSession(refreshed)
                currentSession = refreshed
                realtime.connect(refreshed.accessToken)
                return refreshed
            }
        }
        currentSession = saved
        realtime.connect(saved.accessToken)
        return saved
    }

    suspend fun signIn(email: String, password: String): SupabaseSession {
        val session = supabase.signIn(email, password)
        prefs.saveSession(session)
        currentSession = session
        realtime.connect(session.accessToken)
        return session
    }

    suspend fun signUp(email: String, password: String, fullName: String): SignUpResponse {
        val resp = supabase.signUp(email, password, fullName)
        if (!resp.accessToken.isNullOrBlank() && resp.user != null) {
            val session = SupabaseSession(
                accessToken = resp.accessToken,
                refreshToken = resp.refreshToken.orEmpty(),
                expiresIn = resp.expiresIn,
                user = resp.user
            )
            prefs.saveSession(session)
            currentSession = session
            realtime.connect(session.accessToken)
        }
        return resp
    }

    suspend fun sendPasswordReset(email: String) {
        supabase.recoverPassword(email)
    }

    suspend fun updatePassword(newPassword: String) {
        withAuth { token, _ ->
            supabase.updatePassword(token, newPassword)
        }
    }

    suspend fun signOut() {
        val token = currentSession?.accessToken.orEmpty()
        realtime.disconnect()
        supabase.signOut(token)
        prefs.clearSession()
        currentSession = null
    }

    suspend fun setLocalDarkMode(enabled: Boolean) {
        prefs.setDarkMode(enabled)
    }

    private suspend fun <T> withAuth(block: suspend (token: String, userId: String) -> T): T {
        val session = currentSession ?: prefs.loadSession()
            ?: throw SupabaseException("Please sign in to continue.", 401)
        val userId = session.user?.id?.takeIf { it.isNotBlank() }
            ?: throw SupabaseException("Invalid user session.", 401)
        return try {
            block(session.accessToken, userId)
        } catch (e: SupabaseException) {
            if (e.statusCode == 401 && session.refreshToken.isNotBlank()) {
                val refreshed = supabase.refreshSession(session.refreshToken)
                prefs.saveSession(refreshed)
                currentSession = refreshed
                realtime.connect(refreshed.accessToken)
                block(refreshed.accessToken, refreshed.user?.id ?: userId)
            } else {
                throw e
            }
        }
    }

    suspend fun fetchAllUserData(period: String = FinanceCalculators.currentPeriod()): DashboardBundle =
        withAuth { token, userId ->
            val profiles = supabase.select<Profile>("profiles", "id=eq.$userId&select=*", token)
            val profile = profiles.firstOrNull() ?: run {
                val email = currentSession?.user?.email.orEmpty()
                supabase.upsert<Profile, Profile>(
                    "profiles",
                    Profile(id = userId, email = email, fullName = email.substringBefore("@").ifBlank { "Student" }),
                    "id",
                    token
                ).first()
            }

            val settingsList = supabase.select<UserSettingsRecord>(
                "user_settings",
                "user_id=eq.$userId&select=*",
                token
            )
            val settings = settingsList.firstOrNull() ?: supabase.upsert<SettingsUpsertPayload, UserSettingsRecord>(
                "user_settings",
                SettingsUpsertPayload(userId, darkMode = true, allowEssentialNoSpend = true, alertsEnabled = true, weeklyDigestEnabled = true),
                "user_id",
                token
            ).first()
            prefs.setDarkMode(settings.darkMode)

            val transactions = supabase.select<TransactionRecord>(
                "transactions",
                "user_id=eq.$userId&order=transaction_date.desc,created_at.desc&select=*",
                token
            )

            val budgets = supabase.select<BudgetRecord>(
                "budgets",
                "user_id=eq.$userId&period=eq.$period&select=*",
                token
            )
            val budget = budgets.firstOrNull()

            val catBudgets = supabase.select<CategoryBudgetRecord>(
                "category_budgets",
                "user_id=eq.$userId&period=eq.$period&select=*",
                token
            )

            val goals = supabase.select<SavingsGoalRecord>(
                "savings_goals",
                "user_id=eq.$userId&order=created_at.desc&select=*",
                token
            )

            val alerts = supabase.select<SpendingAlertRecord>(
                "spending_alerts",
                "user_id=eq.$userId&order=created_at.desc&select=*",
                token
            )

            val scores = supabase.select<MoneyScoreRecord>(
                "money_scores",
                "user_id=eq.$userId&order=period.desc&select=*",
                token
            )
            val currentScore = scores.firstOrNull { it.period == period } ?: run {
                val computed = FinanceCalculators.calculateMoneyScore(
                    userId = userId,
                    period = period,
                    budget = budget,
                    transactions = transactions,
                    savingsGoals = goals,
                    noSpendDays = emptyList()
                )
                upsertMoneyScoreInternal(computed, token)
            }

            val noSpend = supabase.select<NoSpendDayRecord>(
                "no_spend_days",
                "user_id=eq.$userId&order=challenge_date.desc&select=*",
                token
            )

            val rawReceipts = supabase.select<ReceiptRecord>(
                "receipts",
                "user_id=eq.$userId&order=created_at.desc&limit=30&select=*",
                token
            )
            val receiptsWithUrls = rawReceipts.map { rec ->
                ReceiptWithSignedUrl(
                    receipt = rec,
                    signedUrl = supabase.createSignedReceiptUrl(rec.storagePath, 3600, token)
                )
            }

            val conversations = supabase.select<AssistantConversationRecord>(
                "assistant_conversations",
                "user_id=eq.$userId&order=created_at.desc&limit=5&select=*",
                token
            )
            val activeConv = conversations.firstOrNull() ?: supabase.insert<ConversationCreatePayload, AssistantConversationRecord>(
                "assistant_conversations",
                ConversationCreatePayload(userId = userId, title = "TrackStack Coach"),
                token
            ).first()

            val messages = supabase.select<AssistantMessageRecord>(
                "assistant_messages",
                "conversation_id=eq.${activeConv.id}&order=created_at.asc&select=*",
                token
            )

            DashboardBundle(
                profile = profile,
                settings = settings,
                transactions = transactions,
                budget = budget,
                categoryBudgets = catBudgets,
                savingsGoals = goals,
                alerts = alerts,
                moneyScore = currentScore,
                scoreHistory = if (scores.any { it.period == period }) scores else listOf(currentScore) + scores,
                noSpendDays = noSpend,
                receipts = receiptsWithUrls,
                conversations = if (conversations.isEmpty()) listOf(activeConv) else conversations,
                messages = messages
            )
        }

    // --- TRANSACTIONS ---

    suspend fun addTransaction(payload: TransactionUpsertPayload): TransactionRecord =
        withAuth { token, userId ->
            val clean = payload.copy(userId = userId)
            supabase.insert<TransactionUpsertPayload, TransactionRecord>("transactions", clean, token).first()
        }

    suspend fun updateTransaction(id: String, payload: TransactionUpsertPayload): TransactionRecord =
        withAuth { token, userId ->
            val clean = payload.copy(userId = userId)
            supabase.update<TransactionUpsertPayload, TransactionRecord>(
                "transactions",
                "id=eq.$id&user_id=eq.$userId",
                clean,
                token
            ).first()
        }

    suspend fun deleteTransaction(id: String) = withAuth { token, userId ->
        supabase.delete("transactions", "id=eq.$id&user_id=eq.$userId", token)
    }

    // --- BUDGETS ---

    suspend fun saveMonthlyBudget(
        period: String,
        pocketMoney: Double,
        totalBudget: Double
    ): BudgetRecord = withAuth { token, userId ->
        supabase.upsert<BudgetUpsertPayload, BudgetRecord>(
            "budgets",
            BudgetUpsertPayload(userId, period, pocketMoney, totalBudget),
            "user_id,period",
            token
        ).first()
    }

    suspend fun saveCategoryBudget(
        budgetId: String?,
        period: String,
        category: String,
        limitAmount: Double
    ): CategoryBudgetRecord = withAuth { token, userId ->
        supabase.upsert<CategoryBudgetUpsertPayload, CategoryBudgetRecord>(
            "category_budgets",
            CategoryBudgetUpsertPayload(userId, budgetId, period, category, limitAmount),
            "user_id,period,category",
            token
        ).first()
    }

    // --- ALERTS ---

    suspend fun createSpendingAlerts(alerts: List<SpendingAlertRecord>): List<SpendingAlertRecord> =
        withAuth { token, userId ->
            if (alerts.isEmpty()) return@withAuth emptyList()
            val created = mutableListOf<SpendingAlertRecord>()
            for (alert in alerts) {
                val res = runCatching {
                    supabase.upsert<AlertCreatePayload, SpendingAlertRecord>(
                        "spending_alerts",
                        AlertCreatePayload(
                            userId = userId,
                            budgetPeriod = alert.budgetPeriod,
                            thresholdPercentage = alert.thresholdPercentage,
                            category = alert.category,
                            spentAmount = alert.spentAmount,
                            budgetAmount = alert.budgetAmount,
                            title = alert.title,
                            message = alert.message,
                            isRead = false
                        ),
                        "user_id,budget_period,threshold_percentage,category",
                        token
                    ).firstOrNull()
                }.getOrNull()
                if (res != null) created += res
            }
            created
        }

    suspend fun markAlertRead(alertId: String) = withAuth { token, userId ->
        supabase.update<AlertReadUpdatePayload, SpendingAlertRecord>(
            "spending_alerts",
            "id=eq.$alertId&user_id=eq.$userId",
            AlertReadUpdatePayload(isRead = true),
            token
        )
    }

    suspend fun deleteAlert(alertId: String) = withAuth { token, userId ->
        supabase.delete("spending_alerts", "id=eq.$alertId&user_id=eq.$userId", token)
    }

    // --- SAVINGS GOALS ---

    suspend fun createSavingsGoal(
        title: String,
        targetAmount: Double,
        targetDate: String?,
        badgeName: String
    ): SavingsGoalRecord = withAuth { token, userId ->
        supabase.insert<SavingsGoalCreatePayload, SavingsGoalRecord>(
            "savings_goals",
            SavingsGoalCreatePayload(
                userId = userId,
                title = title,
                targetAmount = targetAmount,
                savedAmount = 0.0,
                targetDate = targetDate?.takeIf { it.isNotBlank() },
                badgeName = badgeName,
                isCompleted = false
            ),
            token
        ).first()
    }

    suspend fun updateSavingsGoal(goal: SavingsGoalRecord): SavingsGoalRecord = withAuth { token, userId ->
        supabase.update<SavingsGoalUpdatePayload, SavingsGoalRecord>(
            "savings_goals",
            "id=eq.${goal.id}&user_id=eq.$userId",
            SavingsGoalUpdatePayload(
                title = goal.title,
                targetAmount = goal.targetAmount,
                savedAmount = goal.savedAmount,
                targetDate = goal.targetDate?.takeIf { it.isNotBlank() },
                badgeName = goal.badgeName,
                isCompleted = goal.savedAmount >= goal.targetAmount
            ),
            token
        ).first()
    }

    suspend fun addSavingsContribution(goal: SavingsGoalRecord, amount: Double, note: String): SavingsGoalRecord =
        withAuth { token, userId ->
            supabase.insert<SavingsContributionCreatePayload, SavingsContributionRecord>(
                "savings_contributions",
                SavingsContributionCreatePayload(
                    userId = userId,
                    goalId = goal.id,
                    amount = amount,
                    note = note
                ),
                token
            )
            val newSaved = goal.savedAmount + amount
            val completed = newSaved >= goal.targetAmount
            val badge = when {
                completed -> "Goal Crusher"
                newSaved >= goal.targetAmount * 0.5 -> "Halfway Hero"
                else -> "Consistent Saver"
            }
            supabase.update<SavingsGoalUpdatePayload, SavingsGoalRecord>(
                "savings_goals",
                "id=eq.${goal.id}&user_id=eq.$userId",
                SavingsGoalUpdatePayload(
                    title = goal.title,
                    targetAmount = goal.targetAmount,
                    savedAmount = newSaved,
                    targetDate = goal.targetDate,
                    badgeName = badge,
                    isCompleted = completed
                ),
                token
            ).first()
        }

    suspend fun deleteSavingsGoal(goalId: String) = withAuth { token, userId ->
        supabase.delete("savings_goals", "id=eq.$goalId&user_id=eq.$userId", token)
    }

    // --- MONEY SCORE ---

    suspend fun syncMoneyScore(score: MoneyScoreRecord): MoneyScoreRecord = withAuth { token, userId ->
        upsertMoneyScoreInternal(score.copy(userId = userId), token)
    }

    private suspend fun upsertMoneyScoreInternal(score: MoneyScoreRecord, token: String): MoneyScoreRecord {
        return supabase.upsert<MoneyScoreUpsertPayload, MoneyScoreRecord>(
            "money_scores",
            MoneyScoreUpsertPayload(
                userId = score.userId,
                period = score.period,
                score = score.score,
                categoryLabel = score.categoryLabel,
                budgetScore = score.budgetScore,
                consistencyScore = score.consistencyScore,
                savingsScore = score.savingsScore,
                trackingScore = score.trackingScore,
                noSpendScore = score.noSpendScore,
                suggestions = score.suggestions
            ),
            "user_id,period",
            token
        ).first()
    }

    // --- NO-SPEND CHALLENGE ---

    suspend fun logNoSpendDay(dateIso: String, status: String, note: String): NoSpendDayRecord =
        withAuth { token, userId ->
            supabase.upsert<NoSpendUpsertPayload, NoSpendDayRecord>(
                "no_spend_days",
                NoSpendUpsertPayload(userId, dateIso, status, note),
                "user_id,challenge_date",
                token
            ).first()
        }

    // --- RECEIPTS ---

    suspend fun uploadReceiptAndSaveExpense(
        imageBytes: ByteArray,
        merchant: String,
        amount: Double,
        dateIso: String,
        category: String,
        paymentMethod: String,
        rawOcrText: String
    ): Pair<TransactionRecord, ReceiptWithSignedUrl> = withAuth { token, userId ->
        val fileName = "receipt_${UUID.randomUUID()}.jpg"
        val storagePath = supabase.uploadReceiptBytes(userId, fileName, imageBytes, "image/jpeg", token)

        val receipt = supabase.insert<ReceiptCreatePayload, ReceiptRecord>(
            "receipts",
            ReceiptCreatePayload(
                userId = userId,
                storagePath = storagePath,
                merchant = merchant,
                extractedAmount = amount,
                extractedDate = dateIso,
                rawOcrText = rawOcrText,
                transactionId = null
            ),
            token
        ).first()

        val tx = supabase.insert<TransactionUpsertPayload, TransactionRecord>(
            "transactions",
            TransactionUpsertPayload(
                userId = userId,
                amount = amount,
                category = category,
                description = "Receipt: $merchant",
                merchant = merchant,
                paymentMethod = paymentMethod,
                transactionDate = dateIso,
                source = "receipt",
                receiptId = receipt.id,
                isEssential = category in listOf("Education", "Bills", "Health")
            ),
            token
        ).first()

        val signedUrl = supabase.createSignedReceiptUrl(storagePath, 3600, token)
        tx to ReceiptWithSignedUrl(receipt.copy(transactionId = tx.id), signedUrl)
    }

    suspend fun deleteReceipt(receipt: ReceiptRecord) = withAuth { token, userId ->
        supabase.deleteReceiptObject(receipt.storagePath, token)
        supabase.delete("receipts", "id=eq.${receipt.id}&user_id=eq.$userId", token)
    }

    // --- AI ASSISTANT ---

    suspend fun sendAssistantMessage(
        conversationId: String,
        prompt: String,
        bundle: DashboardBundle
    ): Pair<AssistantMessageRecord, AssistantMessageRecord> = withAuth { token, userId ->
        val userMsg = supabase.insert<MessageCreatePayload, AssistantMessageRecord>(
            "assistant_messages",
            MessageCreatePayload(userId, conversationId, "user", prompt),
            token
        ).first()

        val period = FinanceCalculators.currentPeriod()
        val periodTx = bundle.transactions.filter { it.transactionDate.startsWith(period) }
        val totalSpent = periodTx.sumOf { it.amount }
        val contextJson = buildJsonObject {
            put("period", period)
            put("currency", bundle.profile.currencySymbol)
            put("monthlyPocketMoney", bundle.budget?.monthlyPocketMoney ?: bundle.profile.monthlyPocketMoney)
            put("monthlyBudget", bundle.budget?.totalBudget ?: 0.0)
            put("totalSpent", totalSpent)
            put("transactionCount", periodTx.size)
            put("moneyScore", bundle.moneyScore?.score ?: 0)
            put("savingsGoalsCount", bundle.savingsGoals.size)
        }

        val edgeResp = supabase.invokeAiAssistant(prompt, contextJson, token)
        val replyText = if (edgeResp != null && edgeResp.mode == "ai" && edgeResp.reply.isNotBlank()) {
            edgeResp.reply
        } else {
            FinanceCalculators.generateRuleBasedAdvice(
                prompt = prompt,
                period = period,
                currencySymbol = bundle.profile.currencySymbol,
                budget = bundle.budget,
                transactions = bundle.transactions,
                savingsGoals = bundle.savingsGoals,
                moneyScore = bundle.moneyScore
            )
        }

        val assistantMsg = supabase.insert<MessageCreatePayload, AssistantMessageRecord>(
            "assistant_messages",
            MessageCreatePayload(userId, conversationId, "assistant", replyText),
            token
        ).first()

        userMsg to assistantMsg
    }

    // --- PROFILE & SETTINGS ---

    suspend fun updateProfile(
        fullName: String,
        university: String,
        course: String,
        currencySymbol: String,
        monthlyPocketMoney: Double
    ): Profile = withAuth { token, userId ->
        supabase.update<ProfileUpdatePayload, Profile>(
            "profiles",
            "id=eq.$userId",
            ProfileUpdatePayload(fullName, university, course, currencySymbol, monthlyPocketMoney),
            token
        ).first()
    }

    suspend fun updateSettings(settings: UserSettingsRecord): UserSettingsRecord =
        withAuth { token, userId ->
            prefs.setDarkMode(settings.darkMode)
            supabase.upsert<SettingsUpsertPayload, UserSettingsRecord>(
                "user_settings",
                SettingsUpsertPayload(
                    userId = userId,
                    darkMode = settings.darkMode,
                    allowEssentialNoSpend = settings.allowEssentialNoSpend,
                    alertsEnabled = settings.alertsEnabled,
                    weeklyDigestEnabled = settings.weeklyDigestEnabled
                ),
                "user_id",
                token
            ).first()
        }
}
