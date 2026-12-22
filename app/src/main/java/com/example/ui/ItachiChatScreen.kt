package com.example.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.ChatInputBar
import com.example.ui.components.ChatTopBar
import com.example.ui.components.MessageBubble
import com.example.ui.components.SettingsSheet
import com.example.ui.components.WelcomeState
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextPrimary

@Composable
fun ItachiChatScreen(
    viewModel: ChatViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingEvent by viewModel.events.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    val voiceUnavailableText = stringResource(R.string.error_voice_unavailable)
    val voicePromptText = stringResource(R.string.voice_prompt)
    val copiedText = stringResource(R.string.toast_copied)

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.onVoiceResult(spoken)
            }
        }
    }

    LaunchedEffect(pendingEvent) {
        val message = pendingEvent ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeEvent()
    }

    val lastMessageLength = state.messages.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(state.messages.size, lastMessageLength) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    fun launchVoiceInput() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, state.settings.language.code)
                putExtra(RecognizerIntent.EXTRA_PROMPT, voicePromptText)
            }
            speechLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.postMessage(voiceUnavailableText)
        } catch (_: Exception) {
            viewModel.postMessage(voiceUnavailableText)
        }
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("ITACHI AI", text))
        viewModel.postMessage(copiedText)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CrimsonPrimary.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.04f),
                        radius = size.maxDimension * 0.58f
                    )
                )
            },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ObsidianSurfaceHigh,
                    contentColor = TextPrimary,
                    actionColor = CrimsonPrimary
                )
            }
        },
        topBar = {
            ChatTopBar(
                status = state.status,
                autoSpeakEnabled = state.settings.autoSpeak,
                hasMessages = state.messages.isNotEmpty(),
                onToggleAutoSpeak = viewModel::toggleAutoSpeak,
                onNewChat = viewModel::clearConversation,
                onOpenSettings = { viewModel.setSettingsOpen(true) }
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                ChatInputBar(
                    value = state.inputText,
                    isGenerating = state.isGenerating,
                    languageShortLabel = state.settings.language.shortLabel,
                    onValueChange = viewModel::onInputChanged,
                    onSend = { viewModel.sendPrompt() },
                    onStop = viewModel::stopGeneration,
                    onVoiceClick = ::launchVoiceInput,
                    modifier = Modifier.widthIn(max = 760.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (state.messages.isEmpty()) {
                WelcomeState(
                    onStarterSelected = { prompt -> viewModel.sendPrompt(prompt) },
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 720.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(
                        horizontal = 16.dp,
                        vertical = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = state.messages,
                        key = { it.id }
                    ) { msg ->
                        MessageBubble(
                            message = msg,
                            isSpeaking = state.speakingMessageId == msg.id,
                            onSpeakToggle = viewModel::toggleSpeakMessage,
                            onCopy = ::copyToClipboard,
                            onRetry = { failed ->
                                val retry = failed.retryPrompt
                                if (!retry.isNullOrBlank()) {
                                    viewModel.retryPrompt(failed.id, retry)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (state.isSettingsOpen) {
        SettingsSheet(
            settings = state.settings,
            activeModelLabel = state.activeModelLabel,
            hasMessages = state.messages.isNotEmpty(),
            onDismiss = { viewModel.setSettingsOpen(false) },
            onToggleAutoSpeak = { enabled ->
                if (enabled != state.settings.autoSpeak) {
                    viewModel.toggleAutoSpeak()
                }
            },
            onToggleAutoSendVoice = viewModel::setAutoSendVoice,
            onSelectLanguage = viewModel::setSpeechLanguage,
            onSelectPersona = viewModel::setPersona,
            onClearChat = viewModel::clearConversation
        )
    }
}
