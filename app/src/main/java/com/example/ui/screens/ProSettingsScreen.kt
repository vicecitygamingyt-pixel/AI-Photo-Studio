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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StudioPreferences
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

@Composable
fun ProSettingsScreen(
    preferences: StudioPreferences,
    isRewardedLoading: Boolean,
    onWatchRewardedAd: () -> Unit,
    onActivatePlan: (String) -> Unit,
    onRestoreFree: () -> Unit,
    onToggleEcoMode: (Boolean) -> Unit,
    onOpenConsentDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPolicyDetails by remember { mutableStateOf(false) }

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
                        text = "Studio Pro & Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Manage Pro credits, AdMob rewards, low-RAM optimization, and privacy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Active Membership Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(
                        1.5.dp,
                        if (preferences.isProUser) ProGold else StudioBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(ProGold, MagentaPrism))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = StudioObsidian)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preferences.proPlanName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (preferences.isProUser) ProGold else TextPrimary
                                )
                                Text(
                                    text = if (preferences.isProUser) {
                                        "Ad-Free Darkroom • Unlimited 2K Upscale & Pro Art"
                                    } else {
                                        "${preferences.rewardedCredits} Pro Studio Credits remaining"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Rewarded Ad Button
                        AnimatedOutlinedStudioButton(
                            text = if (isRewardedLoading) "Loading Rewarded Ad…" else "Watch Rewarded Ad (+3 Pro Credits)",
                            icon = Icons.Filled.PlayCircle,
                            enabled = !isRewardedLoading,
                            onClick = onWatchRewardedAd,
                            testTag = "pro_watch_rewarded_ad",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Subscription Tiers
            item {
                Text("Subscription Plans", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlanTierCard(
                        title = "Studio Pro Monthly",
                        price = "$4.99 / month",
                        perks = "Remove all banner ads, unlimited 2K AI upscaling & Pro Image studio",
                        isActive = preferences.isProUser && "Monthly" in preferences.proPlanName,
                        onSelect = { onActivatePlan("Studio Pro Monthly ($4.99/mo)") }
                    )
                    PlanTierCard(
                        title = "Studio Pro Annual",
                        price = "$29.99 / year (Save 50%)",
                        perks = "Full ad-free studio, priority 2K generation & unlimited Pro portraits",
                        isActive = preferences.isProUser && "Annual" in preferences.proPlanName,
                        onSelect = { onActivatePlan("Studio Pro Annual ($29.99/yr)") }
                    )
                    if (preferences.isProUser) {
                        OutlinedButton(
                            onClick = onRestoreFree,
                            border = BorderStroke(1.dp, StudioBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Switch Back to Free Ad-Supported Studio", color = TextSecondary)
                        }
                    }
                }
            }

            // Performance Optimization for low-end phones
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Memory, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Eco Memory Mode", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "Downsamples editing previews to 1080p for smooth performance on low-RAM Android devices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = preferences.ecoMemoryMode,
                            onCheckedChange = onToggleEcoMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = StudioObsidian,
                                checkedTrackColor = ElectricCyan
                            )
                        )
                    }
                }
            }

            // Privacy Policy & Consent
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPolicyDetails = !showPolicyDetails }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = LuminousViolet)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Privacy Policy & Ad Consent", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    text = if (preferences.personalizedAdsAllowed) "Personalized Ads Enabled" else "Essential Mode (Non-Personalized Ads)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldSuccess
                                )
                            }
                            Text(
                                text = if (showPolicyDetails) "Hide" else "View",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                        }
                        if (showPolicyDetails) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.privacy_policy_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = onOpenConsentDialog,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated, contentColor = ElectricCyan)
                            ) {
                                Text("Update Consent Preferences")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanTierCard(
    title: String,
    price: String,
    perks: String,
    isActive: Boolean,
    onSelect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) ProGold.copy(alpha = 0.12f) else StudioSurface,
        border = BorderStroke(1.dp, if (isActive) ProGold else StudioBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(price, style = MaterialTheme.typography.labelMedium, color = ProGold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(perks, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            if (isActive) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Active plan", tint = ProGold)
            }
        }
    }
}
