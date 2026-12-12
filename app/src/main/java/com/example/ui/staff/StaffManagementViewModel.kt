package com.example.ui.staff

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.config.PharmacyConfig
import com.example.data.staff.EphemeralStaffCredentials
import com.example.data.staff.StaffErrorCode
import com.example.data.staff.StaffMember
import com.example.data.staff.StaffOperationException
import com.example.data.staff.StaffPermissionKey
import com.example.data.staff.StaffPermissionPreset
import com.example.data.staff.StaffPermissions
import com.example.data.staff.StaffRepository
import com.example.data.staff.StaffRole
import com.example.data.staff.StaffWorkShift
import com.example.ui.chat.observeNetworkConnectivity
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val STAFF_VM_TAG = "StaffManagementVM"

data class StaffUndoAction(
    val id: Long = System.currentTimeMillis(),
    val staffUid: String,
    val staffName: String,
    val previousPerms: StaffPermissions,
    val newPerms: StaffPermissions
)

data class StaffNoticeEvent(
    val id: Long = System.currentTimeMillis(),
    val errorCode: StaffErrorCode? = null,
    val fallbackMessage: String = "",
    val isError: Boolean = false,
    val isSuccessCreate: Boolean = false,
    val isSuccessReset: Boolean = false,
    val isSuccessShift: Boolean = false,
    val isSuccessSuspend: Boolean = false,
    val isSuccessActivate: Boolean = false
)

data class StaffManagementUiState(
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val errorCode: StaffErrorCode? = null,
    val errorDetail: String? = null,
    val searchQuery: String = "",
    val staffList: List<StaffMember> = emptyList(),
    val filteredStaffList: List<StaffMember> = emptyList(),
    val isSaving: Boolean = false,
    val busyStaffUids: Set<String> = emptySet(),
    val ephemeralCredentials: EphemeralStaffCredentials? = null,
    val undoAction: StaffUndoAction? = null,
    val noticeEvent: StaffNoticeEvent? = null
)

