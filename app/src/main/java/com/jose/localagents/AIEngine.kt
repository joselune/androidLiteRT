package com.jose.localagents

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig

data class ChatMessage(
    val id: String,
    val text: String,
    val role: ChatRole
)

enum class ChatRole {
    USER,
    MODEL
}

sealed class ChatUiState {
    object Idle : ChatUiState()
    object Initializing : ChatUiState()
    object Ready : ChatUiState()
    object Sending : ChatUiState()
    data class Error(val message: String) : ChatUiState()
}

class AIEngine(
    val modelPath: String,
    val backendCandidates: List<Backend>,
    private val conversationConfig: ConversationConfig?
) {
    private var engine: Engine? = null
    var activeBackendName: String = "Unknown"
        private set

    val availableBackendNames: List<String>
        get() = backendCandidates.map { backendDisplayName(it) }

    fun initEngine() {
        if (engine != null) return
        initWithBackends(backendCandidates)
    }

    fun initWithBackend(name: String) {
        close()
        val backend = backendCandidates.firstOrNull { backendDisplayName(it) == name }
            ?: throw IllegalArgumentException("Unknown backend: $name")
        initWithBackends(listOf(backend))
    }

    private fun initWithBackends(backends: List<Backend>) {
        val errors = mutableListOf<String>()

        for (backend in backends) {
            val name = backendDisplayName(backend)
            var candidate: Engine? = null
            try {
                val config = EngineConfig(modelPath = modelPath, backend = backend)
                candidate = Engine(config)
                candidate.initialize()
                engine = candidate
                activeBackendName = name
                return
            } catch (t: Throwable) {
                try { candidate?.close() } catch (_: Throwable) {}
                errors.add("$name: ${t.message}")
            }
        }

        throw RuntimeException(
            "All backends failed:\n${errors.joinToString("\n")}"
        )
    }

    fun createConversation(): Conversation {
        val eng = engine ?: throw IllegalStateException("Engine not initialized")
        return conversationConfig?.let { eng.createConversation(it) }
            ?: eng.createConversation()
    }

    fun close() {
        engine?.close()
        engine = null
    }

    private fun backendDisplayName(backend: Backend): String = when (backend) {
        is Backend.NPU -> "NPU"
        is Backend.GPU -> "GPU"
        is Backend.CPU -> "CPU"
        else -> backend.toString()
    }
}

