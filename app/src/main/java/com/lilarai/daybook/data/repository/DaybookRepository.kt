package com.lilarai.daybook.data.repository

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.lilarai.daybook.data.model.BalanceSheetItem
import com.lilarai.daybook.data.model.BalanceSheetItemType
import com.lilarai.daybook.data.model.MonthlySnapshotItem
import com.lilarai.daybook.data.model.TaskItem
import com.lilarai.daybook.data.model.TransactionItem
import com.lilarai.daybook.data.model.TransactionType
import com.lilarai.daybook.data.model.UserProfile
import com.lilarai.daybook.data.remote.FirestoreRestService
import com.lilarai.daybook.data.remote.FirestoreWrite
import com.lilarai.daybook.util.TransferBalanceSheetPlan
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class SnapshotData<T>(
    val data: List<T>,
    val isFromCache: Boolean,
    val error: String? = null
)

class DaybookRepository(
    private val firestoreProvider: () -> FirebaseFirestore = { FirebaseFirestore.getInstance() },
    private val authProvider: () -> FirebaseAuth = { FirebaseAuth.getInstance() },
    private val restService: FirestoreRestService = FirestoreRestService()
) {
    private val firestore: FirebaseFirestore get() = firestoreProvider()
    private val auth: FirebaseAuth get() = authProvider()

    private val projectId: String
        get() = try {
            FirebaseApp.getInstance().options.projectId
                ?: throw IllegalStateException("Firebase projectId is null")
        } catch (e: Exception) {
            throw IllegalStateException("Firebase initialization error or projectId missing", e)
        }

    private suspend fun getIdToken(): String {
        val user = auth.currentUser ?: throw IllegalStateException("User not signed in")
        val result = user.getIdToken(false).await()
        return result.token ?: throw IllegalStateException("Failed to obtain ID token")
    }

    // --- Live Snapshot Listeners ---

    fun listenToTasks(uid: String): Flow<SnapshotData<TaskItem>> = callbackFlow {
        var listener: ListenerRegistration? = null
        try {
            listener = firestore
                .collection("users")
                .document(uid)
                .collection("tasks")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(SnapshotData(emptyList(), isFromCache = false, error = error.localizedMessage))
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val tasks = snapshot.documents.mapNotNull {
                            try {
                                TaskItem.fromSnapshot(it)
                            } catch (_: Exception) {
                                null
                            }
                        }
                        trySend(SnapshotData(tasks, isFromCache = snapshot.metadata.isFromCache))
                    }
                }
        } catch (e: Exception) {
            trySend(SnapshotData(emptyList(), isFromCache = false, error = e.localizedMessage))
        }
        awaitClose { listener?.remove() }
    }

    fun listenToTransactions(uid: String): Flow<SnapshotData<TransactionItem>> = callbackFlow {
        var listener: ListenerRegistration? = null
        try {
            listener = firestore
                .collection("users")
                .document(uid)
                .collection("transactions")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(SnapshotData(emptyList(), isFromCache = false, error = error.localizedMessage))
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val items = snapshot.documents.mapNotNull {
                            try {
                                TransactionItem.fromSnapshot(it)
                            } catch (_: Exception) {
                                null
                            }
                        }
                        trySend(SnapshotData(items, isFromCache = snapshot.metadata.isFromCache))
                    }
                }
        } catch (e: Exception) {
            trySend(SnapshotData(emptyList(), isFromCache = false, error = e.localizedMessage))
        }
        awaitClose { listener?.remove() }
    }

    fun listenToBalanceSheetItems(uid: String): Flow<SnapshotData<BalanceSheetItem>> = callbackFlow {
        var listener: ListenerRegistration? = null
        try {
            listener = firestore
                .collection("users")
                .document(uid)
                .collection("balanceSheetItems")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(SnapshotData(emptyList(), isFromCache = false, error = error.localizedMessage))
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val items = snapshot.documents.mapNotNull {
                            try {
                                BalanceSheetItem.fromSnapshot(it)
                            } catch (_: Exception) {
                                null
                            }
                        }
                        trySend(SnapshotData(items, isFromCache = snapshot.metadata.isFromCache))
                    }
                }
        } catch (e: Exception) {
            trySend(SnapshotData(emptyList(), isFromCache = false, error = e.localizedMessage))
        }
        awaitClose { listener?.remove() }
    }

    fun listenToMonthlySnapshots(uid: String): Flow<SnapshotData<MonthlySnapshotItem>> = callbackFlow {
        var listener: ListenerRegistration? = null
        try {
            listener = firestore
                .collection("users")
                .document(uid)
                .collection("monthlySnapshots")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(SnapshotData(emptyList(), isFromCache = false, error = error.localizedMessage))
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val items = snapshot.documents.mapNotNull {
                            try {
                                MonthlySnapshotItem.fromSnapshot(it)
                            } catch (_: Exception) {
                                null
                            }
                        }
                        trySend(SnapshotData(items, isFromCache = snapshot.metadata.isFromCache))
                    }
                }
        } catch (e: Exception) {
            trySend(SnapshotData(emptyList(), isFromCache = false, error = e.localizedMessage))
        }
        awaitClose { listener?.remove() }
    }

    // --- REST Mutations ---

    suspend fun saveTask(uid: String, task: TaskItem): Result<Unit> {
        val token = getIdToken()
        val docPath = restService.buildResourceName(projectId, uid, "tasks", task.id)
        val write = FirestoreWrite.Update(docPath, task.toRestFields())
        return restService.executeCommit(projectId, token, listOf(write))
    }

    suspend fun deleteTask(uid: String, taskId: String): Result<Unit> {
        val token = getIdToken()
        val docPath = restService.buildResourceName(projectId, uid, "tasks", taskId)
        val write = FirestoreWrite.Delete(docPath)
        return restService.executeCommit(projectId, token, listOf(write))
    }

    suspend fun saveTransaction(uid: String, transaction: TransactionItem): Result<Unit> {
        val token = getIdToken()
        val docPath = restService.buildResourceName(projectId, uid, "transactions", transaction.id)
        val write = FirestoreWrite.Update(docPath, transaction.toRestFields())
        return restService.executeCommit(projectId, token, listOf(write))
    }

    suspend fun deleteTransaction(uid: String, transactionId: String): Result<Unit> {
        return deleteTransactionsAtomically(uid, listOf(transactionId))
    }

    suspend fun deleteTransactionsAtomically(
        uid: String,
        transactionIds: List<String>,
        balanceSheetItemUpdates: List<BalanceSheetItem> = emptyList()
    ): Result<Unit> {
        if (transactionIds.isEmpty() && balanceSheetItemUpdates.isEmpty()) return Result.success(Unit)
        val token = getIdToken()
        val writes = mutableListOf<FirestoreWrite>()
        for (id in transactionIds) {
            val docPath = restService.buildResourceName(projectId, uid, "transactions", id)
            writes.add(FirestoreWrite.Delete(docPath))
        }
        for (item in balanceSheetItemUpdates) {
            val bsPath = restService.buildResourceName(projectId, uid, "balanceSheetItems", item.id)
            writes.add(FirestoreWrite.Update(bsPath, item.toRestFields()))
        }
        return restService.executeCommit(projectId, token, writes)
    }

    suspend fun saveBalanceSheetItem(uid: String, item: BalanceSheetItem): Result<Unit> {
        val token = getIdToken()
        val docPath = restService.buildResourceName(projectId, uid, "balanceSheetItems", item.id)
        val write = FirestoreWrite.Update(docPath, item.toRestFields())
        return restService.executeCommit(projectId, token, listOf(write))
    }

    suspend fun deleteBalanceSheetItem(uid: String, itemId: String): Result<Unit> {
        val token = getIdToken()
        val docPath = restService.buildResourceName(projectId, uid, "balanceSheetItems", itemId)
        val write = FirestoreWrite.Delete(docPath)
        return restService.executeCommit(projectId, token, listOf(write))
    }

    // Atomic linked write: Account Transfer
    suspend fun transferBetweenAccountsAtomically(
        uid: String,
        fromAccount: String,
        toAccount: String,
        amount: Double,
        particulars: String,
        date: String,
        category: String? = null,
        balanceSheetItemUpdate: BalanceSheetItem? = null,
        balanceSheetPlan: TransferBalanceSheetPlan? = null
    ): Result<Unit> {
        val token = getIdToken()
        val transferId = UUID.randomUUID().toString()
        val tx1Id = UUID.randomUUID().toString()
        val tx2Id = UUID.randomUUID().toString()

        val tx1Particulars = if (particulars.isNotBlank()) "To $toAccount — Transfer: $particulars" else "To $toAccount — Transfer"
        val tx2Particulars = if (particulars.isNotBlank()) "From $fromAccount — Transfer: $particulars" else "From $fromAccount — Transfer"

        val fallbackAssetId = if (balanceSheetItemUpdate?.itemType == BalanceSheetItemType.ASSET) balanceSheetItemUpdate.id else null
        val fallbackLiabilityId = if (balanceSheetItemUpdate?.itemType == BalanceSheetItemType.LIABILITY) balanceSheetItemUpdate.id else null

        val tx1 = TransactionItem(
            id = tx1Id,
            timestamp = date,
            account = fromAccount,
            particulars = tx1Particulars,
            transactionType = TransactionType.EXPENSE,
            amount = amount,
            category = category?.trim()?.ifBlank { null },
            transferId = transferId,
            assetItemId = balanceSheetPlan?.fromAssetId ?: fallbackAssetId,
            liabilityItemId = balanceSheetPlan?.fromLiabilityId ?: fallbackLiabilityId
        )

        val tx2 = TransactionItem(
            id = tx2Id,
            timestamp = date,
            account = toAccount,
            particulars = tx2Particulars,
            transactionType = TransactionType.INCOME,
            amount = amount,
            transferId = transferId,
            assetItemId = balanceSheetPlan?.toAssetId ?: fallbackAssetId,
            liabilityItemId = balanceSheetPlan?.toLiabilityId ?: fallbackLiabilityId
        )

        val path1 = restService.buildResourceName(projectId, uid, "transactions", tx1.id)
        val path2 = restService.buildResourceName(projectId, uid, "transactions", tx2.id)

        val writes = mutableListOf<FirestoreWrite>(
            FirestoreWrite.Update(path1, tx1.toRestFields()),
            FirestoreWrite.Update(path2, tx2.toRestFields())
        )

        val bsUpdates = balanceSheetPlan?.balanceSheetUpdates ?: listOfNotNull(balanceSheetItemUpdate)
        for (bsItem in bsUpdates) {
            val bsPath = restService.buildResourceName(projectId, uid, "balanceSheetItems", bsItem.id)
            writes.add(FirestoreWrite.Update(bsPath, bsItem.toRestFields()))
        }

        return restService.executeCommit(projectId, token, writes)
    }

    // Atomic linked write: Redeem Asset
    suspend fun redeemAssetAtomically(
        uid: String,
        asset: BalanceSheetItem,
        redeemAmount: Double,
        destinationAccount: String,
        date: String
    ): Result<Unit> {
        val token = getIdToken()
        val transferId = UUID.randomUUID().toString()
        val transactionId = UUID.randomUUID().toString()
        val remainingAmount = asset.amount - redeemAmount

        val bsPath = restService.buildResourceName(projectId, uid, "balanceSheetItems", asset.id)
        val bsWrite = if (remainingAmount <= 0.001) {
            FirestoreWrite.Delete(bsPath)
        } else {
            val updatedAsset = asset.copy(amount = remainingAmount)
            FirestoreWrite.Update(bsPath, updatedAsset.toRestFields())
        }

        val tx = TransactionItem(
            id = transactionId,
            timestamp = date,
            account = destinationAccount,
            particulars = "Redemption: ${asset.particulars}",
            transactionType = TransactionType.REDEMPTION,
            amount = redeemAmount,
            assetItemId = asset.id,
            transferId = transferId
        )

        val txPath = restService.buildResourceName(projectId, uid, "transactions", tx.id)
        val txWrite = FirestoreWrite.Update(txPath, tx.toRestFields())

        val writes = listOf(bsWrite, txWrite)
        return restService.executeCommit(projectId, token, writes)
    }

    // --- User Profile & Admin Operations ---

    fun listenToAllUsers(): Flow<List<UserProfile>> = callbackFlow {
        var listener: ListenerRegistration? = null
        try {
            listener = firestore
                .collection("users")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val users = snapshot.documents.mapNotNull { doc ->
                            UserProfile.fromSnapshot(doc)
                        }
                        trySend(users)
                    }
                }
        } catch (_: Exception) {
            trySend(emptyList())
        }
        awaitClose { listener?.remove() }
    }

    suspend fun ensureUserProfile(
        uid: String,
        email: String,
        username: String = if (email.contains("@")) email.substringBefore('@') else "user",
        createdAt: Long = System.currentTimeMillis(),
        role: String = if (email.equals("admin@daybook.com", ignoreCase = true)) "admin" else "user"
    ): Result<Unit> {
        return try {
            val docRef = firestore.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val profile = UserProfile(
                    uid = uid,
                    email = email,
                    username = username,
                    createdAt = createdAt,
                    role = role,
                    status = "Active"
                )
                docRef.set(profile.toMap()).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> {
        return try {
            firestore.collection("users")
                .document(profile.uid)
                .set(profile.toMap())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccount(uid: String): Result<Unit> {
        return try {
            val subcollections = listOf("tasks", "transactions", "balanceSheetItems", "monthlySnapshots")
            for (sub in subcollections) {
                try {
                    val subDocs = firestore.collection("users").document(uid).collection(sub).get().await()
                    for (doc in subDocs.documents) {
                        doc.reference.delete().await()
                    }
                } catch (_: Exception) {}
            }
            firestore.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearPersistence() {
        try {
            firestore.terminate().await()
            firestore.clearPersistence().await()
        } catch (e: Exception) {
            // Ignore if clear fails during active instance
        }
    }
}
