package com.lilarai.daybook

import com.lilarai.daybook.data.model.BalanceSheetItem
import com.lilarai.daybook.data.model.BalanceSheetItemType
import com.lilarai.daybook.data.model.TransactionItem
import com.lilarai.daybook.data.model.TransactionType
import com.lilarai.daybook.util.BalanceSheetTransferHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferAndReversalTest {

    @Test
    fun transferToAsset_increasesAsset_andDeleteReversesIt() {
        val asset = BalanceSheetItem(
            id = "asset-1",
            itemType = BalanceSheetItemType.ASSET,
            particulars = "Mutual Fund",
            amount = 10000.0,
            effectiveDate = "2026-12-01"
        )

        val plan = BalanceSheetTransferHelper.calculateTransferBalanceSheetUpdates(
            fromAccount = "Bank",
            toAccount = "Mutual Fund",
            amount = 2500.0,
            date = "2026-12-01 10:00",
            balanceSheetItems = listOf(asset)
        )

        assertEquals(1, plan.balanceSheetUpdates.size)
        val increasedAsset = plan.balanceSheetUpdates.first()
        assertEquals(12500.0, increasedAsset.amount, 0.001)
        assertEquals("asset-1", plan.toAssetId)
        assertNull(plan.toLiabilityId)

        val tx1 = TransactionItem(
            id = "tx-1",
            timestamp = "2026-12-01 10:00",
            account = "Bank",
            particulars = "To Mutual Fund — Transfer: SIP",
            transactionType = TransactionType.EXPENSE,
            amount = 2500.0,
            category = "Investments",
            transferId = "tr-1",
            assetItemId = plan.fromAssetId
        )
        val tx2 = TransactionItem(
            id = "tx-2",
            timestamp = "2026-12-01 10:00",
            account = "Mutual Fund",
            particulars = "From Bank — Transfer: SIP",
            transactionType = TransactionType.INCOME,
            amount = 2500.0,
            transferId = "tr-1",
            assetItemId = plan.toAssetId
        )

        val reversals = BalanceSheetTransferHelper.calculateDeleteReversalUpdates(
            deletedTxs = listOf(tx1, tx2),
            balanceSheetItems = listOf(increasedAsset)
        )

        assertEquals(1, reversals.size)
        assertEquals("asset-1", reversals.first().id)
        assertEquals(10000.0, reversals.first().amount, 0.001)
    }

    @Test
    fun transferToLiability_decreasesLiability_andDeleteReversesIt() {
        val loan = BalanceSheetItem(
            id = "liab-1",
            itemType = BalanceSheetItemType.LIABILITY,
            particulars = "Home Loan",
            amount = 50000.0,
            effectiveDate = "2026-12-01"
        )

        val plan = BalanceSheetTransferHelper.calculateTransferBalanceSheetUpdates(
            fromAccount = "Cash",
            toAccount = "Home Loan",
            amount = 10000.0,
            date = "2026-12-01 11:00",
            balanceSheetItems = listOf(loan)
        )

        assertEquals(1, plan.balanceSheetUpdates.size)
        val decreasedLoan = plan.balanceSheetUpdates.first()
        assertEquals(40000.0, decreasedLoan.amount, 0.001)
        assertEquals("liab-1", plan.toLiabilityId)

        val tx1 = TransactionItem(
            id = "tx-1",
            timestamp = "2026-12-01 11:00",
            account = "Cash",
            particulars = "To Home Loan — Transfer: EMI",
            transactionType = TransactionType.EXPENSE,
            amount = 10000.0,
            category = "Loan EMI",
            transferId = "tr-2",
            liabilityItemId = plan.fromLiabilityId
        )
        val tx2 = TransactionItem(
            id = "tx-2",
            timestamp = "2026-12-01 11:00",
            account = "Home Loan",
            particulars = "From Cash — Transfer: EMI",
            transactionType = TransactionType.INCOME,
            amount = 10000.0,
            transferId = "tr-2",
            liabilityItemId = plan.toLiabilityId
        )

        val reversals = BalanceSheetTransferHelper.calculateDeleteReversalUpdates(
            deletedTxs = listOf(tx1, tx2),
            balanceSheetItems = listOf(decreasedLoan)
        )

        assertEquals(1, reversals.size)
        assertEquals("liab-1", reversals.first().id)
        assertEquals(50000.0, reversals.first().amount, 0.001)
    }

    @Test
    fun deleteOrphanedSingleDebitLeg_reversesAssetViaLinkedId() {
        val asset = BalanceSheetItem(
            id = "asset-2",
            itemType = BalanceSheetItemType.ASSET,
            particulars = "Gold",
            amount = 8000.0,
            effectiveDate = "2026-12-01"
        )

        val tx1 = TransactionItem(
            id = "tx-only",
            timestamp = "2026-12-01 12:00",
            account = "Bank",
            particulars = "To Gold — Transfer",
            transactionType = TransactionType.EXPENSE,
            amount = 3000.0,
            transferId = "tr-3",
            assetItemId = "asset-2"
        )

        val reversals = BalanceSheetTransferHelper.calculateDeleteReversalUpdates(
            deletedTxs = listOf(tx1),
            balanceSheetItems = listOf(asset)
        )

        assertEquals(1, reversals.size)
        assertEquals(5000.0, reversals.first().amount, 0.001)
    }

    @Test
    fun transferFromAssetToBank_decreasesAsset_andDeleteRestoresIt() {
        val asset = BalanceSheetItem(
            id = "asset-3",
            itemType = BalanceSheetItemType.ASSET,
            particulars = "FD",
            amount = 20000.0,
            effectiveDate = "2026-12-01"
        )

        val plan = BalanceSheetTransferHelper.calculateTransferBalanceSheetUpdates(
            fromAccount = "FD",
            toAccount = "Bank",
            amount = 5000.0,
            date = "2026-12-01 13:00",
            balanceSheetItems = listOf(asset)
        )

        assertEquals(1, plan.balanceSheetUpdates.size)
        val reducedAsset = plan.balanceSheetUpdates.first()
        assertEquals(15000.0, reducedAsset.amount, 0.001)

        val tx1 = TransactionItem(
            id = "tx-1",
            timestamp = "2026-12-01 13:00",
            account = "FD",
            particulars = "To Bank — Transfer",
            transactionType = TransactionType.EXPENSE,
            amount = 5000.0,
            transferId = "tr-4",
            assetItemId = plan.fromAssetId
        )
        val tx2 = TransactionItem(
            id = "tx-2",
            timestamp = "2026-12-01 13:00",
            account = "Bank",
            particulars = "From FD — Transfer",
            transactionType = TransactionType.INCOME,
            amount = 5000.0,
            transferId = "tr-4",
            assetItemId = plan.toAssetId
        )

        val reversals = BalanceSheetTransferHelper.calculateDeleteReversalUpdates(
            deletedTxs = listOf(tx1, tx2),
            balanceSheetItems = listOf(reducedAsset)
        )

        assertEquals(1, reversals.size)
        assertEquals(20000.0, reversals.first().amount, 0.001)
    }

    @Test
    fun deleteRedemption_restoresFullyRedeemedAsset() {
        val redemptionTx = TransactionItem(
            id = "tx-red",
            timestamp = "2026-12-01 14:00",
            account = "Bank",
            particulars = "Redemption: Stocks",
            transactionType = TransactionType.REDEMPTION,
            amount = 12000.0,
            assetItemId = "asset-deleted",
            transferId = "tr-red"
        )

        val reversals = BalanceSheetTransferHelper.calculateDeleteReversalUpdates(
            deletedTxs = listOf(redemptionTx),
            balanceSheetItems = emptyList()
        )

        assertEquals(1, reversals.size)
        val restored = reversals.first()
        assertEquals("asset-deleted", restored.id)
        assertEquals("Stocks", restored.particulars)
        assertEquals(12000.0, restored.amount, 0.001)
        assertEquals(BalanceSheetItemType.ASSET, restored.itemType)
    }

    @Test
    fun deleteNonTransferTransaction_doesNotAlterBalanceSheet() {
        val asset = BalanceSheetItem(
            id = "asset-4",
            itemType = BalanceSheetItemType.ASSET,
            particulars = "Gold",
            amount = 5000.0,
            effectiveDate = "2026-12-01"
        )
        val normalTx = TransactionItem(
            id = "tx-normal",
            timestamp = "2026-12-01 15:00",
            account = "Gold",
            particulars = "Manual Entry",
            transactionType = TransactionType.EXPENSE,
            amount = 1000.0,
            category = "Shopping"
        )

        val reversals = BalanceSheetTransferHelper.calculateDeleteReversalUpdates(
            deletedTxs = listOf(normalTx),
            balanceSheetItems = listOf(asset)
        )

        assertTrue(reversals.isEmpty())
    }

    @Test
    fun transactionWithCategory_serializesCategoryToRestFields() {
        val tx = TransactionItem(
            id = "tx-cat",
            timestamp = "2026-12-01 16:00",
            account = "Credit Card",
            particulars = "To Home Loan — Transfer: Top-up",
            transactionType = TransactionType.EXPENSE,
            amount = 1500.0,
            category = "Debt Repayment",
            transferId = "tr-cat"
        )

        val fields = tx.toRestFields()
        assertNotNull(fields.getAsJsonObject("category"))
        assertEquals("Debt Repayment", fields.getAsJsonObject("category").get("stringValue").asString)
    }
}
