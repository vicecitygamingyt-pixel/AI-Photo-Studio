package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StickerOverlayItem
import com.example.data.StickerType
import com.example.data.StudioFrameStyle
import com.example.data.TextOverlayItem
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.MagentaPrism
import com.example.ui.theme.ProGold
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun StudioAtmosphericBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioObsidian)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricCyan.copy(alpha = 0.13f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            LuminousViolet.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.32f),
                        radius = size.maxDimension * 0.55f
                    )
                )
            }
    ) {
        content()
    }
}

@Composable
fun AnimatedOutlinedStudioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    accentColors: List<Color> = listOf(ElectricCyan, LuminousViolet, MagentaPrism, ElectricCyan),
    testTag: String? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "outlined_btn_sweep")
    val shift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gradient_shift"
    )

    val borderBrush = if (enabled) {
        Brush.linearGradient(
            colors = accentColors,
            start = Offset(shift, 0f),
            end = Offset(shift + 320f, 180f)
        )
    } else {
        Brush.linearGradient(listOf(StudioBorder, StudioBorder))
    }

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, borderBrush),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = StudioSurfaceElevated.copy(alpha = 0.85f),
            contentColor = TextPrimary,
            disabledContainerColor = StudioSurface,
            disabledContentColor = TextSecondary.copy(alpha = 0.5f)
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        modifier = modifier
            .height(50.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) ElectricCyan else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AiProcessingScannerOverlay(
    statusLabel: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "ai_scan")
    val scanProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_line"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioObsidian.copy(alpha = 0.72f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lineY = size.height * scanProgress
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        ElectricCyan.copy(alpha = 0.25f),
                        LuminousViolet.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    startY = (lineY - 90f).coerceAtLeast(0f),
                    endY = (lineY + 90f).coerceAtMost(size.height)
                )
            )
            drawLine(
                brush = Brush.horizontalGradient(listOf(ElectricCyan, LuminousViolet, MagentaPrism)),
                start = Offset(0f, lineY),
                end = Offset(size.width, lineY),
                strokeWidth = 4f
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(20.dp))
                .background(StudioSurface.copy(alpha = 0.92f))
                .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(
                color = ElectricCyan,
                trackColor = StudioBorder,
                strokeWidth = 3.dp,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Gemini Neural Studio processing…",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun BeforeAfterComparisonCanvas(
    beforeBitmap: Bitmap,
    afterBitmap: Bitmap,
    modifier: Modifier = Modifier
) {
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = dragAmount / size.width.toFloat().coerceAtLeast(1f)
                    splitFraction = (splitFraction + delta).coerceIn(0.05f, 0.95f)
                }
            }
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val dividerX = totalWidthPx * splitFraction

        // Full AFTER layer underneath
        Image(
            bitmap = afterBitmap.asImageBitmap(),
            contentDescription = "Edited photo",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        // Clipped BEFORE layer on the left
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val imgW = beforeBitmap.width.toFloat()
                val imgH = beforeBitmap.height.toFloat()
                if (imgW > 0f && imgH > 0f) {
                    val scale = minOf(size.width / imgW, size.height / imgH)
                    val drawnW = imgW * scale
                    val drawnH = imgH * scale
                    val left = (size.width - drawnW) / 2f
                    val top = (size.height - drawnH) / 2f

                    clipRect(left = 0f, top = 0f, right = size.width * splitFraction, bottom = size.height) {
                        drawImage(
                            image = beforeBitmap.asImageBitmap(),
                            dstOffset = androidx.compose.ui.unit.IntOffset(left.roundToInt(), top.roundToInt()),
                            dstSize = androidx.compose.ui.unit.IntSize(drawnW.roundToInt(), drawnH.roundToInt())
                        )
                    }
                }
            }
        }

        // Divider Line + Drag Knob
        Box(
            modifier = Modifier
                .offset { IntOffset((dividerX - 18f).roundToInt(), 0) }
                .width(36.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(listOf(ElectricCyan, Color.White, LuminousViolet))
                    )
            )
            Surface(
                shape = CircleShape,
                color = StudioObsidian.copy(alpha = 0.9f),
                border = BorderStroke(1.5.dp, ElectricCyan),
                shadowElevation = 6.dp,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Drag to compare before and after",
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Labels
        Surface(
            color = StudioObsidian.copy(alpha = 0.72f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Text(
                text = "BEFORE",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Surface(
            color = ElectricCyan.copy(alpha = 0.22f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        ) {
            Text(
                text = "AFTER",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun StudioCanvasPreview(
    bitmap: Bitmap,
    frameStyle: StudioFrameStyle,
    textOverlays: List<TextOverlayItem>,
    stickerOverlays: List<StickerOverlayItem>,
    onMoveText: (Long, Float, Float) -> Unit,
    onRemoveText: (Long) -> Unit,
    onMoveSticker: (Long, Float, Float) -> Unit,
    onRemoveSticker: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val frameBgColor = when (frameStyle) {
        StudioFrameStyle.NONE -> Color.Transparent
        StudioFrameStyle.OBSIDIAN -> Color(0xFF0D1018)
        StudioFrameStyle.POLAROID -> Color(0xFFF6F5F0)
        StudioFrameStyle.NEON_CYAN -> Color(0xFF071A24)
        StudioFrameStyle.GOLD_EDITORIAL -> Color(0xFF1A140A)
        StudioFrameStyle.FILM_STRIP -> Color(0xFF0A0A0C)
    }
    val frameBorder = when (frameStyle) {
        StudioFrameStyle.NEON_CYAN -> BorderStroke(2.dp, ElectricCyan)
        StudioFrameStyle.GOLD_EDITORIAL -> BorderStroke(2.dp, ProGold)
        StudioFrameStyle.OBSIDIAN -> BorderStroke(1.dp, StudioBorder)
        else -> null
    }
    val topPad = when (frameStyle) {
        StudioFrameStyle.NONE -> 0.dp
        StudioFrameStyle.POLAROID -> 12.dp
        else -> 10.dp
    }
    val bottomPad = when (frameStyle) {
        StudioFrameStyle.NONE -> 0.dp
        StudioFrameStyle.POLAROID -> 28.dp
        else -> 10.dp
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF05070B)),
        contentAlignment = Alignment.Center
    ) {
        val ratio = (bitmap.width.toFloat() / bitmap.height.toFloat()).coerceIn(0.4f, 2.2f)
        BoxWithConstraints(
            modifier = Modifier
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(10.dp))
                .background(frameBgColor)
                .then(if (frameBorder != null) Modifier.border(frameBorder, RoundedCornerShape(10.dp)) else Modifier)
                .padding(start = topPad, end = topPad, top = topPad, bottom = bottomPad)
        ) {
            val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Photo preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            // Draggable stickers
            stickerOverlays.forEach { sticker ->
                val icon = when (sticker.type) {
                    StickerType.SPARKLE -> Icons.Filled.AutoAwesome
                    StickerType.CROWN -> Icons.Filled.WorkspacePremium
                    StickerType.LENS -> Icons.Filled.CameraAlt
                    StickerType.HEART -> Icons.Filled.Favorite
                    StickerType.STAR -> Icons.Filled.Star
                    StickerType.VERIFIED -> Icons.Filled.Verified
                }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (sticker.normX * boxW - 44).roundToInt(),
                                (sticker.normY * boxH - 44).roundToInt()
                            )
                        }
                        .pointerInput(sticker.id) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onMoveSticker(
                                    sticker.id,
                                    sticker.normX + dragAmount.x / boxW,
                                    sticker.normY + dragAmount.y / boxH
                                )
                            }
                        }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = StudioObsidian.copy(alpha = 0.78f),
                        border = BorderStroke(1.5.dp, Color(sticker.colorArgb)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = sticker.type.label,
                                tint = Color(sticker.colorArgb),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(StudioObsidian)
                            .clickable { onRemoveSticker(sticker.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove sticker",
                            tint = TextPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            // Draggable text overlays
            textOverlays.forEach { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (item.normX * boxW - 110).roundToInt().coerceAtLeast(4),
                                (item.normY * boxH - 28).roundToInt().coerceAtLeast(4)
                            )
                        }
                        .pointerInput(item.id) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onMoveText(
                                    item.id,
                                    item.normX + dragAmount.x / boxW,
                                    item.normY + dragAmount.y / boxH
                                )
                            }
                        }
                ) {
                    Text(
                        text = item.text,
                        color = Color(item.colorArgb),
                        fontSize = (item.sizeSp * 0.78f).sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.25f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(StudioObsidian.copy(alpha = 0.85f))
                            .clickable { onRemoveText(item.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove text",
                            tint = TextPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}
