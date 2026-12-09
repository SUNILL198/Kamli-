package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AssistantStage
import com.example.data.model.VernacularLanguage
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
import com.example.ui.theme.WarmAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SonaCrownHeader(
    isOnline: Boolean,
    isOfflineMode: Boolean,
    isBackgroundActive: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = "👑 King Queen — Sona AI Assistant 💜",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                ),
                color = CrispWhite,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val badgeColor = when {
                    isBackgroundActive -> MintOnline
                    isOfflineMode || !isOnline -> WarmAmber
                    else -> RoyalLavender
                }
                val badgeText = when {
                    isBackgroundActive -> "Hands-Free Active"
                    isOfflineMode -> "Offline Zero-API Mode"
                    !isOnline -> "No Net • Offline Active"
                    else -> "Dual Brain • Female Voice"
                }
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftSilver
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, if (isMuted) SoftRose.copy(alpha = 0.6f) else DeepAmethyst.copy(alpha = 0.65f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggleMute)
                .testTag("mute_toggle_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isMuted) "🔇 Muted" else "🔊 Voice",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isMuted) SoftRose else LilacGlow
                )
            }
        }
    }
}

@Composable
fun CompanionSpotlightCard(
    activeProviderLabel: String,
    activeVoiceLabel: String,
    language: VernacularLanguage,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = ObsidianSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    DeepAmethyst.copy(alpha = 0.7f),
                    RoyalLavender.copy(alpha = 0.4f),
                    CrispWhite.copy(alpha = 0.2f)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(PitchBlack)
                    .border(1.5.dp, RoyalLavender.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.sona_companion_art),
                    contentDescription = stringResource(R.string.cd_companion_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "King & Queen Edition 💜",
                    style = MaterialTheme.typography.labelLarge,
                    color = LilacGlow
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Brain: $activeProviderLabel",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = CrispWhite
                )
                Text(
                    text = "Voice: $activeVoiceLabel • ${language.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftSilver
                )
            }
        }
    }
}

@Composable
fun SonaVoiceOrb(
    stage: AssistantStage,
    audioAmplitude: Float,
    customAvatarPath: String,
    onOrbClick: () -> Unit,
    onUploadAvatarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_transition")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    val smoothAmp by animateFloatAsState(
        targetValue = audioAmplitude,
        animationSpec = spring(stiffness = 280f),
        label = "amp"
    )

    val stagePrimaryColor = when (stage) {
        AssistantStage.LISTENING -> MintOnline
        AssistantStage.THINKING -> LilacGlow
        AssistantStage.SPEAKING -> RoyalLavender
        AssistantStage.ERROR -> SoftRose
        AssistantStage.IDLE -> RoyalLavender
    }

    val customBitmap = androidx.compose.runtime.remember(customAvatarPath) {
        if (customAvatarPath.isNotBlank() && java.io.File(customAvatarPath).exists()) {
            runCatching { android.graphics.BitmapFactory.decodeFile(customAvatarPath) }.getOrNull()
        } else {
            null
        }
    }

    Box(
        modifier = modifier.size(216.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onOrbClick)
                .testTag("voice_orb_button"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.34f
                val dynamicBoost = when (stage) {
                    AssistantStage.LISTENING -> 16f + smoothAmp * 32f
                    AssistantStage.SPEAKING -> 14f + pulse * 24f
                    AssistantStage.THINKING -> 10f + pulse * 14f
                    else -> 5f + pulse * 9f
                }

                // Outer ambient glow halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            stagePrimaryColor.copy(alpha = 0.36f),
                            DeepAmethyst.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.49f
                    ),
                    radius = size.minDimension * 0.49f,
                    center = center
                )

                // Outer harmonic rings
                for (i in 1..3) {
                    val ringRadius = baseRadius + dynamicBoost * (i * 0.48f)
                    drawCircle(
                        color = stagePrimaryColor.copy(alpha = (0.45f - i * 0.11f).coerceAtLeast(0.08f)),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = (3.5f - i * 0.7f).coerceAtLeast(1.2f))
                    )
                }

                // Rotating orbital arcs
                rotate(degrees = rotation, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.Transparent,
                                CrispWhite.copy(alpha = 0.85f),
                                RoyalLavender,
                                Color.Transparent
                            )
                        ),
                        startAngle = 0f,
                        sweepAngle = if (stage == AssistantStage.THINKING) 220f else 130f,
                        useCenter = false,
                        topLeft = Offset(center.x - (baseRadius + 14f), center.y - (baseRadius + 14f)),
                        size = androidx.compose.ui.geometry.Size((baseRadius + 14f) * 2f, (baseRadius + 14f) * 2f),
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                    )
                }
            }

            // Circular Avatar Frame inside the glowing orb
            Box(
                modifier = Modifier
                    .size(138.dp)
                    .clip(CircleShape)
                    .background(ObsidianCard)
                    .border(2.5.dp, stagePrimaryColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (customBitmap != null) {
                    Image(
                        bitmap = customBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_companion_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.sona_companion_art),
                        contentDescription = stringResource(R.string.cd_companion_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (stage == AssistantStage.LISTENING || stage == AssistantStage.SPEAKING) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(PitchBlack.copy(alpha = 0.32f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = stringResource(R.string.cd_stop_speaking),
                            tint = CrispWhite,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }

        // Custom Avatar Upload Button anchored cleanly on bottom-right of orb
        Surface(
            shape = CircleShape,
            color = ObsidianElevated,
            border = BorderStroke(1.5.dp, RoyalLavender),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 22.dp, bottom = 18.dp)
                .size(44.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onUploadAvatarClick)
                .testTag("upload_avatar_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = "📷", fontSize = 16.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VernacularLanguageSheet(
    selectedLanguage: VernacularLanguage,
    onSelectLanguage: (VernacularLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        contentColor = CrispWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Vernacular Voice & AI Language",
                style = MaterialTheme.typography.titleLarge,
                color = CrispWhite
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Powered by Sarvam AI, OpenAI & Gemini multilingual engines",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftSilver
            )
            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(380.dp)
            ) {
                items(VernacularLanguage.entries) { lang ->
                    val isSelected = lang == selectedLanguage
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                onSelectLanguage(lang)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) SoftVioletContainer else ObsidianCard,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) RoyalLavender else ObsidianElevated
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = lang.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrispWhite
                                )
                                Text(
                                    text = "${lang.nativeName} • ${lang.bcp47Code}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SoftSilver
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = RoyalLavender
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
