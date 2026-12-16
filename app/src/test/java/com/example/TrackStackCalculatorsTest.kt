package com.example

import com.example.data.model.BudgetRecord
import com.example.data.model.ExpenseCategory
import com.example.data.model.NoSpendDayRecord
import com.example.data.model.PaymentMethod
import com.example.data.model.SavingsGoalRecord
import com.example.data.model.SpendingAlertRecord
import com.example.data.model.TransactionRecord
import com.example.domain.FinanceCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackStackCalculatorsTest {

    @Test
    fun `voice parser extracts amount category and payment method`() {
        val parsed = FinanceCalculators.parseVoiceExpense("I spent 120 rupees on food via GPay")
        assertEquals(120.0, parsed.amount, 0.01)
        assertEquals(ExpenseCategory.Food, parsed.category)
        assertEquals(PaymentMethod.UPI, parsed.paymentMethod)
    }

    @Test
    fun `receipt parser extracts merchant total and date`() {
        val raw = """
            CAMPUS BOOK HOUSE
            12/10/2026
            Notebook x2    180.00
            GRAND TOTAL    450.00
        """.trimIndent()
        val parsed = FinanceCalculators.parseReceiptText(raw)
        assertEquals("CAMPUS BOOK HOUSE", parsed.merchant)
        assertEquals(450.0, parsed.amount ?: 0.0, 0.01)
        assertEquals("2026-10-12", parsed.date)
        assertEquals(ExpenseCategory.Education, parsed.category)
    }

    @Test
    fun `alert evaluator prevents duplicate threshold alerts for same period`() {
        val period = "2026-12"
        val budget = BudgetRecord(id = "b1", userId = "u1", period = period, monthlyPocketMoney = 2000.0, totalBudget = 1000.0)
        val txs = listOf(
            TransactionRecord(id = "t1", userId = "u1", amount = 800.0, category = "Food", transactionDate = "2026-12-05")
        )
        val existing = listOf(
            SpendingAlertRecord(id = "a1", userId = "u1", budgetPeriod = period, thresholdPercentage = 50, category = "overall")
        )
        val newAlerts = FinanceCalculators.evaluateNewAlerts(
            userId = "u1",
            period = period,
            budget = budget,
            categoryBudgets = emptyList(),
            transactions = txs,
            existingAlerts = existing,
            currencySymbol = "₹"
        )
        // 50% already exists, so only 75% should be emitted
        assertEquals(1, newAlerts.size)
        assertEquals(75, newAlerts.first().thresholdPercentage)
    }

    @Test
    fun `money score calculation stays within 0 to 100 and rewards good habits`() {
        val period = "2026-12"
        val budget = BudgetRecord(id = "b1", userId = "u1", period = period, monthlyPocketMoney = 5000.0, totalBudget = 4000.0)
        val txs = listOf(
            TransactionRecord(id = "t1", userId = "u1", amount = 500.0, category = "Food", transactionDate = "2026-12-01"),
            TransactionRecord(id = "t2", userId = "u1", amount = 500.0, category = "Travel", transactionDate = "2026-12-02")
        )
        val goals = listOf(
            SavingsGoalRecord(id = "g1", userId = "u1", title = "Laptop", targetAmount = 1000.0, savedAmount = 800.0)
        )
        val noSpend = listOf(
            NoSpendDayRecord(id = "n1", userId = "u1", challengeDate = "2026-12-03", status = "success"),
            NoSpendDayRecord(id = "n2", userId = "u1", challengeDate = "2026-12-04", status = "success")
        )
        val score = FinanceCalculators.calculateMoneyScore("u1", period, budget, txs, goals, noSpend)
        assertTrue(score.score in 70..100)
        assertEquals(30, score.budgetScore)
    }
}
