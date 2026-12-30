package com.powerlock.security.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.powerlock.security.R
import com.powerlock.security.model.AppLanguage
import com.powerlock.security.ui.components.CyberPrimaryButton
import com.powerlock.security.ui.components.GlassCard
import com.powerlock.security.ui.components.SectionHeader
import com.powerlock.security.ui.components.StatusPill
import com.powerlock.security.ui.theme.PowerLockColors
import com.powerlock.security.ui.viewmodel.PowerLockUiState

@Composable
fun SettingsScreen(
    state: PowerLockUiState,
    onToggleAutoStart: (Boolean) -> Unit,
    onToggleNotifyOnDisable: (Boolean) -> Unit,
    onToggleLockOnFailedAuth: (Boolean) -> Unit,
    onSelectThreshold: (Int) -> Unit,
    onToggleIntruderDetection: (Boolean) -> Unit,
    onToggleCaptureOnFailed: (Boolean) -> Unit,
    onToggleAlarmOnThree: (Boolean) -> Unit,
    onSetupGuardPasscode: () -> Unit,
    onResetFailedCounter: () -> Unit,
    onToggleDisallowSafeBoot: (Boolean) -> Unit,
    onToggleDisallowFactoryReset: (Boolean) -> Unit,
    onOpenDeviceOwnerGuide: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRunDiagnostics: () -> Unit,
    onTestAuthNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOwner = state.snapshot.isDeviceOwnerActive

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = PowerLockColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.settings_auth_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = PowerLockColors.ElectricBlue
                )
            }
        }

        // Core Protection Controls
        item {
            SectionHeader(title = stringResource(R.string.section_core_protection))
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SettingToggleRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.setting_auto_boot_title),
                    subtitle = stringResource(R.string.setting_auto_boot_desc),
                    checked = state.settings.autoStartOnBoot,
                    onCheckedChange = onToggleAutoStart
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SettingToggleRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = stringResource(R.string.setting_notify_disable_title),
                    subtitle = stringResource(R.string.setting_notify_disable_desc),
                    checked = state.settings.notifyOnDisable,
                    onCheckedChange = onToggleNotifyOnDisable
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SettingToggleRow(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.setting_lock_failed_title),
                    subtitle = if (state.snapshot.isDeviceAdminActive) {
                        stringResource(R.string.setting_lock_failed_desc_active)
                    } else {
                        stringResource(R.string.setting_lock_failed_desc_admin_needed)
                    },
                    checked = state.settings.lockOnFailedAuth,
                    enabled = state.snapshot.isDeviceAdminActive,
                    onCheckedChange = onToggleLockOnFailedAuth
                )
                if (state.snapshot.isDeviceAdminActive) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.setting_threshold_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = PowerLockColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 7).forEach { threshold ->
                            val selected = state.settings.failedAuthThreshold == threshold
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectThreshold(threshold) },
                                label = { Text("$threshold") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PowerLockColors.ElectricBlue.copy(alpha = 0.22f),
                                    selectedLabelColor = PowerLockColors.ElectricBlue,
                                    labelColor = PowerLockColors.TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Intruder Detection AI Section
        item {
            SectionHeader(
                title = stringResource(R.string.section_intruder_ai),
                subtitle = stringResource(R.string.section_intruder_ai_sub)
            )
        }

        item {
            GlassCard(
                borderColor = PowerLockColors.ElectricBlue.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                SettingToggleRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.setting_intruder_ai_title),
                    subtitle = stringResource(R.string.setting_intruder_ai_desc),
                    checked = state.settings.intruderDetectionEnabled,
                    onCheckedChange = onToggleIntruderDetection
                )
                Spacer(modifier = Modifier.height(12.dp))
                SettingToggleRow(
                    icon = Icons.Rounded.CameraAlt,
                    title = stringResource(R.string.setting_capture_photo_title),
                    subtitle = if (state.snapshot.isCameraPermissionGranted) {
                        stringResource(R.string.setting_capture_photo_desc)
                    } else {
                        stringResource(R.string.setting_capture_photo_desc_no_perm)
                    },
                    checked = state.settings.captureOnFailedAttempt,
                    enabled = state.settings.intruderDetectionEnabled,
                    onCheckedChange = onToggleCaptureOnFailed
                )
                Spacer(modifier = Modifier.height(12.dp))
                SettingToggleRow(
                    icon = Icons.Rounded.Warning,
                    title = stringResource(R.string.setting_alarm_three_title),
                    subtitle = stringResource(R.string.setting_alarm_three_desc),
                    checked = state.settings.alarmOnThreeAttempts,
                    enabled = state.settings.intruderDetectionEnabled,
                    onCheckedChange = onToggleAlarmOnThree
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onSetupGuardPasscode,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = if (state.settings.hasGuardPasscode) {
                                stringResource(R.string.action_change_guard_passcode)
                            } else {
                                stringResource(R.string.action_set_guard_passcode)
                            },
                            color = PowerLockColors.ElectricBlue,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    if (state.settings.consecutiveFailedAttempts > 0) {
                        TextButton(
                            onClick = onResetFailedCounter,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_reset_counter),
                                color = PowerLockColors.WarningAmber,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        // Device Owner Hardening Policies
        item {
            SectionHeader(
                title = stringResource(R.string.section_device_owner),
                subtitle = stringResource(R.string.section_device_owner_sub)
            )
        }

        item {
            GlassCard(
                borderColor = if (isOwner) PowerLockColors.VerifiedMint.copy(alpha = 0.4f) else PowerLockColors.GlassBorderSubtle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = if (isOwner) PowerLockColors.VerifiedMint else PowerLockColors.WarningAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isOwner) {
                                stringResource(R.string.owner_status_active)
                            } else {
                                stringResource(R.string.owner_status_inactive)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = PowerLockColors.TextPrimary
                        )
                    }
                    StatusPill(
                        text = if (isOwner) stringResource(R.string.status_enabled) else stringResource(R.string.status_locked),
                        color = if (isOwner) PowerLockColors.VerifiedMint else PowerLockColors.WarningAmber
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                SettingToggleRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.setting_disallow_safe_boot_title),
                    subtitle = stringResource(R.string.setting_disallow_safe_boot_desc),
                    checked = state.snapshot.isSafeBootBlockedByPolicy || state.settings.disallowSafeBoot,
                    enabled = isOwner,
                    onCheckedChange = onToggleDisallowSafeBoot
                )

                Spacer(modifier = Modifier.height(12.dp))

                SettingToggleRow(
                    icon = Icons.Rounded.RestartAlt,
                    title = stringResource(R.string.setting_disallow_factory_reset_title),
                    subtitle = stringResource(R.string.setting_disallow_factory_reset_desc),
                    checked = state.snapshot.isFactoryResetBlockedByPolicy || state.settings.disallowFactoryReset,
                    enabled = isOwner,
                    onCheckedChange = onToggleDisallowFactoryReset
                )

                if (!isOwner) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onOpenDeviceOwnerGuide,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_how_to_enable_owner),
                            color = PowerLockColors.ElectricBlue,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Language Selection (Arabic RTL / English / System)
        item {
            SectionHeader(title = stringResource(R.string.section_language))
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = PowerLockColors.ElectricBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.setting_language_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = PowerLockColors.TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        AppLanguage.ARABIC to stringResource(R.string.lang_arabic),
                        AppLanguage.ENGLISH to stringResource(R.string.lang_english),
                        AppLanguage.SYSTEM to stringResource(R.string.lang_system)
                    ).forEach { (lang, label) ->
                        val selected = state.settings.appLanguage == lang
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectLanguage(lang) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PowerLockColors.ElectricBlue.copy(alpha = 0.22f),
                                selectedLabelColor = PowerLockColors.ElectricBlue,
                                labelColor = PowerLockColors.TextSecondary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Testing & Verification Buttons
        item {
            SectionHeader(title = stringResource(R.string.section_testing))
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CyberPrimaryButton(
                    text = stringResource(R.string.action_test_protection),
                    icon = Icons.Rounded.Radar,
                    onClick = onRunDiagnostics,
                    accentColor = PowerLockColors.ElectricBlue,
                    modifier = Modifier.fillMaxWidth()
                )
                CyberPrimaryButton(
                    text = stringResource(R.string.action_test_auth_now),
                    icon = Icons.Rounded.Fingerprint,
                    onClick = onTestAuthNow,
                    accentColor = PowerLockColors.VerifiedMint,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled && checked) PowerLockColors.ElectricBlue else PowerLockColors.TextMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) PowerLockColors.TextPrimary else PowerLockColors.TextMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = PowerLockColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PowerLockColors.Obsidian,
                checkedTrackColor = PowerLockColors.ElectricBlue,
                uncheckedThumbColor = PowerLockColors.TextSecondary,
                uncheckedTrackColor = PowerLockColors.SlateSurface
            )
        )
    }
}
