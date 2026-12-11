package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.data.model.ResearchDomain
import com.example.data.model.ResearchEntry
import com.example.ui.components.HudPanelCard
import com.example.ui.components.IntentHelper
import com.example.ui.components.ModuleHeaderWithTeach
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanCore
import com.example.ui.theme.DeepHudNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.AiStreamState
import com.example.ui.viewmodel.UiState

@Composable
fun ResearchLabScreen(
    researchState: UiState<List<ResearchEntry>>,
    researchAiState: AiStreamState,
    onAnalyze: (String, ResearchDomain, String, Bitmap?) -> Unit,
    onSaveResearch: (String, ResearchDomain, String, String) -> Unit,
    onTogglePin: (ResearchEntry) -> Unit,
    onDeleteResearch: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onTeachModule: (String, String) -> Unit
) {
    val context = LocalContext.current
    var topicInput by remember { mutableStateOf("") }
    var selectedDomain by remember { mutableStateOf(ResearchDomain.AI_TECH) }
    var selectedMode by remember { mutableStateOf("MENTOR") }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedImageUri = uri
        pickedBitmap = uri?.let { IntentHelper.decodeSampledBitmap(context, it) }
    }

    val entries = (researchState as? UiState.Success)?.data.orEmpty()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                HudPanelCard {
                    ModuleHeaderWithTeach(
                        code = "LAB 01",
                        title = "Research & Innovation Lab",
                        testTagPrefix = "research_lab",
                        onTeachClick = {
                            onTeachModule(
                                "Research & Innovation Lab",
                                "Interactive teacher and prototype architect for Science, History, Philosophy, Politics, Psychology, AI, Future Robotics/3D Innovation, and Product/Market Intelligence, including multimodal photo analysis."
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Mode Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val modes = listOf(
                            "MENTOR" to "Theory Teacher",
                            "INNOVATION" to "Innovation Lab",
                            "MARKET" to "Market Intel"
                        )
                        modes.forEach { (modeKey, modeLabel) ->
                            val active = selectedMode == modeKey
                            FilterChip(
                                selected = active,
                                onClick = { selectedMode = modeKey },
                                label = { Text(modeLabel, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanCore.copy(alpha = 0.22f),
                                    selectedLabelColor = CyanBright
                                ),
                                modifier = Modifier.testTag("research_mode_${modeKey.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Domain Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ResearchDomain.entries.forEach { domain ->
                            FilterChip(
                                selected = selectedDomain == domain,
                                onClick = { selectedDomain = domain },
                                label = { Text(domain.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricBlue.copy(alpha = 0.28f),
                                    selectedLabelColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("research_domain_${domain.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = topicInput,
                        onValueChange = { topicInput = it },
                        label = { Text("Theory, invention idea, product, or question") },
                        placeholder = { Text("e.g. Quantum error correction or AI robotics prototype") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanCore,
                            unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("research_topic_input")
                    )

                    if (pickedBitmap != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                bitmap = pickedBitmap!!.asImageBitmap(),
                                contentDescription = "Selected diagram or product photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            IconButton(
                                onClick = {
                                    pickedImageUri = null
                                    pickedBitmap = null
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(50), color = VoidNavy.copy(alpha = 0.8f)) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove image",
                                        tint = TextPrimary,
                                        modifier = Modifier.padding(6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("research_attach_photo_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Attach photo", tint = CyanCore)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Visual", color = CyanBright)
                        }

                        Button(
                            onClick = { onAnalyze(topicInput, selectedDomain, selectedMode, pickedBitmap) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanCore,
                                contentColor = VoidNavy
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("research_analyze_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analyze with Ultron AI")
                        }
                    }
                }
            }

            if (researchAiState !is AiStreamState.Idle) {
                item {
                    HudPanelCard(accentColor = ElectricBlue) {
                        Text(
                            text = "ULTRON RESEARCH SYNTHESIS",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanCore
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        when (researchAiState) {
                            is AiStreamState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = CyanCore, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Synthesizing multidisciplinary analysis...", color = TextSecondary)
                                }
                            }
                            is AiStreamState.Streaming -> {
                                Text(researchAiState.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                            is AiStreamState.Success -> {
                                Text(researchAiState.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { onSpeakText(researchAiState.text) },
                                        border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.45f)),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak", tint = CyanCore)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Listen", color = CyanBright)
                                    }
                                    Button(
                                        onClick = {
                                            val title = topicInput.trim().ifBlank { selectedDomain.label }
                                            onSaveResearch(
                                                title,
                                                selectedDomain,
                                                researchAiState.text,
                                                "Review synthesis & test next hypothesis"
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = StatusSuccess,
                                            contentColor = VoidNavy
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("save_research_button")
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Save to Vault")
                                    }
                                }
                            }
                            is AiStreamState.Error -> {
                                Text(researchAiState.message, style = MaterialTheme.typography.bodySmall, color = StatusDanger)
                            }
                            AiStreamState.Idle -> Unit
                        }
                    }
                }
            }

            item {
                Text(
                    text = "RESEARCH VAULT (${entries.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextMuted
                )
            }

            if (researchState is UiState.Loading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CyanCore)
                    }
                }
            } else if (entries.isEmpty()) {
                item {
                    HudPanelCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Science, contentDescription = null, tint = CyanCore, modifier = Modifier.size(32.dp))
                            Text(
                                text = "Your Research Vault is ready. Ask Ultron AI about a scientific theory, innovation prototype, or market comparison and save it here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    HudPanelCard(accentColor = if (entry.pinned) CyanCore else ElectricBlue) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CyanCore.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = entry.researchDomain().label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanBright,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onTogglePin(entry) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = "Pin research",
                                        tint = if (entry.pinned) CyanCore else TextMuted
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteResearch(entry.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete research",
                                        tint = TextMuted
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(entry.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        if (entry.summary.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = entry.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 6
                            )
                        }
                    }
                }
            }
        }
    }
}
