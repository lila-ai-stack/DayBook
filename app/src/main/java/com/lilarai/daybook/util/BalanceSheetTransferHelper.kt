package com.lilarai.daybook.util

import com.lilarai.daybook.data.model.BalanceSheetItem
import com.lilarai.daybook.data.model.BalanceSheetItemType
import com.lilarai.daybook.data.model.TransactionItem
import com.lilarai.daybook.data.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max

data class TransferBalanceSheetPlan(
    val balanceSheetUpdates: List<BalanceSheetItem>,
    val fromAssetId: String?,
    val fromLiabilityId: String?,
    val toAssetId: String?,
    val toLiabilityId: String?
)

/**
 * Pure helper for calculating balance sheet adjustments on transfers and reversing them on delete.
 */
object BalanceSheetTransferHelper {

    fun isCashBookAccount(account: String): Boolean {
        val trimmed = account.trim()
        return trimmed.equals("Cash", ignoreCase = true) ||
            trimmed.equals("Bank", ignoreCase = true) ||
            trimmed.contains("Credit", ignoreCase = true)
    }

    fun calculateTransferBalanceSheetUpdates(
        fromAccount: String,
        toAccount: String,
        amount: Double,
        date: String,
        balanceSheetItems: List<BalanceSheetItem>
    ): TransferBalanceSheetPlan {
        val updatedFrom: BalanceSheetItem? = if (!isCashBookAccount(fromAccount)) {
            val existingFrom = balanceSheetItems.find {
                it.particulars.trim().equals(fromAccount.trim(), ignoreCase = true)
            }
            existingFrom?.let { item ->
                if (item.itemType == BalanceSheetItemType.ASSET) {
                    item.copy(amount = max(0.0, item.amount - amount))
                } else {
                    item.copy(amount = item.amount + amount)
                }
            }
        } else {
            null
        }

        val updatedTo: BalanceSheetItem? = if (!isCashBookAccount(toAccount)) {
            val existingTo = balanceSheetItems.find {
                it.particulars.trim().equals(toAccount.trim(), ignoreCase = true)
            }
            if (existingTo != null) {
                if (existingTo.itemType == BalanceSheetItemType.ASSET) {
                    existingTo.copy(amount = existingTo.amount + amount)
                } else {
                    existingTo.copy(amount = max(0.0, existingTo.amount - amount))
                }
            } else {
                val effectiveDate = if (date.length >= 10) {
                    date.take(10)
                } else {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                }
                BalanceSheetItem(
                    id = UUID.randomUUID().toString(),
                    itemType = BalanceSheetItemType.ASSET,
                    particulars = toAccount.trim(),
                    amount = amount,
                    effectiveDate = effectiveDate
                )
            }
        } else {
            null
        }

        val updates = listOfNotNull(updatedFrom, updatedTo)

        val fromAssetId = when {
            updatedFrom != null -> if (updatedFrom.itemType == BalanceSheetItemType.ASSET) updatedFrom.id else null
            updatedTo != null -> if (updatedTo.itemType == BalanceSheetItemType.ASSET) updatedTo.id else null
            else -> null
        }
        val fromLiabilityId = when {
            updatedFrom != null -> if (updatedFrom.itemType == BalanceSheetItemType.LIABILITY) updatedFrom.id else null
            updatedTo != null -> if (updatedTo.itemType == BalanceSheetItemType.LIABILITY) updatedTo.id else null
            else -> null
        }
        val toAssetId = when {
            updatedTo != null -> if (updatedTo.itemType == BalanceSheetItemType.ASSET) updatedTo.id else null
            updatedFrom != null -> if (updatedFrom.itemType == BalanceSheetItemType.ASSET) updatedFrom.id else null
            else -> null
        }
        val toLiabilityId = when {
            updatedTo != null -> if (updatedTo.itemType == BalanceSheetItemType.LIABILITY) updatedTo.id else null
            updatedFrom != null -> if (updatedFrom.itemType == BalanceSheetItemType.LIABILITY) updatedFrom.id else null
            else -> null
        }

        return TransferBalanceSheetPlan(
            balanceSheetUpdates = updates,
            fromAssetId = fromAssetId,
            fromLiabilityId = fromLiabilityId,
            toAssetId = toAssetId,
            toLiabilityId = toLiabilityId
        )
    }

