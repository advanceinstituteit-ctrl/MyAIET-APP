package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiAssistantRepository
import com.example.data.AiPracticeQuestion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AiChatBubble(
    val id: String = UUID.randomUUID().toString(),
    val fromUser: Boolean,
    val text: String,
    val streaming: Boolean = false
)

data class AiAssistantUiState(
    val messages: List<AiChatBubble> = listOf(
        AiChatBubble(
            fromUser = false,
            text = "Namaste! I am your AIET Technical Learning Assistant.\n\nAsk me about Python, Java, C/C++, Web Dev, Linux commands, Docker & Kubernetes, CCNA networking, debugging errors, or tap 'Practice Quiz' to generate instant MCQs."
        )
    ),
    val generating: Boolean = false,
    val error: String? = null,
    val practiceTopic: String = "",
    val practiceQuestions: List<AiPracticeQuestion> = emptyList(),
    val loadingQuiz: Boolean = false
)

class AiAssistantViewModel(
    private val aiRepository: AiAssistantRepository = AiAssistantRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiAssistantUiState())
    val uiState: StateFlow<AiAssistantUiState> = _uiState.asStateFlow()

    fun sendPrompt(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _uiState.value.generating) return

        val historyPairs = _uiState.value.messages
            .drop(1) // skip static welcome message
            .takeLast(12)
            .map { (if (it.fromUser) "user" else "model") to it.text }

        val userBubble = AiChatBubble(fromUser = true, text = clean)
        val assistantId = UUID.randomUUID().toString()
        val placeholderBubble = AiChatBubble(id = assistantId, fromUser = false, text = "", streaming = true)

        _uiState.update {
            it.copy(
                messages = it.messages + userBubble + placeholderBubble,
                generating = true,
                error = null
            )
        }

        viewModelScope.launch {
            try {
                aiRepository.streamTutorReply(historyPairs, clean).collect { partialText ->
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages.map { msg ->
                                if (msg.id == assistantId) msg.copy(text = partialText, streaming = true)
                                else msg
                            }
                        )
                    }
                }
                _uiState.update { state ->
                    state.copy(
                        generating = false,
                        messages = state.messages.map { msg ->
                            if (msg.id == assistantId) msg.copy(streaming = false) else msg
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        generating = false,
                        error = e.localizedMessage ?: "AI tutor request failed. Please check your connection and try again.",
                        messages = state.messages.filterNot { it.id == assistantId && it.text.isBlank() }
                    )
                }
            }
        }
    }

    fun generatePracticeQuiz(topic: String) {
        val clean = topic.trim()
        if (clean.isEmpty() || _uiState.value.loadingQuiz) return
        _uiState.update { it.copy(loadingQuiz = true, practiceTopic = clean, error = null) }
        viewModelScope.launch {
            aiRepository.generatePracticeQuiz(clean)
                .onSuccess { questions ->
                    _uiState.update { it.copy(loadingQuiz = false, practiceQuestions = questions) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            loadingQuiz = false,
                            error = err.localizedMessage ?: "Could not generate practice quiz."
                        )
                    }
                }
        }
    }

    fun clearPracticeQuiz() {
        _uiState.update { it.copy(practiceQuestions = emptyList(), practiceTopic = "") }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun resetChat() {
        _uiState.value = AiAssistantUiState()
    }
}
