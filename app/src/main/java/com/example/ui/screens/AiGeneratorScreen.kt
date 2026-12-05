package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ExportFormat
import com.example.data.GeneratorAspectRatio
import com.example.data.GeneratorStyle
import com.example.data.GeneratorUiState
import com.example.data.ShareTarget
import com.example.ui.components.AiProcessingScannerOverlay
import com.example.ui.components.AnimatedOutlinedStudioButton
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.ProGold
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AiGeneratorScreen(
    prompt: String,
    selectedStyle: GeneratorStyle,
    selectedRatio: GeneratorAspectRatio,
    useProQuality: Boolean,
    isEnhancingPrompt: Boolean,
    isRecordingVoicePrompt: Boolean,
    uiState: GeneratorUiState,
    onPromptChange: (String) -> Unit,
    onEnhancePrompt: () -> Unit,
    onToggleVoicePrompt: () -> Unit,
    onSavePromptToCloud: (() -> Unit)? = null,
    onSelectStyle: (GeneratorStyle) -> Unit,
    onSelectRatio: (GeneratorAspectRatio) -> Unit,
    onToggleProQuality: (Boolean) -> Unit,
    onGenerate: () -> Unit,
    onOpenInEditor: (Bitmap) -> Unit,
    onSaveHd: (Bitmap, ExportFormat) -> Unit,
    onShare: (Bitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    val starterIdeas = listOf(
        "Astronaut standing in a neon bioluminescent rainforest",
        "Luxury minimalist perfume bottle on obsidian marble",
        "Cozy rainy Kyoto alley glowing with paper lanterns"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "AI Photo Generator",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Synthesize original photography & artwork from text via Gemini Nano Banana.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Prompt input + AI Enhance Prompt button
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = onPromptChange,
                        label = { Text("Describe your vision") },
                        placeholder = { Text("e.g., Golden hour alpine cabin reflected in crystal lake") },
                        minLines = 3,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = StudioBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = ElectricCyan
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generator_prompt_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = LuminousViolet.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, LuminousViolet.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .clickable(enabled = prompt.isNotBlank() && !isEnhancingPrompt) { onEnhancePrompt() }
                                    .testTag("enhance_prompt_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isEnhancingPrompt) {
                                        CircularProgressIndicator(
                                            color = ElectricCyan,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Enhance", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (isRecordingVoicePrompt) CoralError.copy(alpha = 0.25f) else StudioSurfaceElevated,
                                border = BorderStroke(1.dp, if (isRecordingVoicePrompt) CoralError else StudioBorder),
                                modifier = Modifier
                                    .clickable(enabled = !isEnhancingPrompt) { onToggleVoicePrompt() }
                                    .testTag("voice_prompt_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isRecordingVoicePrompt) Icons.Filled.Stop else Icons.Filled.Mic,
                                        contentDescription = "Voice prompt",
                                        tint = if (isRecordingVoicePrompt) CoralError else ElectricCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isRecordingVoicePrompt) "Stop" else "Voice",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                }
                            }

                            if (onSavePromptToCloud != null && prompt.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = StudioSurfaceElevated,
                                    border = BorderStroke(1.dp, StudioBorder),
                                    modifier = Modifier
                                        .clickable { onSavePromptToCloud() }
                                        .testTag("save_prompt_cloud_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.BookmarkAdd,
                                            contentDescription = "Save prompt to Cloud",
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Save",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ElectricCyan
                                        )
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("2K Pro", style = MaterialTheme.typography.labelMedium, color = ProGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = useProQuality,
                                onCheckedChange = onToggleProQuality,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = StudioObsidian,
                                    checkedTrackColor = ProGold
                                )
                            )
                        }
                    }
                }
            }

            // Starter Ideas
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(starterIdeas) { idea ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.clickable { onPromptChange(idea) }
                        ) {
                            Text(
                                text = idea,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Artistic Styles
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Artistic Style", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GeneratorStyle.entries) { style ->
                            val selected = selectedStyle == style
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ElectricCyan.copy(alpha = 0.18f) else StudioSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) ElectricCyan else StudioBorder),
                                modifier = Modifier
                                    .clickable { onSelectStyle(style) }
                                    .testTag("style_${style.name.lowercase()}")
                            ) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) ElectricCyan else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Aspect Ratios
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GeneratorAspectRatio.entries.forEach { ratio ->
                            val selected = selectedRatio == ratio
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) LuminousViolet.copy(alpha = 0.24f) else StudioSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) LuminousViolet else StudioBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectRatio(ratio) }
                                    .testTag("ratio_${ratio.label}")
                            ) {
                                Text(
                                    text = ratio.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) ElectricCyan else TextPrimary,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Generate Button
            item {
                AnimatedOutlinedStudioButton(
                    text = if (uiState is GeneratorUiState.Loading) "Synthesizing…" else "Generate Artwork",
                    icon = Icons.Filled.AutoAwesome,
                    enabled = uiState !is GeneratorUiState.Loading,
                    onClick = onGenerate,
                    testTag = "generate_art_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Output / Loading / Error Area
            item {
                when (uiState) {
                    is GeneratorUiState.Idle -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = LuminousViolet, modifier = Modifier.size(38.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Your generated artwork will appear here", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                    is GeneratorUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                        ) {
                            AiProcessingScannerOverlay(statusLabel = uiState.statusLabel)
                        }
                    }
                    is GeneratorUiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CoralError.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CoralError),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CoralError)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(text = uiState.message, style = MaterialTheme.typography.bodyMedium, color = CoralError)
                            }
                        }
                    }
                    is GeneratorUiState.Success -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Image(
                                bitmap = uiState.bitmap.asImageBitmap(),
                                contentDescription = "Generated artwork: ${uiState.prompt}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio((uiState.ratio.widthRatio / uiState.ratio.heightRatio).coerceIn(0.55f, 1.8f))
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.Black)
                                    .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onOpenInEditor(uiState.bitmap) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit", style = MaterialTheme.typography.labelLarge)
                                }
                                Button(
                                    onClick = { onSaveHd(uiState.bitmap, ExportFormat.PNG) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated, contentColor = TextPrimary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save HD", style = MaterialTheme.typography.labelLarge)
                                }
                                Button(
                                    onClick = { onShare(uiState.bitmap) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = LuminousViolet, contentColor = TextPrimary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
