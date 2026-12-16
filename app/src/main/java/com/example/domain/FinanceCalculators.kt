package com.example.domain

import com.example.data.model.BudgetRecord
import com.example.data.model.CategoryBudgetRecord
import com.example.data.model.ExpenseCategory
import com.example.data.model.MoneyScoreRecord
import com.example.data.model.NoSpendDayRecord
import com.example.data.model.ParsedReceiptInfo
import com.example.data.model.ParsedVoiceExpense
import com.example.data.model.PaymentMethod
import com.example.data.model.SavingsGoalRecord
import com.example.data.model.SpendingAlertRecord
import com.example.data.model.TransactionRecord
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

object FinanceCalculators {

    fun currentPeriod(): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(Date())
    }

    fun todayIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun parseVoiceExpense(transcript: String): ParsedVoiceExpense {
        val clean = transcript.trim()
        val lower = clean.lowercase(Locale.US)

        // Extract numeric amount
        val amountRegex = Regex("""(?:₹|rs\.?|inr|\$|usd)?\s*(\d+(?:[.,]\d{1,2})?)\s*(?:rupees|rs|inr|bucks|dollars)?""", RegexOption.IGNORE_CASE)
        val match = amountRegex.find(clean)
        val amount = match?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0

        val category = inferCategory(lower)

        val paymentMethod = when {
            listOf("upi", "gpay", "google pay", "phonepe", "paytm", "bhim").any { it in lower } -> PaymentMethod.UPI
            listOf("card", "credit", "debit", "visa", "mastercard").any { it in lower } -> PaymentMethod.Card
            listOf("cash", "coins", "notes").any { it in lower } -> PaymentMethod.Cash
            listOf("bank", "neft", "imps", "transfer").any { it in lower } -> PaymentMethod.BankTransfer
            listOf("wallet", "amazon pay").any { it in lower } -> PaymentMethod.Wallet
            else -> PaymentMethod.UPI
        }

        val description = clean
            .replace(Regex("""^(i\s+)?(spent|paid|bought|used)\s+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(rupees|rs\.?|inr|dollars|bucks)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            .ifBlank { "${category.label} expense" }

        return ParsedVoiceExpense(
            amount = amount,
            category = category,
            description = description,
            paymentMethod = paymentMethod
        )
    }

    fun inferCategory(lowerText: String): ExpenseCategory {
        return when {
            listOf("food", "lunch", "dinner", "breakfast", "coffee", "tea", "chai", "snack", "canteen", "zomato", "swiggy", "pizza", "burger", "grocery", "meal", "restaurant", "cafe").any { it in lowerText } -> ExpenseCategory.Food
            listOf("travel", "bus", "metro", "train", "uber", "ola", "auto", "cab", "fuel", "petrol", "ticket", "flight", "rickshaw", "commute").any { it in lowerText } -> ExpenseCategory.Travel
            listOf("education", "book", "books", "tuition", "course", "exam", "stationery", "pen", "notebook", "print", "xerox", "college", "library", "lab", "fee").any { it in lowerText } -> ExpenseCategory.Education
            listOf("shopping", "clothes", "shirt", "shoes", "amazon", "flipkart", "myntra", "bag", "gadget", "headphones", "store", "mall").any { it in lowerText } -> ExpenseCategory.Shopping
            listOf("entertainment", "movie", "netflix", "spotify", "game", "gaming", "concert", "outing", "party", "cinema").any { it in lowerText } -> ExpenseCategory.Entertainment
            listOf("bill", "bills", "rent", "wifi", "internet", "recharge", "mobile", "electricity", "water", "hostel", "pg", "subscription").any { it in lowerText } -> ExpenseCategory.Bills
            listOf("health", "medicine", "pharmacy", "doctor", "hospital", "clinic", "gym", "medical", "checkup", "tablet").any { it in lowerText } -> ExpenseCategory.Health
            else -> ExpenseCategory.Other
        }
    }

    fun parseReceiptText(rawText: String): ParsedReceiptInfo {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val merchant = lines.firstOrNull { line ->
            val digits = line.count { it.isDigit() }
            line.length in 3..42 && digits < line.length / 2 &&
                !line.lowercase(Locale.US).contains("receipt") &&
                !line.lowercase(Locale.US).contains("tax invoice")
        } ?: "Campus Merchant"

        // Prioritize lines with total keywords
        val totalKeywords = listOf("grand total", "total", "net payable", "amount due", "amount paid", "balance due", "net amt")
        val numberRegex = Regex("""(?:₹|rs\.?|inr|\$)?\s*(\d{1,6}(?:[.,]\d{2})?)""", RegexOption.IGNORE_CASE)

        var detectedAmount: Double? = null
        for (line in lines.reversed()) {
            val lower = line.lowercase(Locale.US)
            if (totalKeywords.any { it in lower }) {
                val nums = numberRegex.findAll(line)
                    .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
                    .filter { it > 0.0 && it < 1_000_000.0 }
                    .toList()
                if (nums.isNotEmpty()) {
                    detectedAmount = nums.maxOrNull()
                    break
                }
            }
        }
        if (detectedAmount == null) {
            detectedAmount = lines.flatMap { line ->
                numberRegex.findAll(line)
                    .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
                    .filter { it > 1.0 && it < 500_000.0 }
                    .toList()
            }.maxOrNull()
        }

        // Date extraction
        val isoDateRegex = Regex("""\b(20\d{2})[-/](\d{1,2})[-/](\d{1,2})\b""")
        val dmyDateRegex = Regex("""\b(\d{1,2})[-/](\d{1,2})[-/](20\d{2})\b""")
        var detectedDate = todayIso()
        for (line in lines) {
            val iso = isoDateRegex.find(line)
            if (iso != null) {
                val y = iso.groupValues[1]
                val m = iso.groupValues[2].padStart(2, '0')
                val d = iso.groupValues[3].padStart(2, '0')
                if (m.toInt() in 1..12 && d.toInt() in 1..31) {
                    detectedDate = "$y-$m-$d"
                    break
                }
            }
            val dmy = dmyDateRegex.find(line)
            if (dmy != null) {
                val d = dmy.groupValues[1].padStart(2, '0')
                val m = dmy.groupValues[2].padStart(2, '0')
                val y = dmy.groupValues[3]
                if (m.toInt() in 1..12 && d.toInt() in 1..31) {
                    detectedDate = "$y-$m-$d"
                    break
                }
            }
        }

        val category = inferCategory(rawText.lowercase(Locale.US))
        return ParsedReceiptInfo(
            amount = detectedAmount,
            merchant = merchant,
            date = detectedDate,
            category = category,
            rawText = rawText
        )
    }

    fun calculateMoneyScore(
        userId: String,
        period: String,
        budget: BudgetRecord?,
        transactions: List<TransactionRecord>,
        savingsGoals: List<SavingsGoalRecord>,
        noSpendDays: List<NoSpendDayRecord>
    ): MoneyScoreRecord {
        val periodTx = transactions.filter { it.transactionDate.startsWith(period) }
        val totalSpent = periodTx.sumOf { it.amount }
        val totalBudget = budget?.totalBudget?.takeIf { it > 0.0 }
            ?: budget?.monthlyPocketMoney?.takeIf { it > 0.0 }
            ?: 0.0

        // 1. Budget Management (0..30)
        val budgetScore = when {
            totalBudget <= 0.0 -> if (periodTx.isEmpty()) 18 else 15
            totalSpent <= totalBudget * 0.75 -> 30
            totalSpent <= totalBudget * 0.90 -> 24
            totalSpent <= totalBudget -> 18
            else -> {
                val overRatio = ((totalSpent - totalBudget) / totalBudget).coerceIn(0.0, 1.0)
                max(2, (14 * (1.0 - overRatio)).roundToInt())
            }
        }

        // 2. Spending Consistency (0..20)
        val dailyTotals = periodTx.groupBy { it.transactionDate }.values.map { list -> list.sumOf { it.amount } }
        val consistencyScore = if (dailyTotals.size <= 1) {
            14
        } else {
            val mean = dailyTotals.average().coerceAtLeast(1.0)
            val variance = dailyTotals.map { (it - mean) * (it - mean) }.average()
            val cv = sqrt(variance) / mean
            when {
                cv < 0.45 -> 20
                cv < 0.85 -> 16
                cv < 1.25 -> 11
                else -> 6
            }
        }

        // 3. Savings Progress (0..20)
        val savingsScore = if (savingsGoals.isEmpty()) {
            6
        } else {
            val avgProgress = savingsGoals.map { goal ->
                if (goal.targetAmount > 0.0) (goal.savedAmount / goal.targetAmount).coerceIn(0.0, 1.0) else 0.0
            }.average()
            (6 + (avgProgress * 14.0)).roundToInt().coerceIn(0, 20)
        }

        // 4. Expense Tracking Consistency (0..15)
        val trackedDays = (periodTx.map { it.transactionDate } + noSpendDays.filter { it.challengeDate.startsWith(period) }.map { it.challengeDate }).distinct().size
        val trackingScore = min(15, trackedDays * 2 + if (periodTx.isNotEmpty()) 3 else 0)

        // 5. No-Spend Day Participation (0..15)
        val periodNoSpend = noSpendDays.count { it.challengeDate.startsWith(period) && it.status == "success" }
        val noSpendScore = min(15, periodNoSpend * 3)

        val total = (budgetScore + consistencyScore + savingsScore + trackingScore + noSpendScore).coerceIn(0, 100)
        val label = when {
            total >= 85 -> "Financial Master"
            total >= 70 -> "Smart Saver"
            total >= 55 -> "Steady Student"
            total >= 35 -> "Building Habits"
            else -> "Needs Attention"
        }

        val suggestions = buildList {
            if (totalBudget <= 0.0) add("Set a monthly budget so TrackStack can guard your pocket money.")
            else if (totalSpent > totalBudget) add("You exceeded your monthly budget. Pause non-essential spending for 3 days.")
            else if (totalSpent > totalBudget * 0.8) add("You have used over 80% of your budget. Try a No-Spend Day tomorrow.")

            if (savingsGoals.isEmpty()) add("Create at least one savings goal (e.g. Emergency Fund) to boost your score.")
            else if (savingsScore < 14) add("Add a small top-up to your active savings goal this week.")

            if (periodNoSpend < 3) add("Complete 3 No-Spend Days this month to raise your No-Spend score.")
            if (trackingScore < 10) add("Log expenses daily (or use Voice Entry) for stronger tracking consistency.")
            if (isEmpty()) add("Great momentum! Keep maintaining your streak and budget discipline.")
        }

        return MoneyScoreRecord(
            userId = userId,
            period = period,
            score = total,
            categoryLabel = label,
            budgetScore = budgetScore,
            consistencyScore = consistencyScore,
            savingsScore = savingsScore,
            trackingScore = trackingScore,
            noSpendScore = noSpendScore,
            suggestions = suggestions
        )
    }

    fun evaluateNewAlerts(
        userId: String,
        period: String,
        budget: BudgetRecord?,
        categoryBudgets: List<CategoryBudgetRecord>,
        transactions: List<TransactionRecord>,
        existingAlerts: List<SpendingAlertRecord>,
        currencySymbol: String
    ): List<SpendingAlertRecord> {
        val periodTx = transactions.filter { it.transactionDate.startsWith(period) }
        val existingKeys = existingAlerts
            .filter { it.budgetPeriod == period }
            .map { "${it.thresholdPercentage}|${it.category}" }
            .toSet()

        val thresholds = listOf(50, 75, 90, 100)
        val toCreate = mutableListOf<SpendingAlertRecord>()

        // Overall monthly budget checks
        val overallBudget = budget?.totalBudget ?: 0.0
        if (overallBudget > 0.0) {
            val totalSpent = periodTx.sumOf { it.amount }
            val pct = (totalSpent / overallBudget) * 100.0
            val highestCrossed = thresholds.lastOrNull { pct >= it.toDouble() }
            if (highestCrossed != null) {
                for (t in thresholds.filter { it <= highestCrossed }) {
                    val key = "$t|overall"
                    if (key !in existingKeys) {
                        val title = when (t) {
                            100 -> "Monthly Budget Exceeded"
                            90 -> "Critical: 90% Budget Used"
                            75 -> "Heads Up: 75% Budget Used"
                            else -> "Halfway Point: 50% Budget Used"
                        }
                        val msg = if (t == 100) {
                            "You spent $currencySymbol${totalSpent.roundToInt()} against your $currencySymbol${overallBudget.roundToInt()} monthly budget."
                        } else {
                            "You have reached $t% ($currencySymbol${totalSpent.roundToInt()} / $currencySymbol${overallBudget.roundToInt()}) of your $period budget."
                        }
                        toCreate += SpendingAlertRecord(
                            userId = userId,
                            budgetPeriod = period,
                            thresholdPercentage = t,
                            category = "overall",
                            spentAmount = totalSpent,
                            budgetAmount = overallBudget,
                            title = title,
                            message = msg,
                            isRead = false
                        )
                    }
                }
            }
        }

        // Category budget checks
        for (cb in categoryBudgets.filter { it.period == period && it.limitAmount > 0.0 }) {
            val catSpent = periodTx.filter { it.category.equals(cb.category, ignoreCase = true) }.sumOf { it.amount }
            val pct = (catSpent / cb.limitAmount) * 100.0
            val crossed = thresholds.filter { pct >= it.toDouble() }
            for (t in crossed) {
                val key = "$t|${cb.category}"
                if (key !in existingKeys) {
                    val title = if (t == 100) "${cb.category} Budget Exceeded" else "${cb.category} at $t% Budget"
                    val msg = "${cb.category} spending reached $currencySymbol${catSpent.roundToInt()} of your $currencySymbol${cb.limitAmount.roundToInt()} limit."
                    toCreate += SpendingAlertRecord(
                        userId = userId,
                        budgetPeriod = period,
                        thresholdPercentage = t,
                        category = cb.category,
                        spentAmount = catSpent,
                        budgetAmount = cb.limitAmount,
                        title = title,
                        message = msg,
                        isRead = false
                    )
                }
            }
        }

        return toCreate
    }

    fun calculateNoSpendStreak(days: List<NoSpendDayRecord>): Pair<Int, Int> {
        val successDates = days.filter { it.status == "success" }.map { it.challengeDate }.toSet()
        if (successDates.isEmpty()) return 0 to 0

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        // Current streak ending today or yesterday
        val cal = Calendar.getInstance()
        var currentStreak = 0
        val todayStr = sdf.format(cal.time)
        if (todayStr !in successDates) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (sdf.format(cal.time) in successDates) {
            currentStreak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        // Longest streak across all sorted dates
        val sorted = successDates.sorted()
        var longest = 0
        var run = 0
        var prevTime: Long? = null
        for (dateStr in sorted) {
            val t = runCatching { sdf.parse(dateStr)?.time }.getOrNull() ?: continue
            if (prevTime != null && abs(t - prevTime - 86_400_000L) < 7_200_000L) {
                run++
            } else {
                run = 1
            }
            if (run > longest) longest = run
            prevTime = t
        }
        return currentStreak to max(currentStreak, longest)
    }

    fun generateRuleBasedAdvice(
        prompt: String,
        period: String,
        currencySymbol: String,
        budget: BudgetRecord?,
        transactions: List<TransactionRecord>,
        savingsGoals: List<SavingsGoalRecord>,
        moneyScore: MoneyScoreRecord?
    ): String {
        val lower = prompt.lowercase(Locale.US)
        val periodTx = transactions.filter { it.transactionDate.startsWith(period) }
        val totalSpent = periodTx.sumOf { it.amount }
        val byCategory = periodTx.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
        val topCategory = byCategory.firstOrNull()
        val budgetTotal = budget?.totalBudget ?: 0.0
        val pocketMoney = budget?.monthlyPocketMoney ?: 0.0

        return buildString {
            when {
                "save" in lower || "cut" in lower || "reduce" in lower -> {
                    append("Here is your personalized TrackStack Savings Plan for $period:\n\n")
                    if (topCategory != null) {
                        val cut15 = (topCategory.value * 0.15).roundToInt()
                        append("1. Top category: ${topCategory.key} ($currencySymbol${topCategory.value.roundToInt()}). Cutting it by 15% frees up $currencySymbol$cut15/month.\n")
                    }
                    val nonEssential = periodTx.filter { !it.isEssential && it.category !in listOf("Education", "Bills", "Health") }.sumOf { it.amount }
                    append("2. Non-essential spending so far: $currencySymbol${nonEssential.roundToInt()}. Try 2 No-Spend Days this week.\n")
                    val activeGoal = savingsGoals.firstOrNull { !it.isCompleted }
                    if (activeGoal != null) {
                        val rem = (activeGoal.targetAmount - activeGoal.savedAmount).coerceAtLeast(0.0)
                        append("3. Direct those savings to \"${activeGoal.title}\" ($currencySymbol${rem.roundToInt()} remaining).")
                    }
                }
                "budget" in lower || "recommend" in lower -> {
                    val base = if (pocketMoney > 0) pocketMoney else max(totalSpent * 1.1, 3000.0)
                    append("Recommended Student 50/30/20 Split based on $currencySymbol${base.roundToInt()}:\n\n")
                    append("• Essentials (Food, Bills, Education, Health): $currencySymbol${(base * 0.50).roundToInt()} (50%)\n")
                    append("• Lifestyle (Travel, Shopping, Entertainment): $currencySymbol${(base * 0.30).roundToInt()} (30%)\n")
                    append("• Savings & Goals: $currencySymbol${(base * 0.20).roundToInt()} (20%)\n")
                    if (budgetTotal > 0) {
                        append("\nCurrent monthly budget: $currencySymbol${budgetTotal.roundToInt()} (Spent: $currencySymbol${totalSpent.roundToInt()}).")
                    }
                }
                "score" in lower -> {
                    val s = moneyScore?.score ?: 0
                    append("Your Student Money Score is $s/100 (${moneyScore?.categoryLabel ?: "Calculated"}).\n\n")
                    moneyScore?.suggestions?.forEachIndexed { idx, tip ->
                        append("${idx + 1}. $tip\n")
                    }
                }
                else -> {
                    append("Monthly Spending Summary ($period):\n\n")
                    append("• Total Spent: $currencySymbol${totalSpent.roundToInt()} across ${periodTx.size} transactions.\n")
                    if (budgetTotal > 0) {
                        val remaining = budgetTotal - totalSpent
                        append("• Budget Remaining: $currencySymbol${remaining.roundToInt()} of $currencySymbol${budgetTotal.roundToInt()}.\n")
                    }
                    if (byCategory.isNotEmpty()) {
                        append("• Top Categories: ")
                        append(byCategory.take(3).joinToString(", ") { "${it.key} ($currencySymbol${it.value.roundToInt()})" })
                        append(".\n")
                    }
                    append("• Tip: Keep logging daily expenses and schedule 2 No-Spend Days this week to protect your balance.")
                }
            }
        }.trim()
    }
}
