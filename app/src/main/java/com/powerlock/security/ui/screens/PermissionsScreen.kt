package com.powerlock.security.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.powerlock.security.R
import com.powerlock.security.model.BiometricStatus
import com.powerlock.security.ui.components.GlassCard
import com.powerlock.security.ui.components.SectionHeader
import com.powerlock.security.ui.components.StatusPill
import com.powerlock.security.ui.theme.PowerLockColors
import com.powerlock.security.ui.util.biometricLabel
import com.powerlock.security.ui.viewmodel.PowerLockUiState

@Composable
fun PermissionsScreen(
    state: PowerLockUiState,
    onOpenSecuritySettings: () -> Unit,
    onOpenBiometricSettings: () -> Unit,
    onActivateDeviceAdmin: () -> Unit,
    onDeactivateDeviceAdmin: () -> Unit,
    onOpenDeviceOwnerGuide: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snap = state.snapshot

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.permissions_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = PowerLockColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.permissions_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = PowerLockColors.TextSecondary
                )
            }
        }

        // Honest Android OS Limitations Card
        item {
            GlassCard(
                borderColor = PowerLockColors.AlertRed.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.GppMaybe,
                        contentDescription = null,
                        tint = PowerLockColors.AlertRed,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.limits_card_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PowerLockColors.AlertRed
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.limits_card_point_1),
                            style = MaterialTheme.typography.bodySmall,
                            color = PowerLockColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.limits_card_point_2),
                            style = MaterialTheme.typography.bodySmall,
                            color = PowerLockColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.limits_card_point_3),
                            style = MaterialTheme.typography.bodySmall,
                            color = PowerLockColors.ElectricBlue
                        )
                    }
                }
            }
        }

        item { SectionHeader(title = stringResource(R.string.section_permissions_list)) }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.Lock,
                title = stringResource(R.string.perm_screen_lock_title),
                description = stringResource(R.string.perm_screen_lock_desc),
                granted = snap.isDeviceSecure,
                statusText = if (snap.isDeviceSecure) stringResource(R.string.status_granted) else stringResource(R.string.status_missing),
                actionText = if (snap.isDeviceSecure) null else stringResource(R.string.action_configure),
                onAction = onOpenSecuritySettings
            )
        }

        item {
            val bioReady = snap.biometricStatus == BiometricStatus.READY_STRONG ||
                snap.biometricStatus == BiometricStatus.READY_WEAK
            PermissionRowCard(
                icon = Icons.Rounded.Fingerprint,
                title = stringResource(R.string.perm_biometric_title),
                description = biometricLabel(snap.biometricStatus),
                granted = bioReady,
                statusText = if (bioReady) stringResource(R.string.status_ready) else stringResource(R.string.status_optional),
                actionText = if (snap.biometricStatus == BiometricStatus.NOT_ENROLLED) stringResource(R.string.action_configure) else null,
                onAction = onOpenBiometricSettings
            )
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.AdminPanelSettings,
                title = stringResource(R.string.perm_device_admin_title),
                description = stringResource(R.string.perm_device_admin_desc),
                granted = snap.isDeviceAdminActive,
                statusText = if (snap.isDeviceAdminActive) stringResource(R.string.status_active) else stringResource(R.string.status_inactive),
                actionText = if (snap.isDeviceAdminActive) {
                    stringResource(R.string.action_revoke_with_auth)
                } else {
                    stringResource(R.string.action_activate)
                },
                onAction = if (snap.isDeviceAdminActive) onDeactivateDeviceAdmin else onActivateDeviceAdmin
            )
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.Security,
                title = stringResource(R.string.perm_device_owner_title),
                description = stringResource(R.string.perm_device_owner_desc),
                granted = snap.isDeviceOwnerActive,
                statusText = if (snap.isDeviceOwnerActive) stringResource(R.string.status_active) else stringResource(R.string.status_standard_mode),
                actionText = stringResource(R.string.action_view_setup_guide),
                onAction = onOpenDeviceOwnerGuide
            )
        }

        item {
            val notifOk = snap.areNotificationsEnabled && snap.isNotificationPermissionGranted
            PermissionRowCard(
                icon = Icons.Rounded.Notifications,
                title = stringResource(R.string.perm_notifications_title),
                description = stringResource(R.string.perm_notifications_desc),
                granted = notifOk,
                statusText = if (notifOk) stringResource(R.string.status_granted) else stringResource(R.string.status_missing),
                actionText = if (notifOk) null else stringResource(R.string.action_grant),
                onAction = onRequestNotifications
            )
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.CameraAlt,
                title = stringResource(R.string.perm_camera_title),
                description = if (snap.hasFrontCamera) {
                    stringResource(R.string.perm_camera_desc)
                } else {
                    stringResource(R.string.perm_camera_no_hw)
                },
                granted = snap.isCameraPermissionGranted,
                statusText = when {
                    !snap.hasFrontCamera -> stringResource(R.string.status_optional)
                    snap.isCameraPermissionGranted -> stringResource(R.string.status_granted)
                    else -> stringResource(R.string.status_missing)
                },
                actionText = if (snap.hasFrontCamera && !snap.isCameraPermissionGranted) {
                    stringResource(R.string.action_grant)
                } else {
                    null
                },
                onAction = onRequestCamera
            )
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.BatterySaver,
                title = stringResource(R.string.perm_battery_title),
                description = stringResource(R.string.perm_battery_desc),
                granted = snap.isIgnoringBatteryOptimizations,
                statusText = if (snap.isIgnoringBatteryOptimizations) stringResource(R.string.status_exempt) else stringResource(R.string.status_restricted),
                actionText = if (snap.isIgnoringBatteryOptimizations) null else stringResource(R.string.action_allow),
                onAction = onRequestBatteryExemption
            )
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.Shield,
                title = stringResource(R.string.perm_service_title),
                description = stringResource(R.string.perm_service_desc),
                granted = snap.isGuardServiceRunning,
                statusText = if (snap.isGuardServiceRunning) stringResource(R.string.status_running) else stringResource(R.string.status_stopped),
                actionText = null,
                onAction = {}
            )
        }

        // Unsupported Features & POCO X8 Pro / HyperOS Note
        item {
            GlassCard(
                borderColor = PowerLockColors.WarningAmber.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.unsupported_features_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PowerLockColors.WarningAmber
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.unsupported_features_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = PowerLockColors.TextSecondary
                )
            }
        }

        // Device & OS Capabilities Matrix
        item { SectionHeader(title = stringResource(R.string.section_device_capabilities)) }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = PowerLockColors.ElectricBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${snap.manufacturer} ${snap.model}",
                        style = MaterialTheme.typography.titleSmall,
                        color = PowerLockColors.TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                CapabilityRow(
                    label = stringResource(R.string.cap_android_version),
                    value = "Android ${snap.androidRelease} (API ${snap.sdkInt})"
                )
                CapabilityRow(
                    label = stringResource(R.string.cap_security_patch),
                    value = snap.securityPatch
                )
                CapabilityRow(
                    label = stringResource(R.string.cap_direct_boot),
                    value = if (snap.isDirectBootStorageActive) stringResource(R.string.status_active) else stringResource(R.string.status_inactive),
                    valueColor = if (snap.isDirectBootStorageActive) PowerLockColors.VerifiedMint else PowerLockColors.WarningAmber
                )
                CapabilityRow(
                    label = stringResource(R.string.cap_biometric_api30),
                    value = if (snap.supportsStrongBiometricWithCredential) "BIOMETRIC_STRONG | CREDENTIAL" else "API 29 Fallback Mode"
                )
                CapabilityRow(
                    label = stringResource(R.string.cap_per_app_locale),
                    value = if (snap.supportsPerAppLocales) "Native (Android 13+)" else "AppCompat"
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun PermissionRowCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    statusText: String,
    actionText: String?,
    onAction: () -> Unit
) {
    val color = if (granted) PowerLockColors.VerifiedMint else PowerLockColors.WarningAmber
    GlassCard(
        borderColor = color.copy(alpha = 0.3f),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = PowerLockColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(text = statusText, color = color)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = PowerLockColors.TextSecondary
                )
                if (!actionText.isNullOrBlank()) {
                    TextButton(
                        onClick = onAction,
                        contentPadding = PaddingValues(top = 6.dp, bottom = 0.dp)
                    ) {
                        Text(
                            text = actionText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = PowerLockColors.ElectricBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CapabilityRow(
    label: String,
    value: String,
    valueColor: Color = PowerLockColors.TextPrimary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = PowerLockColors.TextSecondary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}
