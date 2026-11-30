package com.lilarai.daybook.data.remote

import com.google.gson.JsonArray
import com.google.gson.JsonObject

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed class FirestoreWrite {
    data class Update(val documentResourceName: String, val fields: JsonObject) : FirestoreWrite()
    data class Delete(val documentResourceName: String) : FirestoreWrite()
}

class FirestoreRestService(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) {

    fun buildResourceName(projectId: String, uid: String, collection: String, documentId: String): String {
        return "projects/$projectId/databases/(default)/documents/users/$uid/$collection/$documentId"
    }

    fun buildCommitBody(writes: List<FirestoreWrite>): JsonObject {
        val root = JsonObject()
        val writesArray = JsonArray()

        for (write in writes) {
            val item = JsonObject()
            when (write) {
                is FirestoreWrite.Update -> {
                    val updateObj = JsonObject()
                    updateObj.addProperty("name", write.documentResourceName)
                    updateObj.add("fields", write.fields)
                    item.add("update", updateObj)
                }
                is FirestoreWrite.Delete -> {
                    item.addProperty("delete", write.documentResourceName)
                }
            }
            writesArray.add(item)
        }

        root.add("writes", writesArray)
        return root
    }

    suspend fun executeCommit(
        projectId: String,
        idToken: String,
        writes: List<FirestoreWrite>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val url = "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents:commit"
            val bodyJson = buildCommitBody(writes)
            val requestBody = bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $idToken")
                .addHeader("Content-Type", "application/json")
                .post(requestBody)
                .build()

            val response = okHttpClient.newCall(request).execute()
            response.use { res ->
                if (res.isSuccessful) {
                    Result.success(Unit)
                } else {
                    val errorMsg = res.body?.string() ?: "No error body"
                    Result.failure(IOException("Firestore write commit failed (HTTP ${res.code}): $errorMsg"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
