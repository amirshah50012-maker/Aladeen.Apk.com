package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.app.configureAppCheck
import com.example.data.local.AladeenDatabase
import com.example.data.prefs.AladeenPreferences
import com.example.data.prefs.LocalAppPrefs
import com.example.data.prefs.SecureKeyStore
import com.example.data.remote.AladeenFirestoreRepository
import com.example.data.remote.ElevenLabsRepository
import com.example.data.remote.GeminiAiRepository
import com.example.data.remote.InternetToolsRepository
import com.example.system.AlarmScheduler
import com.example.system.AndroidDeviceController
import com.example.system.VoiceEngineManager
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.navigation.AladeenRoutes
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.AiMemoryScreen
import com.example.ui.screens.AllToolsScreen
import com.example.ui.screens.ApiConfigScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CallsAndMessagesScreen
import com.example.ui.screens.ConversationHistoryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MusicPlayerScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionsDashboardScreen
import com.example.ui.screens.PrivacySecurityScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartHomeScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.screens.VoiceCloningStudioScreen
import com.example.ui.screens.VoiceSelectionScreen
import com.example.ui.screens.WeatherScreen
import com.example.ui.theme.AladeenTheme
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PureWhite
import com.example.viewmodel.AladeenViewModel
import com.example.viewmodel.PendingSensitiveAction
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        setContent {
            AladeenTheme {
                AladeenRoot()
            }
        }
    }
}

