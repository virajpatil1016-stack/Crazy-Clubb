package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AttendanceRecord
import com.example.data.Gym
import com.example.data.GymMember
import com.example.data.GymNotification
import com.example.data.GymRepository
import com.example.data.MembershipPlan
import com.example.data.PaymentRecord
import com.example.data.SUPER_ADMIN_EMAIL
import com.example.data.SaaSPlanTier
import com.example.data.SupportTicket
import com.example.data.Trainer
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.WorkoutDay
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class CrazyClubViewModel(
    private val repository: GymRepository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String,
    val isEmailVerified: Boolean,
) : ViewModel() {

    val isSuperAdmin: Boolean =
        isEmailVerified && userEmail.equals(SUPER_ADMIN_EMAIL, ignoreCase = true)

    private val _selectedRole = MutableStateFlow(UserRole.OWNER)
    val selectedRole: StateFlow<UserRole> = _selectedRole.asStateFlow()

    private val _activeGymIdOverride = MutableStateFlow<String?>(null)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private fun <T> Flow<T>.asUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w("CrazyClubVM", "[$tag] stream error", root)
                emit(UiState.Error(root.message ?: "Unable to sync $tag"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).asUiState("profile")

    val myGyms: StateFlow<UiState<List<Gym>>> =
        repository.observeMyGyms().asUiState("gyms")

    val activeGym: StateFlow<Gym?> =
        myGyms.map { state ->
            val list = (state as? UiState.Success)?.data.orEmpty()
            val override = _activeGymIdOverride.value
            list.firstOrNull { it.id == override } ?: list.firstOrNull()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val members: StateFlow<UiState<List<GymMember>>> =
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList()) else repository.observeMembers(gym.id)
        }.asUiState("members")

    val plans: StateFlow<UiState<List<MembershipPlan>>> =
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList()) else repository.observePlans(gym.id)
        }.asUiState("plans")

    val trainers: StateFlow<UiState<List<Trainer>>> =
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList()) else repository.observeTrainers(gym.id)
        }.asUiState("trainers")

    val payments: StateFlow<UiState<List<PaymentRecord>>> =
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList()) else repository.observePayments(gym.id)
        }.asUiState("payments")

    val attendance: StateFlow<UiState<List<AttendanceRecord>>> =
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList()) else repository.observeAttendance(gym.id)
        }.asUiState("attendance")

    val workouts: StateFlow<UiState<List<WorkoutDay>>> =
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList()) else repository.observeWorkouts(gym.id)
        }.asUiState("workouts")

    val notifications: StateFlow<UiState<List<GymNotification>>> =
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList()) else repository.observeNotifications(gym.id)
        }.asUiState("notifications")

    val myTickets: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeMySupportTickets().asUiState("my_tickets")

    val allGymsAdmin: StateFlow<UiState<List<Gym>>> =
        (if (isSuperAdmin) repository.observeAllGymsForAdmin() else flowOf(emptyList()))
            .asUiState("admin_gyms")

    val allTicketsAdmin: StateFlow<UiState<List<SupportTicket>>> =
        (if (isSuperAdmin) repository.observeAllSupportTicketsForAdmin() else flowOf(emptyList()))
            .asUiState("admin_tickets")

    fun switchRole(role: UserRole) {
        if (role == UserRole.ADMIN && !isSuperAdmin) return
        _selectedRole.value = role
    }

    fun selectGym(gymId: String) {
        _activeGymIdOverride.value = gymId
    }

    fun clearMessage() {
        _message.value = null
    }

    fun postMessage(msg: String) {
        _message.value = msg
    }

    fun saveLanguageToCloud(langCode: String) {
        viewModelScope.launch {
            repository.updateLanguage(langCode)
        }
    }

    fun createGym(
        name: String,
        city: String,
        address: String,
        phone: String,
        logoUri: String,
        logoPreset: String,
        planTier: SaaSPlanTier,
        loadDemo: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createGym(name, city, address, phone, logoUri, logoPreset, planTier, loadDemo)
            _isBusy.value = false
            res.onSuccess { id ->
                _activeGymIdOverride.value = id
                _message.value = "Gym created & synced to cloud!"
                onSuccess()
            }.onFailure {
                _message.value = it.localizedMessage ?: "Failed to create gym"
            }
        }
    }

    fun updateGymProfile(
        gymId: String,
        name: String,
        city: String,
        address: String,
        phone: String,
        logoUri: String,
        logoPreset: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateGymProfile(gymId, name, city, address, phone, logoUri, logoPreset)
            _isBusy.value = false
            res.onSuccess { _message.value = "Gym profile updated" }
                .onFailure { _message.value = it.localizedMessage ?: "Failed to update gym" }
        }
    }

    fun updateGymSubscription(gymId: String, planTier: SaaSPlanTier, status: String, days: Int = 30) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateGymSubscription(gymId, planTier, status, days)
            _isBusy.value = false
            res.onSuccess { _message.value = "Subscription updated: ${planTier.displayName} ($status)" }
                .onFailure { _message.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun addMember(
        gymId: String,
        fullName: String,
        phone: String,
        email: String,
        plan: MembershipPlan?,
        paidAmountInr: Long,
        trainer: Trainer?,
        workoutSplit: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addMember(gymId, fullName, phone, email, plan, paidAmountInr, trainer, workoutSplit)
            _isBusy.value = false
            res.onSuccess {
                _message.value = "Member added successfully"
                onDone()
            }.onFailure {
                _message.value = it.localizedMessage ?: "Could not add member"
            }
        }
    }

    fun updateMember(
        gymId: String,
        memberId: String,
        fullName: String,
        phone: String,
        email: String,
        planName: String,
        status: String,
        trainerName: String,
        workoutSplit: String,
        dueInr: Long,
        paidInr: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateMember(gymId, memberId, fullName, phone, email, planName, status, trainerName, workoutSplit, dueInr, paidInr)
            _isBusy.value = false
            res.onSuccess {
                _message.value = "Member updated"
                onDone()
            }.onFailure { _message.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun deleteMember(gymId: String, memberId: String) {
        viewModelScope.launch {
            val res = repository.deleteMember(gymId, memberId)
            res.onSuccess { _message.value = "Member removed" }
                .onFailure { _message.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun sendReminder(gymId: String, member: GymMember, onLocalNotify: () -> Unit) {
        viewModelScope.launch {
            val res = repository.sendExpiryReminder(gymId, member)
            res.onSuccess {
                onLocalNotify()
                _message.value = "Expiry reminder sent to ${member.fullName}"
            }.onFailure { _message.value = it.localizedMessage ?: "Reminder failed" }
        }
    }

    fun recordPayment(
        gymId: String,
        memberId: String,
        memberName: String,
        planName: String,
        amountInr: Long,
        method: String,
        onReceiptReady: (PaymentRecord) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.recordPayment(gymId, memberId, memberName, planName, amountInr, method)
            _isBusy.value = false
            res.onSuccess { rec ->
                _message.value = "Payment recorded • Receipt ${rec.receiptNo}"
                onReceiptReady(rec)
            }.onFailure { _message.value = it.localizedMessage ?: "Payment failed" }
        }
    }

    fun addPlan(gymId: String, name: String, durationDays: Long, priceInr: Long, description: String, features: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.addPlan(gymId, name, durationDays, priceInr, description, features)
            res.onSuccess {
                _message.value = "Plan created"
                onDone()
            }.onFailure { _message.value = it.localizedMessage ?: "Failed to create plan" }
        }
    }

    fun deletePlan(gymId: String, planId: String) {
        viewModelScope.launch {
            repository.deletePlan(gymId, planId)
                .onSuccess { _message.value = "Plan deleted" }
                .onFailure { _message.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun addTrainer(gymId: String, name: String, specialty: String, phone: String, shift: String, expYears: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.addTrainer(gymId, name, specialty, phone, shift, expYears)
            res.onSuccess {
                _message.value = "Trainer added"
                onDone()
            }.onFailure { _message.value = it.localizedMessage ?: "Failed to add trainer" }
        }
    }

    fun deleteTrainer(gymId: String, trainerId: String) {
        viewModelScope.launch {
            repository.deleteTrainer(gymId, trainerId)
                .onSuccess { _message.value = "Trainer removed" }
                .onFailure { _message.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun logAttendance(gymId: String, member: GymMember, method: String = "QR") {
        viewModelScope.launch {
            repository.logAttendance(gymId, member, method)
                .onSuccess { _message.value = "${member.fullName} checked in via $method" }
                .onFailure { _message.value = it.localizedMessage ?: "Check-in failed" }
        }
    }

    fun createSupportTicket(gymId: String, gymName: String, subject: String, msg: String, priority: String = "NORMAL", onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.createSupportTicket(gymId, gymName, subject, msg, priority)
                .onSuccess {
                    _message.value = "Support ticket submitted"
                    onDone()
                }.onFailure { _message.value = it.localizedMessage ?: "Submit failed" }
        }
    }

    fun replyTicket(ticketId: String, reply: String, status: String = "RESOLVED", onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.replySupportTicket(ticketId, reply, status)
                .onSuccess {
                    _message.value = "Ticket updated"
                    onDone()
                }.onFailure { _message.value = it.localizedMessage ?: "Reply failed" }
        }
    }

    fun markNotificationRead(gymId: String, notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(gymId, notifId)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
