package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AiPhotoAnalysis
import com.example.data.ColorFilterPreset
import com.example.data.CropAspectPreset
import com.example.data.ManualAdjustments
import com.example.data.PhotoScorecard
import com.example.data.StickerType
import com.example.data.StudioFrameStyle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.MagentaPrism
import com.example.ui.theme.ProGold
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun EnhanceToolPanel(
    isProcessing: Boolean,
    isAnalyzing: Boolean,
    analysis: AiPhotoAnalysis?,
    isScoring: Boolean,
    scorecard: PhotoScorecard?,
    onAnalyzePhoto: () -> Unit,
    onScorePhoto: () -> Unit,
    onRunAiEdit: (label: String, prompt: String, pro: Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // AI Photo Director & Scorecard card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = StudioSurfaceElevated,
            border = BorderStroke(1.dp, LuminousViolet.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Psychology, contentDescription = null, tint = LuminousViolet, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Photo Director", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = ElectricCyan.copy(alpha = 0.16f),
                            modifier = Modifier
                                .clickable(enabled = !isScoring && !isProcessing) { onScorePhoto() }
                                .testTag("ai_score_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isScoring) {
                                    CircularProgressIndicator(
                                        color = ElectricCyan,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                }
                                Text(
                                    text = if (isScoring) "Scoring…" else "Score",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = LuminousViolet.copy(alpha = 0.2f),
                            modifier = Modifier
                                .clickable(enabled = !isAnalyzing && !isProcessing) { onAnalyzePhoto() }
                                .testTag("ai_analyze_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isAnalyzing) {
                                    CircularProgressIndicator(
                                        color = ElectricCyan,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                }
                                Text(
                                    text = if (isAnalyzing) "Inspecting…" else "Analyze",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                            }
                        }
                    }
                }
                if (scorecard != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${scorecard.category} • ${scorecard.verdictLabel}  |  Sharp ${scorecard.sharpnessScore}/10 • Light ${scorecard.lightingScore}/10 • Frame ${scorecard.compositionScore}/10",
                        style = MaterialTheme.typography.labelMedium,
                        color = ProGold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = scorecard.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                if (analysis != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${analysis.subjectSummary} ${analysis.lightingAssessment}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onRunAiEdit(
                                analysis.recommendedActionTitle,
                                analysis.recommendedEditPrompt,
                                false
                            )
                        },
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply: ${analysis.recommendedActionTitle}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                ToolActionPill(
                    title = "Super Enhance",
                    subtitle = "Quality & clarity",
                    icon = Icons.Filled.AutoFixHigh,
                    accent = ElectricCyan,
                    enabled = !isProcessing
                ) {
                    onRunAiEdit(
                        "AI Super Enhance",
                        "Enhance overall photo quality, restore fine textures, balance exposure, deepen micro-contrast, and make colors crisp and natural without altering the subject or composition.",
                        false
                    )
                }
            }
            item {
                ToolActionPill(
                    title = "2K Upscale & Sharpen",
                    subtitle = "Deblur HD • Pro",
                    icon = Icons.Filled.Hd,
                    accent = ProGold,
                    isPro = true,
                    enabled = !isProcessing
                ) {
                    onRunAiEdit(
                        "2K Upscale & Sharpen",
                        "Deblur and upscale this photo to crisp ultra-high-definition studio clarity. Sharpen edges, eyes, fabric, and architectural detail naturally while removing motion blur and compression noise.",
                        true
                    )
                }
            }
            item {
                ToolActionPill(
                    title = "HDR Lighting",
                    subtitle = "Recover shadows",
                    icon = Icons.Filled.WbSunny,
                    accent = LuminousViolet,
                    enabled = !isProcessing
                ) {
                    onRunAiEdit(
                        "AI HDR Lighting",
                        "Relight this photograph with balanced HDR dynamic range: lift dark shadows, recover bright highlights, and enrich true-to-life color vibrancy while keeping the scene authentic.",
                        false
                    )
                }
            }
        }
    }
}

