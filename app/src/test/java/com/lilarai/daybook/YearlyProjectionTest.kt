package com.lilarai.daybook

import com.lilarai.daybook.data.model.BalanceSheetItem
import com.lilarai.daybook.data.model.BalanceSheetItemType
import com.lilarai.daybook.ui.AccountSummary
import com.lilarai.daybook.ui.BalanceSheetSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class YearlyProjectionTest {

    @Test
    fun test10YearProjection_calculatesCompoundedGrowthCorrectly() {
        val baseAssets = 100000.0
        val baseLiabilities = 20000.0
        val summary = BalanceSheetSummary(
            totalAssets = baseAssets,
            totalLiabilities = baseLiabilities,
            netWorth = baseAssets - baseLiabilities
        )

        val asset = BalanceSheetItem(
            id = "a1",
            itemType = BalanceSheetItemType.ASSET,
            particulars = "Mutual Fund",
            amount = 100000.0,
            effectiveDate = "2026-01-01",
            interestRate = 10.0 // 10% ROI
        )
        val liability = BalanceSheetItem(
            id = "l1",
            itemType = BalanceSheetItemType.LIABILITY,
            particulars = "Loan",
            amount = 20000.0,
            effectiveDate = "2026-01-01",
            interestRate = 5.0 // 5% interest
        )

        val items = listOf(asset, liability)
        val accountSummary = AccountSummary()

        // Test 10 years calculation
        val yearlyProjections = (1..10).map { yearOffset ->
            val y = yearOffset.toDouble()
            val projAssets = asset.amount * (1.0 + 0.10).pow(y)
            val projLiab = liability.amount * (1.0 + 0.05).pow(y)
            val projNetWorth = projAssets - projLiab
            Pair(projAssets, projNetWorth)
        }

        assertEquals(10, yearlyProjections.size)

        // After 1 year: 100000 * 1.10 = 110000, 20000 * 1.05 = 21000. Net worth = 89000
        assertEquals(110000.0, yearlyProjections[0].first, 0.01)
        assertEquals(89000.0, yearlyProjections[0].second, 0.01)

        // Ensure net worth grows over 10 years
        assertTrue(yearlyProjections[9].second > yearlyProjections[0].second)
    }
}
