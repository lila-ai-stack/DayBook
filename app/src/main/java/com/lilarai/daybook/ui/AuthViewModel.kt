package com.lilarai.daybook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.lilarai.daybook.data.repository.DaybookRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class AuthUiState(
    val currentUser: FirebaseUser? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class AuthViewModel @JvmOverloads constructor(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val repository: DaybookRepository = DaybookRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(currentUser = try { auth.currentUser } catch (e: Exception) { null })
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var authStateListener: FirebaseAuth.AuthStateListener? = null

    init {
        try {
            authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                val user = firebaseAuth.currentUser
                _uiState.value = _uiState.value.copy(
                    currentUser = user
                )
                if (user != null) {
                    viewModelScope.launch {
                        try {
                            repository.ensureUserProfile(
                                uid = user.uid,
                                email = user.email ?: "",
                                createdAt = user.metadata?.creationTimestamp ?: System.currentTimeMillis()
                            )
                        } catch (_: Exception) {}
                    }
                }
            }
            authStateListener?.let { auth.addAuthStateListener(it) }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onCleared() {
        super.onCleared()
        authStateListener?.let {
            try {
                auth.removeAuthStateListener(it)
            } catch (_: Exception) {}
        }
    }

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Email and password cannot be empty.", successMessage = null)
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            try {
                auth.signInWithEmailAndPassword(email.trim(), password).await()
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = null, successMessage = null)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Failed to sign in.",
                    successMessage = null
                )
            }
        }
    }

    fun signUp(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Email and password cannot be empty.", successMessage = null)
            return
        }
        if (password.length < 6) {
            _uiState.value = _uiState.value.copy(errorMessage = "Password must be at least 6 characters.", successMessage = null)
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            try {
                val authResult = auth.createUserWithEmailAndPassword(email.trim(), password).await()
                authResult.user?.let { user ->
                    try {
                        repository.ensureUserProfile(
                            uid = user.uid,
                            email = user.email ?: email.trim(),
                            createdAt = System.currentTimeMillis()
                        )
                    } catch (_: Exception) {}
                }
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = null, successMessage = null)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Failed to sign up.",
                    successMessage = null
                )
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter your email address to reset your password.", successMessage = null)
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, successMessage = null)
            try {
                auth.sendPasswordResetEmail(email.trim()).await()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = null,
                    successMessage = "Password reset link sent to $email. Please check your inbox."
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Failed to send reset email.",
                    successMessage = null
                )
            }
        }
    }

    fun signOut(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.clearPersistence()
                auth.signOut()
                _uiState.value = AuthUiState(currentUser = null)
                onComplete()
            } catch (e: Exception) {
                try { auth.signOut() } catch (_: Exception) {}
                _uiState.value = AuthUiState(currentUser = null)
                onComplete()
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }
}
