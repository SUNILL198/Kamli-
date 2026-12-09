package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.local.OfflineNoteEntity
import com.example.data.local.SonaSettings
import com.example.data.model.AssistantStage
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepAmethyst
import com.example.ui.theme.LilacGlow
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.RoyalLavender
import com.example.ui.theme.SoftRose
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.SoftVioletContainer
import com.example.voice.SonaLiveStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatAndNotesScreen(
    messages: List<ChatMessageEntity>,
    notes: List<OfflineNoteEntity>,
    liveStatus: SonaLiveStatus,
    settings: SonaSettings,
    onSendMessage: (String) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onReplaySpeech: (String) -> Unit,
    onClearChat: () -> Unit,
    onDeleteNote: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var composerText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoice()
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && selectedTab == 0) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sona Thread & Memory",
                style = MaterialTheme.typography.headlineMedium,
                color = CrispWhite
            )
            if (selectedTab == 0 && messages.isNotEmpty()) {
                TextButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Text("Clear", color = RoyalLavender)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Voice & Text Chat", "Offline Notes (${notes.size})").forEachIndexed { index, label ->
                SegmentedButton(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = SoftVioletContainer,
                        activeContentColor = CrispWhite,
                        inactiveContainerColor = ObsidianCard,
                        inactiveContentColor = SoftSilver,
                        activeBorderColor = RoyalLavender,
                        inactiveBorderColor = ObsidianElevated
                    )
                ) {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 0) {
            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = RoyalLavender,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Start a voice or text chat with Sona",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Supports OpenAI, Gemini fallback, Sarvam vernacular & Offline Mode.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftSilver
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(
                            message = msg,
                            onReplaySpeech = { onReplaySpeech(msg.text) }
                        )
                    }
                }
            }

            // Bottom composer bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isListeningOrSpeaking = liveStatus.stage == AssistantStage.LISTENING ||
                    liveStatus.stage == AssistantStage.SPEAKING
                Surface(
                    shape = CircleShape,
                    color = if (isListeningOrSpeaking) SoftRose else ObsidianElevated,
                    border = BorderStroke(1.dp, RoyalLavender.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .size(48.dp)
                        .minimumInteractiveComponentSize()
                        .clickable {
                            if (isListeningOrSpeaking) {
                                onStopVoice()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) onStartVoice() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                        .testTag("chat_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isListeningOrSpeaking) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = stringResource(R.string.cd_mic_toggle),
                            tint = CrispWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedTextField(
                    value = composerText,
                    onValueChange = { composerText = it },
                    placeholder = {
                        Text(
                            "Message Sona (${settings.language.displayName})…",
                            color = SoftSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalLavender,
                        unfocusedBorderColor = DeepAmethyst.copy(alpha = 0.5f),
                        focusedContainerColor = ObsidianCard,
                        unfocusedContainerColor = ObsidianCard,
                        focusedTextColor = CrispWhite,
                        unfocusedTextColor = CrispWhite,
                        cursorColor = RoyalLavender
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (composerText.isNotBlank()) {
                                onSendMessage(composerText)
                                composerText = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_text_input")
                )

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = RoyalLavender,
                    modifier = Modifier
                        .size(48.dp)
                        .minimumInteractiveComponentSize()
                        .clickable {
                            if (composerText.isNotBlank()) {
                                onSendMessage(composerText)
                                composerText = ""
                            }
                        }
                        .testTag("chat_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = PitchBlack
                        )
                    }
                }
            }
        } else {
            // Offline Notes View
            if (notes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.NoteAlt,
                            contentDescription = null,
                            tint = RoyalLavender,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No offline notes yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "In Offline Mode, say \"Remember that ...\" or \"Yaad rakhna ...\" to save notes locally.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftSilver
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        val dateStr = remember(note.createdAt) {
                            SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                                .format(Date(note.createdAt))
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, DeepAmethyst.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = CrispWhite
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Saved $dateStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftSilver
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteNote(note.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete note",
                                        tint = SoftRose
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageEntity,
    onReplaySpeech: () -> Unit
) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            color = if (isUser) SoftVioletContainer else ObsidianCard,
            border = BorderStroke(
                1.dp,
                if (isUser) RoyalLavender.copy(alpha = 0.7f) else ObsidianElevated
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = message.providerUsed,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (message.providerUsed.contains("Offline")) MintOnline else LilacGlow
                        )
                        if (message.text.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Filled.VolumeUp,
                                contentDescription = "Speak reply",
                                tint = RoyalLavender,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable(onClick = onReplaySpeech)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = message.text.ifBlank { "Thinking…" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = CrispWhite
                )
            }
        }
    }
}
