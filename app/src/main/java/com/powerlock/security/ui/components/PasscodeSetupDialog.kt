package com.powerlock.security.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.powerlock.security.R
import com.powerlock.security.core.GuardPasscodeHasher
import com.powerlock.security.ui.theme.PowerLockColors

@Composable
fun PasscodeSetupDialog(
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = PowerLockColors.DeepNavy,
            border = BorderStroke(1.dp, PowerLockColors.GlassBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.passcode_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = PowerLockColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.passcode_dialog_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = PowerLockColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 8 && it.all(Char::isDigit)) {
                            pin = it
                            errorRes = null
                        }
                    },
                    label = { Text(stringResource(R.string.passcode_enter_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PowerLockColors.ElectricBlue,
                        unfocusedBorderColor = PowerLockColors.GlassBorderSubtle,
                        focusedTextColor = PowerLockColors.TextPrimary,
                        unfocusedTextColor = PowerLockColors.TextPrimary,
                        focusedLabelColor = PowerLockColors.ElectricBlue,
                        unfocusedLabelColor = PowerLockColors.TextSecondary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        if (it.length <= 8 && it.all(Char::isDigit)) {
                            confirmPin = it
                            errorRes = null
                        }
                    },
                    label = { Text(stringResource(R.string.passcode_confirm_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PowerLockColors.ElectricBlue,
                        unfocusedBorderColor = PowerLockColors.GlassBorderSubtle,
                        focusedTextColor = PowerLockColors.TextPrimary,
                        unfocusedTextColor = PowerLockColors.TextPrimary,
                        focusedLabelColor = PowerLockColors.ElectricBlue,
                        unfocusedLabelColor = PowerLockColors.TextSecondary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                errorRes?.let { resId ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(resId),
                        style = MaterialTheme.typography.bodySmall,
                        color = PowerLockColors.AlertRed
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyberPrimaryButton(
                        text = stringResource(R.string.action_save),
                        icon = Icons.Rounded.Lock,
                        onClick = {
                            when {
                                !GuardPasscodeHasher.isValidFormat(pin) -> {
                                    errorRes = R.string.passcode_error_format
                                }
                                pin != confirmPin -> {
                                    errorRes = R.string.passcode_error_mismatch
                                }
                                else -> onSave(pin)
                            }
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
