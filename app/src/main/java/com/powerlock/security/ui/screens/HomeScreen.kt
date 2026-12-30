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
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.powerlock.security.R
import com.powerlock.security.ui.components.CyberDangerOutlineButton
import com.powerlock.security.ui.components.CyberPrimaryButton
import com.powerlock.security.ui.components.GlassCard
import com.powerlock.security.ui.components.PowerLockLogo
import com.powerlock.security.ui.components.ProtectionGauge
import com.powerlock.security.ui.components.StatusPill
import com.powerlock.security.ui.theme.PowerLockColors
import com.powerlock.security.ui.util.authMethodLabel
import com.powerlock.security.ui.util.formatTimestamp
import com.powerlock.security.ui.util.protectionAccentColor
import com.powerlock.security.ui.util.tierLabel
import com.powerlock.security.ui.viewmodel.PowerLockUiState

@Composable
fun HomeScreen(
    state: PowerLockUiState,
    onEnableProtection: () -> Unit,
    onDisableProtection: () -> Unit,
    onOpenGuardScreen: () -> Unit,
    onEmergencyLock: () -> Unit,
    onRunDiagnostics: () -> Unit,
    onOpenPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isProtected = state.settings.isProtectionEnabled
    val accentColor = protectionAccentColor(isProtected, state.score.tier)
    val currentTierText = tierLabel(state.score.tier)
    val riskColor = com.powerlock.security.ui.util.riskLevelColor(state.riskLevel)
    val riskText = com.powerlock.security.ui.util.riskLevelLabel(state.riskLevel)
    val statusText = if (isProtected) {
        stringResource(R.string.status_protected)
    } else {
        stringResource(R.string.status_unprotected)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header with PowerLock Logo
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PowerLockLogo(size = 44.dp, accentColor = accentColor)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_brand_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = PowerLockColors.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.app_brand_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = PowerLockColors.TextSecondary
                    )
                }
                StatusPill(
                    text = if (state.snapshot.isDeviceOwnerActive) {
                        stringResource(R.string.mode_owner_badge)
                    } else if (state.snapshot.isDeviceAdminActive) {
                        stringResource(R.string.mode_admin_badge)
                    } else {
                        stringResource(R.string.mode_standard_badge)
                    },
                    color = if (state.snapshot.isDeviceOwnerActive) {
                        PowerLockColors.VerifiedMint
                    } else if (state.snapshot.isDeviceAdminActive) {
                        PowerLockColors.ElectricBlue
                    } else {
                        PowerLockColors.WarningAmber
                    }
                )
            }
        }

        // Risk Level & Failed-Attempts Counter Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusPill(
                    text = stringResource(R.string.risk_badge_format, riskText),
                    color = riskColor,
                    modifier = Modifier.weight(1f)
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
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Large Circular Protection Status Gauge
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ProtectionGauge(
                    score = state.score.score,
                    isProtected = isProtected,
                    statusLabel = statusText,
                    tierLabel = currentTierText,
                    accentColor = accentColor
                )
            }
        }

        // Primary Enable / Disable Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CyberPrimaryButton(
                    text = stringResource(R.string.action_enable_protection),
                    icon = Icons.Rounded.GppGood,
                    onClick = onEnableProtection,
                    enabled = !isProtected,
                    accentColor = PowerLockColors.ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
                CyberDangerOutlineButton(
                    text = stringResource(R.string.action_disable_protection),
                    icon = Icons.Rounded.GppBad,
                    onClick = onDisableProtection,
                    enabled = isProtected,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Open Active Guard Lock Screen (Intruder Detection AI session)
        item {
            CyberPrimaryButton(
                text = stringResource(R.string.action_open_guard_lock),
                icon = Icons.Rounded.Lock,
                onClick = onOpenGuardScreen,
                accentColor = PowerLockColors.VerifiedMint,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Failed Attempts Alert Banner (only shown when > 0)
        if (state.settings.consecutiveFailedAttempts > 0) {
            item {
                GlassCard(
                    borderColor = PowerLockColors.AlertRed,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.GppBad,
                            contentDescription = null,
                            tint = PowerLockColors.AlertRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(
                                R.string.home_failed_attempts_banner,
                                state.settings.consecutiveFailedAttempts
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = PowerLockColors.AlertRed
                        )
                    }
                }
            }
        }

        // Device Status & Protection Level Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InfoMetricCard(
                    title = stringResource(R.string.card_device_status),
                    value = if (state.snapshot.isDeviceSecure) {
                        stringResource(R.string.device_secured)
                    } else {
                        stringResource(R.string.device_lock_missing)
                    },
                    subtitle = "${state.snapshot.manufacturer} ${state.snapshot.model} • Android ${state.snapshot.androidRelease}",
                    icon = Icons.Rounded.PhoneAndroid,
                    accentColor = if (state.snapshot.isDeviceSecure) PowerLockColors.VerifiedMint else PowerLockColors.AlertRed,
                    modifier = Modifier.weight(1f)
                )
                InfoMetricCard(
                    title = stringResource(R.string.card_protection_level),
                    value = "$currentTierText (${state.score.score}%)",
                    subtitle = stringResource(
                        R.string.controls_active_ratio,
                        state.score.activeControlsCount,
                        state.score.totalControlsCount
                    ),
                    icon = Icons.Rounded.VerifiedUser,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Last Verification Card
        item {
            val lastTs = state.settings.lastVerificationTimestamp
            val hasVerified = lastTs > 0L
            GlassCard(
                borderColor = if (hasVerified) PowerLockColors.GlassBorder else PowerLockColors.GlassBorderSubtle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = if (hasVerified) PowerLockColors.ElectricBlue else PowerLockColors.TextMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.card_last_verification),
                            style = MaterialTheme.typography.labelMedium,
                            color = PowerLockColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (hasVerified) formatTimestamp(lastTs) else stringResource(R.string.status_never),
                            style = MaterialTheme.typography.titleMedium,
                            color = PowerLockColors.TextPrimary
                        )
                        Text(
                            text = if (hasVerified) {
                                authMethodLabel(state.settings.lastVerificationMethod)
                            } else {
                                stringResource(R.string.last_verification_hint)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = PowerLockColors.TextMuted
                        )
                    }
                }
            }
        }

        // Real Quick Actions: Emergency Lock + Protection Test
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    borderColor = PowerLockColors.ElectricBlue.copy(alpha = 0.4f),
                    onClick = onEmergencyLock,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (state.snapshot.isDeviceAdminActive) Icons.Rounded.Lock else Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = PowerLockColors.ElectricBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (state.snapshot.isDeviceAdminActive) {
                                    stringResource(R.string.action_emergency_lock)
                                } else {
                                    stringResource(R.string.action_activate_admin_short)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = PowerLockColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.action_official_api_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = PowerLockColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                GlassCard(
                    borderColor = PowerLockColors.VerifiedMint.copy(alpha = 0.4f),
                    onClick = onRunDiagnostics,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Radar,
                            contentDescription = null,
                            tint = PowerLockColors.VerifiedMint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.action_test_protection),
                                style = MaterialTheme.typography.labelLarge,
                                color = PowerLockColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.action_live_audit_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = PowerLockColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Honest Android OS Capability Transparency Card
        item {
            GlassCard(
                borderColor = PowerLockColors.WarningAmber.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = PowerLockColors.WarningAmber,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.home_os_notice_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = PowerLockColors.WarningAmber
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.home_os_notice_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = PowerLockColors.TextSecondary
                        )
                        TextButton(
                            onClick = onOpenPermissions,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_view_limits_and_permissions),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = PowerLockColors.ElectricBlue
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun InfoMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        borderColor = accentColor.copy(alpha = 0.35f),
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = PowerLockColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = PowerLockColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = PowerLockColors.TextMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
