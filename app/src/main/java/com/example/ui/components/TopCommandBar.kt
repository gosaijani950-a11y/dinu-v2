package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HeaderIconId
import com.example.data.model.HeaderIconTapBinding
import com.example.data.model.HeaderTapAction
import com.example.data.model.HeaderTapConfig
import com.example.data.model.ShieldTier
import com.example.data.model.SubScreen
import com.example.ui.theme.DinuCrimson
import com.example.ui.theme.EmeraldRank
import com.example.ui.theme.GoldShield
import com.example.ui.theme.TierAiims
import com.example.ui.theme.TierBronze
import com.example.ui.theme.TierDiamond
import com.example.ui.theme.TierGold
import com.example.ui.theme.TierPlatinum
import com.example.ui.theme.TierSilver
import com.example.ui.viewmodel.CountdownState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

fun shieldColor(tier: ShieldTier): Color = when (tier) {
    ShieldTier.BRONZE -> TierBronze
    ShieldTier.SILVER -> TierSilver
    ShieldTier.GOLD -> TierGold
    ShieldTier.PLATINUM -> TierPlatinum
    ShieldTier.DIAMOND -> TierDiamond
    ShieldTier.AIIMS_ELITE -> TierAiims
}

/**
 * Smart Multi-Tap Resolver:
 * - 260ms window for Single vs. Double tap
 * - 450ms total window (260ms + 190ms) when a Triple-Tap action is configured
 * - Optional 500ms Long-Press trigger
 * - Built-in Haptic Feedback on resolved triggers
 */
fun Modifier.smartMultiTap(
    binding: HeaderIconTapBinding,
    onAction: (HeaderTapAction) -> Unit,
    onLongPress: (() -> Unit)? = null
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val latestBinding by rememberUpdatedState(binding)
    val latestOnAction by rememberUpdatedState(onAction)
    val latestOnLongPress by rememberUpdatedState(onLongPress)

    var tapCount by remember { mutableIntStateOf(0) }
    var resolveJob by remember { mutableStateOf<Job?>(null) }

    pointerInput(Unit) {
        detectTapGestures(
            onLongPress = if (onLongPress != null) {
                {
                    resolveJob?.cancel()
                    tapCount = 0
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    latestOnLongPress?.invoke()
                }
            } else {
                null
            },
            onTap = {
                val b = latestBinding
                val hasTap2 = b.tap2 != HeaderTapAction.NONE
                val hasTap3 = b.tap3 != HeaderTapAction.NONE

                // Fast-path when only 1-tap is configured (still resolves instantly with zero wait)
                if (!hasTap2 && !hasTap3) {
                    resolveJob?.cancel()
                    tapCount = 0
                    if (b.tap1 != HeaderTapAction.NONE) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnAction(b.tap1)
                    }
                    return@detectTapGestures
                }

                tapCount += 1
                resolveJob?.cancel()

                when {
                    tapCount >= 3 && hasTap3 -> {
                        tapCount = 0
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnAction(b.tap3)
                    }
                    tapCount == 2 && !hasTap3 -> {
                        tapCount = 0
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnAction(b.tap2)
                    }
                    tapCount == 2 && hasTap3 -> {
                        // Extend 260ms window by 190ms (450ms total) to detect triple tap cleanly
                        resolveJob = scope.launch {
                            delay(190L)
                            if (tapCount == 2) {
                                tapCount = 0
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestOnAction(latestBinding.tap2)
                            }
                        }
                    }
                    else -> {
                        resolveJob = scope.launch {
                            delay(260L)
                            if (tapCount == 1) {
                                tapCount = 0
                                if (latestBinding.tap1 != HeaderTapAction.NONE) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnAction(latestBinding.tap1)
                                }
                            }
                        }
                    }
                }
            }
        )
    }
}

