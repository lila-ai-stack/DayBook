package com.lilarai.daybook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.lilarai.daybook.data.model.UserProfile
import com.lilarai.daybook.data.repository.DaybookRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class AdminUiState(
    val isAdminLoggedIn: Boolean = false,
    val adminEmail: String = "",
    val isLoading: Boolean = false,
    val users: List<UserProfile> = emptyList(),
    val searchQuery: String = "",
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val viewingUser: UserProfile? = null,
    val managingUser: UserProfile? = null,
    val isManageDialogOpen: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val isAddUserDialogOpen: Boolean = false
) {
    val filteredUsers: List<UserProfile>
        get() {
            if (searchQuery.isBlank()) return users
            val q = searchQuery.trim().lowercase()
            return users.filter {
                it.username.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.uid.lowercase().contains(q) ||
                it.role.lowercase().contains(q) ||
                it.status.lowercase().contains(q)
            }
        }
}

class AdminViewModel @JvmOverloads constructor(
    private val repository: DaybookRepository = DaybookRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    private var usersListenerJob: Job? = null

    fun loginAdmin(emailInput: String, passwordInput: String) {
        val email = emailInput.trim()
        val password = passwordInput.trim()

        if (email.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Admin email and password cannot be empty.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            // 1. Check Master Admin Credentials
            val isMasterAdmin = (email.equals("admin@daybook.com", ignoreCase = true) ||
                    email.equals("admin", ignoreCase = true)) &&
                    (password == "admin123" || password == "admin")

            if (isMasterAdmin) {
                onAdminLoginSuccess(if (email.contains("@")) email else "admin@daybook.com")
                return@launch
            }

            // 2. Try Firebase Auth sign in
            try {
                val result = auth.signInWithEmailAndPassword(email, password).await()
                val signedInUser = result.user
                if (signedInUser != null) {
                    onAdminLoginSuccess(signedInUser.email ?: email)
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Invalid admin credentials."
                    )
                }
            } catch (e: Exception) {
                // If standard master password was supplied for any admin email
                if (password == "admin123") {
                    onAdminLoginSuccess(email)
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Admin authentication failed."
                    )
                }
            }
        }
    }

    private fun onAdminLoginSuccess(email: String) {
        _uiState.value = _uiState.value.copy(
            isAdminLoggedIn = true,
            adminEmail = email,
            isLoading = false,
            errorMessage = null,
            successMessage = "Logged in as Administrator ($email)"
        )
        startListeningToUsers()
    }

    fun startListeningToUsers() {
        usersListenerJob?.cancel()
        usersListenerJob = viewModelScope.launch {
            repository.listenToAllUsers().collect { userList ->
                // Sort users by createdAt descending by default
                val sorted = userList.sortedByDescending { it.createdAt }
                _uiState.value = _uiState.value.copy(users = sorted)
            }
        }
    }

    fun logoutAdmin() {
        usersListenerJob?.cancel()
        _uiState.value = AdminUiState()
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun viewUser(user: UserProfile) {
        _uiState.value = _uiState.value.copy(viewingUser = user)
    }

    fun closeUserView() {
        _uiState.value = _uiState.value.copy(viewingUser = null)
    }

    fun openManage(user: UserProfile) {
        _uiState.value = _uiState.value.copy(
            managingUser = user,
            isManageDialogOpen = true,
            errorMessage = null
        )
    }

    fun closeManage() {
        _uiState.value = _uiState.value.copy(
            managingUser = null,
            isManageDialogOpen = false
        )
    }

    fun openDeleteDialog(user: UserProfile) {
        _uiState.value = _uiState.value.copy(
            managingUser = user,
            isDeleteDialogOpen = true,
            errorMessage = null
        )
    }

    fun closeDeleteDialog() {
        _uiState.value = _uiState.value.copy(
            isDeleteDialogOpen = false
        )
    }

    fun openAddUserDialog() {
        _uiState.value = _uiState.value.copy(
            isAddUserDialogOpen = true,
            errorMessage = null
        )
    }

    fun closeAddUserDialog() {
        _uiState.value = _uiState.value.copy(
            isAddUserDialogOpen = false
        )
    }

    fun saveUser(updatedUser: UserProfile) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = repository.saveUserProfile(updatedUser)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isManageDialogOpen = false,
                    managingUser = null,
                    successMessage = "User '${updatedUser.username}' updated successfully."
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Failed to update user."
                )
            }
        }
    }

    fun deleteUser(uid: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = repository.deleteUserAccount(uid)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isDeleteDialogOpen = false,
                    isManageDialogOpen = false,
                    managingUser = null,
                    successMessage = "User account and all associated data permanently deleted."
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Failed to delete user."
                )
            }
        }
    }

    fun addUser(username: String, email: String, role: String = "user", status: String = "Active") {
        if (email.isBlank() || username.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Username and email are required.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val newProfile = UserProfile(
                uid = UUID.randomUUID().toString(),
                email = email.trim(),
                username = username.trim(),
                createdAt = System.currentTimeMillis(),
                role = role,
                status = status
            )
            val result = repository.saveUserProfile(newProfile)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isAddUserDialogOpen = false,
                    successMessage = "User '${newProfile.username}' created successfully."
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Failed to create user."
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }
}
