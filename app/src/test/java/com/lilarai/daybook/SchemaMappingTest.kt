package com.lilarai.daybook

import com.lilarai.daybook.data.model.BalanceSheetItem
import com.lilarai.daybook.data.model.BalanceSheetItemType
import com.lilarai.daybook.data.model.MonthlySnapshotItem
import com.lilarai.daybook.data.model.TaskItem
import com.lilarai.daybook.data.model.TaskPriority
import com.lilarai.daybook.data.model.TransactionItem
import com.lilarai.daybook.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SchemaMappingTest {

    @Test
    fun taskItem_toRestFields_containsRequiredFields() {
        val task = TaskItem(
            id = "task123",
            title = "Test Task",
            priority = TaskPriority.HIGH,
            scheduled = "2025-05-20",
            completed = true
        )

        val json = task.toRestFields()
        assertEquals("task123", json.getAsJsonObject("id").get("stringValue").asString)
        assertEquals("Test Task", json.getAsJsonObject("title").get("stringValue").asString)
        assertEquals("High", json.getAsJsonObject("priority").get("stringValue").asString)
        assertEquals("2025-05-20", json.getAsJsonObject("scheduled").get("stringValue").asString)
        assertTrue(json.getAsJsonObject("completed").get("booleanValue").asBoolean)
    }

    @Test
    fun taskItem_toRestFields_whenScheduledIsNull_serializesNullValueEnum() {
        val task = TaskItem(
            id = "task123",
            title = "Test Task",
            priority = TaskPriority.MEDIUM,
            scheduled = null,
            completed = false
        )

        val json = task.toRestFields()
        assertEquals("NULL_VALUE", json.getAsJsonObject("scheduled").get("nullValue").asString)
    }

    @Test
    fun transactionItem_toRestFields_handlesOptionalTransferId() {
        val tx = TransactionItem(
            id = "tx456",
            timestamp = "2025-05-20T10:00:00Z",
            account = "Bank",
            particulars = "Salary Deposit",
            transactionType = TransactionType.INCOME,
            amount = 50000.0,
            transferId = "transfer789"
        )

        val json = tx.toRestFields()
        assertEquals("tx456", json.getAsJsonObject("id").get("stringValue").asString)
        assertEquals("Income", json.getAsJsonObject("transaction_type").get("stringValue").asString)
        assertEquals(50000.0, json.getAsJsonObject("amount").get("doubleValue").asDouble, 0.001)
        assertEquals("transfer789", json.getAsJsonObject("transfer_id").get("stringValue").asString)
    }

    @Test
    fun balanceSheetItem_toRestFields_mapsTypeAndDates() {
        val item = BalanceSheetItem(
            id = "asset1",
            itemType = BalanceSheetItemType.ASSET,
            particulars = "Fixed Deposit",
            amount = 200000.0,
            effectiveDate = "2025-01-01"
        )

        val json = item.toRestFields()
        assertEquals("Asset", json.getAsJsonObject("item_type").get("stringValue").asString)
        assertEquals(200000.0, json.getAsJsonObject("amount").get("doubleValue").asDouble, 0.001)
        assertEquals("NULL_VALUE", json.getAsJsonObject("interest_rate").get("nullValue").asString)
    }

    @Test
    fun balanceSheetItem_toRestFields_mapsInterestRate() {
        val item = BalanceSheetItem(
            id = "asset2",
            itemType = BalanceSheetItemType.ASSET,
            particulars = "Mutual Fund",
            amount = 500000.0,
            effectiveDate = "2025-01-01",
            interestRate = 12.5
        )

        val json = item.toRestFields()
        assertEquals(12.5, json.getAsJsonObject("interest_rate").get("doubleValue").asDouble, 0.001)
    }

    @Test
    fun monthlySnapshot_toRestFields_mapsNetWorth() {
        val snapshot = MonthlySnapshotItem(
            month = "2025-05",
            assets = 500000.0,
            liabilities = 100000.0,
            netWorth = 400000.0
        )

        val json = snapshot.toRestFields()
        assertEquals("2025-05", json.getAsJsonObject("month").get("stringValue").asString)
        assertEquals(400000.0, json.getAsJsonObject("net_worth").get("doubleValue").asDouble, 0.001)
    }
}
