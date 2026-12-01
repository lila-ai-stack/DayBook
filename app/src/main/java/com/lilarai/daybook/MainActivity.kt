package com.lilarai.daybook

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.lilarai.daybook.ui.AdminViewModel
import com.lilarai.daybook.ui.AuthViewModel
import com.lilarai.daybook.ui.MainViewModel
import com.lilarai.daybook.ui.components.BiometricLockOverlay
import com.lilarai.daybook.ui.screens.AdminScreen
import com.lilarai.daybook.ui.screens.MainScreen
import com.lilarai.daybook.ui.screens.SignInScreen
import com.lilarai.daybook.ui.theme.DayBookTheme
import com.lilarai.daybook.util.BiometricAuthHelper

class MainActivity : FragmentActivity() {

    private val authViewModel: AuthViewModel by viewModels()
    private val mainViewModel: MainViewModel by viewModels()
    private val adminViewModel: AdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            DayBookTheme {
                val authState by authViewModel.uiState.collectAsState()
                val mainState by mainViewModel.uiState.collectAsState()
                val adminState by adminViewModel.uiState.collectAsState()

                var inAdminPortal by remember { mutableStateOf(false) }

                val currentUser = authState.currentUser
                val context = LocalContext.current

                var isAppLocked by remember {
                    mutableStateOf(
                        currentUser != null &&
                                BiometricAuthHelper.isBiometricAvailable(context) &&
                                BiometricAuthHelper.isBiometricLockEnabled(context)
                    )
                }

                fun promptBiometricUnlock() {
                    BiometricAuthHelper.showBiometricPrompt(
                        activity = this@MainActivity,
                        onSuccess = { isAppLocked = false },
                        onError = { }
                    )
                }

                LaunchedEffect(currentUser) {
                    if (isAppLocked) {
                        promptBiometricUnlock()
                    }
                }

                if (isAppLocked) {
                    BiometricLockOverlay(
                        onUnlockClick = { promptBiometricUnlock() }
                    )
                }
                // --- 1. ADMIN INSPECTION MODE ---
                else if ((inAdminPortal || adminState.isAdminLoggedIn) && adminState.viewingUser != null) {
                    val inspectingUser = adminState.viewingUser!!

                    LaunchedEffect(inspectingUser.uid) {
                        mainViewModel.initForUser(inspectingUser.uid)
                    }

                    MainScreen(
                        authUiState = authState,
                        mainUiState = mainState,
                        onSignOut = {
                            adminViewModel.closeUserView()
                        },
                        onSaveTask = { task -> mainViewModel.saveTask(task) },
                        onDeleteTask = { id -> mainViewModel.deleteTask(id) },
                        onToggleTaskComplete = { task -> mainViewModel.toggleTaskComplete(task) },
                        onSaveTransaction = { tx -> mainViewModel.saveTransaction(tx) },
                        onDeleteTransaction = { id -> mainViewModel.deleteTransaction(id) },
                        onTransfer = { fromAcc, toAcc, amt, part, dt, cat ->
                            mainViewModel.transferBetweenAccounts(fromAcc, toAcc, amt, part, dt, cat)
                        },
                        onSaveBalanceSheetItem = { item -> mainViewModel.saveBalanceSheetItem(item) },
                        onDeleteBalanceSheetItem = { id -> mainViewModel.deleteBalanceSheetItem(id) },
                        onRedeemAsset = { asset, amt, dest, dt ->
                            mainViewModel.redeemAsset(asset, amt, dest, dt)
                        },
                        onClearActionMessages = { mainViewModel.clearActionMessages() },
                        viewingAsAdminUser = inspectingUser,
                        onExitAdminView = {
                            adminViewModel.closeUserView()
                            currentUser?.let { mainViewModel.initForUser(it.uid) }
                        }
                    )
                }
                // --- 2. ADMIN PORTAL ---
                else if (inAdminPortal || adminState.isAdminLoggedIn) {
                    AdminScreen(
                        adminUiState = adminState,
                        onLoginAdmin = { email, password ->
                            adminViewModel.loginAdmin(email, password)
                        },
                        onLogoutAdmin = {
                            adminViewModel.logoutAdmin()
                            inAdminPortal = false
                        },
                        onBackToUserLogin = {
                            inAdminPortal = false
                            adminViewModel.clearMessages()
                        },
                        onSearchQueryChange = { query ->
                            adminViewModel.setSearchQuery(query)
                        },
                        onViewUser = { user ->
                            adminViewModel.viewUser(user)
                        },
                        onOpenManage = { user ->
                            adminViewModel.openManage(user)
                        },
                        onCloseManage = {
                            adminViewModel.closeManage()
                        },
                        onOpenDelete = { user ->
                            adminViewModel.openDeleteDialog(user)
                        },
                        onCloseDelete = {
                            adminViewModel.closeDeleteDialog()
                        },
                        onOpenAddUser = {
                            adminViewModel.openAddUserDialog()
                        },
                        onCloseAddUser = {
                            adminViewModel.closeAddUserDialog()
                        },
                        onSaveUser = { updatedUser ->
                            adminViewModel.saveUser(updatedUser)
                        },
                        onDeleteUser = { uid ->
                            adminViewModel.deleteUser(uid)
                        },
                        onAddUser = { username, email, role, status ->
                            adminViewModel.addUser(username, email, role, status)
                        },
                        onClearMessages = {
                            adminViewModel.clearMessages()
                        },
                        onRefreshUsers = {
                            adminViewModel.startListeningToUsers()
                        }
                    )
                }
                // --- 3. REGULAR SIGN IN / SIGN UP SCREEN ---
                else if (currentUser == null) {
                    SignInScreen(
                        authUiState = authState,
                        onSignIn = { email, password ->
                            authViewModel.signIn(email, password)
                        },
                        onSignUp = { email, password ->
                            authViewModel.signUp(email, password)
                        },
                        onForgotPassword = { email ->
                            authViewModel.sendPasswordReset(email)
                        },
                        onClearError = {
                            authViewModel.clearError()
                        },
                        onOpenAdmin = {
                            inAdminPortal = true
                        }
                    )
                }
                // --- 4. REGULAR USER MAIN APPLICATION ---
                else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val permissionLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.RequestPermission(),
                            onResult = {}
                        )
                        LaunchedEffect(Unit) {
                            if (ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }

                    LaunchedEffect(currentUser.uid) {
                        mainViewModel.initForUser(currentUser.uid)
                    }

                    MainScreen(
                        authUiState = authState,
                        mainUiState = mainState,
                        onSignOut = {
                            mainViewModel.clearUserData()
                            authViewModel.signOut()
                        },
                        onSaveTask = { task -> mainViewModel.saveTask(task) },
                        onDeleteTask = { id -> mainViewModel.deleteTask(id) },
                        onToggleTaskComplete = { task -> mainViewModel.toggleTaskComplete(task) },
                        onSaveTransaction = { tx -> mainViewModel.saveTransaction(tx) },
                        onDeleteTransaction = { id -> mainViewModel.deleteTransaction(id) },
                        onTransfer = { fromAcc, toAcc, amt, part, dt, cat ->
                            mainViewModel.transferBetweenAccounts(fromAcc, toAcc, amt, part, dt, cat)
                        },
                        onSaveBalanceSheetItem = { item -> mainViewModel.saveBalanceSheetItem(item) },
                        onDeleteBalanceSheetItem = { id -> mainViewModel.deleteBalanceSheetItem(id) },
                        onRedeemAsset = { asset, amt, dest, dt ->
                            mainViewModel.redeemAsset(asset, amt, dest, dt)
                        },
                        onClearActionMessages = { mainViewModel.clearActionMessages() }
                    )
                }
            }
        }
    }
}
