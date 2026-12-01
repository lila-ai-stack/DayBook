package com.lilarai.daybook.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PriceCheck
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lilarai.daybook.data.model.TransactionItem
import com.lilarai.daybook.data.model.TransactionType
import com.lilarai.daybook.ui.AccountSummary
import com.lilarai.daybook.ui.components.DayBookDateTimePickerField
import com.lilarai.daybook.ui.components.DayBookFormDialog
import com.lilarai.daybook.ui.components.DayBookFormField
import com.lilarai.daybook.util.AmountFormatter
import com.lilarai.daybook.util.BiometricAuthHelper
import com.lilarai.daybook.util.BudgetAlertHelper
import com.lilarai.daybook.util.ReportExporter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

private data class BudgetCategoryDef(
    val id: String,
    val name: String,
    val icon: ImageVector = Icons.Default.Category,
    val color: Color = Color(0xFF0C72EC),
    val keywords: List<String> = emptyList(),
    val defaultLimit: Double = 0.0,
    val isCustom: Boolean = true
)

private enum class DateFilterType(val displayName: String) {
    TODAY("Today"),
    ALL("All Time"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    LAST_30_DAYS("Last 30 Days"),
    CUSTOM("Custom Range")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    summary: AccountSummary,
    transactions: List<TransactionItem>,
    balanceSheetItems: List<com.lilarai.daybook.data.model.BalanceSheetItem> = emptyList(),
    isLoading: Boolean,
    isOfflineMode: Boolean,
    onSaveTransaction: (TransactionItem) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onTransfer: (fromAcc: String, toAcc: String, amount: Double, particulars: String, date: String, category: String?) -> Unit
) {
    val context = LocalContext.current
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionItem?>(null) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchField by remember { mutableStateOf(false) }
    var previewReceiptUri by remember { mutableStateOf<String?>(null) }

    var selectedDateFilter by remember { mutableStateOf(DateFilterType.TODAY) }
    var customStartDate by remember { mutableStateOf("") }
    var customEndDate by remember { mutableStateOf("") }

    var isBiometricLockEnabled by remember {
        mutableStateOf(BiometricAuthHelper.isBiometricLockEnabled(context))
    }

    val startDatePicker = remember(context) {
        val cal = Calendar.getInstance()
        DatePickerDialog(context, { _, y, m, d ->
            val calSelected = Calendar.getInstance().apply { set(y, m, d) }
            customStartDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calSelected.time)
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
    }

    val endDatePicker = remember(context) {
        val cal = Calendar.getInstance()
        DatePickerDialog(context, { _, y, m, d ->
            val calSelected = Calendar.getInstance().apply { set(y, m, d) }
            customEndDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calSelected.time)
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
    }

    val prefs = remember(context) { context.getSharedPreferences("budget_user_categories_prefs_v3", Context.MODE_PRIVATE) }

    val categoryList = remember {
        mutableStateListOf<BudgetCategoryDef>().apply {
            val catIds = prefs.getStringSet("cat_ids", emptySet()) ?: emptySet()
            for (catId in catIds) {
                val name = prefs.getString("cat_name_$catId", "") ?: ""
                val limit = prefs.getFloat("cat_limit_$catId", 0f).toDouble()
                if (name.isNotBlank()) {
                    add(BudgetCategoryDef(catId, name, Icons.Default.Category, Color(0xFF0C72EC), listOf(name.lowercase(Locale.ROOT)), limit, isCustom = true))
                }
            }
        }
    }

    val categoryLimits = remember {
        mutableStateMapOf<String, Double>().apply {
            categoryList.forEach { cat ->
                val saved = prefs.getFloat("cat_limit_${cat.id}", cat.defaultLimit.toFloat()).toDouble()
                put(cat.id, saved)
            }
        }
    }

    var editingCategory by remember { mutableStateOf<BudgetCategoryDef?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<BudgetCategoryDef?>(null) }

    val filteredTransactions = remember(transactions, searchQuery, selectedDateFilter, customStartDate, customEndDate) {
        val cal = Calendar.getInstance()

        val dateFiltered = when (selectedDateFilter) {
            DateFilterType.TODAY -> {
                val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                transactions.filter { it.timestamp.take(10) == todayStr }
            }
            DateFilterType.ALL -> transactions
            DateFilterType.THIS_WEEK -> {
                cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                val weekStartStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                transactions.filter { it.timestamp.take(10) >= weekStartStr }
            }
            DateFilterType.THIS_MONTH -> {
                val monthStr = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
                transactions.filter { it.timestamp.startsWith(monthStr) }
            }
            DateFilterType.LAST_30_DAYS -> {
                cal.add(Calendar.DAY_OF_YEAR, -30)
                val date30Ago = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                transactions.filter { it.timestamp.take(10) >= date30Ago }
            }
            DateFilterType.CUSTOM -> {
                if (customStartDate.isBlank() || customEndDate.isBlank()) transactions
                else transactions.filter {
                    val d = it.timestamp.take(10)
                    d >= customStartDate && d <= customEndDate
                }
            }
        }

        if (searchQuery.isBlank()) dateFiltered
        else dateFiltered.filter {
            it.particulars.contains(searchQuery, ignoreCase = true) ||
                    it.account.contains(searchQuery, ignoreCase = true) ||
                    (it.category?.contains(searchQuery, ignoreCase = true) == true)
        }
    }

    Scaffold(
        containerColor = Color.Transparent
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            // Sub-Tab Switcher Bar: Cash Book vs Budgeting
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE2E8F0))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selectedSubTab == 0) Color.White else Color.Transparent)
                        .clickable { selectedSubTab = 0 }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = if (selectedSubTab == 0) Color(0xFF0C72EC) else Color(0xFF64748B),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Cash Book",
                            fontSize = 13.sp,
                            fontWeight = if (selectedSubTab == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedSubTab == 0) Color(0xFF0A192F) else Color(0xFF64748B)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selectedSubTab == 1) Color.White else Color.Transparent)
                        .clickable { selectedSubTab = 1 }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Savings,
                            contentDescription = null,
                            tint = if (selectedSubTab == 1) Color(0xFF0C72EC) else Color(0xFF64748B),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Budgeting",
                            fontSize = 13.sp,
                            fontWeight = if (selectedSubTab == 1) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedSubTab == 1) Color(0xFF0A192F) else Color(0xFF64748B)
                        )
                    }
                }
            }

            when (selectedSubTab) {
                0 -> {
                    // SUB-TAB 0: CASH BOOK INTERFACE
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Total balance",
                                        fontSize = 11.sp,
                                        color = Color(0xFF616161),
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = AmountFormatter.formatCurrency(summary.totalBalance),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (summary.totalBalance < 0) Color(0xFFE53935) else Color(0xFF0A192F)
                                    )
                                }

                                if (!isOfflineMode) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val blueGradient = Brush.horizontalGradient(
                                            listOf(Color(0xFF0052D4), Color(0xFF0C72EC))
                                        )
                                        Button(
                                            onClick = {
                                                editingTx = null
                                                showAddDialog = true
                                            },
                                            modifier = Modifier
                                                .height(30.dp)
                                                .background(blueGradient, RoundedCornerShape(15.dp)),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            shape = RoundedCornerShape(15.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("New", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }

                                        OutlinedButton(
                                            onClick = { showTransferDialog = true },
                                            modifier = Modifier.height(30.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            shape = RoundedCornerShape(15.dp),
                                            border = ButtonDefaults.outlinedButtonBorder.copy(
                                                brush = Brush.horizontalGradient(listOf(Color(0xFF0C72EC), Color(0xFF0C72EC)))
                                            ),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF0C72EC))
                                        ) {
                                            Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = Color(0xFF0C72EC), modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Transfer", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0C72EC))
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.8.dp)
                                    .background(Color(0xFFEFEFEF))
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF2E7D32))
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Cash: ", fontSize = 11.sp, color = Color(0xFF616161))
                                    Text(
                                        AmountFormatter.formatCurrency(summary.cashBalance),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32)
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF1565C0))
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Bank: ", fontSize = 11.sp, color = Color(0xFF616161))
                                    Text(
                                        AmountFormatter.formatCurrency(summary.bankBalance),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1565C0)
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFC62828))
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("CC: ", fontSize = 11.sp, color = Color(0xFF616161))
                                    Text(
                                        AmountFormatter.formatCurrency(summary.creditCardDue),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFC62828)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Transactions (${filteredTransactions.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0A192F)
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { ReportExporter.exportTransactionsCsv(context, filteredTransactions) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.FileDownload,
                                    contentDescription = "Export CSV",
                                    tint = Color(0xFF0C72EC),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = { showSearchField = !showSearchField },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = Color(0xFF616161),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Date Filter Chips Row
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(DateFilterType.entries) { filter ->
                            val isSelected = filter == selectedDateFilter
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) Color(0xFF0C72EC) else Color.White)
                                    .border(1.dp, if (isSelected) Color(0xFF0C72EC) else Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedDateFilter = filter
                                        if (filter == DateFilterType.CUSTOM) {
                                            startDatePicker.show()
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (filter == DateFilterType.CUSTOM && customStartDate.isNotBlank() && customEndDate.isNotBlank()) {
                                        "$customStartDate to $customEndDate"
                                    } else filter.displayName,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else Color(0xFF475569)
                                )
                            }
                        }
                    }

                    if (selectedDateFilter == DateFilterType.CUSTOM && customStartDate.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Range: $customStartDate to ${if (customEndDate.isBlank()) "Select end date" else customEndDate}",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = "Set End Date",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0C72EC),
                                modifier = Modifier.clickable { endDatePicker.show() }
                            )
                        }
                    }

                    if (showSearchField) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search particulars or category...",
                                            fontSize = 13.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                    androidx.compose.foundation.text.BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = androidx.compose.ui.text.TextStyle(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFF0F172A)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Clear,
                                            contentDescription = "Clear",
                                            tint = Color(0xFF94A3B8),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFE8F0FE), RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Particulars / Category",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0A192F),
                                    modifier = Modifier.weight(2.0f)
                                )
                                Text(
                                    text = "Debit / Credit",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0A192F),
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1.2f)
                                )
                                Text(
                                    text = "Balance",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0A192F),
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1.2f)
                                )
                            }

                            Box(modifier = Modifier.fillMaxSize()) {
                                when {
                                    isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center).padding(20.dp))
                                    filteredTransactions.isEmpty() -> {
                                        Text(
                                            text = if (selectedDateFilter == DateFilterType.TODAY && searchQuery.isBlank() && transactions.isNotEmpty()) {
                                                "No transactions recorded for today."
                                            } else {
                                                "No transactions recorded."
                                            },
                                            fontSize = 13.sp,
                                            color = Color(0xFF757575),
                                            modifier = Modifier.align(Alignment.Center).padding(24.dp)
                                        )
                                    }
                                    else -> {
                                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                                            items(filteredTransactions, key = { it.id }) { tx ->
                                                TransactionRowItem(
                                                    transaction = tx,
                                                    isOfflineMode = isOfflineMode,
                                                    onEdit = {
                                                        editingTx = tx
                                                        showAddDialog = true
                                                    },
                                                    onDelete = { onDeleteTransaction(tx.id) },
                                                    onPreviewReceipt = { uri -> previewReceiptUri = uri }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // SUB-TAB 1: BUDGETING INTERFACE, FINANCIAL HEALTH & BIOMETRIC LOCK SETTING
                    val currentMonthStr = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }
                    val currentMonthExpenses = remember(transactions, currentMonthStr) {
                        transactions.filter { !it.isCredit && it.timestamp.startsWith(currentMonthStr) }
                    }
                    val currentMonthIncome = remember(transactions, currentMonthStr) {
                        transactions.filter { it.isCredit && it.timestamp.startsWith(currentMonthStr) }.sumOf { it.amount }
                    }

                    val totalBudget = remember(categoryLimits.values) { categoryLimits.values.sum() }
                    val totalSpent = remember(currentMonthExpenses) { currentMonthExpenses.sumOf { it.amount } }
                    val remainingTotal = totalBudget - totalSpent
                    val overallProgress = if (totalBudget > 0) (totalSpent / totalBudget).toFloat().coerceIn(0f, 1f) else 0f

                    val savingsRate = if (currentMonthIncome > 0) {
                        ((currentMonthIncome - totalSpent) / currentMonthIncome * 100.0).coerceIn(-100.0, 100.0)
                    } else 0.0

                    val healthScore = remember(currentMonthIncome, totalSpent, totalBudget, summary.totalBalance) {
                        var score = 0
                        if (currentMonthIncome > 0) {
                            val sr = (currentMonthIncome - totalSpent) / currentMonthIncome
                            when {
                                sr >= 0.30 -> score += 40
                                sr >= 0.15 -> score += 30
                                sr > 0.0 -> score += 20
                                else -> score += 5
                            }
                        } else {
                            score += 20
                        }

                        if (totalBudget > 0) {
                            val ratio = totalSpent / totalBudget
                            when {
                                ratio <= 0.85 -> score += 30
                                ratio <= 1.0 -> score += 20
                                ratio <= 1.15 -> score += 10
                                else -> score += 0
                            }
                        } else {
                            score += 20
                        }

                        if (summary.totalBalance > 0) score += 30 else score += 10
                        score.coerceIn(0, 100)
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        // Monthly Budget Overview Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Monthly Expense Budget",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0A192F)
                                        )
                                        Text(
                                            text = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()),
                                            fontSize = 11.sp,
                                            color = Color(0xFF64748B)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                when {
                                                    overallProgress >= 0.95f -> Color(0xFFFEF2F2)
                                                    overallProgress >= 0.75f -> Color(0xFFFFFBEB)
                                                    else -> Color(0xFFECFDF5)
                                                }
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${(overallProgress * 100).toInt()}% Used",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                overallProgress >= 0.95f -> Color(0xFFDC2626)
                                                overallProgress >= 0.75f -> Color(0xFFD97706)
                                                else -> Color(0xFF059669)
                                            }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Total Budget", fontSize = 10.sp, color = Color(0xFF64748B))
                                        Text(
                                            AmountFormatter.formatCurrency(totalBudget),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A)
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Total Spent", fontSize = 10.sp, color = Color(0xFF64748B))
                                        Text(
                                            AmountFormatter.formatCurrency(totalSpent),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFE53935)
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Remaining", fontSize = 10.sp, color = Color(0xFF64748B))
                                        Text(
                                            AmountFormatter.formatCurrency(remainingTotal),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (remainingTotal < 0) Color(0xFFDC2626) else Color(0xFF059669)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                LinearProgressIndicator(
                                    progress = { overallProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = when {
                                        overallProgress >= 0.95f -> Color(0xFFEF4444)
                                        overallProgress >= 0.75f -> Color(0xFFF59E0B)
                                        else -> Color(0xFF10B981)
                                    },
                                    trackColor = Color(0xFFE2E8F0)
                                )
                            }
                        }

                        // Financial Health Score & Savings Rate Card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Financial Health & Savings Rate",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Monthly Savings: ${String.format(Locale.US, "%.1f", savingsRate)}%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (savingsRate >= 15.0) Color(0xFF059669) else Color(0xFFDC2626)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                healthScore >= 80 -> Color(0xFFDCFCE7)
                                                healthScore >= 60 -> Color(0xFFFEF3C7)
                                                else -> Color(0xFFFEE2E2)
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Health Score: $healthScore / 100",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            healthScore >= 80 -> Color(0xFF166534)
                                            healthScore >= 60 -> Color(0xFF92400E)
                                            else -> Color(0xFF991B1B)
                                        }
                                    )
                                }
                            }
                        }



                        Spacer(modifier = Modifier.height(6.dp))

                        // Category Budgets Header + Buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Category Budgets (${categoryList.size})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A192F)
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val catList = categoryList.map { cat ->
                                            val limit = categoryLimits[cat.id] ?: cat.defaultLimit
                                            val spent = calculateCategorySpent(cat, currentMonthExpenses)
                                            Pair(cat.name, Pair(limit, spent))
                                        }
                                        ReportExporter.exportBudgetSummaryCsv(context, currentMonthStr, totalBudget, totalSpent, catList)
                                    },
                                    modifier = Modifier.height(28.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color(0xFF0C72EC))
                                ) {
                                    Icon(Icons.Default.FileDownload, contentDescription = "Export Report", tint = Color(0xFF0C72EC), modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Export", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0C72EC))
                                }

                                Button(
                                    onClick = { showAddCategoryDialog = true },
                                    modifier = Modifier.height(28.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0C72EC))
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add Category", tint = Color.White, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("+ Category", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Category Budgets List / Empty State
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            if (categoryList.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.Category,
                                        contentDescription = null,
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "No budget categories created",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Tap '+ Category' above to create your first budget category and set its limit",
                                        fontSize = 12.sp,
                                        color = Color(0xFF64748B),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = { showAddCategoryDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0C72EC)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Create Category", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    items(categoryList, key = { it.id }) { cat ->
                                        val limit = categoryLimits[cat.id] ?: cat.defaultLimit
                                        val spent = calculateCategorySpent(cat, currentMonthExpenses)
                                        val catProgress = if (limit > 0) (spent / limit).toFloat().coerceIn(0f, 1f) else 0f
                                        val catRemaining = limit - spent

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(cat.color.copy(alpha = 0.12f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = cat.icon,
                                                            contentDescription = null,
                                                            tint = cat.color,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Column {
                                                        Text(
                                                            text = cat.name,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF0F172A)
                                                        )
                                                        Text(
                                                            text = "Spent ${AmountFormatter.formatCurrency(spent)} of ${AmountFormatter.formatCurrency(limit)}",
                                                            fontSize = 10.sp,
                                                            color = Color(0xFF64748B)
                                                        )
                                                    }
                                                }

                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Column(horizontalAlignment = Alignment.End) {
                                                        Text(
                                                            text = if (catRemaining < 0) "Over budget" else "Left",
                                                            fontSize = 9.sp,
                                                            color = Color(0xFF64748B)
                                                        )
                                                        Text(
                                                            text = AmountFormatter.formatCurrency(kotlin.math.abs(catRemaining)),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (catRemaining < 0) Color(0xFFDC2626) else Color(0xFF059669)
                                                        )
                                                    }

                                                    IconButton(
                                                        onClick = { editingCategory = cat },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Edit,
                                                            contentDescription = "Edit Category",
                                                            tint = Color(0xFF64748B),
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }

                                                    IconButton(
                                                        onClick = { categoryToDelete = cat },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Delete,
                                                            contentDescription = "Delete Category",
                                                            tint = Color(0xFFEF4444),
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(6.dp))

                                            LinearProgressIndicator(
                                                progress = { catProgress },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                                color = when {
                                                    catProgress >= 0.95f -> Color(0xFFEF4444)
                                                    catProgress >= 0.75f -> Color(0xFFF59E0B)
                                                    else -> cat.color
                                                },
                                                trackColor = Color(0xFFF1F5F9)
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(0.6.dp)
                                                .background(Color(0xFFF1F5F9))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add/Edit Transaction Dialog
        if (showAddDialog) {
            TransactionEditDialog(
                transaction = editingTx,
                isOfflineMode = isOfflineMode,
                categories = categoryList,
                balanceSheetItems = balanceSheetItems,
                onDismiss = { showAddDialog = false },
                onSave = { tx ->
                    if (!tx.isCredit && !tx.category.isNullOrBlank()) {
                        val catDef = categoryList.find { it.name.equals(tx.category, ignoreCase = true) }
                        if (catDef != null) {
                            val limit = categoryLimits[catDef.id] ?: catDef.defaultLimit
                            val currentMonthStr = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
                            val currentMonthExpenses = transactions.filter { !it.isCredit && it.timestamp.startsWith(currentMonthStr) }
                            val spent = calculateCategorySpent(catDef, currentMonthExpenses) + tx.amount
                            BudgetAlertHelper.checkAndTriggerBudgetAlerts(context, catDef.name, limit, spent)
                        }
                    }
                    onSaveTransaction(tx)
                    showAddDialog = false
                }
            )
        }

        // Account Transfer Dialog
        if (showTransferDialog) {
            AccountTransferDialog(
                categories = categoryList,
                balanceSheetItems = balanceSheetItems,
                onDismiss = { showTransferDialog = false },
                onTransfer = { fromAcc, toAcc, amount, particulars, date, category ->
                    if (!category.isNullOrBlank()) {
                        val catDef = categoryList.find { it.name.equals(category, ignoreCase = true) }
                        if (catDef != null) {
                            val limit = categoryLimits[catDef.id] ?: catDef.defaultLimit
                            val currentMonthStr = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
                            val currentMonthExpenses = transactions.filter { !it.isCredit && it.timestamp.startsWith(currentMonthStr) }
                            val spent = calculateCategorySpent(catDef, currentMonthExpenses) + amount
                            BudgetAlertHelper.checkAndTriggerBudgetAlerts(context, catDef.name, limit, spent)
                        }
                    }
                    onTransfer(fromAcc, toAcc, amount, particulars, date, category)
                    showTransferDialog = false
                }
            )
        }

        // Add Custom Category Dialog
        if (showAddCategoryDialog) {
            AddCategoryDialog(
                onDismiss = { showAddCategoryDialog = false },
                onSaveCategory = { catName, limit ->
                    val catId = "cat_${UUID.randomUUID().toString().take(8)}"
                    val newCat = BudgetCategoryDef(catId, catName, Icons.Default.Category, Color(0xFF0C72EC), listOf(catName.lowercase(Locale.ROOT)), limit, isCustom = true)
                    categoryList.add(newCat)
                    categoryLimits[catId] = limit

                    val catIds = (prefs.getStringSet("cat_ids", emptySet()) ?: emptySet()).toMutableSet()
                    catIds.add(catId)
                    prefs.edit()
                        .putStringSet("cat_ids", catIds)
                        .putString("cat_name_$catId", catName)
                        .putFloat("cat_limit_$catId", limit.toFloat())
                        .apply()

                    showAddCategoryDialog = false
                }
            )
        }

        // Edit Category Budget Dialog
        editingCategory?.let { cat ->
            EditCategoryDialog(
                category = cat,
                currentLimit = categoryLimits[cat.id] ?: cat.defaultLimit,
                onDismiss = { editingCategory = null },
                onSave = { newName, newLimit ->
                    val updatedCat = cat.copy(name = newName)
                    val idx = categoryList.indexOfFirst { it.id == cat.id }
                    if (idx >= 0) {
                        categoryList[idx] = updatedCat
                    }
                    categoryLimits[cat.id] = newLimit

                    prefs.edit()
                        .putString("cat_name_${cat.id}", newName)
                        .putFloat("cat_limit_${cat.id}", newLimit.toFloat())
                        .apply()

                    editingCategory = null
                }
            )
        }

        // Delete Category Dialog
        categoryToDelete?.let { cat ->
            AlertDialog(
                onDismissRequest = { categoryToDelete = null },
                title = { Text("Delete Category?") },
                text = { Text("Are you sure you want to delete category \"${cat.name}\"?") },
                confirmButton = {
                    TextButton(onClick = {
                        categoryList.remove(cat)
                        categoryLimits.remove(cat.id)
                        val catIds = (prefs.getStringSet("cat_ids", emptySet()) ?: emptySet()).toMutableSet()
                        catIds.remove(cat.id)
                        prefs.edit()
                            .putStringSet("cat_ids", catIds)
                            .remove("cat_name_${cat.id}")
                            .remove("cat_limit_${cat.id}")
                            .apply()
                        categoryToDelete = null
                    }) { Text("Delete", color = Color.Red, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { categoryToDelete = null }) { Text("Cancel") }
                }
            )
        }

        // Preview Receipt Dialog
        previewReceiptUri?.let { uriStr ->
            AlertDialog(
                onDismissRequest = { previewReceiptUri = null },
                title = { Text("Receipt Preview", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = rememberBitmapFromUri(context, uriStr)
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = "Receipt Image",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text("Unable to load image", fontSize = 13.sp, color = Color(0xFF64748B))
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { previewReceiptUri = null }) { Text("Close") }
                }
            )
        }
    }
}

@Composable
private fun rememberBitmapFromUri(context: Context, uriString: String?): ImageBitmap? {
    if (uriString.isNullOrBlank()) return null
    return remember(uriString) {
        try {
            val uri = Uri.parse(uriString)
            val inputStream = context.contentResolver.openInputStream(uri)
            val bmp = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()
            bmp?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}

private fun calculateCategorySpent(
    cat: BudgetCategoryDef,
    monthExpenses: List<TransactionItem>
): Double {
    return monthExpenses.filter { tx ->
        if (!tx.category.isNullOrBlank()) {
            tx.category.equals(cat.name, ignoreCase = true)
        } else {
            tx.particulars.lowercase(Locale.ROOT).contains(cat.name.lowercase(Locale.ROOT))
        }
    }.sumOf { it.amount }
}

@Composable
private fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onSaveCategory: (String, Double) -> Unit
) {
    var categoryName by remember { mutableStateOf("") }
    var limitInput by remember { mutableStateOf("") }

    DayBookFormDialog(
        title = "Add Expense Category",
        subtitle = "Create a custom category for budgeting",
        icon = Icons.Default.Add,
        iconTint = Color(0xFF0C72EC),
        iconBgColor = Color(0xFFE8F0FE),
        confirmButtonText = "Create Category",
        confirmButtonColor = Color(0xFF0C72EC),
        isConfirmEnabled = categoryName.isNotBlank() && limitInput.toDoubleOrNull() != null && (limitInput.toDoubleOrNull() ?: 0.0) > 0,
        onDismiss = onDismiss,
        onConfirm = {
            val limit = limitInput.toDoubleOrNull() ?: 0.0
            if (categoryName.isNotBlank() && limit > 0) {
                onSaveCategory(categoryName.trim(), limit)
            }
        }
    ) {
        DayBookFormField(
            value = categoryName,
            onValueChange = { categoryName = it },
            label = "Category Name",
            placeholder = "e.g. Groceries, Subscriptions, Fitness",
            leadingIcon = Icons.Default.Category
        )

        DayBookFormField(
            value = limitInput,
            onValueChange = { limitInput = it },
            label = "Monthly Limit (Rs.)",
            placeholder = "e.g. 10000",
            leadingIcon = Icons.Default.Payments,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
    }
}

@Composable
private fun EditCategoryDialog(
    category: BudgetCategoryDef,
    currentLimit: Double,
    onDismiss: () -> Unit,
    onSave: (String, Double) -> Unit
) {
    var categoryName by remember { mutableStateOf(category.name) }
    var limitInput by remember { mutableStateOf(if (currentLimit > 0) currentLimit.toInt().toString() else "") }

    DayBookFormDialog(
        title = "Edit Category Budget",
        subtitle = "Update category name and monthly limit",
        icon = category.icon,
        iconTint = category.color,
        iconBgColor = category.color.copy(alpha = 0.12f),
        confirmButtonText = "Save Changes",
        confirmButtonColor = category.color,
        isConfirmEnabled = categoryName.isNotBlank() && limitInput.toDoubleOrNull() != null && (limitInput.toDoubleOrNull() ?: 0.0) >= 0,
        onDismiss = onDismiss,
        onConfirm = {
            val amount = limitInput.toDoubleOrNull() ?: 0.0
            if (categoryName.isNotBlank()) {
                onSave(categoryName.trim(), amount)
            }
        }
    ) {
        DayBookFormField(
            value = categoryName,
            onValueChange = { categoryName = it },
            label = "Category Name",
            placeholder = "e.g. Groceries",
            leadingIcon = Icons.Default.Category
        )

        DayBookFormField(
            value = limitInput,
            onValueChange = { limitInput = it },
            label = "Monthly Budget Limit (Rs.)",
            placeholder = "e.g. 15000",
            leadingIcon = Icons.Default.Payments,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
    }
}

@Composable
private fun TransactionRowItem(
    transaction: TransactionItem,
    isOfflineMode: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPreviewReceipt: (String) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(2.0f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = transaction.particulars,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A192F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (transaction.isRecurring) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.Default.Repeat,
                            contentDescription = "Recurring",
                            tint = Color(0xFF0C72EC),
                            modifier = Modifier.size(11.dp)
                        )
                    }

                    if (!transaction.receiptUri.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.Default.Image,
                            contentDescription = "Receipt Attached",
                            tint = Color(0xFF059669),
                            modifier = Modifier
                                .size(13.dp)
                                .clickable { onPreviewReceipt(transaction.receiptUri) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when {
                                    transaction.account.equals("Cash", ignoreCase = true) -> Color(0xFFE8F5E9)
                                    transaction.account.equals("Bank", ignoreCase = true) -> Color(0xFFE3F2FD)
                                    else -> Color(0xFFFFEBEE)
                                }
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = transaction.account,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                transaction.account.equals("Cash", ignoreCase = true) -> Color(0xFF2E7D32)
                                transaction.account.equals("Bank", ignoreCase = true) -> Color(0xFF1565C0)
                                else -> Color(0xFFC62828)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!transaction.category.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFF1F5F9))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = transaction.category,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF475569),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = transaction.timestamp.take(10),
                        fontSize = 10.sp,
                        color = Color(0xFF757575),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Text(
                text = if (transaction.isCredit) {
                    "+${AmountFormatter.formatCurrency(transaction.amount)}"
                } else {
                    "-${AmountFormatter.formatCurrency(transaction.amount)}"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (transaction.isCredit) Color(0xFF2E7D32) else Color(0xFFE53935),
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.2f)
            )

            Text(
                text = AmountFormatter.formatCurrency(transaction.runningBalance ?: 0.0),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF0A192F),
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.2f)
            )

            if (!isOfflineMode) {
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Options",
                            tint = Color(0xFF757575),
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit", fontSize = 12.sp) },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", fontSize = 12.sp, color = Color.Red) },
                            onClick = {
                                showMenu = false
                                showDeleteConfirm = true
                            }
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.6.dp)
                .background(Color(0xFFEEEEEE))
        )

        if (showDeleteConfirm) {
            val deleteMessage = when {
                transaction.transactionType == TransactionType.REDEMPTION ->
                    "Are you sure you want to delete this redemption of ${AmountFormatter.formatCurrency(transaction.amount)}? The redeemed asset balance will be restored."
                !transaction.transferId.isNullOrBlank() ->
                    "Are you sure you want to delete this transfer of ${AmountFormatter.formatCurrency(transaction.amount)}? Both sides of the transfer and any linked asset/liability balance change will be reversed."
                else ->
                    "Are you sure you want to delete this transaction of ${AmountFormatter.formatCurrency(transaction.amount)}?"
            }
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text("Delete Transaction?") },
                text = { Text(deleteMessage) },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }) { Text("Delete", color = Color.Red, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionEditDialog(
    transaction: TransactionItem?,
    isOfflineMode: Boolean,
    categories: List<BudgetCategoryDef>,
    balanceSheetItems: List<com.lilarai.daybook.data.model.BalanceSheetItem>,
    onDismiss: () -> Unit,
    onSave: (TransactionItem) -> Unit
) {
    var particulars by remember { mutableStateOf(transaction?.particulars ?: "") }
    var amountText by remember { mutableStateOf(transaction?.amount?.let { if (it == 0.0) "" else it.toString() } ?: "") }
    var isCredit by remember { mutableStateOf(transaction?.isCredit ?: false) }
    var account by remember { mutableStateOf(transaction?.account ?: "Cash") }
    var selectedCategory by remember {
        mutableStateOf(
            transaction?.category ?: categories.firstOrNull()?.name ?: ""
        )
    }
    var timestamp by remember {
        mutableStateOf(
            transaction?.timestamp ?: SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        )
    }

    var receiptUriString by remember { mutableStateOf(transaction?.receiptUri) }
    var isRecurring by remember { mutableStateOf(transaction?.isRecurring ?: false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            receiptUriString = it.toString()
        }
    }

    var expandedAccount by remember { mutableStateOf(false) }
    var expandedCategory by remember { mutableStateOf(false) }

    val isEditing = transaction != null
    val dialogTitle = if (isEditing) "Edit Transaction" else "Add New Transaction"

    val accountOptions = remember(balanceSheetItems) {
        val base = listOf("Cash", "Bank", "Credit Card")
        val extras = balanceSheetItems.map { it.particulars.trim() }.filter { it.isNotBlank() && !base.contains(it) }
        base + extras
    }

    DayBookFormDialog(
        title = dialogTitle,
        subtitle = "Enter transaction details, select category and account",
        icon = if (isEditing) Icons.Default.Edit else Icons.Default.Add,
        iconTint = Color(0xFF0C72EC),
        iconBgColor = Color(0xFFE8F0FE),
        confirmButtonText = if (isEditing) "Update" else "Save Transaction",
        confirmButtonColor = Color(0xFF0C72EC),
        isConfirmEnabled = particulars.isNotBlank() && amountText.toDoubleOrNull() != null && (amountText.toDoubleOrNull() ?: 0.0) > 0,
        onDismiss = onDismiss,
        onConfirm = {
            val amt = amountText.toDoubleOrNull() ?: 0.0
            if (particulars.isNotBlank() && amt > 0) {
                val updated = TransactionItem(
                    id = transaction?.id ?: UUID.randomUUID().toString(),
                    timestamp = timestamp.trim(),
                    account = account,
                    particulars = particulars.trim(),
                    transactionType = if (isCredit) TransactionType.INCOME else TransactionType.EXPENSE,
                    amount = amt,
                    category = if (!isCredit && selectedCategory.isNotBlank()) selectedCategory.trim() else null,
                    transferId = transaction?.transferId,
                    assetItemId = transaction?.assetItemId,
                    liabilityItemId = transaction?.liabilityItemId,
                    receiptUri = receiptUriString,
                    isRecurring = isRecurring,
                    recurringFrequency = if (isRecurring) "Monthly" else null
                )
                onSave(updated)
            }
        }
    ) {
        DayBookFormField(
            value = particulars,
            onValueChange = { particulars = it },
            label = "Particulars / Description",
            placeholder = "e.g. Dinner, Rent, Groceries, Client payment",
            leadingIcon = Icons.Default.ReceiptLong
        )

        DayBookFormField(
            value = amountText,
            onValueChange = { amountText = it },
            label = "Amount (Rs.)",
            placeholder = "0.00",
            leadingIcon = Icons.Default.Payments,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        // Type Selector: Debit (Expense/Outflow) vs Credit (Income/Inflow)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFF1F5F9))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (!isCredit) Color(0xFFEF4444) else Color.Transparent)
                    .clickable { isCredit = false }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Debit (Expense / Outflow)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (!isCredit) Color.White else Color(0xFF64748B)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isCredit) Color(0xFF10B981) else Color.Transparent)
                    .clickable { isCredit = true }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Credit (Income / Inflow)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCredit) Color.White else Color(0xFF64748B)
                )
            }
        }

        // Category Selector (Only for Expense/Debit)
        if (!isCredit) {
            if (categories.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = expandedCategory,
                    onExpandedChange = { expandedCategory = !expandedCategory }
                ) {
                    DayBookFormField(
                        value = if (selectedCategory.isNotBlank()) selectedCategory else "Select Category (Optional)",
                        onValueChange = {},
                        readOnly = true,
                        label = "Expense Category",
                        placeholder = "Select category",
                        leadingIcon = Icons.Default.Category,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCategory) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedCategory,
                        onDismissRequest = { expandedCategory = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name, fontSize = 13.sp) },
                                onClick = {
                                    selectedCategory = cat.name
                                    expandedCategory = false
                                }
                            )
                        }
                    }
                }
            } else {
                DayBookFormField(
                    value = selectedCategory,
                    onValueChange = { selectedCategory = it },
                    label = "Expense Category (Optional)",
                    placeholder = "e.g. Groceries, Rent (or add categories in Budgeting tab)",
                    leadingIcon = Icons.Default.Category
                )
            }
        }

        ExposedDropdownMenuBox(
            expanded = expandedAccount,
            onExpandedChange = { expandedAccount = !expandedAccount }
        ) {
            DayBookFormField(
                value = account,
                onValueChange = {},
                readOnly = true,
                label = "Account",
                placeholder = "Select account",
                leadingIcon = Icons.Default.AccountBalance,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedAccount) },
                modifier = Modifier.menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedAccount,
                onDismissRequest = { expandedAccount = false }
            ) {
                accountOptions.forEach { acc ->
                    DropdownMenuItem(
                        text = { Text(acc, fontSize = 13.sp) },
                        onClick = {
                            account = acc
                            expandedAccount = false
                        }
                    )
                }
            }
        }

        DayBookDateTimePickerField(
            value = timestamp,
            onValueChange = { timestamp = it },
            label = "Transaction Date & Time"
        )

        // Receipt Photo Attachment Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFF8FAFC))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                .clickable { imagePickerLauncher.launch("image/*") }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Image, contentDescription = null, tint = Color(0xFF0C72EC), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (!receiptUriString.isNullOrBlank()) "Receipt Photo Attached ✓" else "Attach Photo Receipt (Optional)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (!receiptUriString.isNullOrBlank()) Color(0xFF059669) else Color(0xFF64748B)
                )
            }
            if (!receiptUriString.isNullOrBlank()) {
                Text(
                    text = "Change",
                    fontSize = 11.sp,
                    color = Color(0xFF0C72EC),
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Recurring Transaction Checkbox
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFF8FAFC))
                .clickable { isRecurring = !isRecurring }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isRecurring,
                onCheckedChange = { isRecurring = it },
                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF0C72EC))
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text("Recurring Monthly Transaction", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                Text("e.g. Monthly Rent, Salary, Subscription", fontSize = 10.sp, color = Color(0xFF64748B))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountTransferDialog(
    categories: List<BudgetCategoryDef>,
    balanceSheetItems: List<com.lilarai.daybook.data.model.BalanceSheetItem>,
    onDismiss: () -> Unit,
    onTransfer: (fromAcc: String, toAcc: String, amount: Double, particulars: String, date: String, category: String?) -> Unit
) {
    var fromAccount by remember { mutableStateOf("Bank") }
    var toAccount by remember { mutableStateOf("Cash") }
    var amountText by remember { mutableStateOf("") }
    var particulars by remember { mutableStateOf("Account Transfer") }
    var selectedCategory by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())) }

    var expandedFrom by remember { mutableStateOf(false) }
    var expandedTo by remember { mutableStateOf(false) }
    var expandedCategory by remember { mutableStateOf(false) }

    val isDebitFromCashBook = fromAccount.equals("Bank", ignoreCase = true) ||
        fromAccount.equals("Cash", ignoreCase = true) ||
        fromAccount.contains("Credit", ignoreCase = true)

    val accountOptions = remember(balanceSheetItems) {
        val base = listOf("Cash", "Bank", "Credit Card")
        val extras = balanceSheetItems.map { it.particulars.trim() }.filter { it.isNotBlank() && !base.contains(it) }
        base + extras
    }

    DayBookFormDialog(
        title = "Transfer Between Accounts",
        subtitle = "Move money between Bank, Cash, Credit Card or Asset/Liability accounts",
        icon = Icons.Default.SwapHoriz,
        iconTint = Color(0xFF0C72EC),
        iconBgColor = Color(0xFFE8F0FE),
        confirmButtonText = "Execute Transfer",
        confirmButtonColor = Color(0xFF0C72EC),
        isConfirmEnabled = amountText.toDoubleOrNull() != null && (amountText.toDoubleOrNull() ?: 0.0) > 0 && fromAccount != toAccount,
        onDismiss = onDismiss,
        onConfirm = {
            val amt = amountText.toDoubleOrNull() ?: 0.0
            if (amt > 0 && fromAccount != toAccount) {
                val categoryToSave = if (isDebitFromCashBook && selectedCategory.isNotBlank()) {
                    selectedCategory.trim()
                } else {
                    null
                }
                onTransfer(fromAccount, toAccount, amt, particulars.trim(), date.trim(), categoryToSave)
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = expandedFrom,
                onExpandedChange = { expandedFrom = !expandedFrom },
                modifier = Modifier.weight(1f)
            ) {
                DayBookFormField(
                    value = fromAccount,
                    onValueChange = {},
                    readOnly = true,
                    label = "From Account",
                    placeholder = "Select source",
                    leadingIcon = Icons.Default.AccountBalance,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedFrom) },
                    modifier = Modifier.menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = expandedFrom,
                    onDismissRequest = { expandedFrom = false }
                ) {
                    accountOptions.forEach { acc ->
                        DropdownMenuItem(
                            text = { Text(acc, fontSize = 12.sp) },
                            onClick = {
                                fromAccount = acc
                                expandedFrom = false
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = expandedTo,
                onExpandedChange = { expandedTo = !expandedTo },
                modifier = Modifier.weight(1f)
            ) {
                DayBookFormField(
                    value = toAccount,
                    onValueChange = {},
                    readOnly = true,
                    label = "To Account",
                    placeholder = "Select destination",
                    leadingIcon = Icons.Default.AccountBalance,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedTo) },
                    modifier = Modifier.menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = expandedTo,
                    onDismissRequest = { expandedTo = false }
                ) {
                    accountOptions.forEach { acc ->
                        DropdownMenuItem(
                            text = { Text(acc, fontSize = 12.sp) },
                            onClick = {
                                toAccount = acc
                                expandedTo = false
                            }
                        )
                    }
                }
            }
        }

        DayBookFormField(
            value = amountText,
            onValueChange = { amountText = it },
            label = "Transfer Amount (Rs.)",
            placeholder = "0.00",
            leadingIcon = Icons.Default.Payments,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        if (isDebitFromCashBook) {
            if (categories.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = expandedCategory,
                    onExpandedChange = { expandedCategory = !expandedCategory }
                ) {
                    DayBookFormField(
                        value = if (selectedCategory.isNotBlank()) selectedCategory else "Select Expense Category (Optional)",
                        onValueChange = {},
                        readOnly = true,
                        label = "Expense Category (Budgeting)",
                        placeholder = "Select category",
                        leadingIcon = Icons.Default.Category,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCategory) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedCategory,
                        onDismissRequest = { expandedCategory = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("None (No Category)", fontSize = 13.sp, color = Color(0xFF64748B)) },
                            onClick = {
                                selectedCategory = ""
                                expandedCategory = false
                            }
                        )
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name, fontSize = 13.sp) },
                                onClick = {
                                    selectedCategory = cat.name
                                    expandedCategory = false
                                }
                            )
                        }
                    }
                }
            } else {
                DayBookFormField(
                    value = selectedCategory,
                    onValueChange = { selectedCategory = it },
                    label = "Expense Category (Optional)",
                    placeholder = "e.g. Investment, Loan EMI (or add in Budgeting tab)",
                    leadingIcon = Icons.Default.Category
                )
            }
        }

        DayBookFormField(
            value = particulars,
            onValueChange = { particulars = it },
            label = "Transfer Note / Particulars",
            placeholder = "e.g. ATM Cash Withdrawal / Debt Repayment",
            leadingIcon = Icons.Default.ReceiptLong
        )

        DayBookDateTimePickerField(
            value = date,
            onValueChange = { date = it },
            label = "Transfer Date & Time"
        )
    }
}
