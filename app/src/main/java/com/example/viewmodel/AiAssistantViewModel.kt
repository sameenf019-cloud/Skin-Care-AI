package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiSkincareService
import com.example.data.DateUtils
import com.example.model.AppLanguage
import com.example.model.ChatMessage
import com.example.model.RoutineStep
import com.example.model.SkincareProduct
import com.example.model.UserSkinProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object Loading : AiChatUiState
    data class Streaming(val partialText: String) : AiChatUiState
    data class Error(val message: String) : AiChatUiState
}

class AiAssistantViewModel(
    private val aiService: GeminiSkincareService = GeminiSkincareService()
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _chatState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val chatState: StateFlow<AiChatUiState> = _chatState.asStateFlow()

    private val _pendingPhotoUri = MutableStateFlow<Uri?>(null)
    val pendingPhotoUri: StateFlow<Uri?> = _pendingPhotoUri.asStateFlow()

    fun setPendingPhoto(uri: Uri?) {
        _pendingPhotoUri.value = uri
    }

    fun clearConversation() {
        _messages.value = emptyList()
        _chatState.value = AiChatUiState.Idle
        _pendingPhotoUri.value = null
    }

    fun sendMessage(
        context: Context,
        prompt: String,
        profile: UserSkinProfile?,
        routineSteps: List<RoutineStep>,
        products: List<SkincareProduct>,
        language: AppLanguage,
        photoUriWithConsent: Uri? = null
    ) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank() && photoUriWithConsent == null) return
        if (_chatState.value is AiChatUiState.Loading || _chatState.value is AiChatUiState.Streaming) return

        val effectivePrompt = trimmed.ifBlank {
            "Please share gentle, general skincare observations about hydration or balance from this photo."
        }
        val historySnapshot = _messages.value
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = effectivePrompt,
            timestampLabel = DateUtils.currentTimeLabel(),
            attachedImageUri = photoUriWithConsent?.toString()
        )
        _messages.value = historySnapshot + userMsg
        _pendingPhotoUri.value = null
        _chatState.value = AiChatUiState.Loading

        viewModelScope.launch {
            try {
                val bitmap: Bitmap? = if (photoUriWithConsent != null) {
                    decodeScaledBitmap(context, photoUriWithConsent)
                } else null

                var finalReply = ""
                aiService.streamChatReply(
                    historyMessages = historySnapshot,
                    userPrompt = effectivePrompt,
                    attachedBitmap = bitmap,
                    profile = profile,
                    routineSteps = routineSteps,
                    products = products,
                    language = language
                ).collect { partial ->
                    finalReply = partial
                    _chatState.value = AiChatUiState.Streaming(partial)
                }

                if (finalReply.isNotBlank()) {
                    val assistantMsg = ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = finalReply,
                        timestampLabel = DateUtils.currentTimeLabel()
                    )
                    _messages.value = _messages.value + assistantMsg
                    _chatState.value = AiChatUiState.Idle
                } else {
                    _chatState.value = AiChatUiState.Error("Gemini returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI skincare response timed out", e)
                _chatState.value = AiChatUiState.Error("Request timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI skincare assistant error", e)
                _chatState.value = AiChatUiState.Error(
                    e.localizedMessage ?: "Unable to reach SkinCare AI right now. Please try again."
                )
            }
        }
    }

    private suspend fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val raw = BitmapFactory.decodeStream(stream) ?: return@use null
                    val maxDim = 1024
                    if (raw.width <= maxDim && raw.height <= maxDim) {
                        raw
                    } else {
                        val scale = maxDim.toFloat() / maxOf(raw.width, raw.height).toFloat()
                        Bitmap.createScaledBitmap(
                            raw,
                            (raw.width * scale).toInt().coerceAtLeast(1),
                            (raw.height * scale).toInt().coerceAtLeast(1),
                            true
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode photo for AI prompt", e)
                null
            }
        }

    private companion object {
        const val TAG = "AiAssistantViewModel"
    }
}
