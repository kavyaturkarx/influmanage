package com.example.feature.teleprompter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.InflumanageEmptyState
import com.example.core.design.InflumanageFilterChip
import com.example.data.models.CreatorScript
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Deliberate high-contrast dark studio surface for glare-free teleprompter reading
private val PrompterBg = Color(0xFF111110)
private val PrompterPanel = Color(0xFF1E1E1B)
private val PrompterText = Color(0xFFF3F1EB)
private val PrompterMuted = Color(0xFF9A9891)
private val PrompterGold = Color(0xFFB6A078)

@Composable
fun TeleprompterScreen(
    scripts: List<CreatorScript>,
    initialScriptId: String?,
    onOpenScriptStudio: () -> Unit,
    onBack: () -> Unit
) {
    val view = LocalView.current
    DisposableEffect(view) {
        val prev = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    var selectedScriptId by remember(initialScriptId, scripts) {
        mutableStateOf(
            when {
                !initialScriptId.isNullOrBlank() && scripts.any { it.id == initialScriptId } -> initialScriptId
                else -> scripts.firstOrNull()?.id
            }
        )
    }
    val activeScript = remember(selectedScriptId, scripts) {
        scripts.firstOrNull { it.id == selectedScriptId }
    }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    var isScrolling by remember { mutableStateOf(false) }
    var countdownEnabled by remember { mutableStateOf(true) }
    var countdownValue by remember { mutableIntStateOf(0) }
    var mirrorMode by remember { mutableStateOf(false) }
    var speedMultiplier by remember { mutableFloatStateOf(1.0f) } // 0.5x to 3.0x
    var fontSizeSp by remember { mutableFloatStateOf(28f) }
    var spaciousLines by remember { mutableStateOf(true) }
    var showControlsPanel by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    // Smooth frame-synced auto-scroll loop
    LaunchedEffect(isScrolling, speedMultiplier) {
        if (!isScrolling) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (isScrolling) {
            val now = withFrameNanos { it }
            val dtSec = ((now - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.1f)
            lastNanos = now
            val pxPerSec = 52f * speedMultiplier
            val target = (scrollState.value + (pxPerSec * dtSec)).toInt()
            if (target >= scrollState.maxValue && scrollState.maxValue > 0) {
                scrollState.scrollTo(scrollState.maxValue)
                isScrolling = false
            } else {
                scrollState.scrollTo(target.coerceAtLeast(0))
            }
        }
    }

    // Recording elapsed timer while rolling
    LaunchedEffect(isScrolling) {
        while (isScrolling) {
            delay(1000L)
            elapsedSeconds += 1L
        }
    }

    // Countdown coroutine when user hits Play
    LaunchedEffect(countdownValue) {
        if (countdownValue > 0) {
            delay(1000L)
            if (countdownValue == 1) {
                countdownValue = 0
                isScrolling = true
            } else {
                countdownValue -= 1
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PrompterBg)
    ) {
        // Minimal top chrome
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PrompterPanel)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { isScrolling = false; onBack() }) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Exit Teleprompter",
                    tint = PrompterText
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeScript?.title ?: "Teleprompter",
                    style = MaterialTheme.typography.titleSmall,
                    color = PrompterText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = String.format("%02d:%02d • %.1fx speed", elapsedSeconds / 60, elapsedSeconds % 60, speedMultiplier),
                    style = MaterialTheme.typography.labelSmall,
                    color = PrompterGold
                )
            }
            IconButton(
                onClick = { mirrorMode = !mirrorMode },
                modifier = Modifier.testTag("teleprompter_mirror_toggle")
            ) {
                Icon(
                    Icons.Outlined.Flip,
                    contentDescription = "Mirror text horizontally",
                    tint = if (mirrorMode) PrompterGold else PrompterMuted
                )
            }
            IconButton(onClick = { showControlsPanel = !showControlsPanel }) {
                Icon(
                    Icons.Outlined.FormatSize,
                    contentDescription = "Toggle reading settings",
                    tint = if (showControlsPanel) PrompterGold else PrompterMuted
                )
            }
        }

        // Quick script picker strip
        if (scripts.size > 1 && !isScrolling) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PrompterPanel.copy(alpha = 0.7f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                scripts.take(10).forEach { script ->
                    InflumanageFilterChip(
                        label = script.title.take(24),
                        selected = script.id == selectedScriptId,
                        onClick = {
                            selectedScriptId = script.id
                            isScrolling = false
                            elapsedSeconds = 0L
                            scope.launch { scrollState.scrollTo(0) }
                        }
                    )
                }
            }
        }

        // Reading surface
        if (activeScript == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                InflumanageEmptyState(
                    icon = Icons.Outlined.Description,
                    title = "No scripts ready yet",
                    message = "Write or generate a script in Script Studio to read it cleanly in the Teleprompter.",
                    actionLabel = "Open Script Studio",
                    onActionClick = onOpenScriptStudio
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .graphicsLayer { scaleX = if (mirrorMode) -1f else 1f }
                        .padding(horizontal = 24.dp)
                ) {
                    Spacer(modifier = Modifier.height(140.dp))
                    Text(
                        text = activeScript.content.ifBlank { "(This script is currently empty.)" },
                        color = PrompterText,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * if (spaciousLines) 1.55f else 1.28f).sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(260.dp))
                }

                // Subtle eye-line reading guide band
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 128.dp)
                        .fillMaxWidth()
                        .height(64.dp)
                        .border(1.dp, PrompterGold.copy(alpha = 0.28f))
                        .background(PrompterGold.copy(alpha = 0.05f))
                )

                // 3-2-1 Countdown overlay
                if (countdownValue > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$countdownValue",
                                fontSize = 84.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrompterGold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Get ready to roll...",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrompterText
                            )
                        }
                    }
                }
            }
        }

        // Expandable sliders panel
        if (showControlsPanel) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PrompterPanel)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Scroll speed", style = MaterialTheme.typography.labelMedium, color = PrompterMuted)
                    Text(String.format("%.1fx", speedMultiplier), style = MaterialTheme.typography.labelMedium, color = PrompterGold)
                }
                Slider(
                    value = speedMultiplier,
                    onValueChange = { speedMultiplier = it },
                    valueRange = 0.5f..3.0f,
                    colors = SliderDefaults.colors(thumbColor = PrompterGold, activeTrackColor = PrompterGold)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Font size", style = MaterialTheme.typography.labelMedium, color = PrompterMuted)
                    Text("${fontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = PrompterGold)
                }
                Slider(
                    value = fontSizeSp,
                    onValueChange = { fontSizeSp = it },
                    valueRange = 18f..44f,
                    colors = SliderDefaults.colors(thumbColor = PrompterGold, activeTrackColor = PrompterGold)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InflumanageFilterChip(
                        label = if (spaciousLines) "Spacious lines" else "Compact lines",
                        selected = spaciousLines,
                        onClick = { spaciousLines = !spaciousLines }
                    )
                    InflumanageFilterChip(
                        label = "3s countdown",
                        selected = countdownEnabled,
                        onClick = { countdownEnabled = !countdownEnabled }
                    )
                }
            }
        }

        // Bottom transport bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PrompterPanel)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    isScrolling = false
                    countdownValue = 0
                    elapsedSeconds = 0L
                    scope.launch { scrollState.animateScrollTo(0) }
                },
                modifier = Modifier.testTag("teleprompter_reset_button")
            ) {
                Icon(Icons.Outlined.Replay, contentDescription = "Reset to top", tint = PrompterText)
            }

            Surface(
                shape = CircleShape,
                color = if (isScrolling) PrompterGold else PrompterText,
                onClick = {
                    if (activeScript == null) return@Surface
                    if (isScrolling) {
                        isScrolling = false
                    } else if (countdownValue > 0) {
                        countdownValue = 0
                    } else if (countdownEnabled) {
                        countdownValue = 3
                    } else {
                        isScrolling = true
                    }
                },
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .testTag("teleprompter_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isScrolling) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (isScrolling) "Pause scrolling" else "Start scrolling",
                        tint = PrompterBg,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            IconButton(onClick = { countdownEnabled = !countdownEnabled }) {
                Icon(
                    Icons.Outlined.Timer,
                    contentDescription = "Toggle 3-second countdown",
                    tint = if (countdownEnabled) PrompterGold else PrompterMuted
                )
            }
        }
    }
}
