package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AdminLocalPreferences
import com.example.core.PreferencesRepository
import com.example.core.UiState
import com.example.core.unwrapFirestoreError
import com.example.data.repository.AdminAuthRepository
import com.example.domain.model.AdminRole
import com.example.domain.model.AdminUser
import com.example.domain.model.AuditLog
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminSessionViewModel(
    private val authRepo: AdminAuthRepository,
    private val prefsRepo: PreferencesRepository,
    private val currentUid: String
) : ViewModel() {

    val adminProfileState: StateFlow<UiState<AdminUser?>> = authRepo.observeAdminProfile(currentUid)
        .map<AdminUser?, UiState<AdminUser?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            Log.w("AdminSessionVM", "Failed observing admin profile", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to verify admin access"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val allAdminsState: StateFlow<UiState<List<AdminUser>>> = authRepo.observeAllAdmins()
        .map<List<AdminUser>, UiState<List<AdminUser>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load admins"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val rolesState: StateFlow<UiState<List<AdminRole>>> = authRepo.observeAdminRoles()
        .map<List<AdminRole>, UiState<List<AdminRole>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load RBAC roles"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> = authRepo.observeAuditLogs()
        .map<List<AuditLog>, UiState<List<AuditLog>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load audit logs"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val localPreferences: StateFlow<AdminLocalPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminLocalPreferences())

    private val _isBootstrapping = MutableStateFlow(false)
    val isBootstrapping: StateFlow<Boolean> = _isBootstrapping.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _bootstrapError = MutableStateFlow<String?>(null)
    val bootstrapError: StateFlow<String?> = _bootstrapError.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun bootstrapOwnerSuperAdmin(user: FirebaseUser) {
        viewModelScope.launch {
            _isBootstrapping.value = true
            _bootstrapError.value = null
            val result = authRepo.bootstrapSuperAdmin(user)
            _isBootstrapping.value = false
            result.onFailure { err ->
                _bootstrapError.value = err.localizedMessage ?: "Super Admin initialization failed"
            }
        }
    }

    fun saveAdmin(admin: AdminUser, isNew: Boolean) {
        viewModelScope.launch {
            authRepo.saveAdminUser(admin, isNew)
                .onSuccess { _actionMessage.value = "Admin account saved to Firestore." }
                .onFailure { _actionMessage.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun deleteAdmin(adminId: String) {
        viewModelScope.launch {
            authRepo.deleteAdminUser(adminId)
                .onSuccess { _actionMessage.value = "Admin removed." }
                .onFailure { _actionMessage.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun saveRole(role: AdminRole) {
        viewModelScope.launch {
            authRepo.saveAdminRole(role)
                .onSuccess { _actionMessage.value = "Role '${role.name}' saved." }
                .onFailure { _actionMessage.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun deleteRole(roleId: String) {
        viewModelScope.launch {
            authRepo.deleteAdminRole(roleId)
                .onSuccess { _actionMessage.value = "Role deleted." }
                .onFailure { _actionMessage.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun updateOwnProfile(displayName: String, twoFactorEnabled: Boolean) {
        viewModelScope.launch {
            authRepo.updateOwnProfile(currentUid, displayName, twoFactorEnabled)
                .onSuccess { _actionMessage.value = "Profile updated." }
                .onFailure { _actionMessage.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun updateWidgetVisibility(kpis: Boolean, charts: Boolean, activity: Boolean, health: Boolean) {
        viewModelScope.launch {
            try {
                prefsRepo.updateWidgetVisibility(kpis, charts, activity, health)
                _actionMessage.value = "Dashboard widgets updated."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _actionMessage.value = "Error saving widget preferences: ${e.localizedMessage}"
            }
        }
    }

    fun updateAdminPrefs(compact: Boolean, language: String, alerts: Boolean) {
        viewModelScope.launch {
            try {
                prefsRepo.updateCompactMode(compact)
                prefsRepo.updateLanguage(language)
                prefsRepo.updateAlertsEnabled(alerts)
                _actionMessage.value = "Preferences saved."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _actionMessage.value = "Error: ${e.localizedMessage}"
            }
        }
    }

    fun saveFilterPreset(preset: String) {
        viewModelScope.launch {
            prefsRepo.saveFilterPreset(preset)
            _actionMessage.value = "Filter preset '$preset' saved."
        }
    }

    fun removeFilterPreset(preset: String) {
        viewModelScope.launch {
            prefsRepo.removeFilterPreset(preset)
        }
    }
}
