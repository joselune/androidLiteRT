package com.jose.localagents.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.Message
import com.jose.localagents.AIEngine
import com.jose.localagents.ChatMessage
import com.jose.localagents.ChatRole
import com.jose.localagents.ChatUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class ChatViewModel(
    private val aiEngine: AIEngine
) : ViewModel() {
    private var conversation: Conversation? = null

    private val _uiState = MutableStateFlow<ChatUiState>(ChatUiState.Idle)
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    val activeBackend: String get() = aiEngine.activeBackendName
    val modelFileName: String get() = aiEngine.modelPath.substringAfterLast("/")
    val availableBackends: List<String> get() = aiEngine.availableBackendNames

    fun onInputChanged(value: String) {
        _inputText.value = value
    }

    fun clearMessages() {
        _messages.value = emptyList()
        _inputText.value = ""
        conversation?.close()
        conversation = aiEngine.createConversation()
    }

    fun switchBackend(name: String) {
        if (_uiState.value is ChatUiState.Sending || _uiState.value is ChatUiState.Initializing) return
        if (name == aiEngine.activeBackendName) return

        conversation?.close()
        conversation = null

        viewModelScope.launch {
            try {
                _uiState.value = ChatUiState.Initializing

                val newConversation = withContext(Dispatchers.IO) {
                    aiEngine.initWithBackend(name)
                    aiEngine.createConversation()
                }
                conversation = newConversation
                _messages.value = emptyList()

                _uiState.value = ChatUiState.Ready
            } catch (e: Exception) {
                _uiState.value = ChatUiState.Error("$name failed: ${e.message}")
            }
        }
    }

    fun releaseEngine() {
        if (_uiState.value is ChatUiState.Sending) return
        conversation?.close()
        conversation = null
        aiEngine.close()
        _uiState.value = ChatUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        conversation?.close()
        aiEngine.close()
    }

    fun initialize() {
        if (_uiState.value is ChatUiState.Initializing || conversation != null) return
        viewModelScope.launch {
            try {
                _uiState.value = ChatUiState.Initializing

                val newConversation = withContext(Dispatchers.IO) {
                    aiEngine.initEngine()
                    aiEngine.createConversation()
                }
                conversation = newConversation

                _uiState.value = ChatUiState.Ready
            } catch (e: Exception) {
                _uiState.value = ChatUiState.Error(e.message ?: "Failed to initialize engine")
            }
        }
    }

    fun sendMessage() {
        val text = _inputText.value.trim()
        val activeConversation = conversation

        if (text.isEmpty()) return
        if (activeConversation == null) {
            _uiState.value = ChatUiState.Error("Conversation is not ready")
            return
        }

        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            text = text,
            role = ChatRole.USER
        )

        val modelMessageId = UUID.randomUUID().toString()

        _messages.value = _messages.value + userMessage + ChatMessage(
            id = modelMessageId,
            text = "",
            role = ChatRole.MODEL
        )

        _inputText.value = ""

        viewModelScope.launch {
            try {
                _uiState.value = ChatUiState.Sending

                val accumulated = StringBuilder()

                activeConversation
                    .sendMessageAsync(text)
                    .collect { message: Message ->
                        accumulated.append(message.toString())

                        val snapshot = accumulated.toString()
                        _messages.value = _messages.value.map { existing ->
                            if (existing.id == modelMessageId) {
                                existing.copy(text = snapshot)
                            } else {
                                existing
                            }
                        }
                    }

                _uiState.value = ChatUiState.Ready
            } catch (e: Exception) {
                _uiState.value = ChatUiState.Error(e.message ?: "Failed to send message")
            }
        }
    }
}