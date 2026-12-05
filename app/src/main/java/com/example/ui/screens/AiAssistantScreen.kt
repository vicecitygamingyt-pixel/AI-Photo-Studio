package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.StudioAssistantRole
import com.example.data.StudioChatMessage
import com.example.data.TranslationLanguage
import com.example.ui.components.AnimatedOutlinedStudioButton
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class AiHubMode(val label: String) {
    CHAT("Gemini Chat"),
    TRANSCRIBE("Transcribe"),
    TRANSLATE("Translate")
}

@Composable
fun AiAssistantScreen(
    hasActivePhoto: Boolean,
    chatRole: StudioAssistantRole,
    chatMessages: List<StudioChatMessage>,
    streamingDraft: String,
    isChatStreaming: Boolean,
    speakReplies: Boolean,
    attachPhoto: Boolean,
    isRecordingChatVoice: Boolean,
    isRecordingTranscribe: Boolean,
    isTranscribing: Boolean,
    transcribedText: String,
    transcriptionError: String?,
    targetLanguage: TranslationLanguage,
    isRecordingTranslate: Boolean,
    isTranslating: Boolean,
    translationSource: String,
    translationOutput: String,
    translationError: String?,
    onSelectRole: (StudioAssistantRole) -> Unit,
    onToggleSpeakReplies: (Boolean) -> Unit,
    onToggleAttachPhoto: (Boolean) -> Unit,
    onSendChat: (String) -> Unit,
    onToggleChatVoiceRecord: () -> Unit,
    onClearChat: () -> Unit,
    onToggleTranscribeRecord: () -> Unit,
    onPickAudioFile: () -> Unit,
    onSendTranscriptToPrompt: (String) -> Unit,
    onSelectLanguage: (TranslationLanguage) -> Unit,
    onToggleTranslateRecord: () -> Unit,
    onSpeakTranslation: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeMode by remember { mutableStateOf(AiHubMode.CHAT) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Gemini AI Studio Hub",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Multi-turn creative chat, audio transcription & voice translation.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Mode Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiHubMode.entries.forEach { mode ->
                    val selected = activeMode == mode
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ElectricCyan.copy(alpha = 0.2f) else StudioSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) ElectricCyan else StudioBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeMode = mode }
                            .testTag("ai_hub_tab_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ElectricCyan else TextPrimary,
                            modifier = Modifier.padding(vertical = 10.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (activeMode) {
                AiHubMode.CHAT -> ChatTabContent(
                    hasActivePhoto = hasActivePhoto,
                    role = chatRole,
                    messages = chatMessages,
                    streamingDraft = streamingDraft,
                    isStreaming = isChatStreaming,
                    speakReplies = speakReplies,
                    attachPhoto = attachPhoto,
                    isRecordingVoice = isRecordingChatVoice,
                    onSelectRole = onSelectRole,
                    onToggleSpeakReplies = onToggleSpeakReplies,
                    onToggleAttachPhoto = onToggleAttachPhoto,
                    onSendChat = onSendChat,
                    onToggleVoiceRecord = onToggleChatVoiceRecord,
                    onClearChat = onClearChat,
                    modifier = Modifier.weight(1f)
                )

                AiHubMode.TRANSCRIBE -> TranscribeTabContent(
                    isRecording = isRecordingTranscribe,
                    isTranscribing = isTranscribing,
                    transcribedText = transcribedText,
                    error = transcriptionError,
                    onToggleRecord = onToggleTranscribeRecord,
                    onPickAudioFile = onPickAudioFile,
                    onUseAsPrompt = onSendTranscriptToPrompt,
                    modifier = Modifier.weight(1f)
                )

                AiHubMode.TRANSLATE -> TranslateTabContent(
                    targetLanguage = targetLanguage,
                    isRecording = isRecordingTranslate,
                    isTranslating = isTranslating,
                    sourceText = translationSource,
                    translatedText = translationOutput,
                    error = translationError,
                    onSelectLanguage = onSelectLanguage,
                    onToggleRecord = onToggleTranslateRecord,
                    onSpeak = onSpeakTranslation,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ChatTabContent(
    hasActivePhoto: Boolean,
    role: StudioAssistantRole,
    messages: List<StudioChatMessage>,
    streamingDraft: String,
    isStreaming: Boolean,
    speakReplies: Boolean,
    attachPhoto: Boolean,
    isRecordingVoice: Boolean,
    onSelectRole: (StudioAssistantRole) -> Unit,
    onToggleSpeakReplies: (Boolean) -> Unit,
    onToggleAttachPhoto: (Boolean) -> Unit,
    onSendChat: (String) -> Unit,
    onToggleVoiceRecord: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingDraft.length) {
        val total = messages.size + if (streamingDraft.isNotEmpty()) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Role pills + Clear
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(StudioAssistantRole.entries) { item ->
                    val selected = role == item
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (selected) LuminousViolet.copy(alpha = 0.25f) else StudioSurface,
                        border = BorderStroke(1.dp, if (selected) LuminousViolet else StudioBorder),
                        modifier = Modifier.clickable { onSelectRole(item) }
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) ElectricCyan else TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            IconButton(onClick = onClearChat) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear chat", tint = TextSecondary)
            }
        }

        // Voice reply + attach photo toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Speak Replies", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(modifier = Modifier.width(6.dp))
                Switch(
                    checked = speakReplies,
                    onCheckedChange = onToggleSpeakReplies,
                    colors = SwitchDefaults.colors(checkedThumbColor = StudioObsidian, checkedTrackColor = ElectricCyan)
                )
            }
            if (hasActivePhoto) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = LuminousViolet, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Include Photo", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = attachPhoto,
                        onCheckedChange = onToggleAttachPhoto,
                        colors = SwitchDefaults.colors(checkedThumbColor = StudioObsidian, checkedTrackColor = LuminousViolet)
                    )
                }
            }
        }

        // Scrollable chat thread
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (messages.isEmpty() && streamingDraft.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Ask ${role.label} anything about photo composition, lighting, retouching, or art prompts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(msg = msg)
                    }
                    if (streamingDraft.isNotEmpty()) {
                        item {
                            ChatBubble(
                                msg = StudioChatMessage(
                                    id = -1L,
                                    isUser = false,
                                    text = streamingDraft
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Input Bar + Voice Mic
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isRecordingVoice) CoralError else StudioSurfaceElevated,
                border = BorderStroke(1.dp, if (isRecordingVoice) CoralError else StudioBorder),
                modifier = Modifier
                    .size(48.dp)
                    .clickable(enabled = !isStreaming) { onToggleVoiceRecord() }
                    .testTag("chat_voice_mic_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = if (isRecordingVoice) "Stop voice message" else "Record voice message",
                        tint = if (isRecordingVoice) TextPrimary else ElectricCyan
                    )
                }
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask Gemini…", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_text_input")
            )

            Surface(
                shape = CircleShape,
                color = if (inputText.isNotBlank() && !isStreaming) ElectricCyan else StudioSurfaceElevated,
                modifier = Modifier
                    .size(48.dp)
                    .clickable(enabled = inputText.isNotBlank() && !isStreaming) {
                        onSendChat(inputText)
                        inputText = ""
                    }
                    .testTag("chat_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isStreaming) {
                        CircularProgressIndicator(
                            color = ElectricCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = if (inputText.isNotBlank()) StudioObsidian else TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: StudioChatMessage) {
    val align = if (msg.isUser) Alignment.End else Alignment.Start
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = align
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (msg.isUser) ElectricCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
            border = BorderStroke(
                1.dp,
                if (msg.isUser) ElectricCyan.copy(alpha = 0.45f) else StudioBorder
            ),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                if (msg.attachedPhotoPreview) {
                    Text(
                        text = "[Attached Editor Photo]",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                }
                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun TranscribeTabContent(
    isRecording: Boolean,
    isTranscribing: Boolean,
    transcribedText: String,
    error: String?,
    onToggleRecord: () -> Unit,
    onPickAudioFile: () -> Unit,
    onUseAsPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioSurfaceElevated,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Audio Transcription", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    text = "Record voice notes or pick an audio file; Gemini transcribes it cleanly for captions or AI image prompts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedOutlinedStudioButton(
                        text = if (isRecording) "Stop Recording" else "Record Audio",
                        icon = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                        enabled = !isTranscribing,
                        onClick = onToggleRecord,
                        testTag = "transcribe_record_button",
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedOutlinedStudioButton(
                        text = "Audio File",
                        icon = Icons.Filled.AudioFile,
                        enabled = !isRecording && !isTranscribing,
                        onClick = onPickAudioFile,
                        testTag = "transcribe_file_button",
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
        }

        if (isTranscribing) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = ElectricCyan, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Transcribing audio via Gemini…", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
            }
        }

        if (error != null) {
            Text(text = error, style = MaterialTheme.typography.bodySmall, color = CoralError)
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = transcribedText.ifBlank { "Transcript will appear here…" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (transcribedText.isBlank()) TextSecondary else TextPrimary
                )
                if (transcribedText.isNotBlank()) {
                    Button(
                        onClick = { onUseAsPrompt(transcribedText) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Use as AI Art Prompt", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun TranslateTabContent(
    targetLanguage: TranslationLanguage,
    isRecording: Boolean,
    isTranslating: Boolean,
    sourceText: String,
    translatedText: String,
    error: String?,
    onSelectLanguage: (TranslationLanguage) -> Unit,
    onToggleRecord: () -> Unit,
    onSpeak: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Translate Spoken Audio Into:", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TranslationLanguage.entries) { lang ->
                val selected = targetLanguage == lang
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) LuminousViolet.copy(alpha = 0.25f) else StudioSurfaceElevated,
                    border = BorderStroke(1.dp, if (selected) LuminousViolet else StudioBorder),
                    modifier = Modifier.clickable { onSelectLanguage(lang) }
                ) {
                    Text(
                        text = lang.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) ElectricCyan else TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        AnimatedOutlinedStudioButton(
            text = if (isRecording) "Stop & Translate" else "Speak to Translate (${targetLanguage.label})",
            icon = if (isRecording) Icons.Filled.Stop else Icons.Filled.Translate,
            enabled = !isTranslating,
            onClick = onToggleRecord,
            testTag = "translate_record_button",
            modifier = Modifier.fillMaxWidth()
        )

        if (isTranslating) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = ElectricCyan, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Translating & speaking…", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
            }
        }

        if (error != null) {
            Text(text = error, style = MaterialTheme.typography.bodySmall, color = CoralError)
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (sourceText.isNotBlank()) {
                    Text("Heard:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Text(sourceText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Text(
                    text = "${targetLanguage.label} Translation:",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                Text(
                    text = translatedText.ifBlank { "Tap the button above, speak, then tap Stop & Translate." },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (translatedText.isBlank()) TextSecondary else TextPrimary
                )
                if (translatedText.isNotBlank()) {
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
                        onClick = onSpeak,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = StudioObsidian),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Speak Translation Again", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
