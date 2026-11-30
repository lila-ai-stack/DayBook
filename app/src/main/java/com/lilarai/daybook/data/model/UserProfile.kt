package com.lilarai.daybook.data.model

import com.google.firebase.firestore.DocumentSnapshot
import com.google.gson.JsonObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val username: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val role: String = "user", // "user" or "admin"
    val status: String = "Active" // "Active", "Suspended"
) {
    val createdAtFormatted: String
        get() {
            return try {
                val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                sdf.format(Date(createdAt))
            } catch (_: Exception) {
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(createdAt))
            }
        }

    fun toMap(): Map<String, Any> {
        return mapOf(
            "uid" to uid,
            "email" to email,
            "username" to username,
            "createdAt" to createdAt,
            "role" to role,
            "status" to status
        )
    }

    fun toRestFields(): JsonObject {
        val fields = JsonObject()
        fields.add("uid", JsonObject().apply { addProperty("stringValue", uid) })
        fields.add("email", JsonObject().apply { addProperty("stringValue", email) })
        fields.add("username", JsonObject().apply { addProperty("stringValue", username) })
        fields.add("createdAt", JsonObject().apply { addProperty("integerValue", createdAt.toString()) })
        fields.add("role", JsonObject().apply { addProperty("stringValue", role) })
        fields.add("status", JsonObject().apply { addProperty("stringValue", status) })
        return fields
    }

    companion object {
        fun fromSnapshot(snapshot: DocumentSnapshot): UserProfile? {
            return try {
                val uid = snapshot.getString("uid") ?: snapshot.id
                val email = snapshot.getString("email") ?: ""
                val username = snapshot.getString("username")
                    ?: (if (email.contains("@")) email.substringBefore('@') else "user")
                val createdAt = snapshot.getLong("createdAt") ?: System.currentTimeMillis()
                val role = snapshot.getString("role") ?: "user"
                val status = snapshot.getString("status") ?: "Active"
                UserProfile(
                    uid = uid,
                    email = email,
                    username = username,
                    createdAt = createdAt,
                    role = role,
                    status = status
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
