package com.lilarai.daybook.data.model

import com.google.firebase.firestore.DocumentSnapshot
import com.google.gson.JsonObject

data class MonthlySnapshotItem(
    val month: String,
    val assets: Double,
    val liabilities: Double,
    val netWorth: Double
) {
    fun toRestFields(): JsonObject {
        val fields = JsonObject()
        fields.add("month", JsonObject().apply { addProperty("stringValue", month) })
        fields.add("assets", JsonObject().apply { addProperty("doubleValue", assets) })
        fields.add("liabilities", JsonObject().apply { addProperty("doubleValue", liabilities) })
        fields.add("net_worth", JsonObject().apply { addProperty("doubleValue", netWorth) })
        return fields
    }

    companion object {
        fun fromSnapshot(snapshot: DocumentSnapshot): MonthlySnapshotItem {
            val month = snapshot.getString("month") ?: snapshot.id

            fun extractDouble(fieldName: String): Double? {
                val raw = snapshot.get(fieldName)
                return when (raw) {
                    is Number -> raw.toDouble()
                    is String -> raw.toDoubleOrNull()
                    else -> null
                }
            }

            val assets = extractDouble("assets") ?: 0.0
            val liabilities = extractDouble("liabilities") ?: 0.0
            val netWorth = extractDouble("net_worth") ?: (assets - liabilities)

            return MonthlySnapshotItem(
                month = month,
                assets = assets,
                liabilities = liabilities,
                netWorth = netWorth
            )
        }
    }
}
