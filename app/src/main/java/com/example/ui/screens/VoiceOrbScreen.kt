package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.local.SonaSettings
import com.example.data.model.AiBrainMode
import com.example.data.model.AssistantStage
import com.example.data.model.VernacularLanguage
import com.example.ui.components.CompanionSpotlightCard
import com.example.ui.components.SonaCrownHeader
import com.example.ui.components.SonaVoiceOrb
import com.example.ui.components.VernacularLanguageSheet
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepAmethyst
import com.example.ui.theme.LilacGlow
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.RoyalLavender
import com.example.ui.theme.SoftRose
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.SoftVioletContainer
import com.example.ui.theme.WarmAmber
import com.example.voice.SonaLiveStatus

@Composable
fun VoiceOrbScreen(
    liveStatus: SonaLiveStatus,
    isTorchOn: Boolean,
    settings: SonaSettings,
    latestAssistantMessage: ChatMessageEntity?,
    onStartListening: () -> Unit,
    onStopVoice: () -> Unit,
    onToggleBackground: (Boolean) -> Unit,
    onToggleOffline: (Boolean) -> Unit,
    onToggleHandsFreeLoop: (Boolean) -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onSelectLanguage: (VernacularLanguage) -> Unit,
    onQuickAction: (String) -> Unit,
    onSendText: (String) -> Unit,
    onReplayMessage: (String) -> Unit,
    onUploadAvatar: (android.net.Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }
    var pendingAction by remember { mutableStateOf<String?>(null) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadAvatar(uri)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (micGranted) {
            permissionNotice = null
            when (pendingAction) {
                "voice" -> onStartListening()
                "background" -> onToggleBackground(true)
            }
        } else {
            permissionNotice = context.getString(R.string.mic_permission_rationale)
        }
        pendingAction = null
    }

    fun requestPermissionsAndRun(action: String) {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val needsNotif = action == "background" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED

        if (hasMic && !needsNotif) {
            if (action == "voice") onStartListening() else onToggleBackground(true)
        } else {
            pendingAction = action
            val perms = buildList {
                if (!hasMic) add(Manifest.permission.RECORD_AUDIO)
                if (needsNotif && Build.VERSION_CODES.TIRAMISU <= Build.VERSION.SDK_INT) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            permissionLauncher.launch(perms)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            SonaCrownHeader(
                isOnline = liveStatus.isOnline,
                isOfflineMode = settings.brainMode == AiBrainMode.OFFLINE_ONLY,
                isBackgroundActive = liveStatus.isBackgroundServiceRunning,
                isMuted = !settings.autoSpeakResponses,
                onToggleMute = { onToggleMute(settings.autoSpeakResponses) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Quick hands-free, background, offline, and language control strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = liveStatus.isBackgroundServiceRunning,
                    onClick = {
                        if (liveStatus.isBackgroundServiceRunning) {
                            onToggleBackground(false)
                        } else {
                            requestPermissionsAndRun("background")
                        }
                    },
                    label = { Text("Background") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.HeadsetMic,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SoftVioletContainer.copy(alpha = 0.9f),
                        selectedLabelColor = MintOnline,
                        selectedLeadingIconColor = MintOnline,
                        containerColor = ObsidianCard.copy(alpha = 0.85f),
                        labelColor = SoftSilver
                    ),
                    modifier = Modifier.testTag("background_mode_chip")
                )

                FilterChip(
                    selected = settings.brainMode == AiBrainMode.OFFLINE_ONLY,
                    onClick = { onToggleOffline(settings.brainMode != AiBrainMode.OFFLINE_ONLY) },
                    label = { Text("Offline Mode") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.CloudOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SoftVioletContainer.copy(alpha = 0.9f),
                        selectedLabelColor = WarmAmber,
                        selectedLeadingIconColor = WarmAmber,
                        containerColor = ObsidianCard.copy(alpha = 0.85f),
                        labelColor = SoftSilver
                    ),
                    modifier = Modifier.testTag("offline_mode_chip")
                )

                FilterChip(
                    selected = settings.handsFreeLoop,
                    onClick = { onToggleHandsFreeLoop(!settings.handsFreeLoop) },
                    label = { Text("Hands-Free") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Loop,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SoftVioletContainer.copy(alpha = 0.9f),
                        selectedLabelColor = LilacGlow,
                        selectedLeadingIconColor = LilacGlow,
                        containerColor = ObsidianCard.copy(alpha = 0.85f),
                        labelColor = SoftSilver
                    ),
                    modifier = Modifier.testTag("hands_free_chip")
                )

                AssistChip(
                    onClick = { showLanguageSheet = true },
                    label = { Text(settings.language.displayName) },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Language,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = ObsidianCard.copy(alpha = 0.85f),
                        labelColor = CrispWhite,
                        leadingIconContentColor = RoyalLavender
                    ),
                    border = BorderStroke(1.dp, DeepAmethyst.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("language_picker_chip")
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Central Living Alexa/Siri Voice Orb with Custom Avatar Frame
            SonaVoiceOrb(
                stage = liveStatus.stage,
                audioAmplitude = liveStatus.audioAmplitude,
                customAvatarPath = settings.customAvatarPath,
                onOrbClick = {
                    if (liveStatus.stage == AssistantStage.LISTENING ||
                        liveStatus.stage == AssistantStage.SPEAKING ||
                        liveStatus.stage == AssistantStage.THINKING
                    ) {
                        onStopVoice()
                    } else {
                        requestPermissionsAndRun("voice")
                    }
                },
                onUploadAvatarClick = {
                    avatarPickerLauncher.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                }
            )

            val stageLabel = when (liveStatus.stage) {
                AssistantStage.IDLE -> "Tap orb or mic — \"Torch on\", \"Shayari\", \"WhatsApp\""
                AssistantStage.LISTENING -> "Listening in ${settings.language.displayName}…"
                AssistantStage.THINKING -> "Sona is thinking via ${liveStatus.activeProviderLabel}…"
                AssistantStage.SPEAKING -> "Speaking via ${liveStatus.activeVoiceLabel}…"
                AssistantStage.ERROR -> liveStatus.errorMessage ?: "Tap orb to try again"
            }

            Text(
                text = stageLabel,
                style = MaterialTheme.typography.titleMedium,
                color = if (liveStatus.stage == AssistantStage.ERROR) SoftRose else LilacGlow,
                textAlign = TextAlign.Center
            )

            AnimatedVisibility(visible = liveStatus.liveTranscript.isNotBlank()) {
                Text(
                    text = "\"${liveStatus.liveTranscript}\"",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CrispWhite,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp, start = 12.dp, end = 12.dp)
                )
            }

            AnimatedVisibility(visible = permissionNotice != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftVioletContainer.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, SoftRose.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = permissionNotice.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispWhite,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Voice & Tap Quick Launchpad (Torch, WhatsApp, YouTube, Google, Instagram, Call, Camera, Shayari)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = ObsidianCard.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, DeepAmethyst.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Voice & Quick Launchpad",
                            style = MaterialTheme.typography.labelLarge,
                            color = LilacGlow
                        )
                        Text(
                            text = "Say or Tap",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftSilver
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickLaunchTile(
                            label = if (isTorchOn) "Torch ON" else "Torch OFF",
                            icon = if (isTorchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                            accentColor = if (isTorchOn) WarmAmber else SoftSilver,
                            isActive = isTorchOn,
                            testTag = "quick_action_torch",
                            onClick = { onQuickAction("torch") }
                        )
                        QuickLaunchTile(
                            label = "WhatsApp",
                            icon = Icons.Filled.Chat,
                            accentColor = MintOnline,
                            isActive = false,
                            testTag = "quick_action_whatsapp",
                            onClick = { onQuickAction("whatsapp") }
                        )
                        QuickLaunchTile(
                            label = "YouTube",
                            icon = Icons.Filled.PlayCircleFilled,
                            accentColor = SoftRose,
                            isActive = false,
                            testTag = "quick_action_youtube",
                            onClick = { onQuickAction("youtube") }
                        )
                        QuickLaunchTile(
                            label = "Google",
                            icon = Icons.Filled.Language,
                            accentColor = LilacGlow,
                            isActive = false,
                            testTag = "quick_action_google",
                            onClick = { onQuickAction("google") }
                        )
                        QuickLaunchTile(
                            label = "Instagram",
                            icon = Icons.Filled.CameraAlt,
                            accentColor = RoyalLavender,
                            isActive = false,
                            testTag = "quick_action_instagram",
                            onClick = { onQuickAction("instagram") }
                        )
                        QuickLaunchTile(
                            label = "Call",
                            icon = Icons.Filled.Call,
                            accentColor = LilacGlow,
                            isActive = false,
                            testTag = "quick_action_call",
                            onClick = { onQuickAction("call") }
                        )
                        QuickLaunchTile(
                            label = "Camera",
                            icon = Icons.Filled.CameraAlt,
                            accentColor = CrispWhite,
                            isActive = false,
                            testTag = "quick_action_camera",
                            onClick = { onQuickAction("camera") }
                        )
                        QuickLaunchTile(
                            label = "Shayari",
                            icon = Icons.Filled.RecordVoiceOver,
                            accentColor = RoyalLavender,
                            isActive = false,
                            testTag = "quick_action_shayari",
                            onClick = { onQuickAction("shayari") }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Latest Sona Response Spotlight Card
            if (latestAssistantMessage != null && latestAssistantMessage.text.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, DeepAmethyst.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = RoyalLavender,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = latestAssistantMessage.providerUsed,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LilacGlow
                                )
                            }
                            IconButton(
                                onClick = { onReplayMessage(latestAssistantMessage.text) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("replay_latest_speech")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VolumeUp,
                                    contentDescription = "Speak reply again",
                                    tint = RoyalLavender
                                )
                            }
                        }
                        Text(
                            text = latestAssistantMessage.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = CrispWhite,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Text(
                    text = "Voice commands you can try:",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftSilver
                )
                Spacer(modifier = Modifier.height(8.dp))
                val starters = listOf(
                    "Namaste Sona • Ek joke sunao • King Queen shayari",
                    "Torch on karo • WhatsApp message bhejo • Open Camera",
                    "Google search latest news • Open YouTube"
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    starters.forEach { prompt ->
                        val runnablePrompt = prompt.substringBefore(" •").trim()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onSendText(runnablePrompt) },
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianCard.copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, ObsidianElevated)
                        ) {
                            Text(
                                text = "✦  $prompt",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LilacGlow,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Bottom Text Input Bar + Easy-to-tap Glowing Mic Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        "Boliye ya likhiye — 'Torch on', 'Shayari'…",
                        color = SoftSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RoyalLavender,
                    unfocusedBorderColor = DeepAmethyst.copy(alpha = 0.55f),
                    focusedContainerColor = ObsidianCard.copy(alpha = 0.90f),
                    unfocusedContainerColor = ObsidianCard.copy(alpha = 0.85f),
                    focusedTextColor = CrispWhite,
                    unfocusedTextColor = CrispWhite,
                    cursorColor = RoyalLavender
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (inputText.isNotBlank()) {
                            onSendText(inputText)
                            inputText = ""
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_text_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = ObsidianElevated,
                border = BorderStroke(1.dp, RoyalLavender),
                modifier = Modifier
                    .size(48.dp)
                    .minimumInteractiveComponentSize()
                    .clickable {
                        if (inputText.isNotBlank()) {
                            onSendText(inputText)
                            inputText = ""
                        }
                    }
                    .testTag("quick_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.cd_send_message),
                        tint = LilacGlow
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            val isActiveVoice = liveStatus.stage == AssistantStage.LISTENING ||
                liveStatus.stage == AssistantStage.SPEAKING
            Surface(
                shape = CircleShape,
                color = if (isActiveVoice) MintOnline else RoyalLavender,
                modifier = Modifier
                    .size(56.dp)
                    .minimumInteractiveComponentSize()
                    .clickable {
                        if (isActiveVoice || liveStatus.stage == AssistantStage.THINKING) {
                            onStopVoice()
                        } else {
                            requestPermissionsAndRun("voice")
                        }
                    }
                    .testTag("bottom_mic_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isActiveVoice) "⏹" else "🎙",
                        color = PitchBlack
                    )
                }
            }
        }
    }

    if (showLanguageSheet) {
        VernacularLanguageSheet(
            selectedLanguage = settings.language,
            onSelectLanguage = onSelectLanguage,
            onDismiss = { showLanguageSheet = false }
        )
    }
}

@Composable
private fun QuickLaunchTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) SoftVioletContainer else ObsidianElevated.copy(alpha = 0.85f),
        border = BorderStroke(
            1.dp,
            if (isActive) accentColor else accentColor.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = CrispWhite
            )
        }
    }
}
