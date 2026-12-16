package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.RoyalClubAiRepository
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.ui.i18n.tr

private const val TAG = "AiViewModel"

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val messages: List<ChatMessage>) : AiUiState
    data class Success(val messages: List<ChatMessage>) : AiUiState
    data class Error(val message: String, val messages: List<ChatMessage>) : AiUiState
}

data class ChatMessage(
    val role: String, // "user" or "model"
    val text: String
)

class AiViewModel(
    private val aiRepository: RoyalClubAiRepository = RoyalClubAiRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val messagesList = mutableListOf<ChatMessage>()

    init {
        // Initial welcome message from Royal Club AI Assistant
        messagesList.add(
            ChatMessage(
                role = "model",
                text = tr("Welcome to Royal Club Pro AI Assistant! Ask me anything about market rules, Jodi/Panna calculations, wallet deposits, withdrawals, or game timings.")
            )
        )
        _uiState.value = AiUiState.Success(messagesList.toList())
    }

    fun sendMessage(prompt: String) {
        if (prompt.isBlank()) return
        val trimmed = prompt.trim()

        viewModelScope.launch {
            val userMsg = ChatMessage(role = "user", text = trimmed)
            messagesList.add(userMsg)
            _uiState.value = AiUiState.Loading

            try {
                // Convert current history to Firebase AI Content objects
                val history = messagesList.dropLast(1).map { msg ->
                    content(msg.role) { text(msg.text) }
                }

                var modelReply = ""
                aiRepository.chatStream(history = history, userMessage = trimmed) { partialText ->
                    modelReply = partialText
                    val currentMessages = messagesList.toMutableList().apply {
                        // Update or add temporary model response
                        if (isNotEmpty() && last().role == "model") {
                            this[size - 1] = ChatMessage("model", modelReply)
                        } else {
                            add(ChatMessage("model", modelReply))
                        }
                    }
                    _uiState.value = AiUiState.Streaming(currentMessages)
                }

                if (modelReply.isBlank()) {
                    modelReply = tr("I am sorry, I could not generate a response. Please try again.")
                }

                // Ensure final message is recorded properly in messagesList
                if (messagesList.lastOrNull()?.role == "model") {
                    messagesList[messagesList.size - 1] = ChatMessage("model", modelReply)
                } else {
                    messagesList.add(ChatMessage("model", modelReply))
                }

                _uiState.value = AiUiState.Success(messagesList.toList())
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _uiState.value = AiUiState.Error(tr("Generation timed out. Please try again."), messagesList.toList())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _uiState.value = AiUiState.Error(e.localizedMessage ?: tr("AI request failed."), messagesList.toList())
            }
        }
    }

    fun clearChat() {
        messagesList.clear()
        messagesList.add(
            ChatMessage(
                role = "model",
                text = tr("Chat history cleared. How can I assist you with Royal Club Pro today?")
            )
        )
        _uiState.value = AiUiState.Success(messagesList.toList())
    }
}
