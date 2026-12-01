package com.lilarai.daybook.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lilarai.daybook.data.model.UserProfile
import com.lilarai.daybook.ui.AuthUiState
import com.lilarai.daybook.ui.MainUiState
import com.lilarai.daybook.ui.components.SettingsDialog

enum class MainTab(val title: String, val icon: ImageVector) {
    TODO("To-do", Icons.Default.CheckCircle),
    ACCOUNT("Account", Icons.Default.AccountBalanceWallet),
    BALANCE_SHEET("Balance Sheet", Icons.Default.AccountBalance),
    CHARTS("Charts", Icons.Default.BarChart)
}

@Composable
fun MainScreen(
    authUiState: AuthUiState,
    mainUiState: MainUiState,
    onSignOut: () -> Unit,
    onSaveTask: (com.lilarai.daybook.data.model.TaskItem) -> Unit,
    onDeleteTask: (String) -> Unit,
    onToggleTaskComplete: (com.lilarai.daybook.data.model.TaskItem) -> Unit,
    onSaveTransaction: (com.lilarai.daybook.data.model.TransactionItem) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onTransfer: (fromAcc: String, toAcc: String, amount: Double, particulars: String, date: String, category: String?) -> Unit,
    onSaveBalanceSheetItem: (com.lilarai.daybook.data.model.BalanceSheetItem) -> Unit,
    onDeleteBalanceSheetItem: (String) -> Unit,
    onRedeemAsset: (asset: com.lilarai.daybook.data.model.BalanceSheetItem, amount: Double, destAcc: String, date: String) -> Unit,
    onClearActionMessages: () -> Unit,
    viewingAsAdminUser: UserProfile? = null,
    onExitAdminView: (() -> Unit)? = null
) {
    var selectedTabOrdinal by remember { mutableIntStateOf(MainTab.TODO.ordinal) }
    val snackbarHostState = remember { SnackbarHostState() }
    var showTopMenu by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val currentTab = MainTab.entries[selectedTabOrdinal]

    LaunchedEffect(mainUiState.actionError, mainUiState.actionSuccess) {
        if (mainUiState.actionError != null) {
            snackbarHostState.showSnackbar(mainUiState.actionError)
            onClearActionMessages()
        } else if (mainUiState.actionSuccess != null) {
            snackbarHostState.showSnackbar(mainUiState.actionSuccess)
            onClearActionMessages()
        }
    }

    val headerGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0044B3),
            Color(0xFF0066E6),
            Color(0xFF0C72EC)
        )
    )

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { selectedTabOrdinal = tab.ordinal },
                        icon = {
                            Icon(
                                tab.icon,
                                contentDescription = tab.title,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        label = {
                            Text(
                                text = tab.title,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF0C72EC),
                            selectedTextColor = Color(0xFF0C72EC),
                            indicatorColor = Color(0xFFE8F0FE),
                            unselectedIconColor = Color(0xFF616161),
                            unselectedTextColor = Color(0xFF616161)
                        )
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .background(headerGradient)
        ) {
            // Admin Inspection Mode Banner
            if (viewingAsAdminUser != null) {
                Surface(
                    color = Color(0xFFFEF3C7),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Admin Inspection Mode",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color(0xFF92400E)
                                )
                                Text(
                                    text = "${viewingAsAdminUser.username} (${viewingAsAdminUser.email})",
                                    fontSize = 11.sp,
                                    color = Color(0xFFB45309),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (onExitAdminView != null) {
                            Button(
                                onClick = onExitAdminView,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFB45309),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("← Exit to Admin", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Header Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Book Icon Badge
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = "DayBook Logo",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DayBook",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    authUiState.currentUser?.email?.let { email ->
                        Text(
                            text = email,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }

                // Three Dots Options Menu Button (Settings & Logout)
                Box {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.15f))
                    ) {
                        IconButton(
                            onClick = { showTopMenu = true },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Menu Options",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showTopMenu,
                        onDismissRequest = { showTopMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Settings", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = Color(0xFF0C72EC),
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showTopMenu = false
                                showSettingsDialog = true
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Logout", fontSize = 13.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(
                                    Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = null,
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showTopMenu = false
                                onSignOut()
                            }
                        )
                    }
                }
            }

            // Offline mode banner
            if (mainUiState.isOfflineMode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF3CD))
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = Color(0xFF856404),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Offline Mode - Changes saved locally",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF856404)
                        )
                    }
                }
            }

            // Main Content Area based on Selected Tab
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(Color(0xFFF1F5F9))
            ) {
                when (currentTab) {
                    MainTab.TODO -> TodoScreen(
                        tasks = mainUiState.tasks,
                        isLoading = mainUiState.isLoading,
                        isOfflineMode = mainUiState.isOfflineMode,
                        onSaveTask = onSaveTask,
                        onDeleteTask = onDeleteTask,
                        onToggleComplete = onToggleTaskComplete
                    )

                    MainTab.ACCOUNT -> AccountScreen(
                        summary = mainUiState.accountSummary,
                        transactions = mainUiState.transactions,
                        balanceSheetItems = mainUiState.balanceSheetItems,
                        isLoading = mainUiState.isLoading,
                        isOfflineMode = mainUiState.isOfflineMode,
                        onSaveTransaction = onSaveTransaction,
                        onDeleteTransaction = onDeleteTransaction,
                        onTransfer = onTransfer
                    )

                    MainTab.BALANCE_SHEET -> BalanceSheetScreen(
                        summary = mainUiState.balanceSheetSummary,
                        items = mainUiState.balanceSheetItems,
                        accountSummary = mainUiState.accountSummary,
                        isLoading = mainUiState.isLoading,
                        isOfflineMode = mainUiState.isOfflineMode,
                        onSaveItem = onSaveBalanceSheetItem,
                        onDeleteItem = onDeleteBalanceSheetItem,
                        onRedeemAsset = onRedeemAsset
                    )

                    MainTab.CHARTS -> ChartsScreen(
                        summary = mainUiState.balanceSheetSummary,
                        dailyPoints = mainUiState.dailyNetWorthPoints,
                        balanceSheetItems = mainUiState.balanceSheetItems,
                        accountSummary = mainUiState.accountSummary,
                        transactions = mainUiState.transactions,
                        isLoading = mainUiState.isLoading
                    )
                }
            }
        }

        // Settings Dialog
        if (showSettingsDialog) {
            SettingsDialog(
                onDismiss = { showSettingsDialog = false }
            )
        }
    }
}
