package com.example.ui.staff

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.staff.StaffErrorCode
import com.example.data.staff.StaffMember
import com.example.data.staff.StaffOperationException
import com.example.data.staff.StaffRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val STAFF_SESSION_TAG = "StaffSessionVM"
private const val SHIFT_POLL_INTERVAL_MS = 30_000L

data class StaffSessionUiState(
    val activeStaff: StaffMember? = null,
    val isSigningIn: Boolean = false,
    val loginErrorCode: StaffErrorCode? = null,
    val kickoutCode: StaffErrorCode? = null,
    val isChangingPassword: Boolean = false,
    val changePasswordErrorCode: StaffErrorCode? = null,
    val changePasswordSuccess: Boolean = false
)

class StaffSessionViewModel(
    application: Application,
    private val repository: StaffRepository = StaffRepository(application)
) : ViewModel() {

    private val _uiState = MutableStateFlow(StaffSessionUiState())
    val uiState: StateFlow<StaffSessionUiState> = _uiState.asStateFlow()

    private var staffListenerJob: Job? = null
    private var shiftMonitorJob: Job? = null

    init {
        restoreSessionIfPresent()
    }

    private fun restoreSessionIfPresent() {
        viewModelScope.launch {
            val result = repository.restoreActiveStaffSession()
            result.onSuccess { restored ->
                if (restored != null) {
                    activateSession(restored)
                }
            }
        }
    }

    fun signInAsStaff(
        rawPhone: String,
        password: String,
        onSuccess: (StaffMember) -> Unit
    ) {
        if (_uiState.value.isSigningIn) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSigningIn = true, loginErrorCode = null) }
            val result = repository.signInAsStaff(rawPhone, password)
            result.fold(
                onSuccess = { member ->
                    _uiState.update { it.copy(isSigningIn = false, loginErrorCode = null) }
                    activateSession(member)
                    onSuccess(member)
                },
                onFailure = { err ->
                    val ex = err as? StaffOperationException
                    _uiState.update {
                        it.copy(
                            isSigningIn = false,
                            loginErrorCode = ex?.code ?: StaffErrorCode.UNKNOWN
                        )
                    }
                }
            )
        }
    }

    private fun activateSession(member: StaffMember) {
        _uiState.update {
            it.copy(
                activeStaff = member,
                loginErrorCode = null,
                kickoutCode = null
            )
        }
        startRealtimeGuard(member.uid)
    }

    private fun startRealtimeGuard(uid: String) {
        staffListenerJob?.cancel()
        shiftMonitorJob?.cancel()

        staffListenerJob = viewModelScope.launch {
            repository.observeStaffMember(uid)
                .catch { e ->
                    Log.w(STAFF_SESSION_TAG, "Realtime staff guard stream error: ${e.message}")
                }
                .collect { liveMember ->
                    when {
                        liveMember == null -> {
                            forceKickOut(StaffErrorCode.ACCOUNT_SUSPENDED)
                        }
                        liveMember.replaced -> {
                            forceKickOut(StaffErrorCode.ACCOUNT_REPLACED)
                        }
                        !liveMember.active -> {
                            forceKickOut(StaffErrorCode.ACCOUNT_SUSPENDED)
                        }
                        !liveMember.shift.isWithinShiftNow() -> {
                            forceKickOut(StaffErrorCode.OUTSIDE_SHIFT)
                        }
                        else -> {
                            _uiState.update { it.copy(activeStaff = liveMember) }
                        }
                    }
                }
        }

        // Periodic 30-second shift boundary check so staff are signed out right when their shift ends
        shiftMonitorJob = viewModelScope.launch {
            while (isActive) {
                delay(SHIFT_POLL_INTERVAL_MS)
                val current = _uiState.value.activeStaff ?: break
                if (!current.shift.isWithinShiftNow()) {
                    forceKickOut(StaffErrorCode.OUTSIDE_SHIFT)
                    break
                }
            }
        }
    }

    private fun forceKickOut(reason: StaffErrorCode) {
        staffListenerJob?.cancel()
        shiftMonitorJob?.cancel()
        repository.signOutStaff()
        _uiState.update {
            it.copy(
                activeStaff = null,
                kickoutCode = reason
            )
        }
    }

    fun logoutStaff() {
        staffListenerJob?.cancel()
        shiftMonitorJob?.cancel()
        repository.signOutStaff()
        _uiState.update {
            StaffSessionUiState()
        }
    }

    fun changeOwnPassword(currentPassword: String, newPassword: String) {
        if (_uiState.value.isChangingPassword) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isChangingPassword = true,
                    changePasswordErrorCode = null,
                    changePasswordSuccess = false
                )
            }
            val result = repository.changeOwnStaffPassword(currentPassword, newPassword)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isChangingPassword = false,
                            changePasswordErrorCode = null,
                            changePasswordSuccess = true
                        )
                    }
                },
                onFailure = { err ->
                    val ex = err as? StaffOperationException
                    _uiState.update {
                        it.copy(
                            isChangingPassword = false,
                            changePasswordErrorCode = ex?.code ?: StaffErrorCode.UNKNOWN,
                            changePasswordSuccess = false
                        )
                    }
                }
            )
        }
    }

    fun clearLoginError() {
        _uiState.update { it.copy(loginErrorCode = null) }
    }

    fun consumeKickout() {
        _uiState.update { it.copy(kickoutCode = null) }
    }

    fun clearChangePasswordState() {
        _uiState.update {
            it.copy(
                changePasswordErrorCode = null,
                changePasswordSuccess = false
            )
        }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StaffSessionViewModel(application) as T
                }
            }
    }
}
