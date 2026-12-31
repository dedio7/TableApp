package com.dedio.dailypulse.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dedio.dailypulse.settings.DashboardScene
import com.dedio.dailypulse.settings.KeepAwakeMode
import com.dedio.dailypulse.ui.i18n.Strings
import kotlin.math.roundToInt

fun sceneLabel(scene: DashboardScene, strings: Strings): String = when (scene) {
    DashboardScene.CUSTOM -> strings.sceneCustom
    DashboardScene.MORNING -> strings.sceneMorning
    DashboardScene.WORK -> strings.sceneWork
    DashboardScene.NIGHT -> strings.sceneNight
    DashboardScene.WEEKEND -> strings.sceneWeekend
}

@Composable
fun SceneConfirmationDialog(
    pendingScene: DashboardScene?,
    strings: Strings,
    onConfirm: (DashboardScene) -> Unit,
    onDismiss: () -> Unit,
) {
    if (pendingScene == null) return
    val name = sceneLabel(pendingScene, strings)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141B2D),
        title = {
            Text(
                text = strings.sceneConfirmTitle.format(name),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Text(
                text = strings.sceneConfirmBody,
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pendingScene) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4FC3F7), contentColor = Color.Black),
            ) {
                Text(strings.sceneApplyAction, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.calendarCancel, color = Color.White.copy(alpha = 0.75f))
            }
        },
    )
}

@Composable
fun QuickControlsBar(
    visibleAlpha: Float,
    activeScene: DashboardScene,
    hasCustomSnapshot: Boolean,
    screenBrightness: Float,
    redNightMode: Boolean,
    powerSaver: Boolean,
    keepAwakeMode: KeepAwakeMode,
    isKeepAwakeActive: Boolean,
    layoutEditMode: Boolean,
    strings: Strings,
    onSceneSelected: (DashboardScene) -> Unit,
    onAdjustBrightness: (Float) -> Unit,
    onToggleRedNight: () -> Unit,
    onTogglePowerSaver: () -> Unit,
    onCycleKeepAwake: () -> Unit,
    onStartLayoutEdit: () -> Unit,
    onFinishLayoutEdit: () -> Unit,
    onCancelLayoutEdit: () -> Unit,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (visibleAlpha <= 0.02f) return

    if (layoutEditMode) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xF2141B2D))
                .border(1.dp, Color(0xFFB388FF).copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = strings.widgetReorderInstruction,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onCancelLayoutEdit, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(strings.widgetReorderCancel, color = Color.White, fontSize = 15.sp)
            }
            Button(
                onClick = onFinishLayoutEdit,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB388FF), contentColor = Color(0xFF171020)),
            ) {
                Text(strings.widgetReorderDone, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    Row(
        modifier = modifier
            .alpha(visibleAlpha)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Scene selector pills (48dp height for easy far/touch tapping)
        val scenesToShow = buildList {
            add(DashboardScene.MORNING)
            add(DashboardScene.WORK)
            add(DashboardScene.NIGHT)
            add(DashboardScene.WEEKEND)
            if (activeScene != DashboardScene.CUSTOM || hasCustomSnapshot) {
                add(DashboardScene.CUSTOM)
            }
        }
        scenesToShow.forEach { scene ->
            val selected = activeScene == scene
            HudPill(
                label = sceneLabel(scene, strings),
                active = selected,
                accentColor = if (scene == DashboardScene.NIGHT) Color(0xFFE53935) else Color(0xFF4FC3F7),
                onClick = {
                    onUserInteraction()
                    onSceneSelected(scene)
                },
            )
        }

        // Quick Brightness controls (-, %, +, Auto)
        Row(
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        onUserInteraction()
                        val base = if (screenBrightness < 0f) 0.6f else screenBrightness
                        onAdjustBrightness((base - 0.15f).coerceIn(0.05f, 1.0f))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("−", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            val bLabel = if (screenBrightness < 0f) {
                strings.brightnessAuto
            } else {
                "${(screenBrightness * 100).roundToInt()}%"
            }
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        onUserInteraction()
                        onAdjustBrightness(-1f)
                    }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("☀ $bLabel", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        onUserInteraction()
                        val base = if (screenBrightness < 0f) 0.5f else screenBrightness
                        onAdjustBrightness((base + 0.15f).coerceIn(0.05f, 1.0f))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Red Night Mode quick toggle
        HudPill(
            label = if (redNightMode) "🌙 Red ON" else "🌙 Red",
            active = redNightMode,
            accentColor = Color(0xFFE53935),
            onClick = {
                onUserInteraction()
                onToggleRedNight()
            },
        )

        // Power Saver quick toggle
        HudPill(
            label = if (powerSaver) "🍃 Eco ON" else "🍃 Eco",
            active = powerSaver,
            accentColor = Color(0xFF66BB6A),
            onClick = {
                onUserInteraction()
                onTogglePowerSaver()
            },
        )

        // Keep Awake quick status/cycle pill
        val awakeLabel = when {
            isKeepAwakeActive -> "🔆 ${strings.keepAwakeBadge}"
            keepAwakeMode == KeepAwakeMode.WHILE_CHARGING -> "🔌 ${strings.keepAwakeCharging}"
            else -> "💤 ${strings.keepAwakeOff}"
        }
        HudPill(
            label = awakeLabel,
            active = isKeepAwakeActive,
            accentColor = Color(0xFFFFCA28),
            onClick = {
                onUserInteraction()
                onCycleKeepAwake()
            },
        )

        HudPill(
            label = strings.reorderWidgetsLabel,
            active = false,
            accentColor = Color(0xFFB388FF),
            onClick = {
                onUserInteraction()
                onStartLayoutEdit()
            },
        )
    }
}

@Composable
private fun HudPill(
    label: String,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (active) accentColor.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.55f))
            .border(
                width = 1.dp,
                color = if (active) accentColor else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(24.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) Color.White else Color.White.copy(alpha = 0.85f),
            fontSize = 13.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
fun BrightnessGestureToast(
    visible: Boolean,
    brightness: Float,
    strings: Strings,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        val percent = (brightness.coerceIn(0.05f, 1f) * 100).roundToInt()
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black.copy(alpha = 0.8f))
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(
                text = "☀ ${strings.brightnessLabel}: $percent%",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun PhotoRevokedToast(
    visible: Boolean,
    message: String,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.78f))
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = message,
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 12.sp,
                maxLines = 2,
            )
        }
    }
}
