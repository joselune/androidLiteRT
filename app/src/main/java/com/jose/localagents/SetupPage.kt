package com.jose.localagents

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jose.localagents.factory.SetupViewModelFactory
import com.jose.localagents.local.model.ModelManager
import com.jose.localagents.models.SetupViewModel
import com.jose.localagents.ui.theme.LocalagentsTheme


class SetupPage : ComponentActivity() {

    private val viewModel: SetupViewModel by viewModels {
        SetupViewModelFactory(
            ModelManager(applicationContext)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val modelManager = ModelManager(applicationContext)
        if (modelManager.modelExists("gemma-4-E2B-it.litertlm")) {
            goToMain()
            return
        }

        enableEdgeToEdge()

        setContent {
            LocalagentsTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SetupScreen(
                        viewModel = viewModel,
                        onDownloadClicked = { viewModel.downloadModel() },
                        onSetupComplete = { goToMain() }
                    )
                }
            }
        }
    }

    private fun goToMain() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    viewModel: SetupViewModel,
    modifier: Modifier = Modifier,
    onDownloadClicked: () -> Unit,
    onSetupComplete: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state) {
        if (state is SetupViewModel.ModelState.Success) {
            onSetupComplete()
        }
    }

    val isDownloading = state is SetupViewModel.ModelState.Downloading
    val buttonEnabled = state is SetupViewModel.ModelState.Idle || state is SetupViewModel.ModelState.Error

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text("Local Agent")
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "Welcome",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Set up your local AI model to start chatting on-device. " +
                                "The model will be downloaded and prepared for use on this device.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = onDownloadClicked,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = buttonEnabled
                    ) {
                        Text("Download model")
                    }

                    DownloadProgressIndicator(state)

                    if (state is SetupViewModel.ModelState.Error) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = (state as SetupViewModel.ModelState.Error).message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadProgressIndicator(state: SetupViewModel.ModelState) {
    val alphaValue: Float
    val progress: Float

    when (state) {
        is SetupViewModel.ModelState.Downloading -> {
            alphaValue = 1f
            progress = state.progress.coerceIn(0f, 1f)
        }
        else -> {
            alphaValue = 0f
            progress = 0f
        }
    }

    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alphaValue)
    )
}
