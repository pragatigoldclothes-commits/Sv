package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutWithCleanup
import com.example.core.AssistantState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EnrollmentScreen
import com.example.ui.theme.BeautyTheme
import com.example.viewmodel.BeautyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory: configure Firebase App Check with launch intent before setContent / ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            BeautyTheme {
                BeautyAppRoot()
            }
        }
    }
}

@Composable
private fun BeautyAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = signedInUser.uid
        key(uid) {
            AuthenticatedBeautyApp(
                user = signedInUser,
                onSignOut = {
                    signOutWithCleanup(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedBeautyApp(
    user: FirebaseUser,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as android.app.Application
    val db = remember(context) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }

    val vm: BeautyViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                BeautyViewModel(
                    application = app,
                    userId = user.uid,
                    userDisplayName = user.displayName ?: "Owner",
                    userEmail = user.email,
                    firestore = db
                )
            }
        }
    )

    val settings by vm.settings.collectAsStateWithLifecycle()
    val assistantState by vm.assistantState.collectAsStateWithLifecycle()
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val audioLevel by vm.audioLevel.collectAsStateWithLifecycle()
    val liveTranscript by vm.liveTranscript.collectAsStateWithLifecycle()
    val lastVoiceScore by vm.lastVoiceScore.collectAsStateWithLifecycle()
    val lastVerificationMessage by vm.lastVerificationMessage.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val memories by vm.memories.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val testResults by vm.testResults.collectAsStateWithLifecycle()
    val isRunningTests by vm.isRunningTests.collectAsStateWithLifecycle()
    val enrollmentState by vm.enrollmentState.collectAsStateWithLifecycle()
    val showPinDialog by vm.showPinUnlockDialog.collectAsStateWithLifecycle()
    val pinError by vm.pinError.collectAsStateWithLifecycle()

    var pendingMicAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        vm.refreshPermissions()
        pendingMicAction?.invoke()
        pendingMicAction = null
    }

    fun runWithMicPrompt(action: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            action()
        } else {
            pendingMicAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(Unit) {
        vm.refreshPermissions()
    }

    if (!settings.isEnrolled) {
        EnrollmentScreen(
            state = enrollmentState,
            language = settings.language,
            onLanguageChange = vm::setLanguage,
            onNameChange = vm::updateEnrollmentName,
            onRecordPhrase = { runWithMicPrompt { vm.recordEnrollmentPhrase() } },
            onComplete = vm::completeEnrollment
        )
    } else {
        DashboardScreen(
            userDisplayName = user.displayName ?: settings.ownerName,
            userEmail = user.email,
            settings = settings,
            assistantState = assistantState,
            activeTab = activeTab,
            audioLevel = audioLevel,
            liveTranscript = liveTranscript,
            lastVoiceScore = lastVoiceScore,
            lastVerificationMessage = lastVerificationMessage,
            statusBanner = statusBanner,
            messages = messages,
            memories = memories,
            tasks = tasks,
            auditLogs = auditLogs,
            permissions = permissions,
            testResults = testResults,
            isRunningTests = isRunningTests,
            showPinDialog = showPinDialog,
            pinError = pinError,
            onSelectTab = vm::selectTab,
            onAvatarTap = {
                if (assistantState == AssistantState.SPEAKING) vm.bargeIn() else runWithMicPrompt { vm.startListening() }
            },
            onMicClick = { runWithMicPrompt { vm.startListening() } },
            onBargeIn = vm::bargeIn,
            onCancelCommand = vm::cancelActiveCommand,
            onSendCommand = vm::submitCommand,
            onToggleMode = vm::toggleExecutionMode,
            onLanguageChange = vm::setLanguage,
            onSimulatedCallerChange = vm::setSimulatedCaller,
            onApproveDraft = vm::approveDraft,
            onCancelDraft = vm::cancelDraft,
            onOpenDialer = vm::openDialer,
            onOpenSystemTimer = vm::openSystemTimer,
            onAddMemory = vm::addMemory,
            onUpdateMemory = vm::updateMemory,
            onDeleteMemory = vm::deleteMemory,
            onToggleTaskDone = vm::toggleTaskDone,
            onToggleTimer = vm::toggleTimerRunning,
            onDeleteTask = vm::deleteTask,
            onAddManualTask = vm::addManualTask,
            onClearLogs = vm::clearLogs,
            onRefreshPermissions = vm::refreshPermissions,
            onOpenPermissionSettings = vm::openPermissionSettings,
            onRunDiagnostics = vm::runCapabilityDiagnostics,
            onSensitivityChange = vm::setSensitivity,
            onPinFallbackToggle = vm::setPinFallbackEnabled,
            onUpdatePin = vm::updatePin,
            onBiometricToggle = vm::setBiometricFallbackEnabled,
            onContinuousVoiceToggle = vm::setContinuousVoiceEnabled,
            onSpeechRateChange = vm::setSpeechRate,
            onSpeechVolumeChange = vm::setSpeechVolume,
            onSpeechPitchChange = vm::setSpeechPitch,
            onTestVoice = vm::testVoice,
            onReEnroll = vm::startReEnroll,
            onOpenPinDialog = vm::openPinUnlockDialog,
            onDismissPinDialog = vm::dismissPinUnlockDialog,
            onVerifyPin = vm::verifyPinAndUnlock,
            onDismissBanner = vm::dismissBanner,
            onSignOut = onSignOut
        )
    }
}
