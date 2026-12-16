package com.example.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class ExpenseCategory(val label: String, val isEssentialDefault: Boolean = false) {
    Food("Food", false),
    Travel("Travel", false),
    Education("Education", true),
    Shopping("Shopping", false),
    Entertainment("Entertainment", false),
    Bills("Bills", true),
    Health("Health", true),
    Other("Other", false);

    companion object {
        fun fromLabel(value: String): ExpenseCategory =
            entries.firstOrNull { it.label.equals(value.trim(), ignoreCase = true) } ?: Other
    }
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    Cash("Cash"),
    Card("Card"),
    BankTransfer("Bank Transfer"),
    Wallet("Wallet");

    companion object {
        fun fromLabel(value: String): PaymentMethod =
            entries.firstOrNull { it.label.equals(value.trim(), ignoreCase = true) } ?: UPI
    }
}

@Serializable
data class SupabaseSession(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String = "",
    @SerialName("expires_at") val expiresAt: Long = 0L,
    @SerialName("expires_in") val expiresIn: Long = 3600L,
    val user: SupabaseUser? = null
)

@Serializable
data class SupabaseUser(
    val id: String,
    val email: String? = null,
    @SerialName("user_metadata") val userMetadata: Map<String, String> = emptyMap()
)

@Serializable
data class Profile(
    val id: String,
    @SerialName("full_name") val fullName: String = "Student",
    val email: String = "",
    val university: String = "",
    val course: String = "",
    @SerialName("currency_symbol") val currencySymbol: String = "₹",
    @SerialName("monthly_pocket_money") val monthlyPocketMoney: Double = 0.0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class TransactionRecord(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val amount: Double = 0.0,
    val category: String = ExpenseCategory.Food.label,
    val description: String = "",
    val merchant: String = "",
    @SerialName("payment_method") val paymentMethod: String = PaymentMethod.UPI.label,
    @SerialName("transaction_date") val transactionDate: String = "",
    val source: String = "manual",
    @SerialName("receipt_id") val receiptId: String? = null,
    @SerialName("is_essential") val isEssential: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class TransactionUpsertPayload(
    @SerialName("user_id") val userId: String,
    val amount: Double,
    val category: String,
    val description: String,
    val merchant: String = "",
    @SerialName("payment_method") val paymentMethod: String,
    @SerialName("transaction_date") val transactionDate: String,
    val source: String = "manual",
    @SerialName("receipt_id") val receiptId: String? = null,
    @SerialName("is_essential") val isEssential: Boolean = false
)

@Serializable
data class BudgetRecord(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val period: String = "",
    @SerialName("monthly_pocket_money") val monthlyPocketMoney: Double = 0.0,
    @SerialName("total_budget") val totalBudget: Double = 0.0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class CategoryBudgetRecord(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("budget_id") val budgetId: String? = null,
    val period: String = "",
    val category: String = "",
    @SerialName("limit_amount") val limitAmount: Double = 0.0
)

@Serializable
data class SavingsGoalRecord(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val title: String = "",
    @SerialName("target_amount") val targetAmount: Double = 0.0,
    @SerialName("saved_amount") val savedAmount: Double = 0.0,
    @SerialName("target_date") val targetDate: String? = null,
    @SerialName("badge_name") val badgeName: String = "Goal Starter",
    @SerialName("is_completed") val isCompleted: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class SavingsContributionRecord(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("goal_id") val goalId: String = "",
    val amount: Double = 0.0,
    val note: String = "",
    @SerialName("contributed_at") val contributedAt: String? = null
)

@Serializable
data class SpendingAlertRecord(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("budget_period") val budgetPeriod: String = "",
    @SerialName("threshold_percentage") val thresholdPercentage: Int = 50,
    val category: String = "overall",
    @SerialName("spent_amount") val spentAmount: Double = 0.0,
    @SerialName("budget_amount") val budgetAmount: Double = 0.0,
    val title: String = "",
    val message: String = "",
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class MoneyScoreRecord(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val period: String = "",
    val score: Int = 0,
    @SerialName("category_label") val categoryLabel: String = "Steady Student",
    @SerialName("budget_score") val budgetScore: Int = 0,
    @SerialName("consistency_score") val consistencyScore: Int = 0,
    @SerialName("savings_score") val savingsScore: Int = 0,
    @SerialName("tracking_score") val trackingScore: Int = 0,
    @SerialName("no_spend_score") val noSpendScore: Int = 0,
    val suggestions: List<String> = emptyList(),
    @SerialName("calculated_at") val calculatedAt: String? = null
)

@Serializable
data class NoSpendDayRecord(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("challenge_date") val challengeDate: String = "",
    val status: String = "success",
    val note: String = ""
)

@Serializable
data class ReceiptRecord(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("storage_path") val storagePath: String = "",
    val merchant: String? = null,
    @SerialName("extracted_amount") val extractedAmount: Double? = null,
    @SerialName("extracted_date") val extractedDate: String? = null,
    @SerialName("raw_ocr_text") val rawOcrText: String? = null,
    @SerialName("transaction_id") val transactionId: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class ReceiptWithSignedUrl(
    val receipt: ReceiptRecord,
    val signedUrl: String?
)

@Serializable
data class AssistantConversationRecord(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val title: String = "Budget Assistant",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AssistantMessageRecord(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("conversation_id") val conversationId: String = "",
    val role: String = "user",
    val content: String = "",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class UserSettingsRecord(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("dark_mode") val darkMode: Boolean = true,
    @SerialName("allow_essential_no_spend") val allowEssentialNoSpend: Boolean = true,
    @SerialName("alerts_enabled") val alertsEnabled: Boolean = true,
    @SerialName("weekly_digest_enabled") val weeklyDigestEnabled: Boolean = true
)

data class ParsedVoiceExpense(
    val amount: Double,
    val category: ExpenseCategory,
    val description: String,
    val paymentMethod: PaymentMethod
)

data class ParsedReceiptInfo(
    val amount: Double?,
    val merchant: String,
    val date: String,
    val category: ExpenseCategory,
    val rawText: String
)