class StaffManagementViewModel(
    private val application: Application,
    private val repository: StaffRepository = StaffRepository(application)
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _remoteStaff = MutableStateFlow<List<StaffMember>>(emptyList())
    private val _optimisticPerms = MutableStateFlow<Map<String, StaffPermissions>>(emptyMap())
    private val _optimisticActive = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private val _isLoading = MutableStateFlow(true)
    private val _errorState = MutableStateFlow<Pair<StaffErrorCode, String>?>(null)
    private val _isSaving = MutableStateFlow(false)
    private val _busyUids = MutableStateFlow<Set<String>>(emptySet())
    private val _ephemeralCredentials = MutableStateFlow<EphemeralStaffCredentials?>(null)
    private val _undoAction = MutableStateFlow<StaffUndoAction?>(null)
    private val _noticeEvent = MutableStateFlow<StaffNoticeEvent?>(null)

    private val isOnlineFlow = observeNetworkConnectivity(application)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    private var listenerJob: Job? = null
    private var currentOwnerName: String = PharmacyConfig.OWNER_NAME

    private val mergedStaffList = combine(
        _remoteStaff,
        _optimisticPerms,
        _optimisticActive
    ) { remote, optPerms, optActive ->
        remote.map { member ->
            var updated = member
            optPerms[member.uid]?.let { updated = updated.copy(perms = it) }
            optActive[member.uid]?.let { updated = updated.copy(active = it) }
            updated
        }
    }

    val uiState: StateFlow<StaffManagementUiState> = combine(
        combine(
            _isLoading,
            isOnlineFlow,
            _errorState,
            _searchQuery,
            mergedStaffList
        ) { loading, online, errorPair, query, list ->
            val q = query.trim().lowercase()
            val filtered = if (q.isBlank()) list else {
                list.filter { m ->
                    m.name.lowercase().contains(q) || m.phone.contains(q)
                }
            }
            StaffBaseSlice(
                isLoading = loading,
                isOffline = !online,
                errorCode = errorPair?.first,
                errorDetail = errorPair?.second,
                searchQuery = query,
                staffList = list,
                filteredStaffList = filtered
            )
        },
        combine(
            _isSaving,
            _busyUids,
            _ephemeralCredentials,
            _undoAction,
            _noticeEvent
        ) { saving, busy, creds, undo, notice ->
            StaffActionSlice(saving, busy, creds, undo, notice)
        }
    ) { base, action ->
        StaffManagementUiState(
            isLoading = base.isLoading,
            isOffline = base.isOffline,
            errorCode = base.errorCode,
            errorDetail = base.errorDetail,
            searchQuery = base.searchQuery,
            staffList = base.staffList,
            filteredStaffList = base.filteredStaffList,
            isSaving = action.isSaving,
            busyStaffUids = action.busyUids,
            ephemeralCredentials = action.credentials,
            undoAction = action.undoAction,
            noticeEvent = action.noticeEvent
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StaffManagementUiState())

    fun startObserving(ownerName: String) {
        currentOwnerName = ownerName.trim().ifBlank { PharmacyConfig.OWNER_NAME }
        if (listenerJob?.isActive == true) return
        restartListener()
    }

    fun retry() {
        restartListener()
    }

    private fun restartListener() {
        listenerJob?.cancel()
        listenerJob = viewModelScope.launch {
            _isLoading.value = true
            _errorState.value = null
            val sessionRes = repository.ensureOwnerFirestoreSession(currentOwnerName)
            if (sessionRes.isFailure) {
                val ex = sessionRes.exceptionOrNull() as? StaffOperationException
                _errorState.value = (ex?.code ?: StaffErrorCode.UNKNOWN) to (ex?.message ?: "Session failed")
                _isLoading.value = false
                return@launch
            }
            repository.observeAllStaff()
                .catch { e ->
                    Log.w(STAFF_VM_TAG, "Staff realtime listener failed", e)
                    val ex = e as? StaffOperationException
                    _errorState.value = (ex?.code ?: StaffErrorCode.UNKNOWN) to (ex?.message ?: e.localizedMessage.orEmpty())
                    _isLoading.value = false
                }
                .collect { members ->
                    _remoteStaff.value = members
                    // Clear optimistic overrides once remote catches up
                    _optimisticPerms.update { map ->
                        map.filter { (uid, optVal) ->
                            val remoteVal = members.firstOrNull { it.uid == uid }?.perms
                            remoteVal != null && remoteVal != optVal
                        }
                    }
                    _optimisticActive.update { map ->
                        map.filter { (uid, optVal) ->
                            val remoteVal = members.firstOrNull { it.uid == uid }?.active
                            remoteVal != null && remoteVal != optVal
                        }
                    }
                    _errorState.value = null
                    _isLoading.value = false
                }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun createStaff(
        fullName: String,
        rawPhone: String,
        password: String,
        role: StaffRole,
        permissions: StaffPermissions,
        shift: StaffWorkShift,
        onSuccess: () -> Unit
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.createStaffMember(
                fullName = fullName,
                rawPhone = rawPhone,
                password = password,
                role = role,
                permissions = permissions,
                shift = shift,
                ownerName = currentOwnerName
            )
            _isSaving.value = false
            result.fold(
                onSuccess = { created ->
                    _ephemeralCredentials.value = EphemeralStaffCredentials(
                        name = created.name,
                        phoneDisplay = created.phone,
                        password = password,
                        role = created.role,
                        isPasswordReset = false
                    )
                    _noticeEvent.value = StaffNoticeEvent(isSuccessCreate = true)
                    onSuccess()
                },
                onFailure = { err ->
                    val ex = err as? StaffOperationException
                    _noticeEvent.value = StaffNoticeEvent(
                        errorCode = ex?.code ?: StaffErrorCode.UNKNOWN,
                        fallbackMessage = err.localizedMessage ?: "Failed to create staff member",
                        isError = true
                    )
                }
            )
        }
    }

    fun togglePermission(member: StaffMember, key: StaffPermissionKey, enabled: Boolean) {
        val prevPerms = member.perms
        val nextPerms = prevPerms.withToggle(key, enabled)
        if (nextPerms == prevPerms) return
        applyOptimisticPermissions(member, prevPerms, nextPerms, offerUndo = true)
    }

    fun applyPreset(member: StaffMember, preset: StaffPermissionPreset) {
        val prevPerms = member.perms
        val nextPerms = StaffPermissions.forPreset(preset, member.role)
        if (nextPerms == prevPerms) return
        applyOptimisticPermissions(member, prevPerms, nextPerms, offerUndo = true)
    }

    fun undoLastPermissionChange() {
        val undo = _undoAction.value ?: return
        _undoAction.value = null
        val member = uiState.value.staffList.firstOrNull { it.uid == undo.staffUid } ?: return
        applyOptimisticPermissions(member, undo.newPerms, undo.previousPerms, offerUndo = false)
    }

    fun consumeUndoAction() {
        _undoAction.value = null
    }

    private fun applyOptimisticPermissions(
        member: StaffMember,
        prevPerms: StaffPermissions,
        nextPerms: StaffPermissions,
        offerUndo: Boolean
    ) {
        _optimisticPerms.update { it + (member.uid to nextPerms) }
        if (offerUndo) {
            _undoAction.value = StaffUndoAction(
                staffUid = member.uid,
                staffName = member.name,
                previousPerms = prevPerms,
                newPerms = nextPerms
            )
        }
        viewModelScope.launch {
            val res = repository.updatePermissions(member.uid, nextPerms, currentOwnerName)
            if (res.isFailure) {
                // Roll back optimistic state on write failure
                _optimisticPerms.update { it - member.uid }
                _undoAction.value = null
                val ex = res.exceptionOrNull() as? StaffOperationException
                _noticeEvent.value = StaffNoticeEvent(
                    errorCode = ex?.code ?: StaffErrorCode.UNKNOWN,
                    fallbackMessage = ex?.message ?: "Failed to update permissions",
                    isError = true
                )
            }
        }
    }

    fun updateShift(member: StaffMember, shift: StaffWorkShift, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busyUids.update { it + member.uid }
            val res = repository.updateShift(member.uid, shift, currentOwnerName)
            _busyUids.update { it - member.uid }
            res.fold(
                onSuccess = {
                    _noticeEvent.value = StaffNoticeEvent(isSuccessShift = true)
                    onDone()
                },
                onFailure = { err ->
                    val ex = err as? StaffOperationException
                    _noticeEvent.value = StaffNoticeEvent(
                        errorCode = ex?.code ?: StaffErrorCode.UNKNOWN,
                        fallbackMessage = err.localizedMessage ?: "Failed to save shift",
                        isError = true
                    )
                }
            )
        }
    }

    fun setStaffActive(member: StaffMember, active: Boolean) {
        _optimisticActive.update { it + (member.uid to active) }
        viewModelScope.launch {
            _busyUids.update { it + member.uid }
            val res = repository.setStaffActive(member.uid, active, currentOwnerName)
            _busyUids.update { it - member.uid }
            res.fold(
                onSuccess = {
                    _noticeEvent.value = StaffNoticeEvent(
                        isSuccessSuspend = !active,
                        isSuccessActivate = active
                    )
                },
                onFailure = { err ->
                    _optimisticActive.update { it - member.uid }
                    val ex = err as? StaffOperationException
                    _noticeEvent.value = StaffNoticeEvent(
                        errorCode = ex?.code ?: StaffErrorCode.UNKNOWN,
                        fallbackMessage = err.localizedMessage ?: "Failed to update status",
                        isError = true
                    )
                }
            )
        }
    }

    fun resetStaffPassword(member: StaffMember, newPassword: String, onSuccess: () -> Unit) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            _busyUids.update { it + member.uid }
            val res = repository.resetStaffPassword(member, newPassword, currentOwnerName)
            _isSaving.value = false
            _busyUids.update { it - member.uid }
            res.fold(
                onSuccess = { updated ->
                    _ephemeralCredentials.value = EphemeralStaffCredentials(
                        name = updated.name,
                        phoneDisplay = updated.phone,
                        password = newPassword,
                        role = updated.role,
                        isPasswordReset = true
                    )
                    _noticeEvent.value = StaffNoticeEvent(isSuccessReset = true)
                    onSuccess()
                },
                onFailure = { err ->
                    val ex = err as? StaffOperationException
                    _noticeEvent.value = StaffNoticeEvent(
                        errorCode = ex?.code ?: StaffErrorCode.UNKNOWN,
                        fallbackMessage = err.localizedMessage ?: "Failed to reset password",
                        isError = true
                    )
                }
            )
        }
    }

    fun dismissCredentialsCard() {
        _ephemeralCredentials.value = null
    }

    fun consumeNotice() {
        _noticeEvent.value = null
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StaffManagementViewModel(application) as T
                }
            }
    }
}

private data class StaffBaseSlice(
    val isLoading: Boolean,
    val isOffline: Boolean,
    val errorCode: StaffErrorCode?,
    val errorDetail: String?,
    val searchQuery: String,
    val staffList: List<StaffMember>,
    val filteredStaffList: List<StaffMember>
)

private data class StaffActionSlice(
    val isSaving: Boolean,
    val busyUids: Set<String>,
    val credentials: EphemeralStaffCredentials?,
    val undoAction: StaffUndoAction?,
    val noticeEvent: StaffNoticeEvent?
)
