package com.example.data

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import com.example.R

sealed interface AiOperationState {
    data object Idle : AiOperationState
    data class Processing(val statusLabel: String) : AiOperationState
    data class Success(val message: String) : AiOperationState
    data class Error(val message: String) : AiOperationState
}

sealed interface GeneratorUiState {
    data object Idle : GeneratorUiState
    data class Loading(val statusLabel: String) : GeneratorUiState
    data class Success(
        val bitmap: Bitmap,
        val prompt: String,
        val style: GeneratorStyle,
        val ratio: GeneratorAspectRatio
    ) : GeneratorUiState
    data class Error(val message: String) : GeneratorUiState
}

enum class EditorToolCategory(val label: String) {
    ENHANCE("AI Enhance"),
    BACKGROUND("Background"),
    EFFECTS("AI Effects"),
    PORTRAIT("Portrait"),
    ADJUST("Adjust & Crop"),
    DECORATE("Text & Frames")
}

enum class GeneratorStyle(val label: String, val promptDirective: String) {
    PHOTOREALISTIC("Photorealistic", "ultra-realistic 85mm DSLR photography, natural lighting, crisp textures"),
    ANIME("Anime", "high-detail Japanese anime illustration, vibrant cel shading, clean line art"),
    DIGITAL_ART("Digital Art", "masterpiece digital concept art, atmospheric volumetric lighting, rich detail"),
    OIL_PAINTING("Oil Painting", "expressive classical oil painting on canvas, visible brushwork, museum quality"),
    CINEMATIC("Cinematic", "cinematic 35mm movie still, anamorphic lens flare, dramatic teal and amber color grade"),
    THREE_D_RENDER("3D Render", "octane 3D render, subsurface scattering, studio rim lighting, sleek tactile materials"),
    CYBERPUNK("Cyberpunk", "futuristic neon cyberpunk aesthetic, rain-slicked reflections, cyan and magenta glow"),
    MINIMALIST("Minimalist", "clean architectural minimalism, soft studio shadows, balanced negative space")
}

enum class GeneratorAspectRatio(val label: String, val widthRatio: Float, val heightRatio: Float) {
    SQUARE_1_1("1:1", 1f, 1f),
    PORTRAIT_3_4("3:4", 3f, 4f),
    LANDSCAPE_4_3("4:3", 4f, 3f),
    STORY_9_16("9:16", 9f, 16f),
    WIDE_16_9("16:9", 16f, 9f)
}

enum class ColorFilterPreset(val label: String) {
    NONE("Original"),
    VIVID("Vivid"),
    NOIR("Noir B&W"),
    WARM("Golden"),
    COOL("Arctic"),
    VINTAGE("Vintage"),
    FADE("Matte")
}

enum class CropAspectPreset(val label: String, val ratio: Float?) {
    ORIGINAL("Free", null),
    SQUARE("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    PORTRAIT_3_4("3:4", 3f / 4f),
    LANDSCAPE_16_9("16:9", 16f / 9f)
}

enum class StudioFrameStyle(val label: String) {
    NONE("None"),
    OBSIDIAN("Obsidian"),
    POLAROID("Polaroid"),
    NEON_CYAN("Neon Glow"),
    GOLD_EDITORIAL("Gold Editorial"),
    FILM_STRIP("35mm Film")
}

data class ManualAdjustments(
    val brightness: Float = 0f,      // -100f .. 100f
    val contrast: Float = 1f,        // 0.5f .. 1.8f
    val saturation: Float = 1f,      // 0f .. 2f
    val sharpness: Float = 0f,       // 0f .. 1f
    val filterPreset: ColorFilterPreset = ColorFilterPreset.NONE,
    val cropPreset: CropAspectPreset = CropAspectPreset.ORIGINAL,
    val rotationDegrees: Int = 0,    // 0, 90, 180, 270
    val flipHorizontal: Boolean = false
) {
    val isDefault: Boolean
        get() = brightness == 0f &&
            contrast == 1f &&
            saturation == 1f &&
            sharpness == 0f &&
            filterPreset == ColorFilterPreset.NONE &&
            cropPreset == CropAspectPreset.ORIGINAL &&
            rotationDegrees == 0 &&
            !flipHorizontal
}

data class TextOverlayItem(
    val id: Long,
    val text: String,
    val colorArgb: Long,
    val sizeSp: Float = 26f,
    val normX: Float = 0.5f,
    val normY: Float = 0.82f
)

enum class StickerType(val label: String) {
    SPARKLE("Sparkle"),
    CROWN("Pro Crown"),
    LENS("35mm Lens"),
    HEART("Love"),
    STAR("Star"),
    VERIFIED("Studio Seal")
}

data class StickerOverlayItem(
    val id: Long,
    val type: StickerType,
    val colorArgb: Long,
    val normX: Float = 0.5f,
    val normY: Float = 0.25f,
    val scale: Float = 1f
)

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    PNG("PNG Lossless", "png", "image/png"),
    JPG("JPG High-Res", "jpg", "image/jpeg")
}

