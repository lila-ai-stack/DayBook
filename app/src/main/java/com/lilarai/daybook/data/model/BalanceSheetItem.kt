package com.lilarai.daybook.data.model

import com.google.firebase.firestore.DocumentSnapshot
import com.google.gson.JsonObject
import java.text.SimpleDateFormat
import java.util.Locale

enum class BalanceSheetItemType(val displayName: String) {
    ASSET("Asset"),
    LIABILITY("Liability");

    companion object {
        fun fromString(value: String?): BalanceSheetItemType {
            if (value == null) return ASSET
            val cleaned = value.trim().uppercase()
            return entries.find { it.name == cleaned || it.displayName.uppercase() == cleaned } ?: ASSET
        }
    }
}

data class BalanceSheetItem(
    val id: String,
    val itemType: BalanceSheetItemType,
    val particulars: String,
    val amount: Double,
    val effectiveDate: String,
    val interestRate: Double? = null // Rate of Interest (%) / Return on Investment (ROI %)
) {
    fun toRestFields(): JsonObject {
        val fields = JsonObject()
        fields.add("id", JsonObject().apply { addProperty("stringValue", id) })
        fields.add("item_type", JsonObject().apply { addProperty("stringValue", itemType.displayName) })
        fields.add("particulars", JsonObject().apply { addProperty("stringValue", particulars) })
        fields.add("amount", JsonObject().apply { addProperty("doubleValue", amount) })
        fields.add("effective_date", JsonObject().apply { addProperty("stringValue", effectiveDate) })
        if (interestRate != null) {
            fields.add("interest_rate", JsonObject().apply { addProperty("doubleValue", interestRate) })
        } else {
            fields.add("interest_rate", JsonObject().apply { addProperty("nullValue", "NULL_VALUE") })
        }
        return fields
    }

    companion object {
        fun fromSnapshot(snapshot: DocumentSnapshot): BalanceSheetItem {
            val id = snapshot.id
            val itemTypeStr = snapshot.getString("item_type")
            val itemType = BalanceSheetItemType.fromString(itemTypeStr)
            val particulars = snapshot.getString("particulars") ?: ""

            val rawAmount = snapshot.get("amount")
            val amount = when (rawAmount) {
                is Number -> rawAmount.toDouble()
                is String -> rawAmount.toDoubleOrNull() ?: 0.0
                else -> 0.0
            }

            val effectiveDateRaw = snapshot.get("effective_date")
            val effectiveDate = when (effectiveDateRaw) {
                is String -> effectiveDateRaw
                is com.google.firebase.Timestamp -> SimpleDateFormat("yyyy-MM-dd", Locale.US).format(effectiveDateRaw.toDate())
                else -> effectiveDateRaw?.toString() ?: ""
            }

            val rawInterestRate = snapshot.get("interest_rate")
                ?: snapshot.get("interestRate")
                ?: snapshot.get("roi")
                ?: snapshot.get("rate_of_interest")
            val interestRate = when (rawInterestRate) {
                is Number -> rawInterestRate.toDouble()
                is String -> rawInterestRate.toDoubleOrNull()
                else -> null
            }

            return BalanceSheetItem(
                id = id,
                itemType = itemType,
                particulars = particulars,
                amount = amount,
                effectiveDate = effectiveDate,
                interestRate = interestRate
            )
        }
    }
}