    fun calculateDeleteReversalUpdates(
        deletedTxs: List<TransactionItem>,
        balanceSheetItems: List<BalanceSheetItem>
    ): List<BalanceSheetItem> {
        if (deletedTxs.isEmpty()) return emptyList()

        val workingItems = balanceSheetItems.toMutableList()
        val modifiedById = linkedMapOf<String, BalanceSheetItem>()

        fun findItem(id: String?, accountOrName: String?): BalanceSheetItem? {
            if (!id.isNullOrBlank()) {
                workingItems.find { it.id == id }?.let { return it }
            }
            if (!accountOrName.isNullOrBlank() && !isCashBookAccount(accountOrName)) {
                return workingItems.find {
                    it.particulars.trim().equals(accountOrName.trim(), ignoreCase = true)
                }
            }
            return null
        }

        fun recordUpdate(updated: BalanceSheetItem) {
            val idx = workingItems.indexOfFirst { it.id == updated.id }
            if (idx >= 0) {
                workingItems[idx] = updated
            } else {
                workingItems.add(updated)
            }
            modifiedById[updated.id] = updated
        }

        fun reverseTransferLeg(
            item: BalanceSheetItem,
            amount: Double,
            transferredIntoItem: Boolean
        ) {
            val reversedAmount = if (transferredIntoItem) {
                if (item.itemType == BalanceSheetItemType.ASSET) {
                    max(0.0, item.amount - amount)
                } else {
                    item.amount + amount
                }
            } else {
                if (item.itemType == BalanceSheetItemType.ASSET) {
                    item.amount + amount
                } else {
                    max(0.0, item.amount - amount)
                }
            }
            recordUpdate(item.copy(amount = reversedAmount))
        }

        val redemptions = deletedTxs.filter { it.transactionType == TransactionType.REDEMPTION }
        for (tx in redemptions) {
            val assetName = tx.particulars.removePrefix("Redemption:").trim()
            val item = findItem(tx.assetItemId, assetName)
            if (item != null) {
                reverseTransferLeg(item, tx.amount, transferredIntoItem = false)
            } else if (!tx.assetItemId.isNullOrBlank()) {
                val effectiveDate = if (tx.timestamp.length >= 10) {
                    tx.timestamp.take(10)
                } else {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                }
                recordUpdate(
                    BalanceSheetItem(
                        id = tx.assetItemId,
                        itemType = BalanceSheetItemType.ASSET,
                        particulars = assetName.ifBlank { "Redeemed Asset" },
                        amount = tx.amount,
                        effectiveDate = effectiveDate
                    )
                )
            }
        }

        val transferTxs = deletedTxs.filter {
            it.transactionType != TransactionType.REDEMPTION &&
                (!it.transferId.isNullOrBlank() ||
                    !it.assetItemId.isNullOrBlank() ||
                    !it.liabilityItemId.isNullOrBlank() ||
                    it.transactionType == TransactionType.TRANSFER)
        }
        val nonCashLegs = transferTxs.filter { !isCashBookAccount(it.account) }

        if (nonCashLegs.isNotEmpty()) {
            for (leg in nonCashLegs) {
                val item = findItem(leg.assetItemId ?: leg.liabilityItemId, leg.account)
                if (item != null) {
                    reverseTransferLeg(item, leg.amount, transferredIntoItem = leg.isCredit)
                }
            }
        } else {
            for (leg in transferTxs) {
                val targetId = leg.assetItemId ?: leg.liabilityItemId
                val parsedTargetName = if (targetId == null) {
                    parseTransferCounterpartyName(leg.particulars)
                } else {
                    null
                }
                val item = findItem(targetId, parsedTargetName)
                if (item != null) {
                    // Cash/Bank/Credit debit means money flowed into the balance sheet item; credit means money came from it.
                    reverseTransferLeg(item, leg.amount, transferredIntoItem = !leg.isCredit)
                }
            }
        }

        return modifiedById.values.toList()
    }

    private fun parseTransferCounterpartyName(particulars: String): String? {
        return when {
            particulars.startsWith("To ", ignoreCase = true) && particulars.contains(" — Transfer") -> {
                particulars.substring(3).substringBefore(" — Transfer").trim().ifBlank { null }
            }
            particulars.startsWith("From ", ignoreCase = true) && particulars.contains(" — Transfer") -> {
                particulars.substring(5).substringBefore(" — Transfer").trim().ifBlank { null }
            }
            else -> null
        }
    }
}
