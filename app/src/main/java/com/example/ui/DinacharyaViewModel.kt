package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiDayPlan
import com.example.data.AiPlannerService
import com.example.data.ChallengeLog
import com.example.data.ChallengeStatus
import com.example.data.CoachAssignmentRequest
import com.example.data.DietPreference
import com.example.data.DinacharyaCatalog
import com.example.data.DinacharyaRepository
import com.example.data.ExerciseLevel
import com.example.data.MeasurementLog
import com.example.data.PurchasedSupplement
import com.example.data.SpecialistProfile
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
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

private const val TAG = "DinacharyaViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiPlannerUiState {
    data object Idle : AiPlannerUiState
    data object Loading : AiPlannerUiState
    data class Success(val plan: AiDayPlan) : AiPlannerUiState
    data class Error(val message: String) : AiPlannerUiState
}

data class CheckoutItem(
    val productId: String,
    val name: String,
    val priceDisplay: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class DinacharyaViewModel(
    private val userId: String,
    private val defaultDisplayName: String,
    private val isEmailVerifiedAdmin: Boolean,
    private val repository: DinacharyaRepository,
    private val aiPlannerService: AiPlannerService
) : ViewModel() {

    private val todayKey = DinacharyaCatalog.todayDateKey()

    val isAdmin: StateFlow<Boolean> = repository.observeAdminDoc(userId)
        .map { hasAdminDoc -> hasAdminDoc || isEmailVerifiedAdmin }
        .catch { emit(isEmailVerifiedAdmin) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = isEmailVerifiedAdmin
        )

    val specialistsState: StateFlow<DataUiState<List<SpecialistProfile>>> = repository.observeSpecialists(userId)
        .map<List<SpecialistProfile>, DataUiState<List<SpecialistProfile>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(DataUiState.Error((firestoreError ?: error).message ?: "Failed to load coaches"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val myCoachRequestsState: StateFlow<DataUiState<List<CoachAssignmentRequest>>> = repository.observeMyCoachRequests(userId)
        .map<List<CoachAssignmentRequest>, DataUiState<List<CoachAssignmentRequest>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(DataUiState.Error((firestoreError ?: error).message ?: "Failed to load requests"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val allCoachRequestsState: StateFlow<DataUiState<List<CoachAssignmentRequest>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) {
                flowOf<DataUiState<List<CoachAssignmentRequest>>>(DataUiState.Success(emptyList()))
            } else {
                repository.observeAllCoachRequests(userId)
                    .map<List<CoachAssignmentRequest>, DataUiState<List<CoachAssignmentRequest>>> { DataUiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(DataUiState.Error((firestoreError ?: error).message ?: "Failed to load all coach requests"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val profileState: StateFlow<DataUiState<UserProfile?>> = repository.observeProfile(userId)
        .map<UserProfile?, DataUiState<UserProfile?>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(DataUiState.Error((firestoreError ?: error).message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val measurementsState: StateFlow<DataUiState<List<MeasurementLog>>> = repository.observeMeasurements(userId)
        .map<List<MeasurementLog>, DataUiState<List<MeasurementLog>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(DataUiState.Error((firestoreError ?: error).message ?: "Failed to load measurements"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val challengesState: StateFlow<DataUiState<List<ChallengeLog>>> = repository.observeChallenges(userId)
        .map<List<ChallengeLog>, DataUiState<List<ChallengeLog>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(DataUiState.Error((firestoreError ?: error).message ?: "Failed to load challenge history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val stackState: StateFlow<DataUiState<List<PurchasedSupplement>>> = repository.observeStack(userId)
        .map<List<PurchasedSupplement>, DataUiState<List<PurchasedSupplement>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(DataUiState.Error((firestoreError ?: error).message ?: "Failed to load supplement stack"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val savedAiPlanState: StateFlow<DataUiState<AiDayPlan?>> = repository.observeLatestAiPlan(userId, todayKey)
        .map<AiDayPlan?, DataUiState<AiDayPlan?>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(DataUiState.Error((firestoreError ?: error).message ?: "Failed to load AI day plan"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    private val _aiPlannerUiState = MutableStateFlow<AiPlannerUiState>(AiPlannerUiState.Idle)
    val aiPlannerUiState: StateFlow<AiPlannerUiState> = _aiPlannerUiState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _checkoutItem = MutableStateFlow<CheckoutItem?>(null)
    val checkoutItem: StateFlow<CheckoutItem?> = _checkoutItem.asStateFlow()

    private val _purchaseConfirmed = MutableStateFlow(false)
    val purchaseConfirmed: StateFlow<Boolean> = _purchaseConfirmed.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    fun currentProfileOrDefault(): UserProfile {
        val loaded = (profileState.value as? DataUiState.Success)?.data
        return loaded ?: UserProfile(
            userId = userId,
            displayName = defaultDisplayName.ifBlank { "Rohan Nair" }
        )
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun openCheckout(item: CheckoutItem) {
        _purchaseConfirmed.value = false
        _checkoutItem.value = item
    }

    fun dismissCheckout() {
        _checkoutItem.value = null
        _purchaseConfirmed.value = false
    }

    fun completeInAppPurchase() {
        val item = _checkoutItem.value ?: return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.addPurchasedSupplement(
                productId = item.productId,
                name = item.name,
                priceDisplay = item.priceDisplay,
                channel = "in_app"
            )
            _isSaving.value = false
            result.onSuccess {
                _purchaseConfirmed.value = true
                _actionMessage.value = "Added ${item.name} to your daily stack."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Purchase could not be saved."
            }
        }
    }

    fun logWebsiteStoreVisit(productId: String, name: String, priceDisplay: String) {
        viewModelScope.launch {
            repository.addPurchasedSupplement(
                productId = productId,
                name = name,
                priceDisplay = priceDisplay,
                channel = "website"
            )
        }
    }

    fun completeOnboarding(profile: UserProfile, onSaved: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val resolved = profile.copy(
                userId = userId,
                displayName = profile.displayName.ifBlank { defaultDisplayName.ifBlank { "Rohan Nair" } },
                onboardingDone = true
            )
            val result = repository.saveProfile(resolved)
            if (result.isSuccess) {
                repository.logMeasurement(
                    dateLabel = DinacharyaCatalog.todayDateLabel(),
                    weightKg = resolved.weightKg,
                    waistCm = resolved.waistCm
                )
                repository.upsertChallengeStatus(
                    dateKey = todayKey,
                    dateLabel = DinacharyaCatalog.todayDateLabel(),
                    exerciseLevel = ExerciseLevel.fromKey(resolved.exerciseLevel),
                    alarmTimeLabel = resolved.alarmTime,
                    status = ChallengeStatus.DUE
                )
                _actionMessage.value = "Profile synced. Your daily routine is ready."
                onSaved()
            } else {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to save profile."
            }
            _isSaving.value = false
        }
    }

    fun saveProfileMeasurements(profile: UserProfile) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveProfile(
                profile.copy(
                    userId = userId,
                    onboardingDone = true
                )
            )
            _isSaving.value = false
            result.onSuccess {
                _actionMessage.value = "Measurements synced to your account."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not save measurements."
            }
        }
    }

    fun updateExerciseLevel(level: ExerciseLevel) {
        viewModelScope.launch {
            val result = repository.updateExerciseLevel(level)
            result.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update exercise level."
            }
        }
    }

    fun updateDietPreference(diet: DietPreference) {
        viewModelScope.launch {
            val result = repository.updateDietPreference(diet)
            result.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update diet preference."
            }
        }
    }

    fun updateNotificationsEnabled(enabled: Boolean, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.updateNotificationsEnabled(enabled)
            result.onSuccess {
                onDone(enabled)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update notification preference."
            }
        }
    }

    fun updateGymPreference(goesToGym: Boolean, gymFocus: String) {
        viewModelScope.launch {
            val result = repository.updateGymPreference(goesToGym, gymFocus)
            result.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update gym preference."
            }
        }
    }

    fun requestCoachAssignment(specialist: SpecialistProfile, notes: String, onDone: () -> Unit) {
        val userName = currentProfileOrDefault().displayName
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.submitCoachRequest(userName, specialist, notes)
            _isSaving.value = false
            result.onSuccess {
                _actionMessage.value = "Request sent for ${specialist.name}."
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not submit coach request."
            }
        }
    }

    fun cancelCoachRequest(requestId: String) {
        viewModelScope.launch {
            val result = repository.deleteCoachRequest(requestId)
            result.onSuccess {
                _actionMessage.value = "Coach request removed."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not remove coach request."
            }
        }
    }

    fun saveSpecialist(specialist: SpecialistProfile, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveSpecialist(specialist)
            _isSaving.value = false
            result.onSuccess {
                _actionMessage.value = if (specialist.id.isBlank()) "Profile added." else "Profile updated."
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not save specialist profile."
            }
        }
    }

    fun toggleSpecialistActive(specialistId: String, active: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleSpecialistActive(specialistId, active)
            result.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update availability."
            }
        }
    }

    fun deleteSpecialist(specialistId: String) {
        viewModelScope.launch {
            val result = repository.deleteSpecialist(specialistId)
            result.onSuccess {
                _actionMessage.value = "Specialist profile deleted."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not delete specialist."
            }
        }
    }

    fun updateCoachRequestStatus(requestId: String, status: String) {
        viewModelScope.launch {
            val result = repository.updateCoachRequestStatus(requestId, status)
            result.onSuccess {
                _actionMessage.value = if (status == "assigned") "Coach assigned to member." else "Request declined."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update request status."
            }
        }
    }

    fun updateTodayChallengeStatus(status: ChallengeStatus) {
        val profile = currentProfileOrDefault()
        val level = ExerciseLevel.fromKey(profile.exerciseLevel)
        val wakeBase = profile.wakeTime.ifBlank { profile.alarmTime }
        val alarmLabel = if (status == ChallengeStatus.DELAYED) {
            DinacharyaCatalog.addMinutesToTimeLabel(wakeBase, 10)
        } else {
            wakeBase
        }
        viewModelScope.launch {
            val result = repository.upsertChallengeStatus(
                dateKey = todayKey,
                dateLabel = DinacharyaCatalog.todayDateLabel(),
                exerciseLevel = level,
                alarmTimeLabel = alarmLabel,
                status = status
            )
            result.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update challenge status."
            }
        }
    }

    fun logMeasurementEntry(weightKg: Double, waistCm: Double, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.logMeasurement(
                dateLabel = DinacharyaCatalog.todayDateLabel(),
                weightKg = weightKg,
                waistCm = waistCm
            )
            if (result.isSuccess) {
                val profile = currentProfileOrDefault()
                repository.saveProfile(
                    profile.copy(
                        userId = userId,
                        weightKg = weightKg.coerceIn(25.0, 300.0),
                        waistCm = waistCm.coerceIn(40.0, 200.0),
                        onboardingDone = true
                    )
                )
                _actionMessage.value = "Measurement entry logged."
                onDone()
            } else {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Could not log measurement."
            }
            _isSaving.value = false
        }
    }

    fun generateAiDayPlan(profile: UserProfile) {
        if (profile.safeModeActive) {
            _aiPlannerUiState.value = AiPlannerUiState.Error(
                "Safe Mode is active. Automated AI day plans are paused for under-18s and medical flags."
            )
            return
        }
        viewModelScope.launch {
            _aiPlannerUiState.value = AiPlannerUiState.Loading
            try {
                val metrics = DinacharyaCatalog.calculateHealthMetrics(profile)
                val generated = aiPlannerService.generateDayPlan(profile, metrics)
                val plan = AiDayPlan(
                    id = todayKey,
                    userId = userId,
                    dateKey = todayKey,
                    summary = generated.summary,
                    slots = generated.slots
                )
                _aiPlannerUiState.value = AiPlannerUiState.Success(plan)
                repository.saveAiDayPlan(
                    dateKey = todayKey,
                    summary = generated.summary,
                    slots = generated.slots
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI day plan generation timed out", e)
                _aiPlannerUiState.value = AiPlannerUiState.Error(
                    "Generation timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI day plan generation failed", e)
                _aiPlannerUiState.value = AiPlannerUiState.Error(
                    e.localizedMessage ?: "Unable to generate AI day plan right now."
                )
            }
        }
    }
}
