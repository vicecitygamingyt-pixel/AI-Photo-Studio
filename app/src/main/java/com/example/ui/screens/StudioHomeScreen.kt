package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EditorToolCategory
import com.example.data.SamplePhotoItem
import com.example.data.StudioPreferences
import com.example.data.StudioSamplePhotos
import com.example.ui.components.AnimatedOutlinedStudioButton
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

private data class StudioSuiteTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val category: EditorToolCategory?
)

@Composable
fun StudioHomeScreen(
    preferences: StudioPreferences,
    hasActivePhoto: Boolean,
    onPickGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onOpenGenerator: () -> Unit,
    onOpenEditorWithCategory: (EditorToolCategory) -> Unit,
    onLoadSamplePhoto: (SamplePhotoItem) -> Unit,
    onOpenPro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val suites = listOf(
        StudioSuiteTile("AI Enhancer", "Upscale, deblur & HDR", Icons.Filled.AutoFixHigh, ElectricCyan, EditorToolCategory.ENHANCE),
        StudioSuiteTile("Backgrounds", "Remove, blur & swap", Icons.Filled.Layers, LuminousViolet, EditorToolCategory.BACKGROUND),
        StudioSuiteTile("AI Effects", "Anime, sketch, cinema", Icons.Filled.Brush, MagentaPrism, EditorToolCategory.EFFECTS),
        StudioSuiteTile("AI Portrait", "Studio light & retouch", Icons.Filled.FaceRetouchingNatural, EmeraldSuccess, EditorToolCategory.PORTRAIT),
        StudioSuiteTile("Adjust & Crop", "Light, color & frames", Icons.Filled.Tune, ProGold, EditorToolCategory.ADJUST),
        StudioSuiteTile("AI Generator", "Text to 2K artwork", Icons.Filled.AutoAwesome, ElectricCyan, null)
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.studio_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (preferences.isProUser) ProGold.copy(alpha = 0.16f) else StudioSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (preferences.isProUser) ProGold else StudioBorder
                        ),
                        modifier = Modifier
                            .clickable(onClick = onOpenPro)
                            .testTag("home_pro_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = "Pro status",
                                tint = ProGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (preferences.isProUser) "PRO" else "${preferences.rewardedCredits} Credits",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (preferences.isProUser) ProGold else TextPrimary
                            )
                        }
                    }
                }
            }

            // Hero Studio Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, StudioBorder),
                    colors = CardDefaults.cardColors(containerColor = StudioSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_studio),
                            contentDescription = "AI Photo Studio atmosphere",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(225.dp)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            StudioObsidian.copy(alpha = 0.25f),
                                            StudioObsidian.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                                .align(Alignment.BottomStart)
                        ) {
                            Surface(
                                color = ElectricCyan.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "GEMINI NEURAL ENGINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.studio_hero_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.studio_hero_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnimatedOutlinedStudioButton(
                                    text = stringResource(R.string.action_pick_gallery),
                                    icon = Icons.Filled.PhotoLibrary,
                                    onClick = onPickGallery,
                                    testTag = "home_pick_gallery_button",
                                    modifier = Modifier.weight(1f)
                                )
                                AnimatedOutlinedStudioButton(
                                    text = stringResource(R.string.action_take_photo),
                                    icon = Icons.Filled.CameraAlt,
                                    onClick = onTakePhoto,
                                    accentColors = listOf(LuminousViolet, ElectricCyan, MagentaPrism, LuminousViolet),
                                    testTag = "home_take_photo_button",
                                    modifier = Modifier.weight(0.85f)
                                )
                            }
                        }
                    }
                }
            }

            // Resume active edit banner if photo is loaded
            if (hasActivePhoto) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ElectricCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenEditorWithCategory(EditorToolCategory.ENHANCE) }
                            .testTag("resume_active_edit_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Active Workspace Ready",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ElectricCyan
                                )
                                Text(
                                    text = "Tap to return to your current photo edits & comparison slider.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.AutoFixHigh,
                                contentDescription = "Open Editor",
                                tint = ElectricCyan
                            )
                        }
                    }
                }
            }

            // AI Studio Suites
            item {
                Text(
                    text = stringResource(R.string.section_quick_tools),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    suites.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { tile ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = StudioSurfaceElevated,
                                    border = BorderStroke(1.dp, StudioBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            if (tile.category != null) {
                                                onOpenEditorWithCategory(tile.category)
                                            } else {
                                                onOpenGenerator()
                                            }
                                        }
                                        .testTag("suite_${tile.title.lowercase().replace(" ", "_")}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(tile.accent.copy(alpha = 0.16f))
                                                .border(1.dp, tile.accent.copy(alpha = 0.4f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = tile.icon,
                                                contentDescription = tile.title,
                                                tint = tile.accent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tile.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = tile.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sample Photos for instant testing
            item {
                Text(
                    text = stringResource(R.string.section_sample_photos),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(StudioSamplePhotos) { sample ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, StudioBorder),
                            colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
                            modifier = Modifier
                                .width(200.dp)
                                .clickable { onLoadSamplePhoto(sample) }
                                .testTag("sample_${sample.id}")
                        ) {
                            Column {
                                Image(
                                    painter = painterResource(id = sample.drawableRes),
                                    contentDescription = sample.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(124.dp)
                                )
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = sample.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = sample.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
