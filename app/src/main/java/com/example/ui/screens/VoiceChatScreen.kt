package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.ui.components.IntentHelper
import com.example.ui.components.ModuleHeaderWithTeach
import com.example.ui.components.UltronAvatarOrb
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanCore
import com.example.ui.theme.DeepHudNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.voice.UltronVoiceController

@Composable
fun VoiceChatScreen(
    messages: List<ChatMessage>,
    isStreaming: Boolean,
    language: AppLanguage,
    voiceController: UltronVoiceController,
    onSendMessage: (String, Bitmap?) -> Unit,
    onSpeakText: (String) -> Unit,
    onTeachModule: (String, String) -> Unit
) {
    val context = LocalContext.current
    val isListening by voiceController.isListening.collectAsStateWithLifecycle()
    val isSpeaking by voiceController.isSpeaking.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var voiceError by remember { mutableStateOf<String?>(null) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedUri = uri
        pickedBitmap = uri?.let { IntentHelper.decodeSampledBitmap(context, it) }
    }

    val startVoiceCapture = remember(language) {
        {
            voiceError = null
            voiceController.startListening(
                language = language,
                onPartialResult = { partial -> inputText = partial },
                onFinalResult = { finalText ->
                    inputText = finalText
                    onSendMessage(finalText, pickedBitmap)
                    inputText = ""
                    pickedUri = null
                    pickedBitmap = null
                },
                onError = { err -> voiceError = err }
            )
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            voiceError = "Microphone permission is required for voice commands."
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            ModuleHeaderWithTeach(
                code = "CORE",
                title = "Ultron Voice & Neural Chat",
                testTagPrefix = "voice_chat",
                onTeachClick = {
                    onTeachModule(
                        "Ultron Voice & Neural Chat",
                        "Real-time streaming multi-turn conversation powered by Firebase AI Logic, supporting trilingual voice recognition (English, Hindi, Odia), resonant text-to-speech, and photo/document vision analysis."
                    )
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Central Holographic Voice Core Header
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DeepHudNavy,
                border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UltronAvatarOrb(
                        size = 64.dp,
                        isActive = isStreaming || isListening || isSpeaking
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isListening -> "LISTENING (${language.nativeLabel})..."
                                isStreaming -> "NEURAL SYNTHESIS ACTIVE..."
                                isSpeaking -> "ULTRON VOICE OUTPUT..."
                                else -> "ULTRON AI · READY (${language.code})"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanCore
                        )
                        Text(
                            text = "Ask for research guidance, daily planning, scientific explanations, or visual analysis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    if (isSpeaking) {
                        IconButton(
                            onClick = { voiceController.stopSpeaking() },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Stop speaking", tint = StatusDanger)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = DeepHudNavy.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("SYSTEM READY", style = MaterialTheme.typography.labelLarge, color = CyanBright)
                                Text(
                                    text = "Tap the microphone to speak in English, Hindi, or Odia, or type a command below.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (msg.isUser) ElectricBlue.copy(alpha = 0.28f) else DeepHudNavy,
                                border = BorderStroke(
                                    1.dp,
                                    if (msg.isUser) ElectricBlue.copy(alpha = 0.6f) else CyanCore.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.widthIn(max = 520.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    if (msg.isStreaming && msg.text.isBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(color = CyanCore, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Thinking...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                    } else {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary
                                        )
                                    }
                                    if (!msg.isUser && !msg.isStreaming && msg.text.isNotBlank()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            IconButton(
                                                onClick = { onSpeakText(msg.text) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = "Speak reply",
                                                    tint = CyanCore,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!voiceError.isNullOrBlank()) {
                Text(
                    text = voiceError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusDanger,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            if (pickedBitmap != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Image(
                        bitmap = pickedBitmap!!.asImageBitmap(),
                        contentDescription = "Attached image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Text("Image attached for Gemini Vision", style = MaterialTheme.typography.labelMedium, color = CyanBright)
                    IconButton(onClick = { pickedUri = null; pickedBitmap = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", tint = TextSecondary)
                    }
                }
            }

            // Bottom Voice + Text Input Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("chat_attach_photo_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Attach photo", tint = CyanCore)
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Command Ultron AI...") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )

                Surface(
                    onClick = {
                        if (isListening) {
                            voiceController.stopListening()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                startVoiceCapture()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isListening) StatusDanger.copy(alpha = 0.25f) else DeepHudNavy,
                    border = BorderStroke(1.dp, if (isListening) StatusDanger else CyanCore),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = "Voice input",
                            tint = if (isListening) StatusDanger else CyanCore
                        )
                    }
                }

                Surface(
                    onClick = {
                        if (inputText.isNotBlank() && !isStreaming) {
                            onSendMessage(inputText, pickedBitmap)
                            inputText = ""
                            pickedUri = null
                            pickedBitmap = null
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = CyanCore,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = VoidNavy
                        )
                    }
                }
            }
        }
    }
}
