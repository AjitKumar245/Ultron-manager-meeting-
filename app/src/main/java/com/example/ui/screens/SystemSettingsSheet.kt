package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.UserProfile
import com.example.ui.components.LanguageSelectorBar
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanCore
import com.example.ui.theme.DeepHudNavy
import com.example.ui.theme.ElevatedHudBlue
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemSettingsSheet(
    profile: UserProfile?,
    userEmail: String?,
    onDismiss: () -> Unit,
    onUpdateName: (String) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onUpdatePitch: (Double) -> Unit,
    onTestVoice: () -> Unit,
    onSignOut: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nameInput by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "Associate") }
    var pitchSlider by remember(profile?.voicePitch) { mutableFloatStateOf((profile?.voicePitch ?: 0.85).toFloat()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepHudNavy,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ULTRON SYSTEM & SECURITY", style = MaterialTheme.typography.titleLarge, color = CyanBright)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close settings", tint = TextSecondary)
                }
            }

            if (!userEmail.isNullOrBlank()) {
                Text(
                    text = "Authenticated Google Account: $userEmail",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanCore
                )
            }

            // Associate Name
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Associate Title / Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.weight(1f).testTag("settings_name_input")
                )
                Button(
                    onClick = { onUpdateName(nameInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanCore, contentColor = VoidNavy),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("settings_save_name_button")
                ) {
                    Text("Save")
                }
            }

            // Language
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SYSTEM LANGUAGE", style = MaterialTheme.typography.labelLarge, color = CyanCore)
                LanguageSelectorBar(
                    selected = profile?.appLanguage() ?: AppLanguage.EN,
                    onSelect = onSelectLanguage
                )
            }

            // Biometric Security
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ElevatedHudBlue,
                border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = CyanCore)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Biometric App Lock", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Require fingerprint, face, or device PIN on launch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = profile?.biometricLockEnabled ?: false,
                        onCheckedChange = onToggleBiometric,
                        colors = SwitchDefaults.colors(checkedThumbColor = VoidNavy, checkedTrackColor = CyanCore),
                        modifier = Modifier.testTag("settings_biometric_switch")
                    )
                }
            }

            // Voice Matrix
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ElevatedHudBlue,
                border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = CyanCore)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Voice Matrix Auto-Speak", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Speak AI briefings and replies automatically.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = profile?.voiceAutoSpeak ?: true,
                            onCheckedChange = onToggleAutoSpeak,
                            colors = SwitchDefaults.colors(checkedThumbColor = VoidNavy, checkedTrackColor = CyanCore)
                        )
                    }
                    Text(
                        text = "Resonant Voice Pitch: ${String.format("%.2f", pitchSlider)}x",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanBright
                    )
                    Slider(
                        value = pitchSlider,
                        onValueChange = { pitchSlider = it },
                        onValueChangeFinished = { onUpdatePitch(pitchSlider.toDouble()) },
                        valueRange = 0.6f..1.25f,
                        colors = SliderDefaults.colors(thumbColor = CyanCore, activeTrackColor = CyanCore)
                    )
                    OutlinedButton(
                        onClick = onTestVoice,
                        border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Text("Test Ultron Voice", color = CyanBright)
                    }
                }
            }

            // Zero-Trust Security Policy
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VoidNavy.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.25f))
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = CyanCore)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.zero_trust_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("settings_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = StatusDanger)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = StatusDanger)
            }
        }
    }
}
