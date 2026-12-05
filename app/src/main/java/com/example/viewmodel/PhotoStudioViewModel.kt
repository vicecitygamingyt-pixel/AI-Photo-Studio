package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.StudioAdManager
import com.example.ai.FirebaseAiPhotoRepository
import com.example.data.AiOperationState
import com.example.data.AiPhotoAnalysis
import com.example.data.ColorFilterPreset
import com.example.data.CropAspectPreset
import com.example.data.EditorToolCategory
import com.example.data.ExportFormat
import com.example.data.GeneratorAspectRatio
import com.example.data.GeneratorStyle
import com.example.data.GeneratorUiState
import com.example.data.ManualAdjustments
import com.example.data.PhotoScorecard
import com.example.data.ShareTarget
import com.example.data.StickerOverlayItem
import com.example.data.StickerType
import com.example.data.StudioAssistantRole
import com.example.data.StudioChatMessage
import com.example.data.StudioFrameStyle
import com.example.data.StudioPreferences
import com.example.data.StudioPreferencesRepository
import com.example.data.TextOverlayItem
import com.example.data.TranslationLanguage
import com.example.utils.BitmapStudioEngine
import com.example.utils.StudioVoiceSpeaker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface StudioUiEvent {
    data class ShowMessage(val message: String) : StudioUiEvent
    data class LaunchShare(val intent: Intent) : StudioUiEvent
    data object OpenProSheet : StudioUiEvent
    data object ShowInterstitialIfReady : StudioUiEvent
}

class PhotoStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val aiRepository = FirebaseAiPhotoRepository(appContext)
    private val prefsRepository = StudioPreferencesRepository(appContext)
    val adManager = StudioAdManager(appContext)
    private val voiceSpeaker = StudioVoiceSpeaker(appContext)

    val preferences: StateFlow<StudioPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, StudioPreferences())

    // Original photo (used as Before in comparison & Reset)
    private val _originalBitmap = MutableStateFlow<Bitmap?>(null)
    val originalBitmap: StateFlow<Bitmap?> = _originalBitmap.asStateFlow()

    // Base bitmap after AI edits (before manual adjustments)
    private val _aiBaseBitmap = MutableStateFlow<Bitmap?>(null)

    // Preview bitmap after manual adjustments
    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    private val undoStack = ArrayDeque<Pair<Bitmap, ManualAdjustments>>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _selectedCategory = MutableStateFlow(EditorToolCategory.ENHANCE)
    val selectedCategory: StateFlow<EditorToolCategory> = _selectedCategory.asStateFlow()

    private val _adjustments = MutableStateFlow(ManualAdjustments())
    val adjustments: StateFlow<ManualAdjustments> = _adjustments.asStateFlow()

    private val _frameStyle = MutableStateFlow(StudioFrameStyle.NONE)
    val frameStyle: StateFlow<StudioFrameStyle> = _frameStyle.asStateFlow()

    private val _textOverlays = MutableStateFlow<List<TextOverlayItem>>(emptyList())
    val textOverlays: StateFlow<List<TextOverlayItem>> = _textOverlays.asStateFlow()

    private val _stickerOverlays = MutableStateFlow<List<StickerOverlayItem>>(emptyList())
    val stickerOverlays: StateFlow<List<StickerOverlayItem>> = _stickerOverlays.asStateFlow()

    private val _isCompareEnabled = MutableStateFlow(false)
    val isCompareEnabled: StateFlow<Boolean> = _isCompareEnabled.asStateFlow()

    private val _aiOperationState = MutableStateFlow<AiOperationState>(AiOperationState.Idle)
    val aiOperationState: StateFlow<AiOperationState> = _aiOperationState.asStateFlow()

    private val _photoAnalysis = MutableStateFlow<AiPhotoAnalysis?>(null)
    val photoAnalysis: StateFlow<AiPhotoAnalysis?> = _photoAnalysis.asStateFlow()

    private val _isAnalyzingPhoto = MutableStateFlow(false)
    val isAnalyzingPhoto: StateFlow<Boolean> = _isAnalyzingPhoto.asStateFlow()

    // AI Generator states
    private val _generatorPrompt = MutableStateFlow("")
    val generatorPrompt: StateFlow<String> = _generatorPrompt.asStateFlow()

    private val _generatorStyle = MutableStateFlow(GeneratorStyle.PHOTOREALISTIC)
    val generatorStyle: StateFlow<GeneratorStyle> = _generatorStyle.asStateFlow()

    private val _generatorRatio = MutableStateFlow(GeneratorAspectRatio.SQUARE_1_1)
    val generatorRatio: StateFlow<GeneratorAspectRatio> = _generatorRatio.asStateFlow()

    private val _useProGenerator = MutableStateFlow(false)
    val useProGenerator: StateFlow<Boolean> = _useProGenerator.asStateFlow()

    private val _isEnhancingPrompt = MutableStateFlow(false)
    val isEnhancingPrompt: StateFlow<Boolean> = _isEnhancingPrompt.asStateFlow()

    private val _generatorUiState = MutableStateFlow<GeneratorUiState>(GeneratorUiState.Idle)
    val generatorUiState: StateFlow<GeneratorUiState> = _generatorUiState.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    // Photo Scorecard
    private val _photoScorecard = MutableStateFlow<PhotoScorecard?>(null)
    val photoScorecard: StateFlow<PhotoScorecard?> = _photoScorecard.asStateFlow()

    private val _isScoringPhoto = MutableStateFlow(false)
    val isScoringPhoto: StateFlow<Boolean> = _isScoringPhoto.asStateFlow()

    // Multi-turn Gemini Chat & Voice Conversation
    private val _chatRole = MutableStateFlow(StudioAssistantRole.PHOTO_DIRECTOR)
    val chatRole: StateFlow<StudioAssistantRole> = _chatRole.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<StudioChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<StudioChatMessage>> = _chatMessages.asStateFlow()

    private val _streamingChatDraft = MutableStateFlow("")
    val streamingChatDraft: StateFlow<String> = _streamingChatDraft.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _speakChatReplies = MutableStateFlow(false)
    val speakChatReplies: StateFlow<Boolean> = _speakChatReplies.asStateFlow()

    private val _attachPhotoToChat = MutableStateFlow(true)
    val attachPhotoToChat: StateFlow<Boolean> = _attachPhotoToChat.asStateFlow()

    // Audio Transcription
    private val _isTranscribing = MutableStateFlow(false)
    val isTranscribing: StateFlow<Boolean> = _isTranscribing.asStateFlow()

    private val _transcribedText = MutableStateFlow("")
    val transcribedText: StateFlow<String> = _transcribedText.asStateFlow()

    private val _transcriptionError = MutableStateFlow<String?>(null)
    val transcriptionError: StateFlow<String?> = _transcriptionError.asStateFlow()

    // Voice Translation
    private val _targetLanguage = MutableStateFlow(TranslationLanguage.SPANISH)
    val targetLanguage: StateFlow<TranslationLanguage> = _targetLanguage.asStateFlow()

    private val _isTranslatingSpeech = MutableStateFlow(false)
    val isTranslatingSpeech: StateFlow<Boolean> = _isTranslatingSpeech.asStateFlow()

    private val _translationSource = MutableStateFlow("")
    val translationSource: StateFlow<String> = _translationSource.asStateFlow()

    private val _translationOutput = MutableStateFlow("")
    val translationOutput: StateFlow<String> = _translationOutput.asStateFlow()

    private val _translationError = MutableStateFlow<String?>(null)
    val translationError: StateFlow<String?> = _translationError.asStateFlow()

    private val _events = MutableSharedFlow<StudioUiEvent>()
    val events: SharedFlow<StudioUiEvent> = _events.asSharedFlow()

    private var previewRenderJob: Job? = null

    init {
        viewModelScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                if (prefs.hasAnsweredConsent) {
                    adManager.initialize(prefs.personalizedAdsAllowed)
                }
            }
        }
    }

    fun saveConsent(accepted: Boolean, personalizedAds: Boolean) {
        viewModelScope.launch {
            prefsRepository.savePrivacyConsent(accepted, personalizedAds)
            adManager.initialize(personalizedAds)
        }
    }

    fun selectToolCategory(category: EditorToolCategory) {
        _selectedCategory.value = category
    }

    fun toggleCompareMode() {
        _isCompareEnabled.value = !_isCompareEnabled.value
    }

    fun dismissAiStatus() {
        _aiOperationState.value = AiOperationState.Idle
    }

    fun loadPhotoFromUri(uri: Uri, onLoaded: () -> Unit = {}) {
        viewModelScope.launch {
            val eco = preferences.value.ecoMemoryMode
            val decoded = BitmapStudioEngine.decodeUriSafely(appContext, uri, eco)
            if (decoded != null) {
                setLoadedPhoto(decoded)
                onLoaded()
            } else {
                _events.emit(StudioUiEvent.ShowMessage("Unable to open selected image."))
            }
        }
    }

    fun loadSamplePhoto(@DrawableRes resId: Int, onLoaded: () -> Unit = {}) {
        viewModelScope.launch {
            val eco = preferences.value.ecoMemoryMode
            val decoded = BitmapStudioEngine.decodeDrawableSafely(appContext, resId, eco)
            if (decoded != null) {
                setLoadedPhoto(decoded)
                onLoaded()
            } else {
                _events.emit(StudioUiEvent.ShowMessage("Unable to load sample photo."))
            }
        }
    }

    fun loadGeneratedBitmapIntoEditor(bitmap: Bitmap) {
        setLoadedPhoto(bitmap.copy(Bitmap.Config.ARGB_8888, false))
    }

    private fun setLoadedPhoto(bitmap: Bitmap) {
        undoStack.clear()
        _canUndo.value = false
        _originalBitmap.value = bitmap
        _aiBaseBitmap.value = bitmap
        _previewBitmap.value = bitmap
        _adjustments.value = ManualAdjustments()
        _frameStyle.value = StudioFrameStyle.NONE
        _textOverlays.value = emptyList()
        _stickerOverlays.value = emptyList()
        _photoAnalysis.value = null
        _photoScorecard.value = null
        _aiOperationState.value = AiOperationState.Idle
        _isCompareEnabled.value = false
    }

    private fun pushUndoSnapshot() {
        val currentBase = _aiBaseBitmap.value ?: return
        val maxStack = if (preferences.value.ecoMemoryMode) 5 else 10
        if (undoStack.size >= maxStack) {
            undoStack.removeFirst()
        }
        undoStack.addLast(currentBase to _adjustments.value)
        _canUndo.value = undoStack.isNotEmpty()
    }

    fun undo() {
        val last = undoStack.removeLastOrNull() ?: return
        _canUndo.value = undoStack.isNotEmpty()
        _aiBaseBitmap.value = last.first
        _adjustments.value = last.second
        reRenderPreview()
    }

    fun resetAllEdits() {
        val original = _originalBitmap.value ?: return
        pushUndoSnapshot()
        _aiBaseBitmap.value = original
        _adjustments.value = ManualAdjustments()
        _frameStyle.value = StudioFrameStyle.NONE
        _textOverlays.value = emptyList()
        _stickerOverlays.value = emptyList()
        _previewBitmap.value = original
        _aiOperationState.value = AiOperationState.Idle
    }

    // --- Manual Adjustments & Overlays ---
    fun updateAdjustments(transform: (ManualAdjustments) -> ManualAdjustments) {
        _adjustments.value = transform(_adjustments.value)
        reRenderPreview()
    }

    fun rotate90() {
        pushUndoSnapshot()
        updateAdjustments { it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) }
    }

    fun toggleFlipHorizontal() {
        pushUndoSnapshot()
        updateAdjustments { it.copy(flipHorizontal = !it.flipHorizontal) }
    }

    fun setCropAspect(preset: CropAspectPreset) {
        pushUndoSnapshot()
        updateAdjustments { it.copy(cropPreset = preset) }
    }

    fun setFilterPreset(preset: ColorFilterPreset) {
        pushUndoSnapshot()
        updateAdjustments { it.copy(filterPreset = preset) }
    }

    fun setFrameStyle(style: StudioFrameStyle) {
        _frameStyle.value = style
    }

    fun addTextOverlay(text: String, colorArgb: Long) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val item = TextOverlayItem(
            id = System.currentTimeMillis(),
            text = trimmed,
            colorArgb = colorArgb
        )
        _textOverlays.value = _textOverlays.value + item
    }

    fun moveTextOverlay(id: Long, normX: Float, normY: Float) {
        _textOverlays.value = _textOverlays.value.map {
            if (it.id == id) it.copy(normX = normX.coerceIn(0.08f, 0.92f), normY = normY.coerceIn(0.08f, 0.92f)) else it
        }
    }

    fun removeTextOverlay(id: Long) {
        _textOverlays.value = _textOverlays.value.filterNot { it.id == id }
    }

    fun addSticker(type: StickerType, colorArgb: Long) {
        val item = StickerOverlayItem(
            id = System.currentTimeMillis(),
            type = type,
            colorArgb = colorArgb
        )
        _stickerOverlays.value = _stickerOverlays.value + item
    }

    fun moveSticker(id: Long, normX: Float, normY: Float) {
        _stickerOverlays.value = _stickerOverlays.value.map {
            if (it.id == id) it.copy(normX = normX.coerceIn(0.08f, 0.92f), normY = normY.coerceIn(0.08f, 0.92f)) else it
        }
    }

    fun removeSticker(id: Long) {
        _stickerOverlays.value = _stickerOverlays.value.filterNot { it.id == id }
    }

    private fun reRenderPreview() {
        val base = _aiBaseBitmap.value ?: return
        val adj = _adjustments.value
        previewRenderJob?.cancel()
        previewRenderJob = viewModelScope.launch {
            val rendered = BitmapStudioEngine.applyManualAdjustments(base, adj, forPreview = true)
            _previewBitmap.value = rendered
        }
    }

    // --- Real AI Editor Operations (Firebase AI Logic) ---
    fun analyzeCurrentPhoto() {
        val current = _previewBitmap.value ?: _aiBaseBitmap.value ?: return
        if (_isAnalyzingPhoto.value) return
        viewModelScope.launch {
            _isAnalyzingPhoto.value = true
            try {
                val analysis = aiRepository.analyzePhotoForRecommendations(current)
                _photoAnalysis.value = analysis
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = aiRepository.mapFriendlyError(
                    e,
                    "AI analysis timed out. Please try again.",
                    "AI photo analysis failed."
                )
                _events.emit(StudioUiEvent.ShowMessage(msg))
            } finally {
                _isAnalyzingPhoto.value = false
            }
        }
    }

    fun runAiPhotoEdit(
        statusLabel: String,
        instruction: String,
        requiresProCredit: Boolean = false
    ) {
        val currentBase = _previewBitmap.value ?: _aiBaseBitmap.value
        if (currentBase == null) {
            viewModelScope.launch {
                _events.emit(StudioUiEvent.ShowMessage("Please load a photo first."))
            }
            return
        }

        viewModelScope.launch {
            val prefs = preferences.value
            val useProModel = if (requiresProCredit) {
                if (prefs.isProUser) {
                    true
                } else if (prefs.rewardedCredits > 0) {
                    prefsRepository.consumeProCredit()
                    true
                } else {
                    _events.emit(StudioUiEvent.ShowMessage("Pro Studio edit requires Pro or a Rewarded Ad credit."))
                    _events.emit(StudioUiEvent.OpenProSheet)
                    return@launch
                }
            } else {
                false
            }

            _aiOperationState.value = AiOperationState.Processing(statusLabel)
            try {
                val edited = aiRepository.editPhotoWithAi(
                    sourceBitmap = currentBase,
                    instruction = instruction,
                    useProModel = useProModel
                )
                pushUndoSnapshot()
                _aiBaseBitmap.value = edited
                _adjustments.value = ManualAdjustments()
                _previewBitmap.value = edited
                _isCompareEnabled.value = true
                _aiOperationState.value = AiOperationState.Success("$statusLabel complete! Drag the slider to compare.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = aiRepository.mapFriendlyError(
                    e,
                    "AI editing timed out after 60s. Please try again.",
                    "AI editing failed. Please try again."
                )
                _aiOperationState.value = AiOperationState.Error(msg)
            }
        }
    }

    fun applyCustomBackgroundUri(bgUri: Uri) {
        val currentBase = _previewBitmap.value ?: _aiBaseBitmap.value ?: return
        viewModelScope.launch {
            _aiOperationState.value = AiOperationState.Processing("Compositing custom background…")
            try {
                val eco = preferences.value.ecoMemoryMode
                val bgBitmap = BitmapStudioEngine.decodeUriSafely(appContext, bgUri, eco)
                    ?: throw IllegalStateException("Could not decode background image.")
                val edited = aiRepository.compositeBackgroundWithAi(
                    subjectBitmap = currentBase,
                    backgroundBitmap = bgBitmap,
                    useProModel = preferences.value.isProUser
                )
                pushUndoSnapshot()
                _aiBaseBitmap.value = edited
                _adjustments.value = ManualAdjustments()
                _previewBitmap.value = edited
                _isCompareEnabled.value = true
                _aiOperationState.value = AiOperationState.Success("Custom background applied!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = aiRepository.mapFriendlyError(
                    e,
                    "Background compositing timed out.",
                    "Failed to composite background."
                )
                _aiOperationState.value = AiOperationState.Error(msg)
            }
        }
    }

    // --- Real AI Photo Generator (Firebase AI Logic) ---
    fun setGeneratorPrompt(prompt: String) {
        _generatorPrompt.value = prompt
    }

    fun setGeneratorStyle(style: GeneratorStyle) {
        _generatorStyle.value = style
    }

    fun setGeneratorRatio(ratio: GeneratorAspectRatio) {
        _generatorRatio.value = ratio
    }

    fun setUseProGenerator(enabled: Boolean) {
        _useProGenerator.value = enabled
    }

    fun enhanceGeneratorPrompt() {
        val raw = _generatorPrompt.value.trim()
        if (raw.isEmpty() || _isEnhancingPrompt.value) return
        viewModelScope.launch {
            _isEnhancingPrompt.value = true
            try {
                val enriched = aiRepository.enhancePrompt(raw, _generatorStyle.value)
                _generatorPrompt.value = enriched
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = aiRepository.mapFriendlyError(
                    e,
                    "Prompt enhancement timed out.",
                    "Unable to enhance prompt right now."
                )
                _events.emit(StudioUiEvent.ShowMessage(msg))
            } finally {
                _isEnhancingPrompt.value = false
            }
        }
    }

    fun generateArtImage() {
        val prompt = _generatorPrompt.value.trim()
        if (prompt.isEmpty()) {
            _generatorUiState.value = GeneratorUiState.Error("Enter a prompt describing the image you want to create.")
            return
        }

        viewModelScope.launch {
            val wantsPro = _useProGenerator.value
            val prefs = preferences.value
            val useProModel = if (wantsPro) {
                if (prefs.isProUser) {
                    true
                } else if (prefs.rewardedCredits > 0) {
                    prefsRepository.consumeProCredit()
                    true
                } else {
                    _events.emit(StudioUiEvent.ShowMessage("2K Pro Studio generation requires Pro or a Rewarded Ad credit."))
                    _events.emit(StudioUiEvent.OpenProSheet)
                    return@launch
                }
            } else {
                false
            }

            val style = _generatorStyle.value
            val ratio = _generatorRatio.value
            _generatorUiState.value = GeneratorUiState.Loading(
                if (useProModel) "Synthesizing 2K Studio Masterpiece…" else "Generating ${style.label} artwork…"
            )
            try {
                val bitmap = aiRepository.generateImageFromText(
                    prompt = prompt,
                    style = style,
                    aspectRatio = ratio,
                    useProModel = useProModel
                )
                _generatorUiState.value = GeneratorUiState.Success(
                    bitmap = bitmap,
                    prompt = prompt,
                    style = style,
                    ratio = ratio
                )
                _events.emit(StudioUiEvent.ShowInterstitialIfReady)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = aiRepository.mapFriendlyError(
                    e,
                    "Image generation timed out after 60s. Please try again.",
                    "Image generation failed."
                )
                _generatorUiState.value = GeneratorUiState.Error(msg)
            }
        }
    }

    // --- Export & Share ---
    fun saveHdToGallery(format: ExportFormat, customBitmap: Bitmap? = null) {
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val finalBitmap = customBitmap ?: buildFinalEditorBitmap()
                if (finalBitmap == null) {
                    _events.emit(StudioUiEvent.ShowMessage("Nothing to export yet."))
                    return@launch
                }
                val result = BitmapStudioEngine.saveBitmapToGallery(appContext, finalBitmap, format)
                result.onSuccess { msg ->
                    _events.emit(StudioUiEvent.ShowMessage(msg))
                    _events.emit(StudioUiEvent.ShowInterstitialIfReady)
                }.onFailure { err ->
                    _events.emit(StudioUiEvent.ShowMessage(err.localizedMessage ?: "Export failed."))
                }
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun shareImage(format: ExportFormat, target: ShareTarget, customBitmap: Bitmap? = null) {
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val finalBitmap = customBitmap ?: buildFinalEditorBitmap()
                if (finalBitmap == null) {
                    _events.emit(StudioUiEvent.ShowMessage("Nothing to share yet."))
                    return@launch
                }
                val result = BitmapStudioEngine.prepareShareIntent(appContext, finalBitmap, format, target)
                result.onSuccess { (intent, fallbackNotice) ->
                    if (fallbackNotice != null) {
                        _events.emit(StudioUiEvent.ShowMessage(fallbackNotice))
                    }
                    _events.emit(StudioUiEvent.LaunchShare(intent))
                }.onFailure { err ->
                    _events.emit(StudioUiEvent.ShowMessage(err.localizedMessage ?: "Share failed."))
                }
            } finally {
                _isExporting.value = false
            }
        }
    }

    private suspend fun buildFinalEditorBitmap(): Bitmap? {
        val base = _aiBaseBitmap.value ?: return null
        return BitmapStudioEngine.renderFinalExportBitmap(
            source = base,
            adjustments = _adjustments.value,
            frameStyle = _frameStyle.value,
            textOverlays = _textOverlays.value,
            stickerOverlays = _stickerOverlays.value
        )
    }

    // --- Monetization & Device Optimization ---
    fun watchRewardedAdForCredits(activity: Activity?) {
        adManager.showRewardedAd(
            activity = activity,
            personalizedAds = preferences.value.personalizedAdsAllowed,
            onRewardEarned = {
                viewModelScope.launch {
                    prefsRepository.addRewardedCredits(3)
                    _events.emit(StudioUiEvent.ShowMessage("Reward earned! +3 Pro Studio Credits added."))
                }
            },
            onUnavailable = { errorMsg ->
                viewModelScope.launch {
                    _events.emit(StudioUiEvent.ShowMessage(errorMsg))
                }
            }
        )
    }

    fun activateProPlan(planName: String) {
        viewModelScope.launch {
            prefsRepository.setProSubscription(isPro = true, planName = planName)
            _events.emit(StudioUiEvent.ShowMessage("$planName unlocked! Ads removed & unlimited 2K Pro Studio enabled."))
        }
    }

    fun restoreFreePlan() {
        viewModelScope.launch {
            prefsRepository.setProSubscription(isPro = false, planName = "Free Studio")
            _events.emit(StudioUiEvent.ShowMessage("Switched back to Free Studio plan."))
        }
    }

    fun setEcoMemoryMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setEcoMemoryMode(enabled)
        }
    }

    // --- Calibrated Photo Scoring & Categorization ---
    fun scoreCurrentPhoto() {
        val current = _previewBitmap.value ?: _aiBaseBitmap.value ?: return
        if (_isScoringPhoto.value) return
        viewModelScope.launch {
            _isScoringPhoto.value = true
            try {
                _photoScorecard.value = aiRepository.scoreAndCategorizePhoto(current)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = aiRepository.mapFriendlyError(
                    e,
                    "Photo scoring timed out. Please try again.",
                    "Unable to score photo."
                )
                _events.emit(StudioUiEvent.ShowMessage(msg))
            } finally {
                _isScoringPhoto.value = false
            }
        }
    }

    // --- Multi-Turn Gemini Chat & Voice Conversation ---
    fun selectChatRole(role: StudioAssistantRole) {
        _chatRole.value = role
    }

    fun toggleSpeakChatReplies(enabled: Boolean) {
        _speakChatReplies.value = enabled
        if (!enabled) voiceSpeaker.stop()
    }

    fun toggleAttachPhotoToChat(enabled: Boolean) {
        _attachPhotoToChat.value = enabled
    }

    fun clearChatHistory() {
        _chatMessages.value = emptyList()
        _streamingChatDraft.value = ""
        voiceSpeaker.stop()
    }

    fun sendChatMessage(rawMessage: String) {
        val trimmed = rawMessage.trim()
        if (trimmed.isEmpty() || _isChatStreaming.value) return

        val photoToAttach = if (_attachPhotoToChat.value) {
            _previewBitmap.value ?: _aiBaseBitmap.value
        } else {
            null
        }
        val historySnapshot = _chatMessages.value
        val userMsg = StudioChatMessage(
            id = System.currentTimeMillis(),
            isUser = true,
            text = trimmed,
            attachedPhotoPreview = photoToAttach != null
        )
        _chatMessages.value = historySnapshot + userMsg
        _streamingChatDraft.value = ""
        _isChatStreaming.value = true

        viewModelScope.launch {
            try {
                val reply = aiRepository.streamStudioChatReply(
                    role = _chatRole.value,
                    history = historySnapshot,
                    userPrompt = trimmed,
                    attachedPhoto = photoToAttach,
                    onDelta = { partial -> _streamingChatDraft.value = partial }
                )
                _streamingChatDraft.value = ""
                _chatMessages.value = _chatMessages.value + StudioChatMessage(
                    id = System.currentTimeMillis() + 1,
                    isUser = false,
                    text = reply
                )
                if (_speakChatReplies.value) {
                    voiceSpeaker.speak(reply)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _streamingChatDraft.value = ""
                val msg = aiRepository.mapFriendlyError(
                    e,
                    "Chat request timed out. Please try again.",
                    "Chat request failed."
                )
                _chatMessages.value = _chatMessages.value + StudioChatMessage(
                    id = System.currentTimeMillis() + 1,
                    isUser = false,
                    text = "Error: $msg"
                )
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    fun sendVoiceChatAudio(audioBytes: ByteArray, mimeType: String) {
        if (_isChatStreaming.value) return
        viewModelScope.launch {
            _isChatStreaming.value = true
            try {
                val spokenText = aiRepository.transcribeAudioBytes(audioBytes, mimeType)
                _isChatStreaming.value = false
                sendChatMessage(spokenText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isChatStreaming.value = false
                val msg = aiRepository.mapFriendlyError(
                    e,
                    "Voice transcription timed out.",
                    "Could not transcribe voice message."
                )
                _events.emit(StudioUiEvent.ShowMessage(msg))
            }
        }
    }

    // --- Audio Transcription & Voice-to-Prompt ---
    fun transcribeAudioForStudio(audioBytes: ByteArray, mimeType: String) {
        if (_isTranscribing.value) return
        viewModelScope.launch {
            _isTranscribing.value = true
            _transcriptionError.value = null
            _transcribedText.value = ""
            try {
                val result = aiRepository.transcribeAudioBytes(
                    audioBytes = audioBytes,
                    mimeType = mimeType,
                    onDelta = { partial -> _transcribedText.value = partial }
                )
                _transcribedText.value = result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = aiRepository.mapFriendlyError(
                    e,
                    "Audio transcription timed out.",
                    "Failed to transcribe audio."
                )
                _transcriptionError.value = msg
            } finally {
                _isTranscribing.value = false
            }
        }
    }

    fun transcribeVoiceIntoGeneratorPrompt(audioBytes: ByteArray, mimeType: String) {
        if (_isEnhancingPrompt.value) return
        viewModelScope.launch {
            _isEnhancingPrompt.value = true
            try {
                val transcript = aiRepository.transcribeAudioBytes(audioBytes, mimeType)
                _generatorPrompt.value = transcript
                _events.emit(StudioUiEvent.ShowMessage("Voice prompt transcribed!"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = aiRepository.mapFriendlyError(
                    e,
                    "Voice prompt transcription timed out.",
                    "Failed to transcribe voice prompt."
                )
                _events.emit(StudioUiEvent.ShowMessage(msg))
            } finally {
                _isEnhancingPrompt.value = false
            }
        }
    }

    // --- Speech-to-Speech Translation ---
    fun selectTargetLanguage(language: TranslationLanguage) {
        _targetLanguage.value = language
    }

    fun translateRecordedSpeech(audioBytes: ByteArray, mimeType: String) {
        if (_isTranslatingSpeech.value) return
        val lang = _targetLanguage.value
        viewModelScope.launch {
            _isTranslatingSpeech.value = true
            _translationError.value = null
            try {
                val (source, translated) = aiRepository.transcribeAndTranslateAudio(
                    audioBytes = audioBytes,
                    mimeType = mimeType,
                    targetLanguage = lang
                )
                _translationSource.value = source
                _translationOutput.value = translated
                voiceSpeaker.speak(translated, lang.localeTag)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = aiRepository.mapFriendlyError(
                    e,
                    "Speech translation timed out.",
                    "Failed to translate speech."
                )
                _translationError.value = msg
            } finally {
                _isTranslatingSpeech.value = false
            }
        }
    }

    fun speakLastTranslation() {
        val text = _translationOutput.value
        if (text.isNotBlank()) {
            voiceSpeaker.speak(text, _targetLanguage.value.localeTag)
        }
    }

    override fun onCleared() {
        voiceSpeaker.shutdown()
        super.onCleared()
    }
}
