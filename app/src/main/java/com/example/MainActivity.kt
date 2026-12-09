package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.firebase.configureAppCheck
import com.example.ui.screens.ApiHubScreen
import com.example.ui.screens.ChatAndNotesScreen
import com.example.ui.screens.VoiceOrbScreen
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.RoyalLavender
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.SoftVioletContainer
import com.example.ui.theme.SonaAiTheme
import com.example.ui.viewmodel.SonaViewModel

const val ROUTE_VOICE_ORB = "voice_orb"
const val ROUTE_CHAT_NOTES = "chat_notes"
const val ROUTE_API_HUB = "api_hub"

private data class SonaNavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val SONA_DESTINATIONS = listOf(
    SonaNavDestination(
        route = ROUTE_VOICE_ORB,
        labelRes = R.string.nav_voice,
        selectedIcon = Icons.Filled.GraphicEq,
        unselectedIcon = Icons.Outlined.GraphicEq,
        testTag = "nav_voice_orb"
    ),
    SonaNavDestination(
        route = ROUTE_CHAT_NOTES,
        labelRes = R.string.nav_chat,
        selectedIcon = Icons.Filled.ChatBubble,
        unselectedIcon = Icons.Outlined.ChatBubbleOutline,
        testTag = "nav_chat_notes"
    ),
    SonaNavDestination(
        route = ROUTE_API_HUB,
        labelRes = R.string.nav_providers,
        selectedIcon = Icons.Filled.Hub,
        unselectedIcon = Icons.Outlined.Hub,
        testTag = "nav_api_hub"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Initialize Firebase App Check with launch intent before any UI or ViewModel calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianSurface.toArgb())
        )

        setContent {
            SonaAiTheme {
                SonaAppShell()
            }
        }
    }
}

@Composable
fun SonaAppShell(
    viewModel: SonaViewModel = viewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val liveStatus by viewModel.liveStatus.collectAsStateWithLifecycle()
    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val offlineNotes by viewModel.offlineNotes.collectAsStateWithLifecycle()

    val latestAssistantMessage = messages.lastOrNull { it.role == "assistant" }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack)
    ) {
        val useNavRail = maxWidth >= 600.dp

        // Full-screen Dark Mode background artwork from user's King/Queen image
        Image(
            painter = painterResource(id = R.drawable.sona_companion_art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.44f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            PitchBlack.copy(alpha = 0.72f),
                            PitchBlack.copy(alpha = 0.42f),
                            PitchBlack.copy(alpha = 0.84f)
                        )
                    )
                )
        )

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface.copy(alpha = 0.88f),
                        contentColor = CrispWhite
                    ) {
                        SONA_DESTINATIONS.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RoyalLavender,
                                    selectedTextColor = CrispWhite,
                                    indicatorColor = SoftVioletContainer,
                                    unselectedIconColor = SoftSilver,
                                    unselectedTextColor = SoftSilver
                                ),
                                modifier = Modifier.testTag(dest.testTag)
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface.copy(alpha = 0.88f),
                        contentColor = CrispWhite
                    ) {
                        SONA_DESTINATIONS.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = RoyalLavender,
                                    selectedTextColor = CrispWhite,
                                    indicatorColor = SoftVioletContainer,
                                    unselectedIconColor = SoftSilver,
                                    unselectedTextColor = SoftSilver
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_VOICE_ORB,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_VOICE_ORB) {
                        VoiceOrbScreen(
                            liveStatus = liveStatus,
                            isTorchOn = isTorchOn,
                            settings = settings,
                            latestAssistantMessage = latestAssistantMessage,
                            onStartListening = viewModel::startVoiceListening,
                            onStopVoice = viewModel::stopVoiceActivity,
                            onToggleBackground = viewModel::toggleBackgroundListening,
                            onToggleOffline = viewModel::toggleOfflineMode,
                            onToggleHandsFreeLoop = viewModel::setHandsFreeLoop,
                            onToggleMute = { currentlyAutoSpeak -> viewModel.setAutoSpeak(!currentlyAutoSpeak) },
                            onSelectLanguage = viewModel::setLanguage,
                            onQuickAction = viewModel::triggerQuickAction,
                            onSendText = viewModel::sendTextMessage,
                            onReplayMessage = viewModel::replayAssistantSpeech,
                            onUploadAvatar = viewModel::saveCustomAvatarFromUri
                        )
                    }
                    composable(ROUTE_CHAT_NOTES) {
                        ChatAndNotesScreen(
                            messages = messages,
                            notes = offlineNotes,
                            liveStatus = liveStatus,
                            settings = settings,
                            onSendMessage = viewModel::sendTextMessage,
                            onStartVoice = viewModel::startVoiceListening,
                            onStopVoice = viewModel::stopVoiceActivity,
                            onReplaySpeech = viewModel::replayAssistantSpeech,
                            onClearChat = viewModel::clearChatHistory,
                            onDeleteNote = viewModel::deleteOfflineNote
                        )
                    }
                    composable(ROUTE_API_HUB) {
                        ApiHubScreen(
                            portals = viewModel.getProviderPortals(settings),
                            settings = settings,
                            onSelectBrainMode = viewModel::setBrainMode,
                            onSelectVoiceEngine = viewModel::setVoiceEngine,
                            onSelectElevenLabsVoice = viewModel::setElevenLabsVoiceId,
                            onSelectLanguage = viewModel::setLanguage,
                            onToggleHandsFreeLoop = viewModel::setHandsFreeLoop,
                            onToggleWakePhrase = viewModel::setWakePhraseRequired,
                            onToggleAutoSpeak = viewModel::setAutoSpeak,
                            onAddCustomRule = viewModel::addCustomRule,
                            onDeleteCustomRule = viewModel::deleteCustomRule,
                            onSaveApiKeys = viewModel::saveOptionalApiKeys,
                            onResetAvatar = viewModel::resetCustomAvatar
                        )
                    }
                }
            }
        }
    }
}
