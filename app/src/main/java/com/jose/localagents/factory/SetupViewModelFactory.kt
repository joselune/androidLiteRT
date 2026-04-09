package com.jose.localagents.factory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.jose.localagents.local.model.ModelManager
import com.jose.localagents.models.SetupViewModel

class SetupViewModelFactory(
    private val modelManager: ModelManager
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SetupViewModel::class.java)) {
            return SetupViewModel(modelManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}