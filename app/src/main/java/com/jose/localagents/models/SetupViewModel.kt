package com.jose.localagents.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jose.localagents.BuildConfig
import com.jose.localagents.local.model.ModelManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SetupViewModel(
    private val modelManager: ModelManager
) : ViewModel() {

    sealed class ModelState {
        object Idle : ModelState()
        data class Downloading(val progress: Float) : ModelState()
        data class Error(val message: String) : ModelState()
        data class Success(val message: String) : ModelState()
    }

    private val _state = MutableStateFlow<ModelState>(ModelState.Idle)
    val state: StateFlow<ModelState> = _state

    private val _modelPath = MutableStateFlow<String?>(null)
    val modelPath: StateFlow<String?> = _modelPath.asStateFlow()

    fun downloadModel() {
        viewModelScope.launch {
            try {
                _state.value = ModelState.Downloading(0f)
                val path = modelManager.downloadModel(
                    url = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm?download=true",
                    bearerToken = BuildConfig.HF_BEARER_TOKEN,
                    modelFileName = "gemma-4-E2B-it.litertlm",
                    onProgress = { progress ->
                        _state.value = ModelState.Downloading(progress)
                    }
                )
                _modelPath.value = path
                _state.value = ModelState.Success("Model Downloaded")
            } catch (e: Exception) {
                e.printStackTrace()
                _state.value = ModelState.Error(e.message ?: "Unknown Error")
            }
        }
    }

    fun deleteModel() {
        modelManager.deleteModel("gemma-4-E2B-it.litertlm")
        _modelPath.value = null
        _state.value = ModelState.Success("Model Deleted")
    }
}