@Composable
fun BackgroundToolPanel(
    isProcessing: Boolean,
    onRunAiEdit: (label: String, prompt: String, pro: Boolean) -> Unit,
    onPickCustomBackground: () -> Unit
) {
    var customBgPrompt by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                ToolActionPill(
                    title = "Remove BG",
                    subtitle = "Clean cutout",
                    icon = Icons.Filled.LayersClear,
                    accent = ElectricCyan,
                    enabled = !isProcessing
                ) {
                    onRunAiEdit(
                        "Remove Background",
                        "Cleanly isolate the main foreground subject from the background, preserving fine hair strands and edges, and place the subject on a pure seamless solid neutral light-gray studio backdrop (#F3F4F6) with zero clutter.",
                        false
                    )
                }
            }
            item {
                ToolActionPill(
                    title = "Blur BG (f/1.4)",
                    subtitle = "DSLR bokeh",
                    icon = Icons.Filled.BlurOn,
                    accent = LuminousViolet,
                    enabled = !isProcessing
                ) {
                    onRunAiEdit(
                        "AI Background Blur",
                        "Keep the foreground subject tack-sharp and apply a realistic optical f/1.4 shallow depth-of-field DSLR bokeh blur to the background with creamy light circles.",
                        false
                    )
                }
            }
            item {
                ToolActionPill(
                    title = "Custom Photo BG",
                    subtitle = "From gallery",
                    icon = Icons.Filled.PhotoLibrary,
                    accent = EmeraldSuccess,
                    enabled = !isProcessing,
                    onClick = onPickCustomBackground
                )
            }
            val presets = listOf(
                "Neon Tokyo" to "a vibrant rainy Tokyo neon street at night with glowing cyan and magenta reflections and realistic ambient rim light on the subject",
                "Sunset Beach" to "a golden hour tropical ocean shoreline with warm sunset reflections and soft sea breeze atmosphere",
                "Minimal Studio" to "a high-end luxury minimalist cyclorama photography studio with soft sculpted directional lighting and subtle floor shadow",
                "Alpine Mist" to "dramatic misty mountain peaks at twilight with cool atmospheric depth"
            )
            items(presets) { (name, scene) ->
                ToolActionPill(
                    title = name,
                    subtitle = "AI scene swap",
                    icon = Icons.Filled.AutoAwesome,
                    accent = MagentaPrism,
                    enabled = !isProcessing
                ) {
                    onRunAiEdit(
                        "Scene: $name",
                        "Preserve the primary foreground subject identically, and seamlessly replace the entire background with $scene. Match perspective, shadows, and lighting naturally.",
                        false
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customBgPrompt,
                onValueChange = { customBgPrompt = it },
                placeholder = { Text("Custom background (e.g., Parisian cafe at dusk)", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val prompt = customBgPrompt.trim()
                    if (prompt.isNotEmpty()) {
                        onRunAiEdit(
                            "Custom Background",
                            "Keep the primary foreground subject intact and seamlessly replace the background with: $prompt. Match lighting and shadows realistically.",
                            false
                        )
                    }
                },
                enabled = !isProcessing && customBgPrompt.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                modifier = Modifier.height(50.dp)
            ) {
                Text("Apply", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun EffectsToolPanel(
    isProcessing: Boolean,
    onRunAiEdit: (label: String, prompt: String, pro: Boolean) -> Unit
) {
    val effects = listOf(
        Triple("Cartoon", "Convert this photo into a vibrant modern animated cartoon illustration with clean outlines and expressive colors while keeping likeness.", ElectricCyan),
        Triple("Anime", "Transform this image into a high-detail Japanese anime film still with luminous sky lighting, expressive cel shading, and crisp line art.", MagentaPrism),
        Triple("Sketch", "Render this photo as a museum-grade hand-drawn graphite and charcoal pencil sketch on textured ivory paper with cross-hatched shading.", TextPrimary),
        Triple("Cinematic", "Apply an epic 35mm anamorphic cinematic film transformation with dramatic moody lighting, rich teal-and-amber tones, and subtle film grain.", ProGold),
        Triple("Oil Paint", "Reimagine this photo as a rich impasto classical oil painting with expressive textured brushwork and luminous gallery lighting.", LuminousViolet),
        Triple("Cyberpunk", "Restyle this photo into a futuristic cyberpunk neon vision with electric cyan and magenta highlights and atmospheric night glow.", ElectricCyan),
        Triple("Watercolor", "Transform this scene into a delicate transparent watercolor painting with soft pigment bleeds on cold-press art paper.", EmeraldSuccess),
        Triple("3D Character", "Reimagine this image in stylized 3D cinema animation style with tactile subsurface lighting, soft shadows, and glossy highlights.", ProGold)
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(effects) { (name, instruction, accent) ->
            ToolActionPill(
                title = name,
                subtitle = "AI style",
                icon = if (name == "Cinematic") Icons.Filled.MovieFilter else Icons.Filled.Brush,
                accent = accent,
                enabled = !isProcessing
            ) {
                onRunAiEdit("Effect: $name", instruction, false)
            }
        }
    }
}

@Composable
fun PortraitToolPanel(
    isProcessing: Boolean,
    onRunAiEdit: (label: String, prompt: String, pro: Boolean) -> Unit
) {
    val portraitTools = listOf(
        Triple("Portrait Retouch", "Subtly retouch this portrait: smooth blemishes naturally while retaining realistic skin pores, brighten eyes slightly, and balance skin tones without changing facial identity.", ElectricCyan),
        Triple("Portrait Bokeh", "Apply creamy optical 85mm f/1.2 portrait lens background blur while keeping the person's face, eyes, and hair crisp and sharp.", LuminousViolet),
        Triple("Rembrandt Light", "Relight the portrait with dramatic editorial Rembrandt studio key lighting, sculptural shadows, and warm skin catchlights while preserving facial identity.", ProGold),
        Triple("Golden Rim", "Add warm golden-hour sunlight rim lighting around the hair and shoulders with soft sunlit glow while keeping facial features authentic.", ProGold),
        Triple("Neon Split Light", "Apply fashion studio split gel lighting with electric cyan on one side and magenta rim glow on the opposite edge.", MagentaPrism),
        Triple("Editorial B&W", "Transform into a high-contrast Leica monochrome editorial portrait with luminous highlights and rich silver-gelatin blacks.", TextPrimary),
        Triple("Kodak Film", "Apply classic warm Kodak Portra analog portrait grading with soft pastel highlights and subtle fine grain.", EmeraldSuccess)
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(portraitTools) { (name, instruction, accent) ->
            ToolActionPill(
                title = name,
                subtitle = if ("Light" in name || "Rim" in name) "Studio light" else "Portrait AI",
                icon = if ("Light" in name || "Rim" in name) Icons.Filled.LightMode else Icons.Filled.FaceRetouchingNatural,
                accent = accent,
                enabled = !isProcessing
            ) {
                onRunAiEdit("Portrait: $name", instruction, false)
            }
        }
    }
}

@Composable
fun AdjustCropToolPanel(
    adjustments: ManualAdjustments,
    onRotate90: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onCropPreset: (CropAspectPreset) -> Unit,
    onFilterPreset: (ColorFilterPreset) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onSaturationChange: (Float) -> Unit,
    onSharpnessChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Transform + Crop row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                CompactChipButton(label = "Rotate 90°", icon = Icons.Filled.RotateRight, selected = false, onClick = onRotate90)
            }
            item {
                CompactChipButton(label = "Flip", icon = Icons.Filled.Flip, selected = adjustments.flipHorizontal, onClick = onFlipHorizontal)
            }
            items(CropAspectPreset.entries) { preset ->
                CompactChipButton(
                    label = preset.label,
                    icon = Icons.Filled.Crop,
                    selected = adjustments.cropPreset == preset,
                    onClick = { onCropPreset(preset) }
                )
            }
        }

        // Instant color filter presets
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ColorFilterPreset.entries) { preset ->
                val selected = adjustments.filterPreset == preset
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) ElectricCyan.copy(alpha = 0.2f) else StudioSurfaceElevated,
                    border = BorderStroke(1.dp, if (selected) ElectricCyan else StudioBorder),
                    modifier = Modifier.clickable { onFilterPreset(preset) }
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) ElectricCyan else TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Sliders
        StudioSliderRow(
            label = "Brightness",
            valueLabel = "${adjustments.brightness.toInt()}",
            value = adjustments.brightness,
            range = -80f..80f,
            onValueChange = onBrightnessChange
        )
        StudioSliderRow(
            label = "Contrast",
            valueLabel = String.format("%.2fx", adjustments.contrast),
            value = adjustments.contrast,
            range = 0.6f..1.6f,
            onValueChange = onContrastChange
        )
        StudioSliderRow(
            label = "Saturation",
            valueLabel = String.format("%.2fx", adjustments.saturation),
            value = adjustments.saturation,
            range = 0f..1.8f,
            onValueChange = onSaturationChange
        )
        StudioSliderRow(
            label = "Sharpness",
            valueLabel = "${(adjustments.sharpness * 100).toInt()}%",
            value = adjustments.sharpness,
            range = 0f..1f,
            onValueChange = onSharpnessChange
        )
    }
}

