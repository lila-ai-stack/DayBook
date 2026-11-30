package com.lilarai.daybook.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lilarai.daybook.data.model.BalanceSheetItem
import com.lilarai.daybook.data.model.BalanceSheetItemType
import com.lilarai.daybook.data.model.MonthlySnapshotItem
import com.lilarai.daybook.data.model.TaskItem
import com.lilarai.daybook.data.model.TransactionItem
import com.lilarai.daybook.data.model.TransactionType
import com.lilarai.daybook.data.repository.DaybookRepository
import com.lilarai.daybook.util.NetworkMonitor
import com.lilarai.daybook.util.TaskReminderScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max

data class AccountSummary(
    val cashBalance: Double = 0.0,
    val bankBalance: Double = 0.0,
    val creditCardDue: Double = 0.0,
    val totalBalance: Double = 0.0
)

data class BalanceSheetSummary(
    val totalAssets: Double = 0.0,
    val totalLiabilities: Double = 0.0,
    val netWorth: Double = 0.0
)

data class DailyNetWorthPoint(
    val date: String,
    val assets: Double,
    val liabilities: Double,
    val netWorth: Double
)

data class MainUiState(
    val isNetworkOnline: Boolean = true,
    val isFromCache: Boolean = false,
    val isOfflineMode: Boolean = false,

    val isLoading: Boolean = true,
    val tasks: List<TaskItem> = emptyList(),
    val transactions: List<TransactionItem> = emptyList(),
    val balanceSheetItems: List<BalanceSheetItem> = emptyList(),
    val monthlySnapshots: List<MonthlySnapshotItem> = emptyList(),

    val accountSummary: AccountSummary = AccountSummary(),
    val balanceSheetSummary: BalanceSheetSummary = BalanceSheetSummary(),
    val dailyNetWorthPoints: List<DailyNetWorthPoint> = emptyList(),

    val actionError: String? = null,
    val actionSuccess: String? = null
)

class MainViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: DaybookRepository = DaybookRepository()
) : AndroidViewModel(application) {

    private val networkMonitor = NetworkMonitor(application.applicationContext)
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var currentUid: String? = null
    private var userJob: Job? = null

    fun initForUser(uid: String) {
        if (currentUid == uid && userJob?.isActive == true) return
        currentUid = uid
        userJob?.cancel()

        userJob = viewModelScope.launch {
            combine(
                networkMonitor.isOnline,
                repository.listenToTasks(uid),
                repository.listenToTransactions(uid),
                repository.listenToBalanceSheetItems(uid),
                repository.listenToMonthlySnapshots(uid)
            ) { isOnline, taskSnap, txSnap, bsSnap, snapSnap ->
                val isCacheUsed = taskSnap.isFromCache || txSnap.isFromCache || bsSnap.isFromCache || snapSnap.isFromCache
                val isOffline = !isOnline

                // Reconcile any past unlinked transfer to asset/liability (e.g. Debtors)
                val unlinkedTransfers = txSnap.data.filter { tx ->
                    !tx.transferId.isNullOrBlank() &&
                    tx.isCredit &&
                    tx.assetItemId == null &&
                    tx.liabilityItemId == null &&
                    !tx.account.equals("Bank", ignoreCase = true) &&
                    !tx.account.equals("Cash", ignoreCase = true) &&
                    !tx.account.contains("Credit", ignoreCase = true)
                }

                val effectiveBsItems = bsSnap.data.toMutableList()
                for (tx in unlinkedTransfers) {
                    val acc = tx.account.trim()
                    val existingIndex = effectiveBsItems.indexOfFirst { it.particulars.trim().equals(acc, ignoreCase = true) }
                    if (existingIndex >= 0) {
                        val existing = effectiveBsItems[existingIndex]
                        effectiveBsItems[existingIndex] = existing.copy(amount = existing.amount + tx.amount)
                    } else {
                        effectiveBsItems.add(
                            BalanceSheetItem(
                                id = UUID.randomUUID().toString(),
                                itemType = BalanceSheetItemType.ASSET,
                                particulars = acc,
                                amount = tx.amount,
                                effectiveDate = if (tx.timestamp.length >= 10) tx.timestamp.take(10) else SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            )
                        )
                    }
                }

                if (unlinkedTransfers.isNotEmpty()) {
                    reconcileUnlinkedTransfers(uid, unlinkedTransfers, bsSnap.data)
                }

                val processedTxResult = processTransactions(txSnap.data)
                val processedBsResult = processBalanceSheet(effectiveBsItems, processedTxResult.first)
                val dailyPoints = calculateDailyNetWorth(effectiveBsItems, txSnap.data)

                _uiState.value.copy(
                    isNetworkOnline = isOnline,
                    isFromCache = isCacheUsed,
                    isOfflineMode = isOffline,
                    isLoading = false,
                    tasks = taskSnap.data.sortedWith(TaskItem.SCHEDULED_DATE_TIME_COMPARATOR),
                    transactions = processedTxResult.second, // Newest first with running balances
                    balanceSheetItems = effectiveBsItems,
                    monthlySnapshots = snapSnap.data,
                    accountSummary = processedTxResult.first,
                    balanceSheetSummary = processedBsResult,
                    dailyNetWorthPoints = dailyPoints
                )
            }.collect { newState ->
                _uiState.value = newState
                TaskReminderScheduler.rescheduleAll(getApplication(), newState.tasks)
                com.lilarai.daybook.util.WidgetDataHelper.updateWidgets(getApplication(), newState.tasks, newState.accountSummary)
            }
        }
    }

    private var isReconciling = false

    private fun reconcileUnlinkedTransfers(
        uid: String,
        unlinkedTransfers: List<TransactionItem>,
        bsItems: List<BalanceSheetItem>
    ) {
        if (isReconciling || unlinkedTransfers.isEmpty()) return
        isReconciling = true
        viewModelScope.launch {
            try {
                val currentBsItems = bsItems.toMutableList()
                for (tx in unlinkedTransfers) {
                    val acc = tx.account.trim()
                    val existing = currentBsItems.find { it.particulars.trim().equals(acc, ignoreCase = true) }
                    if (existing != null) {
                        val updated = existing.copy(amount = existing.amount + tx.amount)
                        val result = repository.saveBalanceSheetItem(uid, updated)
                        if (result.isSuccess) {
                            currentBsItems.remove(existing)
                            currentBsItems.add(updated)
                            repository.saveTransaction(uid, tx.copy(assetItemId = updated.id))
                        }
                    } else {
                        val newItem = BalanceSheetItem(
                            id = UUID.randomUUID().toString(),
                            itemType = BalanceSheetItemType.ASSET,
                            particulars = acc,
                            amount = tx.amount,
                            effectiveDate = if (tx.timestamp.length >= 10) tx.timestamp.take(10) else SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        )
                        val result = repository.saveBalanceSheetItem(uid, newItem)
                        if (result.isSuccess) {
                            currentBsItems.add(newItem)
                            repository.saveTransaction(uid, tx.copy(assetItemId = newItem.id))
                        }
                    }
                }
            } finally {
                isReconciling = false
            }
        }
    }

    fun clearUserData() {
        userJob?.cancel()
        userJob = null
        currentUid = null
        _uiState.value = MainUiState()
    }

    override fun onCleared() {
        super.onCleared()
        clearUserData()
    }

    private fun processTransactions(rawTxs: List<TransactionItem>): Pair<AccountSummary, List<TransactionItem>> {
        val sortedAsc = rawTxs.sortedWith(compareBy({ it.timestamp }, { it.id }))
        val accountBalances = mutableMapOf<String, Double>()

        val withRunningBalances = sortedAsc.map { tx ->
            val acc = tx.account.trim()
            val currentAccBal = accountBalances.getOrDefault(acc, 0.0)
            val isCredit = tx.isCredit

            val newAccBal = if (isCredit) {
                currentAccBal + tx.amount
            } else {
                currentAccBal - tx.amount
            }
            accountBalances[acc] = newAccBal

            var cashAtTime = 0.0
            var bankAtTime = 0.0
            var creditCardDueAtTime = 0.0

            for ((a, bal) in accountBalances) {
                when {
                    a.equals("Cash", ignoreCase = true) -> cashAtTime += bal
                    a.equals("Bank", ignoreCase = true) -> bankAtTime += bal
                    a.contains("Credit", ignoreCase = true) -> creditCardDueAtTime += -bal
                }
            }

            // Total balance at this transaction point in time: (cash + bank - credit)
            val totalBalanceAtTime = cashAtTime + bankAtTime - creditCardDueAtTime
            tx.copy(runningBalance = totalBalanceAtTime)
        }

        var cash = 0.0
        var bank = 0.0
        var creditCardDue = 0.0

        for ((acc, bal) in accountBalances) {
            when {
                acc.equals("Cash", ignoreCase = true) -> cash += bal
                acc.equals("Bank", ignoreCase = true) -> bank += bal
                acc.contains("Credit", ignoreCase = true) -> {
                    creditCardDue += -bal
                }
            }
        }

        val total = cash + bank - creditCardDue
        val summary = AccountSummary(
            cashBalance = cash,
            bankBalance = bank,
            creditCardDue = creditCardDue,
            totalBalance = total
        )

        return Pair(summary, withRunningBalances.reversed())
    }

    private fun processBalanceSheet(items: List<BalanceSheetItem>, accountSummary: AccountSummary): BalanceSheetSummary {
        val directAssets = items.filter { it.itemType == BalanceSheetItemType.ASSET }.sumOf { it.amount }
        val directLiabilities = items.filter { it.itemType == BalanceSheetItemType.LIABILITY }.sumOf { it.amount }

        val totalAssets = directAssets + accountSummary.cashBalance + accountSummary.bankBalance
        val totalLiabilities = directLiabilities + accountSummary.creditCardDue
        val netWorth = totalAssets - totalLiabilities

        return BalanceSheetSummary(
            totalAssets = totalAssets,
            totalLiabilities = totalLiabilities,
            netWorth = netWorth
        )
    }

    private fun calculateDailyNetWorth(
        bsItems: List<BalanceSheetItem>,
        txs: List<TransactionItem>
    ): List<DailyNetWorthPoint> {
        val allDates = mutableSetOf<String>()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = dateFormat.format(Date())

        bsItems.forEach { if (it.effectiveDate.length >= 10) allDates.add(it.effectiveDate.take(10)) }
        txs.forEach { if (it.timestamp.length >= 10) allDates.add(it.timestamp.take(10)) }
        allDates.add(todayStr)

        val sortedDates = allDates.filter { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }.sorted()
        if (sortedDates.isEmpty()) return emptyList()

        return sortedDates.takeLast(14).map { dateStr ->
            val activeAssets = bsItems
                .filter { it.itemType == BalanceSheetItemType.ASSET && it.effectiveDate.take(10) <= dateStr }
                .sumOf { it.amount }

            val activeLiabilities = bsItems
                .filter { it.itemType == BalanceSheetItemType.LIABILITY && it.effectiveDate.take(10) <= dateStr }
                .sumOf { it.amount }

            val txsUpToDate = txs.filter { it.timestamp.take(10) <= dateStr }
            val (accSummary, _) = processTransactions(txsUpToDate)

            val dayAssets = activeAssets + accSummary.cashBalance + accSummary.bankBalance
            val dayLiabilities = activeLiabilities + accSummary.creditCardDue
            val dayNetWorth = dayAssets - dayLiabilities

            DailyNetWorthPoint(
                date = dateStr,
                assets = dayAssets,
                liabilities = dayLiabilities,
                netWorth = dayNetWorth
            )
        }
    }

    // --- Action Handlers ---

    private fun checkCanPerformMutation(): Boolean {
        if (!_uiState.value.isNetworkOnline) {
            _uiState.value = _uiState.value.copy(
                actionError = "You are offline. Please connect to the internet to perform actions."
            )
            return false
        }
        return true
    }

    fun saveTask(task: TaskItem) {
        if (!checkCanPerformMutation()) return
        val uid = currentUid ?: return
        viewModelScope.launch {
            val result = repository.saveTask(uid, task)
            if (result.isSuccess) {
                TaskReminderScheduler.scheduleReminder(getApplication(), task)
            }
            handleMutationResult(result, "Task saved successfully")
        }
    }

    fun deleteTask(taskId: String) {
        if (!checkCanPerformMutation()) return
        val uid = currentUid ?: return
        viewModelScope.launch {
            val result = repository.deleteTask(uid, taskId)
            if (result.isSuccess) {
                TaskReminderScheduler.cancelReminder(getApplication(), taskId)
            }
            handleMutationResult(result, "Task deleted successfully")
        }
    }

    fun toggleTaskComplete(task: TaskItem) {
        val isNowCompleted = !task.completed
        val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date())

        if (!task.completed && task.recurrence != com.lilarai.daybook.data.model.TaskRecurrence.NONE) {
            val nextScheduled = task.getNextRecurrenceScheduled()
            saveTask(task.copy(scheduled = nextScheduled, completed = false, completedAt = null))
        } else {
            saveTask(
                task.copy(
                    completed = isNowCompleted,
                    completedAt = if (isNowCompleted) nowStr else null
                )
            )
        }
    }

    fun saveTransaction(tx: TransactionItem) {
        if (!checkCanPerformMutation()) return
        val uid = currentUid ?: return
        viewModelScope.launch {
            val result = repository.saveTransaction(uid, tx)
            handleMutationResult(result, "Transaction saved successfully")
        }
    }

    fun deleteTransaction(txId: String) {
        if (!checkCanPerformMutation()) return
        val uid = currentUid ?: return
        viewModelScope.launch {
            val tx = _uiState.value.transactions.find { it.id == txId }
            val transferId = tx?.transferId
            val idsToDelete = if (!transferId.isNullOrBlank()) {
                val paired = _uiState.value.transactions.filter { it.transferId == transferId }.map { it.id }
                if (paired.isNotEmpty()) paired else listOf(txId)
            } else {
                listOf(txId)
            }
            val result = repository.deleteTransactionsAtomically(uid, idsToDelete)
            handleMutationResult(result, "Transaction deleted successfully")
        }
    }

    fun saveBalanceSheetItem(item: BalanceSheetItem) {
        if (!checkCanPerformMutation()) return
        val uid = currentUid ?: return
        viewModelScope.launch {
            val result = repository.saveBalanceSheetItem(uid, item)
            handleMutationResult(result, "Item saved successfully")
        }
    }

    fun deleteBalanceSheetItem(itemId: String) {
        if (!checkCanPerformMutation()) return
        val uid = currentUid ?: return
        viewModelScope.launch {
            val result = repository.deleteBalanceSheetItem(uid, itemId)
            handleMutationResult(result, "Item deleted successfully")
        }
    }

    fun transferBetweenAccounts(
        fromAccount: String,
        toAccount: String,
        amount: Double,
        particulars: String,
        date: String
    ) {
        if (!checkCanPerformMutation()) return
        val uid = currentUid ?: return
        viewModelScope.launch {
            val matchingItem = _uiState.value.balanceSheetItems.find {
                it.particulars.trim().equals(toAccount.trim(), ignoreCase = true)
            }
            val balanceSheetUpdate = if (matchingItem != null) {
                if (matchingItem.itemType == BalanceSheetItemType.ASSET) {
                    matchingItem.copy(amount = matchingItem.amount + amount)
                } else {
                    matchingItem.copy(amount = max(0.0, matchingItem.amount - amount))
                }
            } else if (!toAccount.equals("Bank", ignoreCase = true) &&
                !toAccount.equals("Cash", ignoreCase = true) &&
                !toAccount.contains("Credit", ignoreCase = true)
            ) {
                BalanceSheetItem(
                    id = UUID.randomUUID().toString(),
                    itemType = BalanceSheetItemType.ASSET,
                    particulars = toAccount.trim(),
                    amount = amount,
                    effectiveDate = if (date.length >= 10) date.take(10) else SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                )
            } else {
                null
            }

            val result = repository.transferBetweenAccountsAtomically(
                uid = uid,
                fromAccount = fromAccount,
                toAccount = toAccount,
                amount = amount,
                particulars = particulars,
                date = date,
                balanceSheetItemUpdate = balanceSheetUpdate
            )
            handleMutationResult(result, "Transfer completed successfully")
        }
    }

    fun redeemAsset(
        asset: BalanceSheetItem,
        redeemAmount: Double,
        destinationAccount: String,
        date: String
    ) {
        if (!checkCanPerformMutation()) return
        val uid = currentUid ?: return
        viewModelScope.launch {
            val result = repository.redeemAssetAtomically(
                uid = uid,
                asset = asset,
                redeemAmount = redeemAmount,
                destinationAccount = destinationAccount,
                date = date
            )
            handleMutationResult(result, "Asset redeemed successfully")
        }
    }

    private fun handleMutationResult(result: Result<Unit>, successMessage: String) {
        result.fold(
            onSuccess = {
                _uiState.value = _uiState.value.copy(actionSuccess = successMessage, actionError = null)
            },
            onFailure = { ex ->
                _uiState.value = _uiState.value.copy(
                    actionError = ex.localizedMessage ?: "Operation failed",
                    actionSuccess = null
                )
            }
        )
    }

    fun clearActionMessages() {
        _uiState.value = _uiState.value.copy(actionError = null, actionSuccess = null)
    }
}
