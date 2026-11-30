package com.lilarai.daybook

import com.lilarai.daybook.data.model.TransactionItem
import com.lilarai.daybook.data.model.TransactionType
import com.lilarai.daybook.ui.AccountSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionProcessingTest {

    private fun processTransactionsForTest(rawTxs: List<TransactionItem>): Pair<AccountSummary, List<TransactionItem>> {
        val sortedAsc = rawTxs.sortedWith(compareBy({ it.timestamp }, { it.id }))
        val accountBalances = mutableMapOf<String, Double>()

        val withRunningBalances = sortedAsc.map { tx ->
            val acc = tx.account.trim()
            val currentAccBal = accountBalances.getOrDefault(acc, 0.0)
            val isCredit = tx.isCredit

            val newAccBal = if (isCredit) {
                currentAccBal + tx.amount
            } else {
                currentAccBal - tx.amount
            }
            accountBalances[acc] = newAccBal

            var cashAtTime = 0.0
            var bankAtTime = 0.0
            var creditCardDueAtTime = 0.0

            for ((a, bal) in accountBalances) {
                when {
                    a.equals("Cash", ignoreCase = true) -> cashAtTime += bal
                    a.equals("Bank", ignoreCase = true) -> bankAtTime += bal
                    a.contains("Credit", ignoreCase = true) -> creditCardDueAtTime += -bal
                }
            }

            val totalBalanceAtTime = cashAtTime + bankAtTime - creditCardDueAtTime
            tx.copy(runningBalance = totalBalanceAtTime)
        }

        var cash = 0.0
        var bank = 0.0
        var creditCardDue = 0.0

        for ((acc, bal) in accountBalances) {
            when {
                acc.equals("Cash", ignoreCase = true) -> cash += bal
                acc.equals("Bank", ignoreCase = true) -> bank += bal
                acc.contains("Credit", ignoreCase = true) -> {
                    creditCardDue += -bal
                }
            }
        }

        val total = cash + bank - creditCardDue
        val summary = AccountSummary(
            cashBalance = cash,
            bankBalance = bank,
            creditCardDue = creditCardDue,
            totalBalance = total
        )

        return Pair(summary, withRunningBalances.reversed())
    }

    @Test
    fun processTransactions_matchesDaybookPcScenario() {
        // Cash deposit of 5000, Bank starting 10000, spent 2788.19 -> Bank 7211.81, Credit Card spent 32117.00
        val txs = listOf(
            TransactionItem("1", "2026-11-01 10:00", "Cash", "Initial Cash", TransactionType.INCOME, 5000.0),
            TransactionItem("2", "2026-11-01 10:00", "Bank", "Initial Bank", TransactionType.INCOME, 10000.0),
            TransactionItem("3", "2026-11-02 10:00", "Bank", "Expenses", TransactionType.EXPENSE, 2788.19),
            TransactionItem("4", "2026-11-03 10:00", "Credit Card", "Shopping", TransactionType.EXPENSE, 32117.0)
        )

        val (summary, processed) = processTransactionsForTest(txs)

        assertEquals(5000.0, summary.cashBalance, 0.001)
        assertEquals(7211.81, summary.bankBalance, 0.001)
        assertEquals(32117.0, summary.creditCardDue, 0.001)
        assertEquals(-19905.19, summary.totalBalance, 0.001)

        // Newest transaction (Credit Card) -> Total balance = 5000 + 7211.81 - 32117 = -19905.19
        assertEquals(-19905.19, processed[0].runningBalance ?: 0.0, 0.001)
        // Previous transaction (Bank Expenses) -> Total balance = 5000 + 7211.81 - 0 = 12211.81
        assertEquals(12211.81, processed[1].runningBalance ?: 0.0, 0.001)
        // Bank Initial -> Total balance = 5000 + 10000 = 15000
        assertEquals(15000.0, processed[2].runningBalance ?: 0.0, 0.001)
        // Cash Initial -> Total balance = 5000
        assertEquals(5000.0, processed[3].runningBalance ?: 0.0, 0.001)
    }

    @Test
    fun processTransactions_multipleCreditCards_aggregatesDueCorrectly() {
        val txs = listOf(
            TransactionItem("1", "2025-01-01 10:00", "Credit Card 1", "Shopping", TransactionType.EXPENSE, 100.0),
            TransactionItem("2", "2025-01-02 10:00", "Credit Card 2", "Dining", TransactionType.EXPENSE, 50.0)
        )

        val (summary, _) = processTransactionsForTest(txs)

        assertEquals(150.0, summary.creditCardDue, 0.001)
        assertEquals(-150.0, summary.totalBalance, 0.001)
    }
}
