package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.ApprovalStatus
import com.example.data.model.CommDraft
import com.example.data.model.MeetingStatus
import com.example.data.model.ResearchEntry
import com.example.data.model.UltronMeeting
import com.example.data.model.UltronTask
import com.example.data.model.UserProfile
import com.example.ui.components.HudPanelCard
import com.example.ui.components.LanguageSelectorBar
import com.example.ui.components.ModuleHeaderWithTeach
import com.example.ui.components.UltronAvatarOrb
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanCore
import com.example.ui.theme.DeepHudNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeuralViolet
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.AiStreamState
import com.example.ui.viewmodel.UiState

@Composable
fun CommandDashboardScreen(
    profileState: UiState<UserProfile?>,
    tasksState: UiState<List<UltronTask>>,
    meetingsState: UiState<List<UltronMeeting>>,
    researchState: UiState<List<ResearchEntry>>,
    commsState: UiState<List<CommDraft>>,
    briefingState: AiStreamState,
    greetingText: String,
    onLanguageSelected: (AppLanguage) -> Unit,
    onGenerateBriefing: () -> Unit,
    onSpeakText: (String) -> Unit,
    onTeachModule: (String, String) -> Unit,
    onOpenResearch: () -> Unit,
    onOpenOperations: (Int) -> Unit,
    onOpenVoiceChat: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val meetings = (meetingsState as? UiState.Success)?.data.orEmpty()
    val research = (researchState as? UiState.Success)?.data.orEmpty()
    val comms = (commsState as? UiState.Success)?.data.orEmpty()

    val openTasksCount = tasks.count { !it.completed }
    val scheduledMeetingsCount = meetings.count { it.meetingStatus() == MeetingStatus.SCHEDULED }
    val pendingApprovalsCount = comms.count { it.commApproval() == ApprovalStatus.PENDING_APPROVAL }
    val currentLanguage = profile?.appLanguage() ?: AppLanguage.EN

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Hero Holographic Command Header
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = DeepHudNavy,
                    border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_hud_banner),
                            contentDescription = "Holographic command background",
                            contentScale = ContentScale.Crop,
                            alpha = 0.28f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(VoidNavy.copy(alpha = 0.35f), DeepHudNavy.copy(alpha = 0.92f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "SYS.CORE // ONLINE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanCore
                                    )
                                    Text(
                                        text = "ULTRON AI COMMAND",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = TextPrimary
                                    )
                                }
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("open_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "System settings",
                                        tint = CyanCore
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                UltronAvatarOrb(
                                    size = 96.dp,
                                    isActive = briefingState is AiStreamState.Loading || briefingState is AiStreamState.Streaming
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = greetingText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            onClick = { onSpeakText(greetingText) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = CyanCore.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.4f)),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("speak_greeting_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = "Speak greeting",
                                                    tint = CyanCore,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Brief Me", style = MaterialTheme.typography.labelMedium, color = CyanBright)
                                            }
                                        }
                                        Surface(
                                            onClick = onOpenVoiceChat,
                                            shape = RoundedCornerShape(10.dp),
                                            color = ElectricBlue.copy(alpha = 0.25f),
                                            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("hero_voice_command_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Mic,
                                                    contentDescription = "Voice command",
                                                    tint = TextPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Voice AI", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                LanguageSelectorBar(
                    selected = currentLanguage,
                    onSelect = onLanguageSelected
                )
            }

            item {
                // AI Daily Executive Briefing Panel
                HudPanelCard(accentColor = CyanCore) {
                    ModuleHeaderWithTeach(
                        code = "AI BRIEF",
                        title = "Daily Priority Briefing",
                        testTagPrefix = "briefing",
                        onTeachClick = {
                            onTeachModule(
                                "Daily Priority Briefing",
                                "Synthesizes the user's open tasks, scheduled Google Meet discussions, saved research projects, and pending communication drafts using Firebase AI Logic in English, Hindi, or Odia."
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val savedBriefing = profile?.dailyBriefing
                    when (briefingState) {
                        is AiStreamState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = CyanCore, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Analyzing research, comms, and schedule...", color = TextSecondary)
                            }
                        }
                        is AiStreamState.Streaming -> {
                            Text(
                                text = briefingState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                        is AiStreamState.Success -> {
                            Text(
                                text = briefingState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                        is AiStreamState.Error -> {
                            Text(
                                text = briefingState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusDanger
                            )
                        }
                        AiStreamState.Idle -> {
                            if (!savedBriefing.isNullOrBlank()) {
                                Text(
                                    text = savedBriefing,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            } else {
                                Text(
                                    text = "Tap Analyze Priorities to let Ultron AI synthesize your Research, Social Updates, and Meetings into an actionable briefing.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onGenerateBriefing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanCore,
                            contentColor = VoidNavy
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("generate_briefing_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.refresh_briefing))
                    }
                }
            }

            // Section 01: Personal Research & Knowledge
            item {
                HudPanelCard(
                    accentColor = CyanCore,
                    onClick = onOpenResearch
                ) {
                    ModuleHeaderWithTeach(
                        code = "01",
                        title = "Personal Research & Knowledge",
                        testTagPrefix = "sec01",
                        onTeachClick = {
                            onTeachModule(
                                "01 · Personal Research & Knowledge",
                                "Multidisciplinary learning lab covering Science, History, Philosophy, Politics, Psychology, AI, Future Innovation prototypes, and Multimodal image analysis."
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${research.size} saved research notes · ${research.count { it.pinned }} pinned focus areas",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanBright
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = research.firstOrNull()?.let { "Latest: ${it.title} (${it.researchDomain().label})" }
                            ?: "Explore AI theories, philosophy, science discoveries, and future prototypes with Gemini mentorship.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionActionLink("Open Research & Innovation Lab")
                }
            }

            // Section 02: Social Media & Digital Updates
            item {
                HudPanelCard(
                    accentColor = ElectricBlue,
                    onClick = { onOpenOperations(2) }
                ) {
                    ModuleHeaderWithTeach(
                        code = "02",
                        title = "Social Media & Digital Updates",
                        testTagPrefix = "sec02",
                        accentColor = ElectricBlue,
                        onTeachClick = {
                            onTeachModule(
                                "02 · Social Media & Digital Updates",
                                "Drafts posts and updates for Instagram, YouTube, Facebook, and WhatsApp with AI assistance and enforces human approval before opening the target app."
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$pendingApprovalsCount drafts awaiting your approval · ${comms.size} total drafts",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (pendingApprovalsCount > 0) StatusWarning else CyanBright
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Generate platform-ready social posts, review content safely, and dispatch with one tap via official Android share flows.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionActionLink("Manage Social & Draft Queue")
                }
            }

            // Section 03: Communication, Schedule & Product Intelligence
            item {
                HudPanelCard(
                    accentColor = NeuralViolet,
                    onClick = { onOpenOperations(1) }
                ) {
                    ModuleHeaderWithTeach(
                        code = "03",
                        title = "Comms, Meet & Product Intel",
                        testTagPrefix = "sec03",
                        accentColor = NeuralViolet,
                        onTeachClick = {
                            onTeachModule(
                                "03 · Communication & Product Intelligence",
                                "Coordinates Google Meet agendas, personal tasks, email/call preparation drafts, and market/product intelligence comparisons with full user control."
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$openTasksCount active tasks · $scheduledMeetingsCount scheduled Google Meets",
                        style = MaterialTheme.typography.labelLarge,
                        color = StatusSuccess
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = meetings.firstOrNull()?.let { "Next Meet: ${it.title} (${it.scheduledLabel})" }
                            ?: "Schedule Google Meet reviews, organize emails/calls, and compare emerging tech products.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionActionLink("Open Tasks & Google Meet Hub")
                }
            }

            // Quick Actions Grid
            item {
                Text(
                    text = "QUICK COMMAND ACTIONS",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.CheckCircle,
                        label = "Tasks",
                        modifier = Modifier.weight(1f).testTag("quick_tasks"),
                        onClick = { onOpenOperations(0) }
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.VideoCall,
                        label = "Meet",
                        modifier = Modifier.weight(1f).testTag("quick_meet"),
                        onClick = { onOpenOperations(1) }
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Science,
                        label = "Lab",
                        modifier = Modifier.weight(1f).testTag("quick_lab"),
                        onClick = onOpenResearch
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Forum,
                        label = "Ask AI",
                        modifier = Modifier.weight(1f).testTag("quick_chat"),
                        onClick = onOpenVoiceChat
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SectionActionLink(label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = CyanCore
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = CyanCore,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = DeepHudNavy,
        border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.35f)),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = CyanCore, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        }
    }
}