@Composable
fun TopCommandHeader(
    subScreen: SubScreen,
    countdown: CountdownState,
    dailyProgressPct: Int,
    streakDays: Long,
    booster45mDone: Boolean,
    shieldTier: ShieldTier,
    protectorsLeft: Long,
    totalXpPoints: Long,
    shieldXpExpanded: Boolean,
    onShieldXpBoundsChanged: (Rect) -> Unit,
    onlineCount: Int,
    alertCount: Int,
    syncPulsing: Boolean,
    hideCountdownTicker: Boolean,
    isExamModeActive: Boolean,
    examTimerLabel: String,
    fontScale: Float,
    warmReaderMode: Boolean,
    showZoomPanel: Boolean,
    headerTapConfig: HeaderTapConfig,
    onSetFontScale: (Float) -> Unit,
    onToggleWarmReader: (Boolean) -> Unit,
    onSubmitExamFromBar: () -> Unit,
    onBackClick: () -> Unit,
    onExecuteHeaderAction: (HeaderTapAction) -> Unit,
    onDinuLongPressSearch: () -> Unit
) {
    val formattedXp = remember(totalXpPoints) {
        NumberFormat.getNumberInstance(Locale.US).format(totalXpPoints)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            if (isExamModeActive) {
                // Distraction-Free Exam Focus Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = DinuCrimson.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(1.dp, DinuCrimson.copy(alpha = 0.4f), RoundedCornerShape(50))
                    ) {
                        Text(
                            text = "⏱ $examTimerLabel",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = DinuCrimson,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ZoomChipButton(
                            binding = headerTapConfig.bindingFor(HeaderIconId.FONT_ZOOM),
                            onAction = onExecuteHeaderAction
                        )
                        ThemeChipButton(
                            binding = headerTapConfig.bindingFor(HeaderIconId.THEME),
                            onAction = onExecuteHeaderAction
                        )
                        Button(
                            onClick = onSubmitExamFromBar,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldRank),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("exam_bar_submit_button")
                        ) {
                            Text("Submit", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            } else {
                // Row 1: Strict Single-Row Command Bar with All 10 Admin-Configurable Icons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. [AL] App Logo (1-Tap Sync / 2-Tap Vault #1 / 3-Tap Diagnostic)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(DinuCrimson, Color(0xFFB91C1C))))
                            .smartMultiTap(
                                binding = headerTapConfig.bindingFor(HeaderIconId.LOGO),
                                onAction = onExecuteHeaderAction
                            )
                            .testTag("logo_sync_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (syncPulsing) "↻" else "AL",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    // 2. [DINU] Brand (1-Tap Home / 2-Tap Vault #2 / 3-Tap Admin / 500ms Long-Press Search)
                    Text(
                        text = "DINU",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .smartMultiTap(
                                binding = headerTapConfig.bindingFor(HeaderIconId.BRAND_DINU),
                                onAction = onExecuteHeaderAction,
                                onLongPress = onDinuLongPressSearch
                            )
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("dinu_brand_button")
                    )

                    // Center Scrollable Badge Strip — keeps header strictly single-row with zero overflow
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // 3. [🟢] Live Online Counter
                        HeaderChip(
                            text = "🟢$onlineCount",
                            bg = EmeraldRank.copy(alpha = 0.14f),
                            fg = EmeraldRank,
                            tag = "online_counter_chip",
                            binding = headerTapConfig.bindingFor(HeaderIconId.ONLINE_COUNTER),
                            onAction = onExecuteHeaderAction
                        )

                        // 4. [🔥] Streak (1-Tap Calendar / 2-Tap 45m Booster)
                        HeaderChip(
                            text = if (booster45mDone) "🔥${streakDays}d✓" else "🔥${streakDays}d",
                            bg = Color(0xFFF97316).copy(alpha = 0.16f),
                            fg = Color(0xFFFB923C),
                            tag = "streak_chip",
                            binding = headerTapConfig.bindingFor(HeaderIconId.STREAK),
                            onAction = onExecuteHeaderAction
                        )

                        // 5. [🛡️⚡] Inline Expandable Shield + XP Cluster (No Separate Page/Modal)
                        val sColor = shieldColor(shieldTier)
                        Row(
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    onShieldXpBoundsChanged(coords.boundsInRoot())
                                }
                                .animateContentSize()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (shieldXpExpanded) sColor.copy(alpha = 0.22f)
                                    else sColor.copy(alpha = 0.14f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = sColor.copy(alpha = if (shieldXpExpanded) 0.75f else 0.45f),
                                    shape = RoundedCornerShape(50)
                                )
                                .smartMultiTap(
                                    binding = headerTapConfig.bindingFor(HeaderIconId.SHIELD_XP),
                                    onAction = onExecuteHeaderAction
                                )
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                .testTag("shield_badge_chip"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = "Shield & XP Trigger",
                                tint = sColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (shieldXpExpanded) {
                                    "${shieldTier.badgeLabel} (${protectorsLeft}/${shieldTier.monthlyProtectors})"
                                } else {
                                    shieldTier.badgeLabel
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = sColor,
                                maxLines = 1
                            )
                            if (!shieldXpExpanded) {
                                Text(
                                    text = "⚡",
                                    fontSize = 10.sp,
                                    color = GoldShield,
                                    maxLines = 1
                                )
                            }
                            AnimatedVisibility(
                                visible = shieldXpExpanded,
                                enter = fadeIn() + expandHorizontally(),
                                exit = fadeOut() + shrinkHorizontally()
                            ) {
                                Surface(
                                    color = GoldShield.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .border(1.dp, GoldShield.copy(alpha = 0.55f), RoundedCornerShape(50))
                                        .testTag("inline_xp_badge")
                                ) {
                                    Text(
                                        text = "⚡ $formattedXp XP",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = GoldShield,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        // 6. [A±] Font Zoom
                        ZoomChipButton(
                            binding = headerTapConfig.bindingFor(HeaderIconId.FONT_ZOOM),
                            onAction = onExecuteHeaderAction
                        )

                        // 7. [🌗] Theme Toggle
                        ThemeChipButton(
                            binding = headerTapConfig.bindingFor(HeaderIconId.THEME),
                            onAction = onExecuteHeaderAction
                        )
                    }

                    // 8. [🔔] Notifications
                    Box(
                        modifier = Modifier
                            .size(31.dp)
                            .clip(CircleShape)
                            .smartMultiTap(
                                binding = headerTapConfig.bindingFor(HeaderIconId.NOTIFICATIONS),
                                onAction = onExecuteHeaderAction
                            )
                            .testTag("alerts_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Alerts",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        if (alertCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(DinuCrimson)
                            )
                        }
                    }

                    // 9. [👤] Profile & Security
                    Box(
                        modifier = Modifier
                            .size(31.dp)
                            .clip(CircleShape)
                            .smartMultiTap(
                                binding = headerTapConfig.bindingFor(HeaderIconId.PROFILE),
                                onAction = onExecuteHeaderAction
                            )
                            .testTag("profile_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Profile & Dual-Code Security",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // 10. [☰] Master Menu
                    Box(
                        modifier = Modifier
                            .size(31.dp)
                            .clip(CircleShape)
                            .smartMultiTap(
                                binding = headerTapConfig.bindingFor(HeaderIconId.MENU),
                                onAction = onExecuteHeaderAction
                            )
                            .testTag("drawer_menu_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "Master Menu",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Inline Font Zoom & Warm Reader Control Strip (toggled via A± action)
            AnimatedVisibility(visible = showZoomPanel) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Zoom: ${(fontScale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onSetFontScale((fontScale - 0.1f).coerceIn(0.8f, 1.5f)) },
                                    modifier = Modifier.height(30.dp)
                                ) { Text("A-", fontSize = 11.sp) }
                                OutlinedButton(
                                    onClick = { onSetFontScale((fontScale + 0.1f).coerceIn(0.8f, 1.5f)) },
                                    modifier = Modifier.height(30.dp)
                                ) { Text("A+", fontSize = 11.sp) }
                                Text("Warm", style = MaterialTheme.typography.labelSmall)
                                Switch(checked = warmReaderMode, onCheckedChange = onToggleWarmReader)
                            }
                        }
                        Slider(
                            value = fontScale,
                            onValueChange = { onSetFontScale(it) },
                            valueRange = 0.8f..1.5f,
                            steps = 6,
                            modifier = Modifier.height(26.dp)
                        )
                    }
                }
            }

            // Dedicated Sub-Screen Top-Left [← Back] Strip (Steps back 1 screen; DINU brand jumps Home)
            AnimatedVisibility(visible = subScreen != SubScreen.NONE && !isExamModeActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onBackClick)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("top_back_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back one screen",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Back",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = subScreen.name.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            // Row 2: Slim 28dp Live NEET UG 2027 Countdown Ticker (auto-hides during tests)
            AnimatedVisibility(
                visible = !hideCountdownTicker && !isExamModeActive,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                )
                            )
                        )
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "⏳ NEET UG 2027: ${countdown.days}d ${countdown.hours}h ${countdown.minutes}m ${countdown.seconds}s",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "🎯 Target: $dailyProgressPct%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldRank,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomChipButton(
    binding: HeaderIconTapBinding,
    onAction: (HeaderTapAction) -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .smartMultiTap(binding = binding, onAction = onAction)
            .padding(horizontal = 7.dp, vertical = 4.dp)
            .testTag("font_zoom_button")
    ) {
        Text(
            "A±",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ThemeChipButton(
    binding: HeaderIconTapBinding,
    onAction: (HeaderTapAction) -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .smartMultiTap(binding = binding, onAction = onAction)
            .padding(horizontal = 7.dp, vertical = 4.dp)
            .testTag("theme_toggle_button")
    ) {
        Text("🌗", fontSize = 12.sp)
    }
}

@Composable
private fun HeaderChip(
    text: String,
    bg: Color,
    fg: Color,
    tag: String,
    binding: HeaderIconTapBinding,
    onAction: (HeaderTapAction) -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .smartMultiTap(binding = binding, onAction = onAction)
            .padding(horizontal = 7.dp, vertical = 4.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun AntiPiracyWatermarkOverlay(
    enabled: Boolean,
    username: String,
    mobile: String
) {
    if (!enabled) return
    val tagText = "@${username.ifBlank { "aspirant" }} • ${mobile.ifBlank { "NEET2027" }}"
    val color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.045f)
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            rotate(-24f) {
                val stepX = 360f
                val stepY = 260f
                var y = -size.height
                while (y < size.height * 2) {
                    var x = -size.width
                    while (x < size.width * 2) {
                        drawCircle(color = color, radius = 2.5f, center = Offset(x, y))
                        x += stepX
                    }
                    y += stepY
                }
            }
        }
        Text(
            text = tagText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = 84.dp)
        )
    }
}
