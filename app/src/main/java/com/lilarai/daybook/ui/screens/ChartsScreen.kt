package com.lilarai.daybook.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lilarai.daybook.data.model.BalanceSheetItem
import com.lilarai.daybook.data.model.BalanceSheetItemType
import com.lilarai.daybook.data.model.TransactionItem
import com.lilarai.daybook.ui.AccountSummary
import com.lilarai.daybook.ui.BalanceSheetSummary
import com.lilarai.daybook.ui.DailyNetWorthPoint
import com.lilarai.daybook.util.AmountFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.pow

enum class ChartViewType(val displayName: String) {
    OVERVIEW("Overview & Daily Trend"),
    MONTH_OVER_MONTH("Month-over-Month Category Comparison"),
    PROJECTION_10_YEARS("10 Years Assets & Liabilities Projection")
}

enum class DailyTrendFilter(val displayName: String, val count: Int) {
    LAST_5_DAYS("Last 5 Days", 5),
    LAST_7_DAYS("Last 7 Days", 7),
    LAST_14_DAYS("Last 14 Days", 14),
    LAST_30_DAYS("Last 30 Days", 30),
    ALL_TIME("All History", Int.MAX_VALUE)
}

data class CategoryComparisonItem(
    val categoryName: String,
    val currentMonthSpent: Double,
    val previousMonthSpent: Double,
    val diffAmount: Double,
    val diffPct: Double
)

data class YearlyProjectionPoint(
    val yearIndex: Int,
    val calendarYear: Int,
    val yearLabel: String,
    val assets: Double,
    val liabilities: Double,
    val netWorth: Double,
    val netGrowth: Double,
    val netGrowthPct: Double
)

