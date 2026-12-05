package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.data.AiPhotoAnalysis
import com.example.data.GeneratorAspectRatio
import com.example.data.GeneratorStyle
import com.example.data.PhotoScorecard
import com.example.data.StudioAssistantRole
import com.example.data.StudioChatMessage
import com.example.data.TranslationLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FirebaseAiPhotoRepo"
private const val TEXT_PRIMARY_TIMEOUT_MS = 25_000L
private const val TEXT_FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class FirebaseAiPhotoRepository(context: Context) {

    private val appContext = context.applicationContext

    private fun ensureAiReady() {
        com.example.firebase.FirebaseManager.requireInitialized(appContext)
    }

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "subjectSummary" to Schema.string(description = "Brief 1-sentence description of the main subject and scene"),
            "lightingAssessment" to Schema.string(description = "Concise note about current lighting, sharpness, and colors"),
            "recommendedActionTitle" to Schema.string(description = "Short 2-4 word button title for the top recommended AI edit"),
            "recommendedEditPrompt" to Schema.string(description = "Detailed image-editing instruction tailored to elevate this photo")
        )
    )

    private fun analysisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAnalysisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = analysisConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackAnalysisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = analysisConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val standardImageEditModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val proImageEditModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3-pro-image",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun createGenerationModel(
        aspectRatio: GeneratorAspectRatio,
        useProModel: Boolean
    ): GenerativeModel {
        val sdkAspectRatio = when (aspectRatio) {
            GeneratorAspectRatio.SQUARE_1_1 -> AspectRatio.SQUARE_1x1
            GeneratorAspectRatio.PORTRAIT_3_4 -> AspectRatio.PORTRAIT_3x4
            GeneratorAspectRatio.LANDSCAPE_4_3 -> AspectRatio.LANDSCAPE_4x3
            GeneratorAspectRatio.STORY_9_16 -> AspectRatio.PORTRAIT_9x16
            GeneratorAspectRatio.WIDE_16_9 -> AspectRatio.LANDSCAPE_16x9
        }
        val modelName = if (useProModel) "gemini-3-pro-image" else "gemini-nano-banana-2.1"
        val imageSize = if (useProModel) ImageSize.SIZE_2K else ImageSize.SIZE_1K
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(sdkAspectRatio)
                    .setImageSize(imageSize)
                    .build()
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runTextWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(TEXT_PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary text model timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary text model hit transient failure; failing over", e)
        }
        return withTimeout(TEXT_FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzePhotoForRecommendations(bitmap: Bitmap): AiPhotoAnalysis {
        ensureAiReady()
        val scaled = scaleBitmapForUpload(bitmap, maxDim = 1024)
        val prompt = content {
            image(scaled)
            text(
                "You are an expert AI photo director. Inspect this image's subject, lighting, sharpness, and background. " +
                    "Return a JSON object with a concise subjectSummary, lightingAssessment, a short 2-4 word recommendedActionTitle, " +
                    "and a detailed recommendedEditPrompt to dramatically enhance this photo while preserving the subject."
            )
        }
        val jsonString = runTextWithFallback(primaryAnalysisModel, fallbackAnalysisModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) {
            throw IllegalStateException("AI analysis returned an empty response.")
        }
        val json = JSONObject(jsonString)
        return AiPhotoAnalysis(
            subjectSummary = json.optString("subjectSummary", "Photo analyzed successfully."),
            lightingAssessment = json.optString("lightingAssessment", "Ready for studio enhancement."),
            recommendedActionTitle = json.optString("recommendedActionTitle", "Studio Master"),
            recommendedEditPrompt = json.optString(
                "recommendedEditPrompt",
                "Enhance overall clarity, dynamic range, and balanced cinematic lighting while preserving natural details."
            )
        )
    }

    suspend fun enhancePrompt(rawIdea: String, style: GeneratorStyle): String {
        ensureAiReady()
        val instruction = """
            Rewrite and enrich the following image generation idea into a vivid, cohesive single-paragraph prompt
            matching the '${style.label}' style (${style.promptDirective}).
            Keep it under 65 words, concrete and visual, with no markdown or quotes.
            Idea: $rawIdea
        """.trimIndent()

        val result = runTextWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(instruction).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString().trim()
        }
        if (result.isBlank()) {
            throw IllegalStateException("Prompt enhancement returned an empty response.")
        }
        return result
    }

    suspend fun streamStudioChatReply(
        role: StudioAssistantRole,
        history: List<StudioChatMessage>,
        userPrompt: String,
        attachedPhoto: Bitmap?,
        onDelta: (String) -> Unit
    ): String {
        ensureAiReady()
        val sysInstruction = content { text(role.systemInstruction) }
        val primary = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW),
            systemInstruction = sysInstruction
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sysInstruction
        )

        val sdkHistory = history.takeLast(14).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }

        val scaledPhoto = attachedPhoto?.let { scaleBitmapForUpload(it, maxDim = 960) }
        val userContent = content("user") {
            if (scaledPhoto != null) {
                image(scaledPhoto)
            }
            text(userPrompt)
        }

        val fullReply = runTextWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onDelta(buffer.toString())
                }
            }
            buffer.toString().trim()
        }

        if (fullReply.isBlank()) {
            throw IllegalStateException("Assistant returned an empty response.")
        }
        return fullReply
    }

    suspend fun transcribeAudioBytes(
        audioBytes: ByteArray,
        mimeType: String,
        onDelta: (String) -> Unit = {}
    ): String {
        ensureAiReady()
        val audioContent = content {
            inlineData(audioBytes, mimeType)
            text(
                "Transcribe the spoken audio accurately and cleanly. " +
                    "Return only the verbatim spoken transcript without commentary or timestamps."
            )
        }
        val transcript = runTextWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(audioContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onDelta(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
        if (transcript.isBlank()) {
            throw IllegalStateException("No clear speech was detected in the audio.")
        }
        return transcript
    }

    suspend fun transcribeAndTranslateAudio(
        audioBytes: ByteArray,
        mimeType: String,
        targetLanguage: TranslationLanguage
    ): Pair<String, String> {
        ensureAiReady()
        val translateSchema = Schema.obj(
            properties = mapOf(
                "sourceTranscript" to Schema.string(description = "Verbatim transcript in the original spoken language"),
                "translatedText" to Schema.string(description = "Natural translation into ${targetLanguage.label}")
            )
        )
        fun translateConfig(level: ThinkingLevel) = generationConfig {
            responseMimeType = "application/json"
            responseSchema = translateSchema
            maxOutputTokens = 2048
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }

        val primary = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = translateConfig(ThinkingLevel.LOW)
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = translateConfig(ThinkingLevel.MINIMAL)
        )

        val audioPrompt = content {
            inlineData(audioBytes, mimeType)
            text(
                "Transcribe what is spoken in the audio as sourceTranscript, and translate it naturally into " +
                    "${targetLanguage.label} as translatedText."
            )
        }

        val jsonStr = runTextWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(audioPrompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) {
            throw IllegalStateException("Translation returned an empty response.")
        }
        val json = JSONObject(jsonStr)
        val source = json.optString("sourceTranscript", "").trim()
        val translated = json.optString("translatedText", "").trim()
        if (translated.isBlank()) {
            throw IllegalStateException("Could not detect speech to translate.")
        }
        return source to translated
    }

    suspend fun scoreAndCategorizePhoto(bitmap: Bitmap): PhotoScorecard {
        ensureAiReady()
        val scaled = scaleBitmapForUpload(bitmap, maxDim = 960)
        val scorecardSchema = Schema.obj(
            properties = mapOf(
                "category" to Schema.enumeration(
                    values = listOf("Portrait", "Landscape", "Street", "Product", "Architecture", "Night", "Artistic"),
                    description = "Primary photography category"
                ),
                "sharpnessScore" to Schema.integer(description = "Clarity and focus score from 1 to 10"),
                "lightingScore" to Schema.integer(description = "Exposure and lighting balance score from 1 to 10"),
                "compositionScore" to Schema.integer(description = "Framing and visual balance score from 1 to 10"),
                "verdictLabel" to Schema.enumeration(
                    values = listOf("Print Ready", "Strong", "Needs Polish", "Rescue"),
                    description = "Calibrated quality verdict"
                ),
                "summary" to Schema.string(description = "Concise 1-sentence editorial verdict")
            )
        )
        val scoringModel = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scorecardSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
        val prompt = content {
            image(scaled)
            text("Evaluate this photo's category, sharpness (1-10), lighting (1-10), composition (1-10), and calibrated verdict.")
        }
        val jsonStr = withTimeout(TEXT_FALLBACK_TIMEOUT_MS) {
            val buffer = StringBuilder()
            scoringModel.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) {
            throw IllegalStateException("Photo scoring returned an empty response.")
        }
        val json = JSONObject(jsonStr)
        return PhotoScorecard(
            category = json.optString("category", "Portrait"),
            sharpnessScore = json.optInt("sharpnessScore", 7).coerceIn(1, 10),
            lightingScore = json.optInt("lightingScore", 7).coerceIn(1, 10),
            compositionScore = json.optInt("compositionScore", 7).coerceIn(1, 10),
            verdictLabel = json.optString("verdictLabel", "Strong"),
            summary = json.optString("summary", "Balanced image ready for studio finishing.")
        )
    }

    suspend fun editPhotoWithAi(
        sourceBitmap: Bitmap,
        instruction: String,
        useProModel: Boolean = false
    ): Bitmap {
        ensureAiReady()
        val scaled = scaleBitmapForUpload(sourceBitmap, maxDim = 1280)
        val model = if (useProModel) proImageEditModel else standardImageEditModel
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            model.generateContent(
                content {
                    image(scaled)
                    text(instruction)
                }
            )
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("The AI model did not return an edited image. Try refining your selection or prompt.")
    }

    suspend fun compositeBackgroundWithAi(
        subjectBitmap: Bitmap,
        backgroundBitmap: Bitmap,
        useProModel: Boolean = false
    ): Bitmap {
        ensureAiReady()
        val scaledSubject = scaleBitmapForUpload(subjectBitmap, maxDim = 1024)
        val scaledBg = scaleBitmapForUpload(backgroundBitmap, maxDim = 1024)
        val model = if (useProModel) proImageEditModel else standardImageEditModel
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            model.generateContent(
                content {
                    image(scaledSubject)
                    image(scaledBg)
                    text(
                        "Isolate the primary subject from the first photo cleanly (preserving hair, edges, clothing, and identity) " +
                            "and place them naturally into the environment of the second image. Match perspective, ambient lighting, color temperature, " +
                            "and soft contact shadows so the composite looks photorealistic."
                    )
                }
            )
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("The AI model could not composite the background image. Please try another photo.")
    }

    suspend fun generateImageFromText(
        prompt: String,
        style: GeneratorStyle,
        aspectRatio: GeneratorAspectRatio,
        useProModel: Boolean = false
    ): Bitmap {
        ensureAiReady()
        val model = createGenerationModel(aspectRatio = aspectRatio, useProModel = useProModel)
        val fullPrompt = "$prompt. Style: ${style.promptDirective}."
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            model.generateContent(fullPrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("No image was generated. Please adjust your prompt and try again.")
    }

    fun mapFriendlyError(e: Throwable, timeoutMessage: String, genericMessage: String): String {
        Log.e(TAG, "AI operation error", e)
        return when (e) {
            is TimeoutCancellationException -> timeoutMessage
            is QuotaExceededException -> "AI quota or rate limit reached. Please try again shortly or verify Firebase Blaze billing."
            else -> {
                val msg = e.localizedMessage.orEmpty()
                when {
                    "app check" in msg.lowercase() || "403" in msg ->
                        "App Check verification failed (HTTP 403). Ensure Firebase AI Logic is provisioned and App Check is valid."
                    "blaze" in msg.lowercase() || "billing" in msg.lowercase() ->
                        "Image generation requires the Firebase Blaze plan on your Firebase project."
                    msg.isNotBlank() -> msg
                    else -> genericMessage
                }
            }
        }
    }

    private fun scaleBitmapForUpload(source: Bitmap, maxDim: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDim && height <= maxDim) return source
        val scale = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height)
        val targetW = (width * scale).toInt().coerceAtLeast(1)
        val targetH = (height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
