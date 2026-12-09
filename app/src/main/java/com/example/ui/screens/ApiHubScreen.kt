package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.SonaSettings
import com.example.data.model.AiBrainMode
import com.example.data.model.ElevenLabsPresets
import com.example.data.model.ProviderPortalInfo
import com.example.data.model.VernacularLanguage
import com.example.data.model.VoiceOutputEngine
import com.example.ui.components.VernacularLanguageSheet
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepAmethyst
import com.example.ui.theme.LilacGlow
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.RoyalLavender
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.SoftVioletContainer
import com.example.ui.theme.WarmAmber

@Composable
fun ApiHubScreen(
    portals: List<ProviderPortalInfo>,
    settings: SonaSettings,
    onSelectBrainMode: (AiBrainMode) -> Unit,
    onSelectVoiceEngine: (VoiceOutputEngine) -> Unit,
    onSelectElevenLabsVoice: (String) -> Unit,
    onSelectLanguage: (VernacularLanguage) -> Unit,
    onToggleHandsFreeLoop: (Boolean) -> Unit,
    onToggleWakePhrase: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onAddCustomRule: (String, String) -> Unit,
    onDeleteCustomRule: (String) -> Unit,
    onSaveApiKeys: (String, String, String, String) -> Unit,
    onResetAvatar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    var showLanguageSheet by remember { mutableStateOf(false) }

    var trainTrigger by remember { mutableStateOf("") }
    var trainReply by remember { mutableStateOf("") }

    var openAiKeyInput by remember(settings.userOpenAiKey) { mutableStateOf(settings.userOpenAiKey) }
    var geminiKeyInput by remember(settings.userGeminiKey) { mutableStateOf(settings.userGeminiKey) }
    var sarvamKeyInput by remember(settings.userSarvamKey) { mutableStateOf(settings.userSarvamKey) }
    var elevenKeyInput by remember(settings.userElevenLabsKey) { mutableStateOf(settings.userElevenLabsKey) }
    var keysSavedBanner by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Settings, Trainer & AI Hub",
            style = MaterialTheme.typography.headlineMedium,
            color = CrispWhite
        )
        Text(
            text = "Teach Sona custom Q&A rules, optionally paste API keys (offline mode works with blank keys), or configure voice & language.",
            style = MaterialTheme.typography.bodyMedium,
            color = SoftSilver
        )

        // 0. Custom Command Trainer ("When I say X -> Sona replies Y")
        SectionHeader(icon = Icons.Filled.Tune, title = "Custom Command Trainer")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, RoyalLavender.copy(alpha = 0.55f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "When I say X → Sona replies Y (saved locally)",
                    style = MaterialTheme.typography.labelSmall,
                    color = LilacGlow
                )
                androidx.compose.material3.OutlinedTextField(
                    value = trainTrigger,
                    onValueChange = { trainTrigger = it },
                    label = { Text("When I say (trigger)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("train_trigger_input")
                )
                androidx.compose.material3.OutlinedTextField(
                    value = trainReply,
                    onValueChange = { trainReply = it },
                    label = { Text("Sona replies") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("train_reply_input")
                )
                androidx.compose.material3.Button(
                    onClick = {
                        if (trainTrigger.isNotBlank() && trainReply.isNotBlank()) {
                            onAddCustomRule(trainTrigger, trainReply)
                            trainTrigger = ""
                            trainReply = ""
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalLavender,
                        contentColor = PitchBlack
                    ),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("add_custom_rule_button")
                ) {
                    Text("Add Custom Rule")
                }

                settings.customRules.forEach { rule ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianElevated)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("Say: \"${rule.trigger}\"", style = MaterialTheme.typography.labelLarge, color = LilacGlow)
                                Text("Reply: ${rule.reply}", style = MaterialTheme.typography.bodySmall, color = SoftSilver)
                            }
                            OutlinedButton(
                                onClick = { onDeleteCustomRule(rule.id) },
                                border = BorderStroke(1.dp, com.example.ui.theme.SoftRose.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = com.example.ui.theme.SoftRose)
                            ) {
                                Text("Delete")
                            }
                        }
                    }
                }
            }
        }

        // 0b. Optional API Keys (saved in DataStore, blank = Offline / Firebase fallback)
        SectionHeader(icon = Icons.Filled.Psychology, title = "Optional API Keys")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, DeepAmethyst.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Leave blank to keep Offline Zero-API Mode active. Keys are saved locally on your device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftSilver
                )
                androidx.compose.material3.OutlinedTextField(
                    value = openAiKeyInput,
                    onValueChange = { openAiKeyInput = it; keysSavedBanner = false },
                    label = { Text("OpenAI API Key (gpt-4o-mini)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = geminiKeyInput,
                    onValueChange = { geminiKeyInput = it; keysSavedBanner = false },
                    label = { Text("Gemini API Key (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = sarvamKeyInput,
                    onValueChange = { sarvamKeyInput = it; keysSavedBanner = false },
                    label = { Text("Sarvam AI API Key") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = elevenKeyInput,
                    onValueChange = { elevenKeyInput = it; keysSavedBanner = false },
                    label = { Text("ElevenLabs API Key") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.Button(
                    onClick = {
                        onSaveApiKeys(openAiKeyInput, geminiKeyInput, sarvamKeyInput, elevenKeyInput)
                        keysSavedBanner = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalLavender,
                        contentColor = PitchBlack
                    ),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) {
                    Text(if (keysSavedBanner) "Saved Locally ✓" else "Save Optional Keys")
                }

                if (settings.customAvatarPath.isNotBlank()) {
                    OutlinedButton(
                        onClick = onResetAvatar,
                        border = BorderStroke(1.dp, RoyalLavender),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LilacGlow),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Text("Restore Default King & Queen Avatar")
                    }
                }
            }
        }

        // 1. API Provider Cards with direct Website Links
        portals.forEach { portal ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = ObsidianCard,
                border = BorderStroke(
                    1.dp,
                    if (portal.isConfigured) RoyalLavender.copy(alpha = 0.65f) else DeepAmethyst.copy(alpha = 0.45f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = portal.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite
                            )
                            Text(
                                text = portal.role,
                                style = MaterialTheme.typography.labelLarge,
                                color = LilacGlow
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (portal.isConfigured) MintOnline else WarmAmber
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = portal.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftSilver
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = portal.statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (portal.isConfigured) MintOnline else WarmAmber
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { uriHandler.openUri(portal.websiteUrl) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RoyalLavender),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrispWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("portal_link_${portal.id}")
                    ) {
                        Text("Open ${portal.websiteLabel}")
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open ${portal.websiteLabel} website",
                            tint = RoyalLavender,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 2. Primary & Fallback AI Brain Selector
        SectionHeader(icon = Icons.Filled.Psychology, title = "AI Brain Routing")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, ObsidianElevated)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                AiBrainMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectBrainMode(mode) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.brainMode == mode,
                            onClick = { onSelectBrainMode(mode) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = RoyalLavender,
                                unselectedColor = SoftSilver
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(mode.label, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Text(mode.subtitle, style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                        }
                    }
                }
            }
        }

        // 3. Voice Output Engine & ElevenLabs Voice Persona
        SectionHeader(icon = Icons.Filled.RecordVoiceOver, title = "Voice Output & ElevenLabs Persona")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, ObsidianElevated)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                VoiceOutputEngine.entries.forEach { engine ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectVoiceEngine(engine) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.voiceEngine == engine,
                            onClick = { onSelectVoiceEngine(engine) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = RoyalLavender,
                                unselectedColor = SoftSilver
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(engine.label, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Text(engine.subtitle, style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "ElevenLabs Neural Voice",
                    style = MaterialTheme.typography.labelLarge,
                    color = LilacGlow,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                ElevenLabsPresets.all.forEach { preset ->
                    val selected = settings.elevenLabsVoiceId == preset.voiceId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectElevenLabsVoice(preset.voiceId) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) SoftVioletContainer else ObsidianSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(preset.name, style = MaterialTheme.typography.bodyLarge, color = CrispWhite)
                                Text(preset.tone, style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                            }
                            if (selected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = RoyalLavender)
                            }
                        }
                    }
                }
            }
        }

        // 4. Vernacular & Hands-Free Controls
        SectionHeader(icon = Icons.Filled.Tune, title = "Hands-Free & Vernacular Controls")
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, ObsidianElevated)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { showLanguageSheet = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = RoyalLavender)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Vernacular Language", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Text(
                                "${settings.language.displayName} (${settings.language.nativeName})",
                                style = MaterialTheme.typography.labelSmall,
                                color = LilacGlow
                            )
                        }
                    }
                    Text("Change", style = MaterialTheme.typography.labelLarge, color = RoyalLavender)
                }

                ToggleRow(
                    title = "Continuous Hands-Free Loop",
                    subtitle = "Automatically resume listening after Sona finishes speaking",
                    checked = settings.handsFreeLoop,
                    onCheckedChange = onToggleHandsFreeLoop
                )

                ToggleRow(
                    title = "Require \"Hey Sona\" in Background",
                    subtitle = "Filter background audio until wake phrase is spoken",
                    checked = settings.wakePhraseRequired,
                    onCheckedChange = onToggleWakePhrase
                )

                ToggleRow(
                    title = "Auto-Speak Text Replies",
                    subtitle = "Speak replies aloud when you send typed messages",
                    checked = settings.autoSpeakResponses,
                    onCheckedChange = onToggleAutoSpeak
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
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
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = RoyalLavender, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = CrispWhite)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = CrispWhite)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SoftSilver)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PitchBlack,
                checkedTrackColor = RoyalLavender,
                uncheckedThumbColor = SoftSilver,
                uncheckedTrackColor = ObsidianElevated
            )
        )
    }
}