@Composable
fun ChartsScreen(
    summary: BalanceSheetSummary,
    dailyPoints: List<DailyNetWorthPoint>,
    balanceSheetItems: List<BalanceSheetItem> = emptyList(),
    accountSummary: AccountSummary = AccountSummary(),
    transactions: List<TransactionItem> = emptyList(),
    isLoading: Boolean
) {
    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    var selectedView by remember { mutableStateOf(ChartViewType.OVERVIEW) }
    var isViewMenuExpanded by remember { mutableStateOf(false) }
    var assumedAssetRoi by remember { mutableDoubleStateOf(8.0) }
    val assumedLiabilityRate = 6.0

    var selectedTrendFilter by remember { mutableStateOf(DailyTrendFilter.LAST_5_DAYS) }
    var isTrendFilterMenuExpanded by remember { mutableStateOf(false) }

    val filteredDailyPoints = remember(dailyPoints, selectedTrendFilter) {
        if (selectedTrendFilter.count >= dailyPoints.size) dailyPoints
        else dailyPoints.takeLast(selectedTrendFilter.count)
    }

    // Compute 10-Year Projections based on real item interest rates / ROIs
    val yearlyProjections = remember(summary, balanceSheetItems, accountSummary, assumedAssetRoi) {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val baseNetWorth = summary.netWorth
        val customAssets = balanceSheetItems.filter { it.itemType == BalanceSheetItemType.ASSET }
        val customLiabilities = balanceSheetItems.filter { it.itemType == BalanceSheetItemType.LIABILITY }

        (1..10).map { yearOffset ->
            val calYear = currentYear + yearOffset
            val y = yearOffset.toDouble()

            val projectedAssets = if (customAssets.isEmpty() && accountSummary.cashBalance == 0.0 && accountSummary.bankBalance == 0.0) {
                summary.totalAssets * (1.0 + assumedAssetRoi / 100.0).pow(y)
            } else {
                var a = accountSummary.cashBalance
                a += accountSummary.bankBalance * (1.0 + 0.03).pow(y)
                for (item in customAssets) {
                    val r = (item.interestRate ?: assumedAssetRoi) / 100.0
                    a += item.amount * (1.0 + r).pow(y)
                }
                a
            }

            val projectedLiabilities = if (customLiabilities.isEmpty() && accountSummary.creditCardDue == 0.0) {
                summary.totalLiabilities * (1.0 + assumedLiabilityRate / 100.0).pow(y)
            } else {
                var l = accountSummary.creditCardDue
                for (item in customLiabilities) {
                    val r = (item.interestRate ?: assumedLiabilityRate) / 100.0
                    l += item.amount * (1.0 + r).pow(y)
                }
                l
            }

            val projectedNetWorth = projectedAssets - projectedLiabilities
            val netGrowth = projectedNetWorth - baseNetWorth
            val netGrowthPct = if (baseNetWorth != 0.0) (netGrowth / Math.abs(baseNetWorth)) * 100.0 else 0.0

            YearlyProjectionPoint(
                yearIndex = yearOffset,
                calendarYear = calYear,
                yearLabel = "$calYear (Yr $yearOffset)",
                assets = projectedAssets,
                liabilities = projectedLiabilities,
                netWorth = projectedNetWorth,
                netGrowth = netGrowth,
                netGrowthPct = netGrowthPct
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Section: Title & View Dropdown Menu
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFE8F0FE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                when (selectedView) {
                                    ChartViewType.OVERVIEW -> Icons.Default.BarChart
                                    ChartViewType.MONTH_OVER_MONTH -> Icons.Default.Compare
                                    ChartViewType.PROJECTION_10_YEARS -> Icons.Default.AutoGraph
                                },
                                contentDescription = null,
                                tint = Color(0xFF0C72EC),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column {
                            Text(
                                text = "Financial Charts",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A192F)
                            )
                            Text(
                                text = when (selectedView) {
                                    ChartViewType.OVERVIEW -> "Current position & trends"
                                    ChartViewType.MONTH_OVER_MONTH -> "Monthly category comparison"
                                    ChartViewType.PROJECTION_10_YEARS -> "10-Year trajectory model"
                                },
                                fontSize = 10.sp,
                                color = Color(0xFF616161)
                            )
                        }
                    }

                    // View Dropdown Menu Selector
                    Box {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { isViewMenuExpanded = true }
                                .border(1.dp, Color(0xFF0C72EC).copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                            color = Color(0xFFE8F0FE)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (selectedView) {
                                        ChartViewType.OVERVIEW -> "Overview"
                                        ChartViewType.MONTH_OVER_MONTH -> "MoM Compare"
                                        ChartViewType.PROJECTION_10_YEARS -> "10-Yr Projection"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0C72EC)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    Icons.Default.ArrowDropDown,
                                    contentDescription = "Select View",
                                    tint = Color(0xFF0C72EC),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = isViewMenuExpanded,
                            onDismissRequest = { isViewMenuExpanded = false }
                        ) {
                            ChartViewType.entries.forEach { viewType ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = viewType.displayName,
                                            fontSize = 12.sp,
                                            fontWeight = if (selectedView == viewType) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedView == viewType) Color(0xFF0C72EC) else Color(0xFF0A192F)
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            when (viewType) {
                                                ChartViewType.OVERVIEW -> Icons.Default.ShowChart
                                                ChartViewType.MONTH_OVER_MONTH -> Icons.Default.Compare
                                                ChartViewType.PROJECTION_10_YEARS -> Icons.Default.TrendingUp
                                            },
                                            contentDescription = null,
                                            tint = if (selectedView == viewType) Color(0xFF0C72EC) else Color(0xFF757575),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = if (selectedView == viewType) {
                                        {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color(0xFF0C72EC),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        selectedView = viewType
                                        isViewMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        when (selectedView) {
            ChartViewType.MONTH_OVER_MONTH -> {
                // VIEW: MONTH-OVER-MONTH CATEGORY COMPARISON
                val cal = Calendar.getInstance()
                val curMonthFormatter = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                val curMonthName = curMonthFormatter.format(cal.time)
                val curMonthStr = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)

                cal.add(Calendar.MONTH, -1)
                val prevMonthName = curMonthFormatter.format(cal.time)
                val prevMonthStr = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)

                val monthOverMonthList = remember(transactions, curMonthStr, prevMonthStr) {
                    val curExpenses = transactions.filter { !it.isCredit && it.timestamp.startsWith(curMonthStr) }
                    val prevExpenses = transactions.filter { !it.isCredit && it.timestamp.startsWith(prevMonthStr) }

                    val categories = mutableSetOf<String>()
                    curExpenses.mapNotNull { it.category?.ifBlank { null } ?: it.particulars }.forEach { categories.add(it) }
                    prevExpenses.mapNotNull { it.category?.ifBlank { null } ?: it.particulars }.forEach { categories.add(it) }

                    categories.map { cat ->
                        val curSpent = curExpenses.filter {
                            (it.category != null && it.category.equals(cat, ignoreCase = true)) || it.particulars.equals(cat, ignoreCase = true)
                        }.sumOf { it.amount }

                        val prevSpent = prevExpenses.filter {
                            (it.category != null && it.category.equals(cat, ignoreCase = true)) || it.particulars.equals(cat, ignoreCase = true)
                        }.sumOf { it.amount }

                        val diff = curSpent - prevSpent
                        val diffPct = if (prevSpent > 0) (diff / prevSpent) * 100.0 else 0.0

                        CategoryComparisonItem(
                            categoryName = cat,
                            currentMonthSpent = curSpent,
                            previousMonthSpent = prevSpent,
                            diffAmount = diff,
                            diffPct = diffPct
                        )
                    }.sortedByDescending { max(it.currentMonthSpent, it.previousMonthSpent) }
                }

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
                                Text("Category Spending Comparison", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A192F))
                                Text("$curMonthName vs. $prevMonthName", fontSize = 11.sp, color = Color(0xFF64748B))
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF0C72EC)))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(curMonthName.take(3), fontSize = 10.sp, color = Color(0xFF64748B))
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF8B5CF6)))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(prevMonthName.take(3), fontSize = 10.sp, color = Color(0xFF64748B))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (monthOverMonthList.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text("No expense transactions recorded for comparison", fontSize = 12.sp, color = Color(0xFF94A3B8))
                            }
                        } else {
                            val maxVal = monthOverMonthList.maxOfOrNull { max(it.currentMonthSpent, it.previousMonthSpent) }?.coerceAtLeast(10.0) ?: 10.0

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp)
                            ) {
                                monthOverMonthList.forEach { item ->
                                    val curFraction = (item.currentMonthSpent / maxVal).toFloat().coerceIn(0.04f, 1f)
                                    val prevFraction = (item.previousMonthSpent / maxVal).toFloat().coerceIn(0.04f, 1f)

                                    Column(
                                        modifier = Modifier
                                            .width(84.dp)
                                            .padding(horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (item.diffAmount > 0) Color(0xFFFEF2F2) else Color(0xFFECFDF5))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = String.format(Locale.US, "%s%.0f%%", if (item.diffAmount >= 0) "+" else "", item.diffPct),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (item.diffAmount > 0) Color(0xFFDC2626) else Color(0xFF059669)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Box(
                                            modifier = Modifier
                                                .width(52.dp)
                                                .height(130.dp),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.Bottom
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height((120 * curFraction).dp)
                                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                        .background(Color(0xFF0C72EC))
                                                )

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height((120 * prevFraction).dp)
                                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                        .background(Color(0xFF8B5CF6))
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Text(
                                            text = item.categoryName,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ChartViewType.PROJECTION_10_YEARS -> {
                // VIEW: 10-YEAR PROJECTION
                val tenYearEnd = yearlyProjections.lastOrNull()
                val tenYearNetWorth = tenYearEnd?.netWorth ?: summary.netWorth
                val tenYearAssets = tenYearEnd?.assets ?: summary.totalAssets
                val tenYearLiabilities = tenYearEnd?.liabilities ?: summary.totalLiabilities
                val tenYearNetGrowth = tenYearEnd?.netGrowth ?: 0.0
                val tenYearNetGrowthPct = tenYearEnd?.netGrowthPct ?: 0.0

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
                                    text = "10-Year Projected Net Worth",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF616161)
                                )
                                Text(
                                    text = AmountFormatter.formatCurrency(tenYearNetWorth),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (tenYearNetWorth < 0) Color(0xFFE53935) else Color(0xFF0C72EC)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (tenYearNetGrowth >= 0) Color(0xFFEAF7ED) else Color(0xFFFDEAEA))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%s%s (%.1f%%)",
                                        if (tenYearNetGrowth >= 0) "+" else "",
                                        AmountFormatter.format(tenYearNetGrowth),
                                        tenYearNetGrowthPct
                                    ),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tenYearNetGrowth >= 0) Color(0xFF2E7D32) else Color(0xFFC62828)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFEAF7ED))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Column {
                                    Text("Projected Assets (10Y)", fontSize = 10.sp, color = Color(0xFF2E7D32))
                                    Text(
                                        AmountFormatter.formatCurrency(tenYearAssets),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFDEAEA))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Column {
                                    Text("Projected Liab. (10Y)", fontSize = 10.sp, color = Color(0xFFC62828))
                                    Text(
                                        AmountFormatter.formatCurrency(tenYearLiabilities),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFC62828)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Baseline ROI:",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF757575)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(6.0, 8.0, 10.0, 12.0, 15.0).forEach { rate ->
                                    val isSelected = assumedAssetRoi == rate
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) Color(0xFF0C72EC) else Color(0xFFEEEEEE))
                                            .clickable { assumedAssetRoi = rate }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${rate.toInt()}%",
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) Color.White else Color(0xFF424242)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.TrendingUp, contentDescription = null, tint = Color(0xFF0C72EC), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "10-Year Growth Trajectory",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0A192F)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF2E7D32)))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Assets", fontSize = 9.sp, color = Color(0xFF616161))
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFE53935)))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Liab", fontSize = 9.sp, color = Color(0xFF616161))
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF0C72EC)))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Net", fontSize = 9.sp, color = Color(0xFF616161))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Projection10YearChart(points = yearlyProjections)
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, tint = Color(0xFF0C72EC), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Year-by-Year Projection (Next 10 Years)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A192F)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFE8F0FE))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Year",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A192F),
                                modifier = Modifier.weight(1.0f)
                            )
                            Text(
                                text = "Assets",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A192F),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1.2f)
                            )
                            Text(
                                text = "Liabilities",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A192F),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1.2f)
                            )
                            Text(
                                text = "Net Worth",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A192F),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1.3f)
                            )
                        }

                        yearlyProjections.forEachIndexed { index, point ->
                            val rowBg = if (index % 2 == 1) Color(0xFFF9FBFF) else Color.White
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(rowBg)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1.0f)) {
                                    Text(
                                        text = point.calendarYear.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0A192F)
                                    )
                                    Text(
                                        text = "Yr ${point.yearIndex}",
                                        fontSize = 9.sp,
                                        color = Color(0xFF757575)
                                    )
                                }

                                Text(
                                    text = AmountFormatter.formatCurrency(point.assets),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32),
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1.2f)
                                )

                                Text(
                                    text = AmountFormatter.formatCurrency(point.liabilities),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC62828),
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1.2f)
                                )

                                Column(
                                    modifier = Modifier.weight(1.3f),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = AmountFormatter.formatCurrency(point.netWorth),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (point.netWorth < 0) Color(0xFFE53935) else Color(0xFF0C72EC),
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%s%.1f%%", if (point.netGrowthPct >= 0) "+" else "", point.netGrowthPct),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (point.netGrowthPct >= 0) Color(0xFF2E7D32) else Color(0xFFC62828)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.6.dp)
                                    .background(Color(0xFFEEEEEE))
                            )
                        }
                    }
                }
            }

            ChartViewType.OVERVIEW -> {
                // VIEW: DEFAULT OVERVIEW & DAILY TREND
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE8F0FE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.MonetizationOn,
                                        contentDescription = null,
                                        tint = Color(0xFF0C72EC),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column {
                                    Text(
                                        text = "Assets vs. Liabilities",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0A192F)
                                    )
                                    Text(
                                        text = "Current financial position",
                                        fontSize = 10.sp,
                                        color = Color(0xFF757575)
                                    )
                                }
                            }

                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFF9E9E9E),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFEAF7ED))
                                    .padding(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFC8E6C9)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.MonetizationOn,
                                            contentDescription = null,
                                            tint = Color(0xFF2E7D32),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Column {
                                        Text(
                                            text = "Assets",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF2E7D32)
                                        )
                                        Text(
                                            text = AmountFormatter.format(summary.totalAssets),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF2E7D32)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFDEAEA))
                                    .padding(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFCDD2)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.CreditCard,
                                            contentDescription = null,
                                            tint = Color(0xFFC62828),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Column {
                                        Text(
                                            text = "Liabilities",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFC62828)
                                        )
                                        Text(
                                            text = AmountFormatter.format(summary.totalLiabilities),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFC62828)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val totalSum = (summary.totalAssets + summary.totalLiabilities).coerceAtLeast(1.0)
                        val assetsPct = (summary.totalAssets / totalSum * 100).coerceIn(0.0, 100.0)
                        val liabilitiesPct = (summary.totalLiabilities / totalSum * 100).coerceIn(0.0, 100.0)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Assets (${AmountFormatter.format(summary.totalAssets)})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0A192F)
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f%%", assetsPct),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32)
                                    )
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color(0xFFE0E0E0))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((assetsPct / 100.0).toFloat().coerceIn(0.02f, 1f))
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFF2E7D32))
                                    )
                                }
                            }

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Liabilities (${AmountFormatter.format(summary.totalLiabilities)})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0A192F)
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f%%", liabilitiesPct),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFC62828)
                                    )
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color(0xFFE0E0E0))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((liabilitiesPct / 100.0).toFloat().coerceIn(0.02f, 1f))
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFFE53935))
                                    )
                                }
                            }
                        }
                    }
                }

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
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE8F0FE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.ShowChart,
                                        contentDescription = null,
                                        tint = Color(0xFF0C72EC),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column {
                                    Text(
                                        text = "Daily Net Worth Trend",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0A192F)
                                    )
                                    Text(
                                        text = "Reconstructed from transaction history & assets",
                                        fontSize = 10.sp,
                                        color = Color(0xFF757575)
                                    )
                                }
                            }

                            // Interactive Trend Filter Dropdown Selector
                            Box {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { isTrendFilterMenuExpanded = true }
                                        .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(8.dp)),
                                    color = Color.White
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = Color(0xFF0C72EC),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = selectedTrendFilter.displayName,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0A192F)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = "Select Filter",
                                            tint = Color(0xFF616161),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = isTrendFilterMenuExpanded,
                                    onDismissRequest = { isTrendFilterMenuExpanded = false }
                                ) {
                                    DailyTrendFilter.entries.forEach { filter ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = filter.displayName,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selectedTrendFilter == filter) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (selectedTrendFilter == filter) Color(0xFF0C72EC) else Color(0xFF0A192F)
                                                )
                                            },
                                            onClick = {
                                                selectedTrendFilter = filter
                                                isTrendFilterMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (filteredDailyPoints.isEmpty()) {
                            Text(
                                text = "Insufficient history to display daily trend.",
                                fontSize = 12.sp,
                                color = Color(0xFF757575),
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            DailyBarChartWithBadges(points = filteredDailyPoints)

                            Spacer(modifier = Modifier.height(12.dp))

                            val latestPoint = filteredDailyPoints.lastOrNull()
                            val firstPoint = filteredDailyPoints.firstOrNull()

                            val latestNetWorth = latestPoint?.netWorth ?: summary.netWorth
                            val firstNetWorth = firstPoint?.netWorth ?: latestNetWorth
                            val diff = latestNetWorth - firstNetWorth
                            val pctChange = if (firstNetWorth != 0.0) (diff / firstNetWorth * 100) else 0.0

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFEBF3FE))
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.TrackChanges,
                                                contentDescription = null,
                                                tint = Color(0xFF0C72EC),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Column {
                                            Text(
                                                text = "Latest Net Worth",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF616161)
                                            )
                                            Text(
                                                text = AmountFormatter.format(latestNetWorth),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF0C72EC)
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(28.dp)
                                            .background(Color.LightGray.copy(alpha = 0.5f))
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFEAF7ED)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.ArrowUpward,
                                                contentDescription = null,
                                                tint = Color(0xFF2E7D32),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        Column {
                                            Text(
                                                text = String.format(Locale.US, "+%s (+%.1f%%)", AmountFormatter.format(diff), pctChange),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF2E7D32)
                                            )
                                            Text(
                                                text = "vs. ${firstPoint?.date?.takeLast(5) ?: "start"}",
                                                fontSize = 10.sp,
                                                color = Color(0xFF757575)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Projection10YearChart(points: List<YearlyProjectionPoint>) {
    val maxVal = points.maxOfOrNull { max(it.assets, max(it.liabilities, it.netWorth)) }?.coerceAtLeast(10.0) ?: 10.0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp)
    ) {
        points.forEach { point ->
            val assetsFraction = (point.assets / maxVal).toFloat().coerceIn(0.04f, 1f)
            val liabilitiesFraction = (point.liabilities / maxVal).toFloat().coerceIn(0.04f, 1f)

            Column(
                modifier = Modifier
                    .width(68.dp)
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (point.netWorth >= 0) Color(0xFFE8F0FE) else Color(0xFFFFEBEE))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = AmountFormatter.format(point.netWorth),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (point.netWorth >= 0) Color(0xFF0C72EC) else Color(0xFFC62828),
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .width(46.dp)
                        .height(130.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((120 * assetsFraction).dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF4CAF50), Color(0xFF2E7D32))
                                    )
                                )
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((120 * liabilitiesFraction).dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFFEF5350), Color(0xFFC62828))
                                    )
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "'${point.calendarYear.toString().takeLast(2)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0A192F)
                )
                Text(
                    text = "Y${point.yearIndex}",
                    fontSize = 9.sp,
                    color = Color(0xFF757575)
                )
            }
        }
    }
}

