package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.compose.runtime.key
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ads.AdMobBannerBar
import com.example.ai.FirebaseInitializationGuard
import com.example.ai.configureAppCheck
import com.example.data.ExportFormat
import com.example.data.GeneratorAspectRatio
import com.example.data.GeneratorStyle
import com.example.data.ShareTarget
import com.example.firebase.StudioCloudRepository
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.authStateFlow
import com.example.firebase.onGoogleSignInClicked
import com.example.firebase.safeFirebaseAuth
import com.example.firebase.signOutFromGoogle
import com.example.ui.components.ExportShareBottomSheet
import com.example.ui.components.PrivacyConsentDialog
import com.example.ui.components.ProUpgradeBottomSheet
import com.example.ui.components.StudioAtmosphericBackground
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AiGeneratorScreen
import com.example.ui.screens.PhotoEditorScreen
import com.example.ui.screens.ProSettingsScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.theme.AiPhotoStudioTheme
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.utils.BitmapStudioEngine
import com.example.utils.StudioAudioRecorder
import com.example.viewmodel.CloudSyncViewModel
import com.example.viewmodel.PhotoStudioViewModel
import com.example.viewmodel.StudioUiEvent
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private enum class StudioRoute(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("studio_home", R.string.nav_studio, Icons.Filled.Home, Icons.Outlined.Home),
    EDITOR("photo_editor", R.string.nav_editor, Icons.Filled.Edit, Icons.Outlined.Edit),
    CREATE("ai_create", R.string.nav_create, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    AI_HUB("ai_hub", R.string.nav_ai_hub, Icons.Filled.RecordVoiceOver, Icons.Outlined.RecordVoiceOver),
    PRO("pro_settings", R.string.nav_pro, Icons.Filled.WorkspacePremium, Icons.Outlined.WorkspacePremium)
}

private enum class ActiveMicTarget {
    CHAT,
    TRANSCRIBE,
    TRANSLATE,
    GENERATOR_PROMPT
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Required before setContent, ViewModels, or Firebase AI calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            AiPhotoStudioTheme {
                AiPhotoStudioApp()
            }
        }
    }
}

