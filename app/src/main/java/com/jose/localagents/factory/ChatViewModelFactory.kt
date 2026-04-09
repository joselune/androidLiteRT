package com.jose.localagents.factory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.jose.localagents.AIEngine
import com.jose.localagents.models.ChatViewModel

class ChatViewModelFactory(
    private val aiEngine: AIEngine
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
            return ChatViewModel(aiEngine) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}