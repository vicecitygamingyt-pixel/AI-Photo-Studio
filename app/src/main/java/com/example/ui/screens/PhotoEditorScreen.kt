package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiOperationState
import com.example.data.AiPhotoAnalysis
import com.example.data.ColorFilterPreset
import com.example.data.CropAspectPreset
import com.example.data.EditorToolCategory
import com.example.data.ManualAdjustments
import com.example.data.PhotoScorecard
import com.example.data.SamplePhotoItem
import com.example.data.StickerOverlayItem
import com.example.data.StickerType
import com.example.data.StudioFrameStyle
import com.example.data.StudioSamplePhotos
import com.example.data.TextOverlayItem
import com.example.ui.components.AiProcessingScannerOverlay
import com.example.ui.components.AnimatedOutlinedStudioButton
import com.example.ui.components.BeforeAfterComparisonCanvas
import com.example.ui.components.StudioCanvasPreview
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

@Composable
fun PhotoEditorScreen(
    originalBitmap: Bitmap?,
    previewBitmap: Bitmap?,
    selectedCategory: EditorToolCategory,
    adjustments: ManualAdjustments,
    frameStyle: StudioFrameStyle,
    textOverlays: List<TextOverlayItem>,
    stickerOverlays: List<StickerOverlayItem>,
    canUndo: Boolean,
    isCompareEnabled: Boolean,
    aiState: AiOperationState,
    isAnalyzing: Boolean,
    photoAnalysis: AiPhotoAnalysis?,
    isScoring: Boolean,
    photoScorecard: PhotoScorecard?,
    onPickGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onLoadSample: (SamplePhotoItem) -> Unit,
    onPickCustomBackground: () -> Unit,
    onSelectCategory: (EditorToolCategory) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onToggleCompare: () -> Unit,
    onOpenExport: () -> Unit,
    onDismissAiStatus: () -> Unit,
    onAnalyzePhoto: () -> Unit,
    onScorePhoto: () -> Unit,
    onRunAiEdit: (String, String, Boolean) -> Unit,
    onRotate90: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onCropPreset: (CropAspectPreset) -> Unit,
    onFilterPreset: (ColorFilterPreset) -> Unit,
    onUpdateAdjustments: ((ManualAdjustments) -> ManualAdjustments) -> Unit,
    onSelectFrame: (StudioFrameStyle) -> Unit,
    onAddText: (String, Long) -> Unit,
    onMoveText: (Long, Float, Float) -> Unit,
    onRemoveText: (Long) -> Unit,
    onAddSticker: (StickerType, Long) -> Unit,
    onMoveSticker: (Long, Float, Float) -> Unit,
    onRemoveSticker: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (previewBitmap == null || originalBitmap == null) {
            EditorEmptyState(
                onPickGallery = onPickGallery,
                onTakePhoto = onTakePhoto,
                onLoadSample = onLoadSample
            )
            return@Box
        }

        val isProcessing = aiState is AiOperationState.Processing

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Top Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPickGallery,
                        modifier = Modifier.testTag("editor_pick_button")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Open another photo", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo && !isProcessing,
                        modifier = Modifier.testTag("editor_undo_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (canUndo) TextPrimary else TextSecondary.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = onReset,
                        enabled = !isProcessing,
                        modifier = Modifier.testTag("editor_reset_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = "Reset all edits", tint = TextSecondary)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCompareEnabled) ElectricCyan.copy(alpha = 0.2f) else StudioSurfaceElevated,
                        border = BorderStroke(1.dp, if (isCompareEnabled) ElectricCyan else StudioBorder),
                        modifier = Modifier
                            .clickable(onClick = onToggleCompare)
                            .testTag("editor_compare_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Compare,
                                contentDescription = "Before and After comparison",
                                tint = if (isCompareEnabled) ElectricCyan else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.action_compare),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isCompareEnabled) ElectricCyan else TextPrimary
                            )
                        }
                    }

                    Button(
                        onClick = onOpenExport,
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("editor_export_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(stringResource(R.string.action_export), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Main Interactive Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (isCompareEnabled) {
                    BeforeAfterComparisonCanvas(
                        beforeBitmap = originalBitmap,
                        afterBitmap = previewBitmap
                    )
                } else {
                    StudioCanvasPreview(
                        bitmap = previewBitmap,
                        frameStyle = frameStyle,
                        textOverlays = textOverlays,
                        stickerOverlays = stickerOverlays,
                        onMoveText = onMoveText,
                        onRemoveText = onRemoveText,
                        onMoveSticker = onMoveSticker,
                        onRemoveSticker = onRemoveSticker
                    )
                }

                if (aiState is AiOperationState.Processing) {
                    AiProcessingScannerOverlay(statusLabel = aiState.statusLabel)
                }
            }

            // AI Status / Error Banner
            AnimatedVisibility(visible = aiState is AiOperationState.Success || aiState is AiOperationState.Error) {
                val isError = aiState is AiOperationState.Error
                val message = when (aiState) {
                    is AiOperationState.Error -> aiState.message
                    is AiOperationState.Success -> aiState.message
                    else -> ""
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isError) CoralError.copy(alpha = 0.16f) else EmeraldSuccess.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, if (isError) CoralError else EmeraldSuccess.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isError) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CoralError, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) CoralError else EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissAiStatus, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Dismiss status", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Category Tabs
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(EditorToolCategory.entries) { category ->
                    val selected = selectedCategory == category
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (selected) LuminousViolet.copy(alpha = 0.24f) else StudioSurface,
                        border = BorderStroke(1.dp, if (selected) LuminousViolet else StudioBorder),
                        modifier = Modifier
                            .clickable { onSelectCategory(category) }
                            .testTag("cat_${category.name.lowercase()}")
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ElectricCyan else TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Active Tool Panel
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 235.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    when (selectedCategory) {
                        EditorToolCategory.ENHANCE -> EnhanceToolPanel(
                            isProcessing = isProcessing,
                            isAnalyzing = isAnalyzing,
                            analysis = photoAnalysis,
                            isScoring = isScoring,
                            scorecard = photoScorecard,
                            onAnalyzePhoto = onAnalyzePhoto,
                            onScorePhoto = onScorePhoto,
                            onRunAiEdit = onRunAiEdit
                        )
                        EditorToolCategory.BACKGROUND -> BackgroundToolPanel(
                            isProcessing = isProcessing,
                            onRunAiEdit = onRunAiEdit,
                            onPickCustomBackground = onPickCustomBackground
                        )
                        EditorToolCategory.EFFECTS -> EffectsToolPanel(
                            isProcessing = isProcessing,
                            onRunAiEdit = onRunAiEdit
                        )
                        EditorToolCategory.PORTRAIT -> PortraitToolPanel(
                            isProcessing = isProcessing,
                            onRunAiEdit = onRunAiEdit
                        )
                        EditorToolCategory.ADJUST -> AdjustCropToolPanel(
                            adjustments = adjustments,
                            onRotate90 = onRotate90,
                            onFlipHorizontal = onFlipHorizontal,
                            onCropPreset = onCropPreset,
                            onFilterPreset = onFilterPreset,
                            onBrightnessChange = { v -> onUpdateAdjustments { it.copy(brightness = v) } },
                            onContrastChange = { v -> onUpdateAdjustments { it.copy(contrast = v) } },
                            onSaturationChange = { v -> onUpdateAdjustments { it.copy(saturation = v) } },
                            onSharpnessChange = { v -> onUpdateAdjustments { it.copy(sharpness = v) } }
                        )
                        EditorToolCategory.DECORATE -> DecorateToolPanel(
                            selectedFrame = frameStyle,
                            onSelectFrame = onSelectFrame,
                            onAddText = onAddText,
                            onAddSticker = onAddSticker
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorEmptyState(
    onPickGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onLoadSample: (SamplePhotoItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 540.dp)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = StudioSurfaceElevated,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.AddPhotoAlternate,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.editor_empty_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.editor_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedOutlinedStudioButton(
                        text = "Gallery",
                        icon = Icons.Filled.PhotoLibrary,
                        onClick = onPickGallery,
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedOutlinedStudioButton(
                        text = "Camera",
                        icon = Icons.Filled.CameraAlt,
                        onClick = onTakePhoto,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioSamplePhotos.forEach { sample ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onLoadSample(sample) }
                        ) {
                            Text(
                                text = "Try ${sample.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