@Composable
fun DecorateToolPanel(
    selectedFrame: StudioFrameStyle,
    onSelectFrame: (StudioFrameStyle) -> Unit,
    onAddText: (String, Long) -> Unit,
    onAddSticker: (StickerType, Long) -> Unit
) {
    var textInput by remember { mutableStateOf("") }
    var selectedColor by remember { mutableLongStateOf(0xFFFFFFFFL) }
    val palette = listOf(0xFFFFFFFFL, 0xFF22D3EEL, 0xFF8B5CF6L, 0xFFEC4899L, 0xFFF59E0BL, 0xFF10B981L)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Color swatches + text add row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = { Text("Add caption or watermark…", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Filled.TextFields, contentDescription = null, tint = ElectricCyan) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (textInput.isNotBlank()) {
                        onAddText(textInput, selectedColor)
                        textInput = ""
                    }
                },
                enabled = textInput.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                modifier = Modifier.height(50.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add text")
            }
        }

        // Color Picker Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Tint:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            palette.forEach { argb ->
                val isSelected = selectedColor == argb
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) Color.White else StudioBorder,
                            shape = CircleShape
                        )
                        .clickable { selectedColor = argb }
                )
            }
        }

        // Stickers Row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StickerType.entries) { sticker ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.clickable { onAddSticker(sticker, selectedColor) }
                ) {
                    Text(
                        text = "+ ${sticker.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Frames Row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StudioFrameStyle.entries) { frame ->
                val selected = selectedFrame == frame
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) LuminousViolet.copy(alpha = 0.22f) else StudioSurfaceElevated,
                    border = BorderStroke(1.dp, if (selected) LuminousViolet else StudioBorder),
                    modifier = Modifier.clickable { onSelectFrame(frame) }
                ) {
                    Text(
                        text = "Frame: ${frame.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) ElectricCyan else TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolActionPill(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    isPro: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.4f) else StudioBorder),
        modifier = Modifier
            .width(142.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("tool_${title.lowercase().replace(" ", "_")}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
                }
                if (isPro) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = "Pro feature",
                        tint = ProGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun CompactChipButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) ElectricCyan.copy(alpha = 0.18f) else StudioSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) ElectricCyan else StudioBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) ElectricCyan else TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) ElectricCyan else TextPrimary
            )
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            modifier = Modifier.width(78.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ElectricCyan,
                activeTrackColor = ElectricCyan,
                inactiveTrackColor = StudioBorder
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueLabel,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            modifier = Modifier.width(46.dp)
        )
    }
}
