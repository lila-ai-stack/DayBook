package com.lilarai.daybook.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.lilarai.daybook.data.model.BalanceSheetItem
import com.lilarai.daybook.data.model.TransactionItem
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    fun exportTransactionsCsv(context: Context, transactions: List<TransactionItem>) {
        val sb = StringBuilder()
        sb.append("Date & Time,Particulars,Account,Category,Type,Amount (Rs.),Running Balance (Rs.)\n")

        for (tx in transactions) {
            val dateStr = escapeCsv(tx.timestamp)
            val particulars = escapeCsv(tx.particulars)
            val account = escapeCsv(tx.account)
            val category = escapeCsv(tx.category ?: "")
            val type = if (tx.isCredit) "Credit" else "Debit"
            val amount = tx.amount
            val balance = tx.runningBalance ?: 0.0

            sb.append("$dateStr,$particulars,$account,$category,$type,$amount,$balance\n")
        }

        shareCsvFile(context, "DayBook_Transactions_${getTodayFilenameStr()}.csv", sb.toString(), "Export Cash Book Statement")
    }

    fun exportBudgetSummaryCsv(
        context: Context,
        monthStr: String,
        totalBudget: Double,
        totalSpent: Double,
        categoryBudgets: List<Pair<String, Pair<Double, Double>>>
    ) {
        val sb = StringBuilder()
        sb.append("DayBook Monthly Budget Report - $monthStr\n\n")
        sb.append("Summary Metric,Amount (Rs.)\n")
        sb.append("Total Monthly Budget,$totalBudget\n")
        sb.append("Total Spent,$totalSpent\n")
        sb.append("Remaining Budget,${totalBudget - totalSpent}\n\n")

        sb.append("Category Name,Budget Limit (Rs.),Spent (Rs.),Remaining (Rs.),Status\n")
        for ((catName, pair) in categoryBudgets) {
            val limit = pair.first
            val spent = pair.second
            val rem = limit - spent
            val status = when {
                spent > limit -> "Over Budget"
                spent >= limit * 0.8 -> "Warning (80%+ Used)"
                else -> "Within Budget"
            }
            sb.append("${escapeCsv(catName)},$limit,$spent,$rem,$status\n")
        }

        shareCsvFile(context, "DayBook_Budget_Report_${monthStr}.csv", sb.toString(), "Export Monthly Budget Report")
    }

    private fun shareCsvFile(context: Context, filename: String, csvContent: String, chooserTitle: String) {
        try {
            val cacheDir = File(context.cacheDir, "exports")
            if (!cacheDir.exists()) cacheDir.mkdirs()

            val file = File(cacheDir, filename)
            file.writeText(csvContent)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {}
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun getTodayFilenameStr(): String {
        return SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    }
}
