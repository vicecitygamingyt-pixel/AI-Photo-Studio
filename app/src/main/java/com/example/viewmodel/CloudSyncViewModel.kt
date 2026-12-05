package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.firebase.SavedStudioPrompt
import com.example.firebase.StudioCloudRepository
import com.example.firebase.UserStudioProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

class CloudSyncViewModel(
    private val repository: StudioCloudRepository,
    private val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<CloudUiState<UserStudioProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserStudioProfile?, CloudUiState<UserStudioProfile?>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing studio profile", rootError)
                emit(CloudUiState.Error(rootError.message ?: "Failed to load cloud profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CloudUiState.Loading
            )

    val savedPromptsState: StateFlow<CloudUiState<List<SavedStudioPrompt>>> =
        repository.observeSavedPrompts(currentUserId)
            .map<List<SavedStudioPrompt>, CloudUiState<List<SavedStudioPrompt>>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing saved prompts", rootError)
                emit(CloudUiState.Error(rootError.message ?: "Failed to load saved prompts"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CloudUiState.Loading
            )

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    fun syncPreferences(
        displayName: String,
        proPlanName: String,
        ecoMemoryMode: Boolean,
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.upsertUserProfile(
                userId = currentUserId,
                displayName = displayName,
                proPlanName = proPlanName,
                ecoMemoryMode = ecoMemoryMode
            )
            _isSyncing.value = false
            res.onSuccess { onResult("Studio preferences synced to Cloud Firestore.") }
                .onFailure { err -> onResult(err.localizedMessage ?: "Cloud sync failed.") }
        }
    }

    fun savePromptToCloud(
        promptText: String,
        styleName: String,
        aspectRatio: String,
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.savePromptPreset(
                userId = currentUserId,
                promptText = promptText,
                styleName = styleName,
                aspectRatio = aspectRatio
            )
            _isSyncing.value = false
            res.onSuccess { onResult("Prompt saved to Cloud Firestore.") }
                .onFailure { err -> onResult(err.localizedMessage ?: "Unable to save prompt.") }
        }
    }

    fun deletePromptFromCloud(promptId: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val res = repository.deletePromptPreset(currentUserId, promptId)
            res.onSuccess { onResult("Prompt deleted from Cloud.") }
                .onFailure { err -> onResult(err.localizedMessage ?: "Unable to delete prompt.") }
        }
    }

    private companion object {
        const val TAG = "CloudSyncVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