@Composable
private fun AladeenRoot() {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val prefs = remember(appContext) { AladeenPreferences(appContext) }
    val localPrefs by prefs.prefsFlow.collectAsStateWithLifecycle(initialValue = LocalAppPrefs())
    val scope = rememberCoroutineScope()

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    when {
        showSplash -> {
            SplashScreen(onFinished = { showSplash = false })
        }
        !localPrefs.onboardingCompleted -> {
            OnboardingScreen(
                onComplete = {
                    scope.launch { prefs.setOnboardingCompleted(true) }
                }
            )
        }
        currentUser == null -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        }
        else -> {
            val signedInUser = currentUser!!
            key(signedInUser.uid) {
                AuthenticatedAladeenApp(
                    user = signedInUser,
                    prefs = prefs
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedAladeenApp(
    user: FirebaseUser,
    prefs: AladeenPreferences
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: AladeenViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(
                    appContext.getString(R.string.firestore_database_id)
                )
                val database = AladeenDatabase.getInstance(appContext)
                AladeenViewModel(
                    appContext = appContext,
                    currentUserId = user.uid,
                    userEmail = user.email.orEmpty(),
                    userPhotoUrl = user.photoUrl?.toString(),
                    initialDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Aamir",
                    firestoreRepo = AladeenFirestoreRepository(db = db, auth = Firebase.auth),
                    geminiRepo = GeminiAiRepository(),
                    elevenLabsRepo = ElevenLabsRepository(),
                    internetRepo = InternetToolsRepository(),
                    dao = database.aladeenDao(),
                    prefs = prefs,
                    secureKeyStore = SecureKeyStore(appContext),
                    deviceController = AndroidDeviceController(appContext),
                    alarmScheduler = AlarmScheduler(appContext),
                    voiceEngine = VoiceEngineManager(appContext)
                )
            }
        }
    )

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
    val pendingAction by vm.pendingSensitiveAction.collectAsStateWithLifecycle()

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    val performLogout: () -> Unit = {
        signOutUser(
            credentialManager = credentialManager,
            scope = scope
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = AladeenRoutes.HOME
        ) {
            composable(AladeenRoutes.HOME) {
                HomeDashboardScreen(
                    vm = vm,
                    onNavigate = { route -> navController.navigate(route) },
                    onLogout = performLogout
                )
            }
            composable(AladeenRoutes.VOICE_ASSISTANT) {
                VoiceAssistantScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onOpenChat = { navController.navigate(AladeenRoutes.AI_CHAT) }
                )
            }
            composable(AladeenRoutes.AI_CHAT) {
                AiChatScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onOpenVoiceHub = { navController.navigate(AladeenRoutes.VOICE_ASSISTANT) }
                )
            }
            composable(AladeenRoutes.VOICE_CLONING_STUDIO) {
                VoiceCloningStudioScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onOpenApiConfig = { navController.navigate(AladeenRoutes.API_CONFIG) },
                    onOpenVoiceSelection = { navController.navigate(AladeenRoutes.VOICE_SELECTION) }
                )
            }
            composable(AladeenRoutes.VOICE_SELECTION) {
                VoiceSelectionScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onOpenStudio = { navController.navigate(AladeenRoutes.VOICE_CLONING_STUDIO) }
                )
            }
            composable(AladeenRoutes.ALL_TOOLS) {
                AllToolsScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onNavigate = { route -> navController.navigate(route) }
                )
            }
            composable(AladeenRoutes.CALLS_MESSAGES) {
                CallsAndMessagesScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AladeenRoutes.SMART_HOME) {
                SmartHomeScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onOpenApiConfig = { navController.navigate(AladeenRoutes.API_CONFIG) }
                )
            }
            composable(AladeenRoutes.MUSIC_PLAYER) {
                MusicPlayerScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AladeenRoutes.WEATHER) {
                WeatherScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AladeenRoutes.REMINDERS) {
                RemindersScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AladeenRoutes.CALENDAR) {
                CalendarScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AladeenRoutes.AI_MEMORY) {
                AiMemoryScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AladeenRoutes.CONVERSATION_HISTORY) {
                ConversationHistoryScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onOpenConversation = { convId ->
                        vm.selectConversation(convId)
                        navController.navigate(AladeenRoutes.AI_CHAT)
                    }
                )
            }
            composable(AladeenRoutes.SETTINGS) {
                SettingsScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onOpenVoiceSelection = { navController.navigate(AladeenRoutes.VOICE_SELECTION) },
                    onOpenApiConfig = { navController.navigate(AladeenRoutes.API_CONFIG) },
                    onOpenPermissions = { navController.navigate(AladeenRoutes.PERMISSIONS) }
                )
            }
            composable(AladeenRoutes.PRIVACY_SECURITY) {
                PrivacySecurityScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onAccountDeleted = performLogout
                )
            }
            composable(AladeenRoutes.USER_PROFILE) {
                UserProfileScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onOpenMemory = { navController.navigate(AladeenRoutes.AI_MEMORY) },
                    onOpenVoiceStudio = { navController.navigate(AladeenRoutes.VOICE_CLONING_STUDIO) },
                    onOpenPrivacy = { navController.navigate(AladeenRoutes.PRIVACY_SECURITY) },
                    onLogout = performLogout
                )
            }
            composable(AladeenRoutes.API_CONFIG) {
                ApiConfigScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AladeenRoutes.PERMISSIONS) {
                PermissionsDashboardScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
        ) { data ->
            Snackbar(
                containerColor = GlassSurfaceElevated,
                contentColor = PureWhite,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(data.visuals.message)
            }
        }
    }

    pendingAction?.let { action ->
        val (title, body, confirmLabel) = when (action) {
            is PendingSensitiveAction.Call -> Triple(
                "Confirm Phone Call",
                "Aladeen is ready to call ${action.name} (${action.phoneNumber}). Proceed?",
                "Call Now"
            )
            is PendingSensitiveAction.Sms -> Triple(
                "Confirm SMS Message",
                "Send SMS to ${action.name} (${action.phoneNumber}):\n\n\"${action.message}\"",
                "Send SMS"
            )
        }
        AlertDialog(
            onDismissRequest = { vm.dismissSensitiveAction() },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                Button(
                    onClick = { vm.confirmSensitiveAction() },
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                ) {
                    Text(confirmLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissSensitiveAction() }) {
                    Text("Cancel")
                }
            }
        )
    }
}