@Composable
fun DailyBarChartWithBadges(points: List<DailyNetWorthPoint>) {
    val maxWorth = points.maxOfOrNull { it.netWorth }?.coerceAtLeast(10.0) ?: 10.0
    val range = maxWorth.coerceAtLeast(1.0)
    val isScrollable = points.size > 7

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
    ) {
        Column(
            modifier = Modifier
                .width(36.dp)
                .height(140.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            Text(AmountFormatter.format(maxWorth), fontSize = 9.sp, color = Color(0xFF757575))
            Text(AmountFormatter.format(maxWorth * 0.75), fontSize = 9.sp, color = Color(0xFF757575))
            Text(AmountFormatter.format(maxWorth * 0.5), fontSize = 9.sp, color = Color(0xFF757575))
            Text(AmountFormatter.format(maxWorth * 0.25), fontSize = 9.sp, color = Color(0xFF757575))
            Text("0", fontSize = 9.sp, color = Color(0xFF757575))
        }

        Spacer(modifier = Modifier.width(6.dp))

        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val h = size.height
                    for (i in 0..4) {
                        val y = h * (i / 4f)
                        drawLine(
                            color = Color(0xFFEEEEEE),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (isScrollable) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
                    horizontalArrangement = if (isScrollable) Arrangement.Start else Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    points.forEach { point ->
                        val barFraction = (point.netWorth / range).toFloat().coerceIn(0.05f, 1f)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = if (isScrollable) Modifier.width(56.dp).padding(horizontal = 4.dp) else Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = AmountFormatter.format(point.netWorth),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0A192F),
                                    maxLines = 1
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height((100 * barFraction).dp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF2979FF), Color(0xFF0C72EC))
                                        )
                                    )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isScrollable) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
                horizontalArrangement = if (isScrollable) Arrangement.Start else Arrangement.SpaceEvenly
            ) {
                points.forEach { point ->
                    Text(
                        text = point.date.takeLast(5),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF616161),
                        textAlign = TextAlign.Center,
                        modifier = if (isScrollable) Modifier.width(56.dp) else Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
