package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.UltronAiService
import com.example.auth.authStateFlow
import com.example.auth.signOutUltron
import com.example.data.firestore.UltronRepository
import com.example.security.configureAppCheck
import com.example.ui.components.HolographicBackground
import com.example.ui.components.ModuleTeachBottomSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BiometricGateScreen
import com.example.ui.screens.CommandDashboardScreen
import com.example.ui.screens.OperationsHubScreen
import com.example.ui.screens.ResearchLabScreen
import com.example.ui.screens.SystemSettingsSheet
import com.example.ui.screens.VoiceChatScreen
import com.example.ui.theme.CyanCore
import com.example.ui.theme.DeepHudNavy
import com.example.ui.theme.ElevatedHudBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.UltronTheme
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.UltronViewModel
import com.example.voice.UltronVoiceController
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private const val ROUTE_COMMAND = "command"
private const val ROUTE_RESEARCH = "research"
private const val ROUTE_OPERATIONS = "operations"
private const val ROUTE_VOICE = "voice"

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            UltronTheme {
                UltronAppRoot()
            }
        }
    }
}

@Composable
fun UltronAppRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ })
    } else {
        key(user.uid) {
            AuthenticatedUltronShell(
                currentUserId = user.uid,
                userEmail = user.email,
                initialDisplayName = user.displayName ?: "Associate"
            )
        }
    }
}

