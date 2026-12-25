package com.powerlock.security.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.powerlock.security.R
import com.powerlock.security.model.DiagnosticCheck
import com.powerlock.security.model.DiagnosticStatus
import com.powerlock.security.model.FixAction
import com.powerlock.security.ui.theme.PowerLockColors
import com.powerlock.security.ui.util.diagString

@Composable
fun DiagnosticsDialog(
    score: Int,
    tierText: String,
    checks: List<DiagnosticCheck>,
    onFixAction: (FixAction) -> Unit,
    onDismiss: () -> Unit
) {
    val passed = checks.count { it.status == DiagnosticStatus.PASS }
    val warnings = checks.count { it.status == DiagnosticStatus.WARNING }
    val failed = checks.count { it.status == DiagnosticStatus.FAIL }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(24.dp),
            color = PowerLockColors.DeepNavy,
            border = BorderStroke(1.dp, PowerLockColors.GlassBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = PowerLockColors.ElectricBlue,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.diag_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = PowerLockColors.TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.diag_summary, score, tierText),
                            style = MaterialTheme.typography.bodySmall,
                            color = PowerLockColors.ElectricBlue
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        text = stringResource(R.string.diag_count_pass, passed),
                        color = PowerLockColors.VerifiedMint,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(
                        text = stringResource(R.string.diag_count_warn, warnings),
                        color = PowerLockColors.WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(
                        text = stringResource(R.string.diag_count_fail, failed),
                        color = PowerLockColors.AlertRed,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(checks, key = { it.id }) { check ->
                        val (icon, color) = when (check.status) {
                            DiagnosticStatus.PASS -> Icons.Rounded.CheckCircle to PowerLockColors.VerifiedMint
                            DiagnosticStatus.WARNING -> Icons.Rounded.Warning to PowerLockColors.WarningAmber
                            DiagnosticStatus.FAIL -> Icons.Rounded.Cancel to PowerLockColors.AlertRed
                            DiagnosticStatus.UNSUPPORTED -> Icons.Rounded.Info to PowerLockColors.ElectricBlue
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = color.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = diagString(check.titleResKey),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PowerLockColors.TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = diagString(check.detailResKey),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PowerLockColors.TextSecondary
                                )
                                if (check.fixAction != FixAction.NONE) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    TextButton(
                                        onClick = { onFixAction(check.fixAction) },
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_fix_now),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = PowerLockColors.ElectricBlue
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                CyberPrimaryButton(
                    text = stringResource(R.string.action_close),
                    icon = Icons.Rounded.CheckCircle,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun DeviceOwnerGuideDialog(
    adbCommand: String,
    isAlreadyOwner: Boolean,
    onCopied: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = PowerLockColors.DeepNavy,
            border = BorderStroke(1.dp, PowerLockColors.GlassBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.owner_guide_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = PowerLockColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isAlreadyOwner) {
                        stringResource(R.string.owner_guide_active_body)
                    } else {
                        stringResource(R.string.owner_guide_body)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = PowerLockColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF060B15),
                    border = BorderStroke(1.dp, PowerLockColors.ElectricBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = adbCommand,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            color = PowerLockColors.ElectricBlue
                        ),
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.owner_guide_limit_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = PowerLockColors.WarningAmber
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyberPrimaryButton(
                        text = stringResource(R.string.action_copy_command),
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            clipboard.setText(AnnotatedString(adbCommand))
                            onCopied()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(54.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_close),
                            color = PowerLockColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}
