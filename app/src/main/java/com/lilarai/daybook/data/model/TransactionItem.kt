package com.lilarai.daybook.data.model

import com.google.firebase.firestore.DocumentSnapshot
import com.google.gson.JsonObject
import java.text.SimpleDateFormat
import java.util.Locale

enum class TransactionType(val displayName: String) {
    INCOME("Credit"),
    EXPENSE("Debit"),
    TRANSFER("Transfer"),
    REDEMPTION("Redemption");

    companion object {
        fun fromString(value: String?): TransactionType {
            if (value == null) return EXPENSE
            val cleaned = value.trim().uppercase()
            return when (cleaned) {
                "CREDIT", "INCOME", "DEPOSIT" -> INCOME
                "DEBIT", "EXPENSE", "WITHDRAWAL" -> EXPENSE
                "TRANSFER" -> TRANSFER
                "REDEMPTION" -> REDEMPTION
                else -> entries.find { it.name == cleaned || it.displayName.uppercase() == cleaned } ?: EXPENSE
            }
        }
    }
}

data class TransactionItem(
    val id: String,
    val timestamp: String,
    val account: String,
    val particulars: String,
    val transactionType: TransactionType,
    val amount: Double,
    val category: String? = null,
    val transferId: String? = null,
    val liabilityItemId: String? = null,
    val assetItemId: String? = null,
    val runningBalance: Double? = null,
    val receiptUri: String? = null,
    val isRecurring: Boolean = false,
    val recurringFrequency: String? = null
) {
    val isCredit: Boolean
        get() = transactionType == TransactionType.INCOME || transactionType == TransactionType.REDEMPTION

    val isDebit: Boolean
        get() = !isCredit

    fun toRestFields(): JsonObject {
        val fields = JsonObject()
        fields.add("id", JsonObject().apply { addProperty("stringValue", id) })
        fields.add("timestamp", JsonObject().apply { addProperty("stringValue", timestamp) })
        fields.add("account", JsonObject().apply { addProperty("stringValue", account) })
        fields.add("particulars", JsonObject().apply { addProperty("stringValue", particulars) })
        fields.add("transaction_type", JsonObject().apply { addProperty("stringValue", if (isCredit) "Income" else "Expense") })
        fields.add("type", JsonObject().apply { addProperty("stringValue", if (isCredit) "Credit" else "Debit") })
        fields.add("amount", JsonObject().apply { addProperty("doubleValue", amount) })

        if (category != null) {
            fields.add("category", JsonObject().apply { addProperty("stringValue", category) })
        }

        if (isCredit) {
            fields.add("credit", JsonObject().apply { addProperty("doubleValue", amount) })
            fields.add("debit", JsonObject().apply { addProperty("doubleValue", 0.0) })
        } else {
            fields.add("debit", JsonObject().apply { addProperty("doubleValue", amount) })
            fields.add("credit", JsonObject().apply { addProperty("doubleValue", 0.0) })
        }

        if (transferId != null) {
            fields.add("transfer_id", JsonObject().apply { addProperty("stringValue", transferId) })
        }
        if (liabilityItemId != null) {
            fields.add("liability_item_id", JsonObject().apply { addProperty("stringValue", liabilityItemId) })
        }
        if (assetItemId != null) {
            fields.add("asset_item_id", JsonObject().apply { addProperty("stringValue", assetItemId) })
        }
        if (receiptUri != null) {
            fields.add("receipt_uri", JsonObject().apply { addProperty("stringValue", receiptUri) })
        }
        if (isRecurring) {
            fields.add("is_recurring", JsonObject().apply { addProperty("booleanValue", true) })
            if (recurringFrequency != null) {
                fields.add("recurring_frequency", JsonObject().apply { addProperty("stringValue", recurringFrequency) })
            }
        }

        return fields
    }

    companion object {
        fun fromSnapshot(snapshot: DocumentSnapshot): TransactionItem {
            val id = snapshot.id

            val rawDate = snapshot.getString("date")
            val rawTime = snapshot.getString("time")
            val timestampRaw = snapshot.get("timestamp")
            val timestamp = when {
                !rawDate.isNullOrBlank() && !rawTime.isNullOrBlank() -> "$rawDate $rawTime"
                !rawDate.isNullOrBlank() -> rawDate
                timestampRaw is String -> timestampRaw
                timestampRaw is com.google.firebase.Timestamp -> {
                    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(timestampRaw.toDate())
                }
                else -> timestampRaw?.toString() ?: ""
            }

            val account = snapshot.getString("account") ?: "Cash"
            val particulars = snapshot.getString("particulars") ?: ""
            val category = snapshot.getString("category")

            val rawDebit = snapshot.get("debit")
            val debitVal = when (rawDebit) {
                is Number -> rawDebit.toDouble()
                is String -> rawDebit.toDoubleOrNull() ?: 0.0
                else -> 0.0
            }

            val rawCredit = snapshot.get("credit")
            val creditVal = when (rawCredit) {
                is Number -> rawCredit.toDouble()
                is String -> rawCredit.toDoubleOrNull() ?: 0.0
                else -> 0.0
            }

            val rawAmount = snapshot.get("amount")
            val explicitAmount = when (rawAmount) {
                is Number -> rawAmount.toDouble()
                is String -> rawAmount.toDoubleOrNull() ?: 0.0
                else -> 0.0
            }

            val typeCandidate = (snapshot.getString("type")
                ?: snapshot.getString("transaction_type")
                ?: snapshot.getString("transactionType")
                ?: "").trim()

            val transactionType = when {
                creditVal > 0.0 && debitVal == 0.0 -> TransactionType.INCOME
                debitVal > 0.0 && creditVal == 0.0 -> TransactionType.EXPENSE
                typeCandidate.equals("credit", ignoreCase = true) || typeCandidate.equals("income", ignoreCase = true) -> TransactionType.INCOME
                typeCandidate.equals("debit", ignoreCase = true) || typeCandidate.equals("expense", ignoreCase = true) -> TransactionType.EXPENSE
                typeCandidate.equals("redemption", ignoreCase = true) -> TransactionType.REDEMPTION
                typeCandidate.equals("transfer", ignoreCase = true) -> {
                    if (particulars.startsWith("From ", ignoreCase = true) || particulars.contains("Transfer from", ignoreCase = true)) {
                        TransactionType.INCOME
                    } else {
                        TransactionType.EXPENSE
                    }
                }
                particulars.startsWith("From ", ignoreCase = true) || particulars.contains("Transfer from", ignoreCase = true) -> TransactionType.INCOME
                particulars.startsWith("To ", ignoreCase = true) || particulars.contains("Transfer to", ignoreCase = true) -> TransactionType.EXPENSE
                else -> TransactionType.fromString(typeCandidate)
            }

            val finalAmount = when {
                creditVal > 0.0 -> creditVal
                debitVal > 0.0 -> debitVal
                explicitAmount > 0.0 -> explicitAmount
                else -> 0.0
            }

            val transferId = snapshot.getString("transfer_id")
            val liabilityItemId = snapshot.getString("liability_item_id")
            val assetItemId = snapshot.getString("asset_item_id")

            val receiptUri = snapshot.getString("receipt_uri") ?: snapshot.getString("receiptUri")
            val isRecurringRaw = snapshot.get("is_recurring") ?: snapshot.get("isRecurring")
            val isRecurring = when (isRecurringRaw) {
                is Boolean -> isRecurringRaw
                is String -> isRecurringRaw.equals("true", ignoreCase = true)
                else -> false
            }
            val recurringFrequency = snapshot.getString("recurring_frequency") ?: snapshot.getString("recurringFrequency")

            return TransactionItem(
                id = id,
                timestamp = timestamp,
                account = account,
                particulars = particulars,
                transactionType = transactionType,
                amount = finalAmount,
                category = category,
                transferId = transferId,
                liabilityItemId = liabilityItemId,
                assetItemId = assetItemId,
                receiptUri = receiptUri,
                isRecurring = isRecurring,
                recurringFrequency = recurringFrequency
            )
        }
    }
}