enum class ShareTarget(val label: String, val packageName: String?) {
    INSTAGRAM("Instagram", "com.instagram.android"),
    WHATSAPP("WhatsApp", "com.whatsapp"),
    FACEBOOK("Facebook", "com.facebook.katana"),
    SYSTEM("More Apps", null)
}

data class AiPhotoAnalysis(
    val subjectSummary: String,
    val lightingAssessment: String,
    val recommendedActionTitle: String,
    val recommendedEditPrompt: String
)

data class SamplePhotoItem(
    val id: String,
    val title: String,
    val subtitle: String,
    @DrawableRes val drawableRes: Int
)

val StudioSamplePhotos = listOf(
    SamplePhotoItem(
        id = "portrait",
        title = "Urban Portrait",
        subtitle = "Test Portrait Light & BG",
        drawableRes = R.drawable.img_sample_portrait
    ),
    SamplePhotoItem(
        id = "landscape",
        title = "Alpine Dusk",
        subtitle = "Test AI Enhance & Styles",
        drawableRes = R.drawable.img_sample_landscape
    )
)

data class StudioPreferences(
    val privacyConsentAccepted: Boolean = false,
    val hasAnsweredConsent: Boolean = false,
    val personalizedAdsAllowed: Boolean = false,
    val isProUser: Boolean = false,
    val proPlanName: String = "Free Studio",
    val rewardedCredits: Int = 3,
    val ecoMemoryMode: Boolean = false
)

enum class StudioAssistantRole(
    val label: String,
    val systemInstruction: String
) {
    PHOTO_DIRECTOR(
        label = "Photo Director",
        systemInstruction = "You are a senior creative photography director for AI Photo Studio. Give practical, specific, concise feedback on framing, color grading, retouching, and visual storytelling."
    ),
    PROMPT_ARCHITECT(
        label = "Prompt Architect",
        systemInstruction = "You are an expert generative AI prompt engineer. Help users craft vivid, detailed image-generation and background-swap prompts with lighting, lens, and texture cues."
    ),
    LIGHTING_COACH(
        label = "Lighting Coach",
        systemInstruction = "You are a portrait and studio lighting specialist. Recommend key light angles, rim lighting, aperture bokeh, and exposure fixes in clear, actionable steps."
    )
}

data class StudioChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val attachedPhotoPreview: Boolean = false
)

enum class TranslationLanguage(val label: String, val localeTag: String) {
    ENGLISH("English", "en-US"),
    SPANISH("Spanish", "es-ES"),
    HINDI("Hindi", "hi-IN"),
    FRENCH("French", "fr-FR"),
    GERMAN("German", "de-DE"),
    JAPANESE("Japanese", "ja-JP"),
    ARABIC("Arabic", "ar-SA")
}

data class PhotoScorecard(
    val category: String,
    val sharpnessScore: Int,
    val lightingScore: Int,
    val compositionScore: Int,
    val verdictLabel: String,
    val summary: String
)