@Composable
private fun AuthenticatedUltronShell(
    currentUserId: String,
    userEmail: String?,
    initialDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: UltronViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                UltronViewModel(
                    repository = UltronRepository(db),
                    aiService = UltronAiService(),
                    voiceController = UltronVoiceController(app),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val meetingsState by viewModel.meetingsState.collectAsStateWithLifecycle()
    val researchState by viewModel.researchState.collectAsStateWithLifecycle()
    val commsState by viewModel.commsState.collectAsStateWithLifecycle()
    val briefingState by viewModel.briefingState.collectAsStateWithLifecycle()
    val researchAiState by viewModel.researchAiState.collectAsStateWithLifecycle()
    val draftAiState by viewModel.draftAiState.collectAsStateWithLifecycle()
    val teachState by viewModel.teachState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatStreaming by viewModel.chatStreaming.collectAsStateWithLifecycle()
    val actionFeedback by viewModel.actionFeedback.collectAsStateWithLifecycle()
    val biometricUnlocked by viewModel.biometricUnlockedThisSession.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val requiresBiometricGate = (profile?.biometricLockEnabled == true) && !biometricUnlocked

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionFeedback) {
        val msg = actionFeedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(profile?.language, profile?.voicePitch) {
        val activeProfile = profile
        if (activeProfile != null) {
            viewModel.voiceController.updateSettings(
                activeProfile.appLanguage(),
                activeProfile.voicePitch.toFloat()
            )
        }
    }

    DisposableEffect(currentUserId) {
        onDispose {
            viewModel.voiceController.stopListening()
            viewModel.voiceController.stopSpeaking()
        }
    }

    if (requiresBiometricGate) {
        BiometricGateScreen(
            associateName = profile?.displayName ?: initialDisplayName,
            onUnlocked = { viewModel.markBiometricUnlocked() },
            onSignOut = { signOutUltron(credentialManager, scope) }
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_COMMAND
    var operationsSubTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    val navItems = remember {
        listOf(
            NavDestinationItem(ROUTE_COMMAND, R.string.nav_command, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
            NavDestinationItem(ROUTE_RESEARCH, R.string.nav_research, Icons.Rounded.Science, Icons.Outlined.Science),
            NavDestinationItem(ROUTE_OPERATIONS, R.string.nav_operations, Icons.Rounded.Hub, Icons.Outlined.Hub),
            NavDestinationItem(ROUTE_VOICE, R.string.nav_voice, Icons.Rounded.Mic, Icons.Outlined.Mic)
        )
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    HolographicBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = DeepHudNavy.copy(alpha = 0.96f),
                            contentColor = TextPrimary,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CyanCore,
                                        selectedTextColor = CyanCore,
                                        indicatorColor = ElevatedHudBlue,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag("nav_${item.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = DeepHudNavy.copy(alpha = 0.96f),
                            contentColor = TextPrimary
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CyanCore,
                                        selectedTextColor = CyanCore,
                                        indicatorColor = ElevatedHudBlue,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag("rail_${item.route}")
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_COMMAND,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(ROUTE_COMMAND) {
                            CommandDashboardScreen(
                                profileState = profileState,
                                tasksState = tasksState,
                                meetingsState = meetingsState,
                                researchState = researchState,
                                commsState = commsState,
                                briefingState = briefingState,
                                greetingText = viewModel.localizedGreeting(profile),
                                onLanguageSelected = { viewModel.updateLanguage(it) },
                                onGenerateBriefing = { viewModel.generateDailyBriefing() },
                                onSpeakText = {
                                    viewModel.voiceController.speak(
                                        it,
                                        viewModel.currentLanguage(),
                                        (profile?.voicePitch ?: 0.85).toFloat()
                                    )
                                },
                                onTeachModule = { title, ctx -> viewModel.teachModule(title, ctx) },
                                onOpenResearch = { navigateToTab(ROUTE_RESEARCH) },
                                onOpenOperations = { subTab ->
                                    operationsSubTab = subTab
                                    navigateToTab(ROUTE_OPERATIONS)
                                },
                                onOpenVoiceChat = { navigateToTab(ROUTE_VOICE) },
                                onOpenSettings = { showSettings = true }
                            )
                        }
                        composable(ROUTE_RESEARCH) {
                            ResearchLabScreen(
                                researchState = researchState,
                                researchAiState = researchAiState,
                                onAnalyze = { topic, domain, mode, bmp ->
                                    viewModel.analyzeResearch(topic, domain, mode, bmp)
                                },
                                onSaveResearch = { title, domain, summary, nextStep ->
                                    viewModel.addResearchEntry(title, domain, summary, nextStep)
                                },
                                onTogglePin = { viewModel.toggleResearchPin(it) },
                                onDeleteResearch = { viewModel.deleteResearch(it) },
                                onSpeakText = {
                                    viewModel.voiceController.speak(
                                        it,
                                        viewModel.currentLanguage(),
                                        (profile?.voicePitch ?: 0.85).toFloat()
                                    )
                                },
                                onTeachModule = { title, ctx -> viewModel.teachModule(title, ctx) }
                            )
                        }
                        composable(ROUTE_OPERATIONS) {
                            OperationsHubScreen(
                                selectedTab = operationsSubTab,
                                onSelectTab = { operationsSubTab = it },
                                tasksState = tasksState,
                                meetingsState = meetingsState,
                                commsState = commsState,
                                draftAiState = draftAiState,
                                onAddTask = { title, cat, prio, due ->
                                    viewModel.addTask(title, cat, prio, due)
                                },
                                onToggleTask = { viewModel.toggleTask(it) },
                                onDeleteTask = { viewModel.deleteTask(it) },
                                onAddMeeting = { title, agenda, time, url, venue ->
                                    viewModel.addMeeting(title, agenda, time, url, venue)
                                },
                                onSaveMeetingNotes = { id, notes, done ->
                                    viewModel.saveMeetingNotes(id, notes, done)
                                },
                                onDeleteMeeting = { viewModel.deleteMeeting(it) },
                                onGenerateDraft = { ch, rec, topic ->
                                    viewModel.generateCommDraft(ch, rec, topic)
                                },
                                onClearDraftAi = { viewModel.clearDraftAiState() },
                                onAddCommDraft = { ch, rec, sub, body ->
                                    viewModel.addCommDraft(ch, rec, sub, body)
                                },
                                onUpdateCommApproval = { draft, status ->
                                    viewModel.updateCommApproval(draft, status)
                                },
                                onDeleteCommDraft = { viewModel.deleteCommDraft(it) },
                                onTeachModule = { title, ctx -> viewModel.teachModule(title, ctx) }
                            )
                        }
                        composable(ROUTE_VOICE) {
                            VoiceChatScreen(
                                messages = chatMessages,
                                isStreaming = chatStreaming,
                                language = viewModel.currentLanguage(),
                                voiceController = viewModel.voiceController,
                                onSendMessage = { msg, bmp -> viewModel.sendChatMessage(msg, bmp) },
                                onSpeakText = {
                                    viewModel.voiceController.speak(
                                        it,
                                        viewModel.currentLanguage(),
                                        (profile?.voicePitch ?: 0.85).toFloat()
                                    )
                                },
                                onTeachModule = { title, ctx -> viewModel.teachModule(title, ctx) }
                            )
                        }
                    }
                }
            }

            ModuleTeachBottomSheet(
                teachState = teachState,
                onDismiss = { viewModel.dismissTeachSheet() }
            )

            if (showSettings) {
                SystemSettingsSheet(
                    profile = profile,
                    userEmail = userEmail,
                    onDismiss = { showSettings = false },
                    onUpdateName = { viewModel.updateDisplayName(it) },
                    onSelectLanguage = { viewModel.updateLanguage(it) },
                    onToggleBiometric = { viewModel.toggleBiometricLock(it) },
                    onToggleAutoSpeak = { viewModel.toggleVoiceAutoSpeak(it) },
                    onUpdatePitch = { viewModel.updateVoicePitch(it) },
                    onTestVoice = {
                        viewModel.voiceController.speak(
                            viewModel.localizedGreeting(profile),
                            viewModel.currentLanguage(),
                            (profile?.voicePitch ?: 0.85).toFloat()
                        )
                    },
                    onSignOut = {
                        showSettings = false
                        signOutUltron(credentialManager, scope)
                    }
                )
            }
        }
    }
}