@Composable
fun AiPhotoStudioApp(
    viewModel: PhotoStudioViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val originalBitmap by viewModel.originalBitmap.collectAsStateWithLifecycle()
    val previewBitmap by viewModel.previewBitmap.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val adjustments by viewModel.adjustments.collectAsStateWithLifecycle()
    val frameStyle by viewModel.frameStyle.collectAsStateWithLifecycle()
    val textOverlays by viewModel.textOverlays.collectAsStateWithLifecycle()
    val stickerOverlays by viewModel.stickerOverlays.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val isCompareEnabled by viewModel.isCompareEnabled.collectAsStateWithLifecycle()
    val aiState by viewModel.aiOperationState.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzingPhoto.collectAsStateWithLifecycle()
    val photoAnalysis by viewModel.photoAnalysis.collectAsStateWithLifecycle()

    val generatorPrompt by viewModel.generatorPrompt.collectAsStateWithLifecycle()
    val generatorStyle by viewModel.generatorStyle.collectAsStateWithLifecycle()
    val generatorRatio by viewModel.generatorRatio.collectAsStateWithLifecycle()
    val useProGenerator by viewModel.useProGenerator.collectAsStateWithLifecycle()
    val isEnhancingPrompt by viewModel.isEnhancingPrompt.collectAsStateWithLifecycle()
    val generatorUiState by viewModel.generatorUiState.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val isRewardedLoading by viewModel.adManager.isRewardedLoading.collectAsStateWithLifecycle()

    val isScoringPhoto by viewModel.isScoringPhoto.collectAsStateWithLifecycle()
    val photoScorecard by viewModel.photoScorecard.collectAsStateWithLifecycle()
    val chatRole by viewModel.chatRole.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val streamingChatDraft by viewModel.streamingChatDraft.collectAsStateWithLifecycle()
    val isChatStreaming by viewModel.isChatStreaming.collectAsStateWithLifecycle()
    val speakChatReplies by viewModel.speakChatReplies.collectAsStateWithLifecycle()
    val attachPhotoToChat by viewModel.attachPhotoToChat.collectAsStateWithLifecycle()
    val isTranscribing by viewModel.isTranscribing.collectAsStateWithLifecycle()
    val transcribedText by viewModel.transcribedText.collectAsStateWithLifecycle()
    val transcriptionError by viewModel.transcriptionError.collectAsStateWithLifecycle()
    val targetLanguage by viewModel.targetLanguage.collectAsStateWithLifecycle()
    val isTranslatingSpeech by viewModel.isTranslatingSpeech.collectAsStateWithLifecycle()
    val translationSource by viewModel.translationSource.collectAsStateWithLifecycle()
    val translationOutput by viewModel.translationOutput.collectAsStateWithLifecycle()
    val translationError by viewModel.translationError.collectAsStateWithLifecycle()

    var showExportSheet by remember { mutableStateOf(false) }
    var showProSheet by remember { mutableStateOf(false) }
    var showConsentDialog by remember { mutableStateOf(false) }
    var shareCustomBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val audioRecorder = remember(context) { StudioAudioRecorder(context) }
    var activeMicTarget by remember { mutableStateOf<ActiveMicTarget?>(null) }
    var pendingMicTarget by remember { mutableStateOf<ActiveMicTarget?>(null) }

    val isFirebaseReady = remember { FirebaseInitializationGuard.ensureInitialized(context) != null }
    val firebaseStatusText = if (isFirebaseReady) {
        "Firebase Ready • Auth, Firestore & AI Logic Active"
    } else {
        FirebaseInitializationGuard.lastInitError ?: "Firebase not initialized"
    }
    val firebaseAuth = remember(isFirebaseReady) { safeFirebaseAuth(context) }
    val currentUser by (firebaseAuth?.authStateFlow() ?: flowOf(null))
        .collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isAuthLoading by remember { mutableStateOf(false) }

    val cloudSyncViewModel: CloudSyncViewModel? = currentUser?.let { user ->
        key(user.uid) {
            viewModel<CloudSyncViewModel>(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(
                            this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                        )
                        val db = StudioCloudRepository.createConfiguredFirestore(app)
                        CloudSyncViewModel(StudioCloudRepository(db), user.uid)
                    }
                }
            )
        }
    }
    val cloudProfileState by (cloudSyncViewModel?.profileState ?: flowOf(null))
        .collectAsStateWithLifecycle(initialValue = null)
    val savedPromptsState by (cloudSyncViewModel?.savedPromptsState ?: flowOf(null))
        .collectAsStateWithLifecycle(initialValue = null)
    val isCloudSyncing by (cloudSyncViewModel?.isSyncing ?: flowOf(false))
        .collectAsStateWithLifecycle(initialValue = false)

    LaunchedEffect(firebaseAuth) {
        if (firebaseAuth != null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {},
                onUnauthenticated = {}
            )
        }
    }

    DisposableEffect(audioRecorder) {
        onDispose {
            audioRecorder.stopAndDiscard()
        }
    }

    fun navigateTo(route: StudioRoute) {
        navController.navigate(route.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Photo Picker (Zero storage permissions required)
    val mainPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.loadPhotoFromUri(uri) {
                navigateTo(StudioRoute.EDITOR)
            }
        }
    }

    val customBgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.applyCustomBackgroundUri(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.loadPhotoFromUri(uri) {
                navigateTo(StudioRoute.EDITOR)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (uri, _) = BitmapStudioEngine.createCameraCaptureUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.error_camera_permission))
            }
        }
    }

    fun launchCameraFlow() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            val (uri, _) = BitmapStudioEngine.createCameraCaptureUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGalleryFlow() {
        mainPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingMicTarget
        pendingMicTarget = null
        if (granted && target != null) {
            if (audioRecorder.startRecording()) {
                activeMicTarget = target
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar("Unable to access microphone right now.")
                }
            }
        } else if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.error_mic_permission))
            }
        }
    }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val loaded = StudioAudioRecorder.readAudioUri(context, uri)
            if (loaded != null) {
                viewModel.transcribeAudioForStudio(loaded.first, loaded.second)
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar("Unable to read audio file (must be under 18 MB).")
                }
            }
        }
    }

    fun toggleMic(target: ActiveMicTarget) {
        val current = activeMicTarget
        if (current != null) {
            val recorded = audioRecorder.stopAndReadBytes()
            activeMicTarget = null
            if (recorded != null) {
                when (current) {
                    ActiveMicTarget.CHAT -> viewModel.sendVoiceChatAudio(recorded.first, recorded.second)
                    ActiveMicTarget.TRANSCRIBE -> viewModel.transcribeAudioForStudio(recorded.first, recorded.second)
                    ActiveMicTarget.TRANSLATE -> viewModel.translateRecordedSpeech(recorded.first, recorded.second)
                    ActiveMicTarget.GENERATOR_PROMPT -> viewModel.transcribeVoiceIntoGeneratorPrompt(recorded.first, recorded.second)
                }
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar("No audio captured. Please speak clearly and try again.")
                }
            }
            if (current == target) return
        }

        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (audioRecorder.startRecording()) {
                activeMicTarget = target
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar("Unable to start audio recording.")
                }
            }
        } else {
            pendingMicTarget = target
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is StudioUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is StudioUiEvent.LaunchShare -> context.startActivity(event.intent)
                is StudioUiEvent.OpenProSheet -> showProSheet = true
                is StudioUiEvent.ShowInterstitialIfReady -> {
                    viewModel.adManager.showInterstitialIfReady(
                        activity = activity,
                        isProUser = preferences.isProUser,
                        personalizedAds = preferences.personalizedAdsAllowed
                    )
                }
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: StudioRoute.HOME.route

    StudioAtmosphericBackground {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                Column {
                    if (preferences.hasAnsweredConsent) {
                        AdMobBannerBar(
                            adManager = viewModel.adManager,
                            personalizedAds = preferences.personalizedAdsAllowed,
                            isProUser = preferences.isProUser
                        )
                    }
                    NavigationBar(
                        containerColor = StudioSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        StudioRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = LuminousViolet.copy(alpha = 0.25f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = StudioRoute.HOME.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable(StudioRoute.HOME.route) {
                    StudioHomeScreen(
                        preferences = preferences,
                        hasActivePhoto = previewBitmap != null,
                        onPickGallery = ::launchGalleryFlow,
                        onTakePhoto = ::launchCameraFlow,
                        onOpenGenerator = { navigateTo(StudioRoute.CREATE) },
                        onOpenEditorWithCategory = { category ->
                            viewModel.selectToolCategory(category)
                            navigateTo(StudioRoute.EDITOR)
                        },
                        onLoadSamplePhoto = { sample ->
                            viewModel.loadSamplePhoto(sample.drawableRes) {
                                navigateTo(StudioRoute.EDITOR)
                            }
                        },
                        onOpenPro = { navigateTo(StudioRoute.PRO) }
                    )
                }

                composable(StudioRoute.EDITOR.route) {
                    PhotoEditorScreen(
                        originalBitmap = originalBitmap,
                        previewBitmap = previewBitmap,
                        selectedCategory = selectedCategory,
                        adjustments = adjustments,
                        frameStyle = frameStyle,
                        textOverlays = textOverlays,
                        stickerOverlays = stickerOverlays,
                        canUndo = canUndo,
                        isCompareEnabled = isCompareEnabled,
                        aiState = aiState,
                        isAnalyzing = isAnalyzing,
                        photoAnalysis = photoAnalysis,
                        isScoring = isScoringPhoto,
                        photoScorecard = photoScorecard,
                        onPickGallery = ::launchGalleryFlow,
                        onTakePhoto = ::launchCameraFlow,
                        onLoadSample = { sample ->
                            viewModel.loadSamplePhoto(sample.drawableRes)
                        },
                        onPickCustomBackground = {
                            customBgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onSelectCategory = viewModel::selectToolCategory,
                        onUndo = viewModel::undo,
                        onReset = viewModel::resetAllEdits,
                        onToggleCompare = viewModel::toggleCompareMode,
                        onOpenExport = {
                            shareCustomBitmap = null
                            showExportSheet = true
                        },
                        onDismissAiStatus = viewModel::dismissAiStatus,
                        onAnalyzePhoto = viewModel::analyzeCurrentPhoto,
                        onScorePhoto = viewModel::scoreCurrentPhoto,
                        onRunAiEdit = viewModel::runAiPhotoEdit,
                        onRotate90 = viewModel::rotate90,
                        onFlipHorizontal = viewModel::toggleFlipHorizontal,
                        onCropPreset = viewModel::setCropAspect,
                        onFilterPreset = viewModel::setFilterPreset,
                        onUpdateAdjustments = viewModel::updateAdjustments,
                        onSelectFrame = viewModel::setFrameStyle,
                        onAddText = viewModel::addTextOverlay,
                        onMoveText = viewModel::moveTextOverlay,
                        onRemoveText = viewModel::removeTextOverlay,
                        onAddSticker = viewModel::addSticker,
                        onMoveSticker = viewModel::moveSticker,
                        onRemoveSticker = viewModel::removeSticker
                    )
                }

                composable(StudioRoute.CREATE.route) {
                    AiGeneratorScreen(
                        prompt = generatorPrompt,
                        selectedStyle = generatorStyle,
                        selectedRatio = generatorRatio,
                        useProQuality = useProGenerator,
                        isEnhancingPrompt = isEnhancingPrompt,
                        isRecordingVoicePrompt = activeMicTarget == ActiveMicTarget.GENERATOR_PROMPT,
                        uiState = generatorUiState,
                        onPromptChange = viewModel::setGeneratorPrompt,
                        onEnhancePrompt = viewModel::enhanceGeneratorPrompt,
                        onToggleVoicePrompt = { toggleMic(ActiveMicTarget.GENERATOR_PROMPT) },
                        onSavePromptToCloud = cloudSyncViewModel?.let { cloudVm ->
                            {
                                cloudVm.savePromptToCloud(
                                    promptText = generatorPrompt,
                                    styleName = generatorStyle.name,
                                    aspectRatio = generatorRatio.name
                                ) { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            }
                        },
                        onSelectStyle = viewModel::setGeneratorStyle,
                        onSelectRatio = viewModel::setGeneratorRatio,
                        onToggleProQuality = viewModel::setUseProGenerator,
                        onGenerate = viewModel::generateArtImage,
                        onOpenInEditor = { bmp ->
                            viewModel.loadGeneratedBitmapIntoEditor(bmp)
                            navigateTo(StudioRoute.EDITOR)
                        },
                        onSaveHd = { bmp, format ->
                            viewModel.saveHdToGallery(format, bmp)
                        },
                        onShare = { bmp ->
                            shareCustomBitmap = bmp
                            showExportSheet = true
                        }
                    )
                }

                composable(StudioRoute.AI_HUB.route) {
                    AiAssistantScreen(
                        hasActivePhoto = previewBitmap != null,
                        chatRole = chatRole,
                        chatMessages = chatMessages,
                        streamingDraft = streamingChatDraft,
                        isChatStreaming = isChatStreaming,
                        speakReplies = speakChatReplies,
                        attachPhoto = attachPhotoToChat,
                        isRecordingChatVoice = activeMicTarget == ActiveMicTarget.CHAT,
                        isRecordingTranscribe = activeMicTarget == ActiveMicTarget.TRANSCRIBE,
                        isTranscribing = isTranscribing,
                        transcribedText = transcribedText,
                        transcriptionError = transcriptionError,
                        targetLanguage = targetLanguage,
                        isRecordingTranslate = activeMicTarget == ActiveMicTarget.TRANSLATE,
                        isTranslating = isTranslatingSpeech,
                        translationSource = translationSource,
                        translationOutput = translationOutput,
                        translationError = translationError,
                        onSelectRole = viewModel::selectChatRole,
                        onToggleSpeakReplies = viewModel::toggleSpeakChatReplies,
                        onToggleAttachPhoto = viewModel::toggleAttachPhotoToChat,
                        onSendChat = viewModel::sendChatMessage,
                        onToggleChatVoiceRecord = { toggleMic(ActiveMicTarget.CHAT) },
                        onClearChat = viewModel::clearChatHistory,
                        onToggleTranscribeRecord = { toggleMic(ActiveMicTarget.TRANSCRIBE) },
                        onPickAudioFile = { audioFilePicker.launch("audio/*") },
                        onSendTranscriptToPrompt = { transcript ->
                            viewModel.setGeneratorPrompt(transcript)
                            navigateTo(StudioRoute.CREATE)
                        },
                        onSelectLanguage = viewModel::selectTargetLanguage,
                        onToggleTranslateRecord = { toggleMic(ActiveMicTarget.TRANSLATE) },
                        onSpeakTranslation = viewModel::speakLastTranslation
                    )
                }

                composable(StudioRoute.PRO.route) {
                    val user = currentUser
                    ProSettingsScreen(
                        preferences = preferences,
                        isRewardedLoading = isRewardedLoading,
                        isFirebaseInitialized = isFirebaseReady,
                        firebaseStatusText = firebaseStatusText,
                        isSignedIn = user != null,
                        signedInDisplayName = user?.displayName,
                        signedInEmail = user?.email,
                        isAuthLoading = isAuthLoading,
                        isCloudSyncing = isCloudSyncing,
                        cloudProfileState = cloudProfileState,
                        savedPromptsState = savedPromptsState,
                        onGoogleSignIn = {
                            isAuthLoading = true
                            onGoogleSignInClicked(
                                context = activity ?: context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isAuthLoading = false
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Signed in with Google!")
                                    }
                                },
                                onAuthError = { msg ->
                                    isAuthLoading = false
                                    scope.launch {
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                },
                                onAuthCancelled = {
                                    isAuthLoading = false
                                }
                            )
                        },
                        onSignOut = {
                            signOutFromGoogle(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Signed out of Google account.")
                                    }
                                }
                            )
                        },
                        onSyncToCloud = {
                            cloudSyncViewModel?.syncPreferences(
                                displayName = user?.displayName ?: "Studio Creator",
                                proPlanName = preferences.proPlanName,
                                ecoMemoryMode = preferences.ecoMemoryMode
                            ) { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        },
                        onApplyCloudPrompt = { saved ->
                            viewModel.setGeneratorPrompt(saved.promptText)
                            val matchedStyle = GeneratorStyle.entries.firstOrNull { it.name == saved.styleName }
                            if (matchedStyle != null) viewModel.setGeneratorStyle(matchedStyle)
                            val matchedRatio = GeneratorAspectRatio.entries.firstOrNull { it.name == saved.aspectRatio }
                            if (matchedRatio != null) viewModel.setGeneratorRatio(matchedRatio)
                            navigateTo(StudioRoute.CREATE)
                        },
                        onDeleteCloudPrompt = { promptId ->
                            cloudSyncViewModel?.deletePromptFromCloud(promptId) { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        },
                        onWatchRewardedAd = { viewModel.watchRewardedAdForCredits(activity) },
                        onActivatePlan = viewModel::activateProPlan,
                        onRestoreFree = viewModel::restoreFreePlan,
                        onToggleEcoMode = viewModel::setEcoMemoryMode,
                        onOpenConsentDialog = { showConsentDialog = true }
                    )
                }
            }
        }
    }

    if (!preferences.hasAnsweredConsent || showConsentDialog) {
        PrivacyConsentDialog(
            onAcceptPersonalized = {
                viewModel.saveConsent(accepted = true, personalizedAds = true)
                showConsentDialog = false
            },
            onEssentialOnly = {
                viewModel.saveConsent(accepted = true, personalizedAds = false)
                showConsentDialog = false
            }
        )
    }

    if (showExportSheet) {
        ExportShareBottomSheet(
            isExporting = isExporting,
            onDismiss = { showExportSheet = false },
            onSaveGallery = { format ->
                viewModel.saveHdToGallery(format, shareCustomBitmap)
                showExportSheet = false
            },
            onShare = { format, target ->
                viewModel.shareImage(format, target, shareCustomBitmap)
                showExportSheet = false
            }
        )
    }

    if (showProSheet) {
        ProUpgradeBottomSheet(
            rewardedCredits = preferences.rewardedCredits,
            isProUser = preferences.isProUser,
            isRewardedLoading = isRewardedLoading,
            onDismiss = { showProSheet = false },
            onWatchRewardedAd = {
                showProSheet = false
                viewModel.watchRewardedAdForCredits(activity)
            },
            onActivatePlan = { plan ->
                viewModel.activateProPlan(plan)
                showProSheet = false
            }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
