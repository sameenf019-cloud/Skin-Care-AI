package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DateUtils
import com.example.data.GuestLocalStore
import com.example.data.IngredientGlossary
import com.example.data.SkincareRepository
import com.example.model.AppLanguage
import com.example.model.RoutineCompletion
import com.example.model.RoutinePeriod
import com.example.model.RoutineStep
import com.example.model.SkinProgressLog
import com.example.model.SkinType
import com.example.model.SkincareProduct
import com.example.model.UiState
import com.example.model.UserSkinProfile
import com.example.reminders.ReminderScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SkincareDashboardData(
    val profile: UserSkinProfile,
    val routineSteps: List<RoutineStep>,
    val products: List<SkincareProduct>,
    val progressLogs: List<SkinProgressLog>,
    val completions: List<RoutineCompletion>,
    val routineConflicts: List<String>
)

class SkincareViewModel(
    private val repository: SkincareRepository,
    private val userId: String,
    private val displayName: String,
    private val email: String,
    private val appContext: Context
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized(userId, displayName, email)
                .onFailure { err ->
                    Log.w(TAG, "Initial seed check failed", err)
                }
        }
    }

    val uiState: StateFlow<UiState<SkincareDashboardData>> = combine(
        repository.observeProfile(userId),
        repository.observeRoutineSteps(userId),
        repository.observeProducts(userId),
        repository.observeProgressLogs(userId),
        repository.observeCompletions(userId)
    ) { profile, steps, products, logs, completions ->
        val safeProfile = profile ?: UserSkinProfile(
            userId = userId,
            displayName = displayName.ifBlank { "SkinCare User" },
            email = email
        )
        val conflicts = IngredientGlossary.detectStrongActiveConflicts(steps)
        UiState.Success(
            SkincareDashboardData(
                profile = safeProfile,
                routineSteps = steps,
                products = products,
                progressLogs = logs,
                completions = completions,
                routineConflicts = conflicts
            )
        ) as UiState<SkincareDashboardData>
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.e(TAG, "Error observing SkinCare AI data", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load skincare data."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = UiState.Loading
    )

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun showMessage(msg: String) {
        _actionMessage.value = msg
    }

    fun saveSkinProfile(
        profile: UserSkinProfile,
        regenerateRoutine: Boolean = false,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveProfile(userId, profile.copy(onboardingCompleted = true))
            if (result.isSuccess && regenerateRoutine) {
                repository.regenerateStarterRoutine(
                    userId = userId,
                    skinType = SkinType.fromRaw(profile.skinType),
                    concerns = profile.concerns
                )
            }
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    ReminderScheduler.syncReminders(
                        context = appContext,
                        morningEnabled = profile.morningReminderEnabled,
                        morningTime = profile.morningReminderTime,
                        eveningEnabled = profile.eveningReminderEnabled,
                        eveningTime = profile.eveningReminderTime,
                        trackingEnabled = profile.trackingReminderEnabled
                    )
                    _actionMessage.value = "Skin profile saved."
                    onComplete()
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "Could not save skin profile."
                }
            )
        }
    }

    fun updateLanguage(currentProfile: UserSkinProfile, language: AppLanguage) {
        viewModelScope.launch {
            repository.saveProfile(userId, currentProfile.copy(language = language.label))
                .onSuccess { _actionMessage.value = "Language set to ${language.label}." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to change language." }
        }
    }

    fun updateReminderSettings(updatedProfile: UserSkinProfile) {
        viewModelScope.launch {
            repository.saveProfile(userId, updatedProfile)
                .onSuccess {
                    ReminderScheduler.syncReminders(
                        context = appContext,
                        morningEnabled = updatedProfile.morningReminderEnabled,
                        morningTime = updatedProfile.morningReminderTime,
                        eveningEnabled = updatedProfile.eveningReminderEnabled,
                        eveningTime = updatedProfile.eveningReminderTime,
                        trackingEnabled = updatedProfile.trackingReminderEnabled
                    )
                    _actionMessage.value = "Reminder preferences updated."
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Could not update reminders."
                }
        }
    }

    fun toggleStepCompletion(step: RoutineStep, allSteps: List<RoutineStep>) {
        viewModelScope.launch {
            val today = DateUtils.todayIso()
            repository.toggleRoutineStepCompletion(userId, step, today, allSteps)
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Failed to update step completion."
                }
        }
    }

    fun saveRoutineStep(step: RoutineStep, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveRoutineStep(userId, step.copy(demoItem = false))
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Routine step saved."
                    onSuccess()
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "Could not save routine step."
                }
            )
        }
    }

    fun deleteRoutineStep(stepId: String) {
        viewModelScope.launch {
            repository.deleteRoutineStep(userId, stepId)
                .onSuccess { _actionMessage.value = "Routine step removed." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not remove step." }
        }
    }

    fun saveProduct(product: SkincareProduct, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveProduct(userId, product.copy(demoItem = false))
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = "${product.name} saved to library."
                    onSuccess()
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "Could not save product."
                }
            )
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(userId, productId)
                .onSuccess { _actionMessage.value = "Product removed." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete product." }
        }
    }

    fun saveProgressLog(
        log: SkinProgressLog,
        pickedPhotoUri: Uri?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val privatePhotoUri = try {
                if (pickedPhotoUri != null) {
                    GuestLocalStore.copyPhotoToAppPrivateStorage(appContext, pickedPhotoUri)
                } else {
                    log.localPhotoUri
                }
            } catch (e: Exception) {
                _isBusy.value = false
                _actionMessage.value = e.localizedMessage ?: "Could not store photo privately."
                return@launch
            }
            val result = repository.saveProgressLog(
                userId,
                log.copy(localPhotoUri = privatePhotoUri, demoItem = false)
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Skin progress entry logged."
                    onSuccess()
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "Could not save skin entry."
                }
            )
        }
    }

    fun deleteProgressLog(logId: String) {
        viewModelScope.launch {
            repository.deleteProgressLog(userId, logId)
                .onSuccess { _actionMessage.value = "Journal entry deleted." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete entry." }
        }
    }

    fun clearAllProgressPhotos(logs: List<SkinProgressLog>) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.clearAllProgressPhotos(userId, logs)
                .onSuccess { _actionMessage.value = "All private progress photos cleared." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to clear photos." }
            _isBusy.value = false
        }
    }

    fun clearDemoData() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.clearDemoData(userId)
                .onSuccess { _actionMessage.value = "Demo sample items removed." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to clear demo data." }
            _isBusy.value = false
        }
    }

    fun deleteAllDataAndReset(onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteAllUserData(userId)
                .onSuccess {
                    _actionMessage.value = "All personal data deleted."
                    onDone()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to delete data." }
            _isBusy.value = false
        }
    }

    private companion object {
        const val TAG = "SkincareViewModel"
    }
}
