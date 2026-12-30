package com.powerlock.security.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerlock.security.R
import com.powerlock.security.ui.components.CyberBackground
import com.powerlock.security.ui.components.PowerLockLogo
import com.powerlock.security.ui.components.StatusPill
import com.powerlock.security.ui.theme.PowerLockColors
import com.powerlock.security.ui.util.riskLevelColor
import com.powerlock.security.ui.util.riskLevelLabel
import com.powerlock.security.ui.viewmodel.PowerLockUiState
import kotlin.math.roundToInt

@Composable
fun GuardLockScreen(
    state: PowerLockUiState,
    onSubmitPasscode: (String) -> Unit,
    onUnlockWithBiometric: () -> Unit,
    onSetupPasscode: () -> Unit,
    modifier: Modifier = Modifier
) {
    var entered by remember { mutableStateOf("") }
    val haptics = LocalHapticFeedback.current

    // Clear input whenever alarm triggers
    LaunchedEffect(state.isAlarmActive) {
        if (state.isAlarmActive) {
            entered = ""
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        CyberBackground(
            accentColor = if (state.settings.consecutiveFailedAttempts > 0) {
                PowerLockColors.AlertRed
            } else {
                PowerLockColors.ElectricBlue
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Status Bar: Risk level & consecutive failed attempts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = stringResource(
                            R.string.risk_badge_format,
                            riskLevelLabel(state.riskLevel)
                        ),
                        color = riskLevelColor(state.riskLevel)
                    )
                    StatusPill(
                        text = stringResource(
                            R.string.guard_attempts_badge,
                            state.settings.consecutiveFailedAttempts
                        ),
                        color = if (state.settings.consecutiveFailedAttempts > 0) {
                            PowerLockColors.AlertRed
                        } else {
                            PowerLockColors.ElectricBlue
                        }
                    )
                }

                // Center Header & PIN Dots
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PowerLockLogo(
                        size = 58.dp,
                        accentColor = if (state.settings.consecutiveFailedAttempts > 0) {
                            PowerLockColors.AlertRed
                        } else {
                            PowerLockColors.ElectricBlue
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.guard_screen_title),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = PowerLockColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.guard_screen_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = PowerLockColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Honest Camera Status Pill (never secret)
                    val cameraActive = state.settings.intruderDetectionEnabled &&
                        state.settings.captureOnFailedAttempt &&
                        state.snapshot.isCameraPermissionGranted
                    StatusPill(
                        text = if (cameraActive) {
                            stringResource(R.string.guard_ai_camera_active)
                        } else {
                            stringResource(R.string.guard_ai_camera_inactive)
                        },
                        color = if (cameraActive) PowerLockColors.VerifiedMint else PowerLockColors.WarningAmber
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // PIN Dots Indicator
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dotCount = entered.length.coerceAtLeast(4).coerceAtMost(8)
                        for (i in 0 until dotCount) {
                            val filled = i < entered.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (filled) PowerLockColors.ElectricBlue else Color.Transparent
                                    )
                                    .border(
                                        width = 1.6.dp,
                                        color = if (filled) {
                                            PowerLockColors.ElectricBlue
                                        } else {
                                            PowerLockColors.GlassBorderSubtle
                                        },
                                        shape = CircleShape
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (state.isCapturingIntruder) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = PowerLockColors.WarningAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.guard_analyzing_ai),
                                style = MaterialTheme.typography.labelMedium,
                                color = PowerLockColors.WarningAmber
                            )
                        }
                    } else if (state.lastGuardFeedback.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.GppBad,
                                contentDescription = null,
                                tint = PowerLockColors.AlertRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = state.lastGuardFeedback,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = PowerLockColors.AlertRed,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else if (!state.settings.hasGuardPasscode) {
                        TextButton(onClick = onSetupPasscode) {
                            Text(
                                text = stringResource(R.string.action_set_guard_passcode),
                                color = PowerLockColors.ElectricBlue,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.height(22.dp))
                    }
                }

                // Numeric Keypad
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9")
                    )
                    rows.forEach { rowDigits ->
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            rowDigits.forEach { digit ->
                                KeypadButton(
                                    label = digit,
                                    onClick = {
                                        if (entered.length < 8) {
                                            entered += digit
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        KeypadIconButton(
                            icon = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = stringResource(R.string.action_backspace),
                            onClick = {
                                if (entered.isNotEmpty()) entered = entered.dropLast(1)
                            }
                        )
                        KeypadButton(
                            label = "0",
                            onClick = {
                                if (entered.length < 8) {
                                    entered += "0"
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        )
                        KeypadIconButton(
                            icon = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.action_confirm),
                            tint = if (entered.length >= 4) PowerLockColors.VerifiedMint else PowerLockColors.TextMuted,
                            borderColor = if (entered.length >= 4) {
                                PowerLockColors.VerifiedMint.copy(alpha = 0.65f)
                            } else {
                                PowerLockColors.GlassBorderSubtle
                            },
                            onClick = {
                                if (entered.length >= 4) {
                                    val attempt = entered
                                    entered = ""
                                    onSubmitPasscode(attempt)
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Native Biometric / Device Lock fallback
                    TextButton(onClick = onUnlockWithBiometric) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = PowerLockColors.ElectricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.guard_unlock_with_device_lock),
                            color = PowerLockColors.ElectricBlue,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Full-Screen 3-Attempt Flashing Red Alarm Overlay (exactly 5 seconds)
        if (state.isAlarmActive) {
            IntruderAlarmOverlay(
                remainingSeconds = state.alarmRemainingSeconds,
                attempts = state.settings.consecutiveFailedAttempts
            )
        }
    }
}

@Composable
private fun IntruderAlarmOverlay(
    remainingSeconds: Int,
    attempts: Int
) {
    val infinite = rememberInfiniteTransition(label = "intruder_alarm")
    val flash by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 220, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alarm_flash"
    )
    val shakeX by infinite.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 85, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alarm_shake"
    )

    val bgColor = Color(
        red = (0.78f + 0.22f * flash).coerceIn(0f, 1f),
        green = (0.04f * (1f - flash)).coerceIn(0f, 1f),
        blue = (0.08f * (1f - flash)).coerceIn(0f, 1f),
        alpha = 0.98f
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .clickable(enabled = false) {}
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(84.dp)
                    .offset { IntOffset(shakeX.roundToInt(), 0) }
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.alarm_leave_phone_text),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 48.sp,
                    lineHeight = 56.sp,
                    fontWeight = FontWeight.Black
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.offset { IntOffset(shakeX.roundToInt(), 0) }
            )
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
            ) {
                Text(
                    text = stringResource(R.string.alarm_countdown_subtitle, attempts, remainingSeconds),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.alarm_event_logged_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color(0xB8111C31),
        border = BorderStroke(1.dp, PowerLockColors.GlassBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = PowerLockColors.TextPrimary
            )
        }
    }
}

@Composable
private fun KeypadIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = PowerLockColors.TextPrimary,
    borderColor: Color = PowerLockColors.GlassBorderSubtle
) {
    Surface(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color(0x88111C31),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
