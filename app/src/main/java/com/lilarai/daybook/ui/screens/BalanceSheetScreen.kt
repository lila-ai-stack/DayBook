package com.lilarai.daybook.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PriceCheck
import com.lilarai.daybook.ui.components.DayBookDatePickerField
import com.lilarai.daybook.ui.components.DayBookDateTimePickerField
import com.lilarai.daybook.ui.components.DayBookFormDialog
import com.lilarai.daybook.ui.components.DayBookFormField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lilarai.daybook.data.model.BalanceSheetItem
import com.lilarai.daybook.data.model.BalanceSheetItemType
import com.lilarai.daybook.ui.AccountSummary
import com.lilarai.daybook.ui.BalanceSheetSummary
import com.lilarai.daybook.util.AmountFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class DisplayBalanceItem(
    val id: String,
    val particulars: String,
    val amount: Double,
    val effectiveDate: String,
    val isAsset: Boolean,
    val isLiveAccount: Boolean = false,
    val interestRate: Double? = null,
    val originalItem: BalanceSheetItem? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceSheetScreen(
    summary: BalanceSheetSummary,
    items: List<BalanceSheetItem>,
    accountSummary: AccountSummary = AccountSummary(),
    isLoading: Boolean,
    isOfflineMode: Boolean,
    onSaveItem: (BalanceSheetItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onRedeemAsset: (asset: BalanceSheetItem, redeemAmount: Double, destinationAccount: String, date: String) -> Unit
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0 = Assets, 1 = Liabilities
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<BalanceSheetItem?>(null) }
    var redeemingAsset by remember { mutableStateOf<BalanceSheetItem?>(null) }

    // Assets: Live Cash + Live Bank + Custom Assets
    val displayAssetsList = remember(items, accountSummary) {
        val list = mutableListOf<DisplayBalanceItem>()
        // 1. Live Cash Balance
        list.add(
            DisplayBalanceItem(
                id = "live_cash",
                particulars = "Cash Balance",
                amount = accountSummary.cashBalance,
                effectiveDate = "Live Account",
                isAsset = true,
                isLiveAccount = true
            )
        )
        // 2. Live Bank Balance
        list.add(
            DisplayBalanceItem(
                id = "live_bank",
                particulars = "Bank Balance",
                amount = accountSummary.bankBalance,
                effectiveDate = "Live Account",
                isAsset = true,
                isLiveAccount = true
            )
        )
        // 3. Custom Assets
        items.filter { it.itemType == BalanceSheetItemType.ASSET }.forEach {
            list.add(
                DisplayBalanceItem(
                    id = it.id,
                    particulars = it.particulars,
                    amount = it.amount,
                    effectiveDate = it.effectiveDate,
                    isAsset = true,
                    isLiveAccount = false,
                    interestRate = it.interestRate,
                    originalItem = it
                )
            )
        }
        list
    }

    // Liabilities: Live Credit Card Due + Custom Liabilities
    val displayLiabilitiesList = remember(items, accountSummary) {
        val list = mutableListOf<DisplayBalanceItem>()
        // 1. Live Credit Card Due
        list.add(
            DisplayBalanceItem(
                id = "live_credit_card",
                particulars = "Credit Card Due",
                amount = accountSummary.creditCardDue,
                effectiveDate = "Live Account",
                isAsset = false,
                isLiveAccount = true
            )
        )
        // 2. Custom Liabilities
        items.filter { it.itemType == BalanceSheetItemType.LIABILITY }.forEach {
            list.add(
                DisplayBalanceItem(
                    id = it.id,
                    particulars = it.particulars,
                    amount = it.amount,
                    effectiveDate = it.effectiveDate,
                    isAsset = false,
                    isLiveAccount = false,
                    interestRate = it.interestRate,
                    originalItem = it
                )
            )
        }
        list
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
            // Ultra-compact Net Worth Summary Card (~56dp height)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Net Worth",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF616161)
                        )
                        Text(
                            text = AmountFormatter.formatCurrency(summary.netWorth),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (summary.netWorth < 0) Color(0xFFE53935) else Color(0xFF0A192F)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Total Assets Stat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFEAF7ED))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Assets", fontSize = 9.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Medium)
                                Text(
                                    AmountFormatter.formatCurrency(summary.totalAssets),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32)
                                )
                            }
                        }

                        // Total Liabilities Stat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFDEAEA))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Liabilities", fontSize = 9.sp, color = Color(0xFFC62828), fontWeight = FontWeight.Medium)
                                Text(
                                    AmountFormatter.formatCurrency(summary.totalLiabilities),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC62828)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Single Row: Segmented Tabs (Assets / Liabilities) + Compact "+ Add" Button (~32dp height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Segmented Tabs Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFE0E0E0).copy(alpha = 0.5f))
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val assetsCount = displayAssetsList.size
                    val liabilitiesCount = displayLiabilitiesList.size

                    // Assets Tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selectedTabIndex == 0) Color(0xFF0C72EC) else Color.Transparent)
                            .clickable { selectedTabIndex = 0 }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Assets ($assetsCount)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTabIndex == 0) Color.White else Color(0xFF424242)
                        )
                    }

                    // Liabilities Tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selectedTabIndex == 1) Color(0xFF0C72EC) else Color.Transparent)
                            .clickable { selectedTabIndex = 1 }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Liabilities ($liabilitiesCount)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTabIndex == 1) Color.White else Color(0xFF424242)
                        )
                    }
                }

                // Compact "+ Add" Button
                if (!isOfflineMode) {
                    val blueGradient = Brush.horizontalGradient(
                        listOf(Color(0xFF0052D4), Color(0xFF0C72EC))
                    )
                    Button(
                        onClick = {
                            editingItem = null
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
                        Text(
                            if (selectedTabIndex == 0) "Add Asset" else "Add Liability",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Balance Sheet Items List Card — Fills the remaining >78% screen height!
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val currentList = if (selectedTabIndex == 0) displayAssetsList else displayLiabilitiesList
                    when {
                        isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center).padding(20.dp))
                        currentList.isEmpty() -> {
                            Text(
                                text = if (selectedTabIndex == 0) "No Assets recorded" else "No Liabilities recorded",
                                fontSize = 13.sp,
                                color = Color(0xFF757575),
                                modifier = Modifier.align(Alignment.Center).padding(24.dp)
                            )
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(currentList, key = { it.id }) { displayItem ->
                                    BalanceSheetRowItem(
                                        item = displayItem,
                                        isOfflineMode = isOfflineMode,
                                        onEdit = {
                                            displayItem.originalItem?.let {
                                                editingItem = it
                                                showAddDialog = true
                                            }
                                        },
                                        onDelete = {
                                            displayItem.originalItem?.let {
                                                onDeleteItem(it.id)
                                            }
                                        },
                                        onRedeem = {
                                            displayItem.originalItem?.let {
                                                redeemingAsset = it
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            BalanceSheetItemEditDialog(
                item = editingItem,
                defaultType = if (selectedTabIndex == 0) BalanceSheetItemType.ASSET else BalanceSheetItemType.LIABILITY,
                onDismiss = { showAddDialog = false },
                onSave = { newItem ->
                    onSaveItem(newItem)
                    showAddDialog = false
                }
            )
        }

        if (redeemingAsset != null) {
            RedeemAssetDialog(
                asset = redeemingAsset!!,
                onDismiss = { redeemingAsset = null },
                onRedeem = { asset, amount, destAcc, dt ->
                    onRedeemAsset(asset, amount, destAcc, dt)
                    redeemingAsset = null
                }
            )
        }
    }
}

@Composable
fun BalanceSheetRowItem(
    item: DisplayBalanceItem,
    isOfflineMode: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRedeem: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showLiveAccountInfo by remember { mutableStateOf(false) }

    val iconBgColor = if (item.isAsset) Color(0xFFEAF7ED) else Color(0xFFFDEAEA)
    val iconTint = if (item.isAsset) Color(0xFF2E7D32) else Color(0xFFC62828)

    val itemIcon = when {
        item.id == "live_cash" -> Icons.Default.Payments
        item.id == "live_bank" -> Icons.Default.AccountBalance
        item.id == "live_credit_card" -> Icons.Default.CreditCard
        item.isAsset -> Icons.Default.MonetizationOn
        else -> Icons.Default.CreditCard
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon Badge
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    itemIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(15.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Particulars & Tag
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.particulars,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0A192F),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(1.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.isLiveAccount) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFE8F0FE))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "Live Account",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1565C0)
                            )
                        }
                    } else {
                        Text(
                            text = "Effective: ${item.effectiveDate}",
                            fontSize = 9.sp,
                            color = Color(0xFF757575),
                            maxLines = 1
                        )

                        if (item.interestRate != null) {
                            Spacer(modifier = Modifier.width(5.dp))
                            val rateBg = if (item.isAsset) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                            val rateTextColor = if (item.isAsset) Color(0xFF2E7D32) else Color(0xFFC62828)
                            val rateLabel = if (item.isAsset) "ROI: ${item.interestRate}%" else "Rate: ${item.interestRate}%"
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(rateBg)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = rateLabel,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = rateTextColor
                                )
                            }
                        }
                    }
                }
            }

            // Amount + Annual Interest/Return estimate
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = AmountFormatter.formatCurrency(item.amount),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = iconTint
                )
                if (item.interestRate != null && item.amount > 0) {
                    val annualEstimated = item.amount * item.interestRate / 100.0
                    Text(
                        text = "${if (item.isAsset) "+" else "-"}${AmountFormatter.formatCurrency(annualEstimated)}/yr",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = iconTint
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Action: Three dots on every row (or info icon for live accounts)
            if (item.isLiveAccount) {
                IconButton(
                    onClick = { showLiveAccountInfo = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "Live Account Info",
                        tint = Color(0xFF9E9E9E),
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else if (!isOfflineMode) {
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = Color(0xFF616161),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        // Assets have Redeem, Edit, Delete
                        if (item.isAsset) {
                            DropdownMenuItem(
                                text = { Text("Redeem", fontSize = 13.sp) },
                                leadingIcon = {
                                    Icon(Icons.Default.PriceCheck, contentDescription = null, tint = Color(0xFF0C72EC), modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMenu = false
                                    onRedeem()
                                }
                            )
                        }

                        // Both Assets and Liabilities have Edit
                        DropdownMenuItem(
                            text = { Text("Edit", fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0xFF616161), modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )

                        // Both Assets and Liabilities have Delete (shows confirmation dialog)
                        DropdownMenuItem(
                            text = { Text("Delete", fontSize = 13.sp, color = Color.Red) },
                            leadingIcon = {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red, modifier = Modifier.size(18.dp))
                            },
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
                .height(0.8.dp)
                .background(Color(0xFFEEEEEE))
        )
    }

    if (showLiveAccountInfo) {
        AlertDialog(
            onDismissRequest = { showLiveAccountInfo = false },
            title = { Text(item.particulars) },
            text = {
                Text(
                    "This balance is automatically synchronized with your recorded transactions for Cash, Bank, and Credit Card accounts. You can add or update transactions in the Account tab.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showLiveAccountInfo = false }) { Text("OK") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Item?") },
            text = { Text("Are you sure you want to delete \"${item.particulars}\"? This action cannot be undone.") },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceSheetItemEditDialog(
    item: BalanceSheetItem?,
    defaultType: BalanceSheetItemType,
    onDismiss: () -> Unit,
    onSave: (BalanceSheetItem) -> Unit
) {
    var particulars by remember { mutableStateOf(item?.particulars ?: "") }
    var amountText by remember { mutableStateOf(item?.amount?.toString() ?: "") }
    var interestRateText by remember { mutableStateOf(item?.interestRate?.toString() ?: "") }
    var itemType by remember { mutableStateOf(item?.itemType ?: defaultType) }
    var effectiveDate by remember {
        mutableStateOf(
            item?.effectiveDate ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        )
    }

    var expandedType by remember { mutableStateOf(false) }

    val isEditing = item != null
    val dialogTitle = if (isEditing) "Edit Item" else "Add Item"
    val dialogSubtitle = if (itemType == BalanceSheetItemType.ASSET) {
        "Record an Asset (e.g. FD, Mutual Fund, Real Estate, Gold, Debtors)"
    } else {
        "Record a Liability (e.g. Home Loan, Personal Loan, Creditors)"
    }

    val headerIcon = if (itemType == BalanceSheetItemType.ASSET) Icons.Default.MonetizationOn else Icons.Default.CreditCard
    val headerTint = if (itemType == BalanceSheetItemType.ASSET) Color(0xFF10B981) else Color(0xFFEF4444)
    val headerBg = if (itemType == BalanceSheetItemType.ASSET) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)

    DayBookFormDialog(
        title = dialogTitle,
        subtitle = dialogSubtitle,
        icon = headerIcon,
        iconTint = headerTint,
        iconBgColor = headerBg,
        confirmButtonText = if (isEditing) "Update Item" else "Save Item",
        confirmButtonColor = if (itemType == BalanceSheetItemType.ASSET) Color(0xFF10B981) else Color(0xFFEF4444),
        isConfirmEnabled = particulars.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) >= 0,
        onDismiss = onDismiss,
        onConfirm = {
            val amt = amountText.toDoubleOrNull()
            if (amt != null && particulars.isNotBlank()) {
                val parsedRate = interestRateText.toDoubleOrNull()
                val newItem = BalanceSheetItem(
                    id = item?.id ?: UUID.randomUUID().toString(),
                    itemType = itemType,
                    particulars = particulars.trim(),
                    amount = amt,
                    effectiveDate = effectiveDate.trim(),
                    interestRate = if (parsedRate != null && parsedRate >= 0) parsedRate else null
                )
                onSave(newItem)
            }
        }
    ) {
        DayBookFormField(
            value = particulars,
            onValueChange = { particulars = it },
            label = "Particulars / Name",
            placeholder = if (itemType == BalanceSheetItemType.ASSET) "e.g. Fixed Deposit, Gold, Debtors, Property" else "e.g. Home Loan, Car Loan, Creditors",
            leadingIcon = Icons.Default.MonetizationOn
        )

        DayBookFormField(
            value = amountText,
            onValueChange = { amountText = it },
            label = "Valuation / Amount (₹)",
            placeholder = "e.g. 150000.00",
            leadingIcon = Icons.Default.Payments,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        val rateFieldLabel = if (itemType == BalanceSheetItemType.ASSET) {
            "Rate of Interest / ROI (% p.a.) (Optional)"
        } else {
            "Rate of Interest (% p.a.) (Optional)"
        }
        val ratePlaceholder = if (itemType == BalanceSheetItemType.ASSET) {
            "e.g. 7.50 for 7.5% annual return"
        } else {
            "e.g. 9.25 for 9.25% interest rate"
        }

        DayBookFormField(
            value = interestRateText,
            onValueChange = { interestRateText = it },
            label = rateFieldLabel,
            placeholder = ratePlaceholder,
            leadingIcon = Icons.Default.Percent,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )

        ExposedDropdownMenuBox(
            expanded = expandedType,
            onExpandedChange = { expandedType = !expandedType }
        ) {
            DayBookFormField(
                value = itemType.displayName,
                onValueChange = {},
                readOnly = true,
                label = "Classification (Asset / Liability)",
                placeholder = "Select Asset or Liability",
                leadingIcon = Icons.Default.AccountBalance,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedType) },
                modifier = Modifier.menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedType,
                onDismissRequest = { expandedType = false }
            ) {
                BalanceSheetItemType.entries.forEach { t ->
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val tagColor = if (t == BalanceSheetItemType.ASSET) Color(0xFF10B981) else Color(0xFFEF4444)
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(tagColor)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(t.displayName, fontSize = 13.sp)
                            }
                        },
                        onClick = {
                            itemType = t
                            expandedType = false
                        }
                    )
                }
            }
        }

        DayBookDatePickerField(
            value = effectiveDate,
            onValueChange = { effectiveDate = it },
            label = "Effective Date",
            placeholder = "Tap to select date"
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RedeemAssetDialog(
    asset: BalanceSheetItem,
    onDismiss: () -> Unit,
    onRedeem: (asset: BalanceSheetItem, amount: Double, destinationAccount: String, date: String) -> Unit
) {
    var redeemAmountText by remember { mutableStateOf(asset.amount.toString()) }
    var destinationAccount by remember { mutableStateOf("Bank") }
    var dateStr by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()))
    }

    val accounts = listOf("Cash", "Bank")
    var expandedAcc by remember { mutableStateOf(false) }

    val parsedRedeemAmount = redeemAmountText.toDoubleOrNull()
    val canRedeem = parsedRedeemAmount != null && parsedRedeemAmount > 0 && parsedRedeemAmount <= asset.amount

    DayBookFormDialog(
        title = "Redeem Asset",
        subtitle = "Liquidate or transfer proceeds from ${asset.particulars}",
        icon = Icons.Default.PriceCheck,
        iconTint = Color(0xFF10B981),
        iconBgColor = Color(0xFFE8F5E9),
        confirmButtonText = "Confirm Redeem",
        confirmButtonIcon = Icons.Default.PriceCheck,
        confirmButtonColor = Color(0xFF10B981),
        isConfirmEnabled = canRedeem,
        onDismiss = onDismiss,
        onConfirm = {
            val amt = redeemAmountText.toDoubleOrNull()
            if (amt != null && amt > 0 && amt <= asset.amount) {
                onRedeem(asset, amt, destinationAccount, dateStr.trim())
            }
        }
    ) {
        // Valuation Info Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
            border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDCFCE7)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.MonetizationOn,
                        contentDescription = null,
                        tint = Color(0xFF16A34A),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = asset.particulars,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF166534)
                    )
                    Text(
                        text = "Current Value: ${AmountFormatter.formatCurrency(asset.amount)}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF15803D)
                    )
                }
            }
        }

        DayBookFormField(
            value = redeemAmountText,
            onValueChange = { redeemAmountText = it },
            label = "Amount to Redeem (₹)",
            placeholder = "e.g. 50000.00 (Max: ₹${asset.amount})",
            leadingIcon = Icons.Default.PriceCheck,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        ExposedDropdownMenuBox(
            expanded = expandedAcc,
            onExpandedChange = { expandedAcc = !expandedAcc }
        ) {
            DayBookFormField(
                value = destinationAccount,
                onValueChange = {},
                readOnly = true,
                label = "Deposit Proceeds Into",
                placeholder = "Select Bank or Cash",
                leadingIcon = Icons.Default.AccountBalance,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedAcc) },
                modifier = Modifier.menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedAcc,
                onDismissRequest = { expandedAcc = false }
            ) {
                accounts.forEach { acc ->
                    DropdownMenuItem(
                        text = { Text(acc, fontSize = 13.sp) },
                        onClick = {
                            destinationAccount = acc
                            expandedAcc = false
                        }
                    )
                }
            }
        }

        DayBookDateTimePickerField(
            value = dateStr,
            onValueChange = { dateStr = it },
            label = "Redemption Date & Time",
            placeholder = "Tap to select date & time"
        )
    }
}
