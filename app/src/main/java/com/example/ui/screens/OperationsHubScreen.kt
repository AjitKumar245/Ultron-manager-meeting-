package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VideoCall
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.ApprovalStatus
import com.example.data.model.CommChannel
import com.example.data.model.CommDraft
import com.example.data.model.MeetingStatus
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.example.data.model.UltronMeeting
import com.example.data.model.UltronTask
import com.example.ui.components.HudPanelCard
import com.example.ui.components.IntentHelper
import com.example.ui.components.ModuleHeaderWithTeach
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanCore
import com.example.ui.theme.DeepHudNavy
import com.example.ui.theme.ElectricBlue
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
fun OperationsHubScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    tasksState: UiState<List<UltronTask>>,
    meetingsState: UiState<List<UltronMeeting>>,
    commsState: UiState<List<CommDraft>>,
    draftAiState: AiStreamState,
    onAddTask: (String, TaskCategory, TaskPriority, String) -> Unit,
    onToggleTask: (UltronTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddMeeting: (String, String, String, String, String) -> Unit,
    onSaveMeetingNotes: (String, String, Boolean) -> Unit,
    onDeleteMeeting: (String) -> Unit,
    onGenerateDraft: (CommChannel, String, String) -> Unit,
    onClearDraftAi: () -> Unit,
    onAddCommDraft: (CommChannel, String, String, String) -> Unit,
    onUpdateCommApproval: (CommDraft, ApprovalStatus) -> Unit,
    onDeleteCommDraft: (String) -> Unit,
    onTeachModule: (String, String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = DeepHudNavy,
            contentColor = CyanCore,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = CyanCore
                )
            },
            modifier = Modifier.widthIn(max = 720.dp)
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { onSelectTab(0) },
                text = { Text("Tasks") },
                modifier = Modifier.testTag("hub_tab_tasks")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { onSelectTab(1) },
                text = { Text("Google Meet") },
                modifier = Modifier.testTag("hub_tab_meet")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { onSelectTab(2) },
                text = { Text("Social & Comms") },
                modifier = Modifier.testTag("hub_tab_comms")
            )
        }

        when (selectedTab) {
            0 -> TasksTabContent(
                tasksState = tasksState,
                onAddTask = onAddTask,
                onToggleTask = onToggleTask,
                onDeleteTask = onDeleteTask,
                onTeachModule = onTeachModule
            )
            1 -> MeetingsTabContent(
                meetingsState = meetingsState,
                onAddMeeting = onAddMeeting,
                onSaveMeetingNotes = onSaveMeetingNotes,
                onDeleteMeeting = onDeleteMeeting,
                onTeachModule = onTeachModule
            )
            else -> CommsTabContent(
                commsState = commsState,
                draftAiState = draftAiState,
                onGenerateDraft = onGenerateDraft,
                onClearDraftAi = onClearDraftAi,
                onAddCommDraft = onAddCommDraft,
                onUpdateCommApproval = onUpdateCommApproval,
                onDeleteCommDraft = onDeleteCommDraft,
                onTeachModule = onTeachModule
            )
        }
    }
}

@Composable
private fun TasksTabContent(
    tasksState: UiState<List<UltronTask>>,
    onAddTask: (String, TaskCategory, TaskPriority, String) -> Unit,
    onToggleTask: (UltronTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onTeachModule: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var dueLabel by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TaskCategory.GENERAL) }
    var priority by remember { mutableStateOf(TaskPriority.HIGH) }

    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HudPanelCard {
                ModuleHeaderWithTeach(
                    code = "TASKS",
                    title = "Priority Task Queue",
                    testTagPrefix = "tasks",
                    onTeachClick = {
                        onTeachModule(
                            "Priority Task Queue",
                            "Organizes personal, research, social, and meeting tasks in Cloud Firestore and feeds them into Ultron AI's Daily Executive Briefing."
                        )
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("New task or reminder") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = dueLabel,
                    onValueChange = { dueLabel = it },
                    label = { Text("Schedule / Due note (optional)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("task_due_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text("${p.label} Priority") }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onAddTask(title, category, priority, dueLabel)
                        title = ""
                        dueLabel = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanCore, contentColor = VoidNavy),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("add_task_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Priority Task")
                }
            }
        }

        if (tasksState is UiState.Loading) {
            item { Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = CyanCore) } }
        } else {
            items(tasks, key = { it.id }) { task ->
                HudPanelCard(accentColor = if (task.completed) StatusSuccess else CyanCore) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onToggleTask(task) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_task_${task.id}")
                        ) {
                            Icon(
                                imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Toggle task",
                                tint = if (task.completed) StatusSuccess else CyanCore
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (task.completed) TextMuted else TextPrimary,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                text = "${task.taskCategory().label} · ${task.taskPriority().label}" +
                                    (task.dueLabel?.let { " · $it" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = { onDeleteTask(task.id) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MeetingsTabContent(
    meetingsState: UiState<List<UltronMeeting>>,
    onAddMeeting: (String, String, String, String, String) -> Unit,
    onSaveMeetingNotes: (String, String, Boolean) -> Unit,
    onDeleteMeeting: (String) -> Unit,
    onTeachModule: (String, String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var agenda by remember { mutableStateOf("") }
    var scheduledLabel by remember { mutableStateOf("") }
    var meetUrl by remember { mutableStateOf("https://meet.google.com/") }
    var venue by remember { mutableStateOf("") }

    val meetings = (meetingsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HudPanelCard {
                ModuleHeaderWithTeach(
                    code = "MEET",
                    title = "Google Meet & Project Sync",
                    testTagPrefix = "meet",
                    onTeachClick = {
                        onTeachModule(
                            "Google Meet & Project Discussions",
                            "Schedules ULTRON AI development reviews and personal meetings with agendas, Google Meet links, optional physical venues (openable in Google Maps), and post-meeting locked notes."
                        )
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Meeting title") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("meet_title_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = scheduledLabel,
                    onValueChange = { scheduledLabel = it },
                    label = { Text("Date & Time (e.g. Today 4:30 PM)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("meet_time_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = agenda,
                    onValueChange = { agenda = it },
                    label = { Text("Agenda & discussion points") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("meet_agenda_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = meetUrl,
                    onValueChange = { meetUrl = it },
                    label = { Text("Google Meet link") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("meet_url_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it },
                    label = { Text("Location / Campus Venue (optional for Maps)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("meet_venue_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onAddMeeting(title, agenda, scheduledLabel, meetUrl, venue)
                        title = ""
                        agenda = ""
                        scheduledLabel = ""
                        venue = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanCore, contentColor = VoidNavy),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("schedule_meet_button")
                ) {
                    Icon(Icons.Rounded.VideoCall, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Schedule Meeting")
                }
            }
        }

        items(meetings, key = { it.id }) { meeting ->
            val isCompleted = meeting.meetingStatus() == MeetingStatus.COMPLETED
            var notesDraft by remember(meeting.id, meeting.notes) { mutableStateOf(meeting.notes) }

            HudPanelCard(accentColor = if (isCompleted) StatusSuccess else ElectricBlue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(meeting.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "${meeting.scheduledLabel} · ${meeting.meetingStatus().label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCompleted) StatusSuccess else CyanBright
                        )
                    }
                    IconButton(
                        onClick = { onDeleteMeeting(meeting.id) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete meeting", tint = TextMuted)
                    }
                }
                if (meeting.agenda.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Agenda: ${meeting.agenda}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (meeting.meetUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { IntentHelper.openUrl(context, meeting.meetUrl) },
                            border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.5f)),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.VideoCall, contentDescription = null, tint = CyanCore, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Join Meet", color = CyanBright)
                        }
                    }
                    if (meeting.venue.isNotBlank()) {
                        OutlinedButton(
                            onClick = { IntentHelper.openGoogleMapsVenue(context, meeting.venue) },
                            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Map", color = TextPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { if (!isCompleted) notesDraft = it },
                    enabled = !isCompleted,
                    label = { Text(if (isCompleted) "Final Meeting Notes (Locked)" else "Meeting Notes") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!isCompleted) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSaveMeetingNotes(meeting.id, notesDraft, false) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Text("Save Notes", color = CyanBright)
                        }
                        Button(
                            onClick = { onSaveMeetingNotes(meeting.id, notesDraft, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess, contentColor = VoidNavy),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Text("Complete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommsTabContent(
    commsState: UiState<List<CommDraft>>,
    draftAiState: AiStreamState,
    onGenerateDraft: (CommChannel, String, String) -> Unit,
    onClearDraftAi: () -> Unit,
    onAddCommDraft: (CommChannel, String, String, String) -> Unit,
    onUpdateCommApproval: (CommDraft, ApprovalStatus) -> Unit,
    onDeleteCommDraft: (String) -> Unit,
    onTeachModule: (String, String) -> Unit
) {
    val context = LocalContext.current
    var selectedChannel by remember { mutableStateOf(CommChannel.WHATSAPP) }
    var recipient by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var draftBody by remember { mutableStateOf("") }

    LaunchedEffect(draftAiState) {
        if (draftAiState is AiStreamState.Success) {
            draftBody = draftAiState.text
        } else if (draftAiState is AiStreamState.Streaming) {
            draftBody = draftAiState.text
        }
    }

    val drafts = (commsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HudPanelCard {
                ModuleHeaderWithTeach(
                    code = "COMMS",
                    title = "Social, Email & Call Prep",
                    testTagPrefix = "comms",
                    onTeachClick = {
                        onTeachModule(
                            "Social Media & Communication Approvals",
                            "Prepares posts for Instagram, YouTube, and Facebook, plus WhatsApp updates, email replies, and call talking points. Nothing is ever sent automatically — you approve and dispatch via official Android app intents."
                        )
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CommChannel.entries.forEach { ch ->
                        FilterChip(
                            selected = selectedChannel == ch,
                            onClick = { selectedChannel = ch },
                            label = { Text(ch.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanCore.copy(alpha = 0.22f),
                                selectedLabelColor = CyanBright
                            ),
                            modifier = Modifier.testTag("comm_channel_${ch.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Recipient / Email / Phone / Handle") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("comm_recipient_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Topic / Subject") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("comm_subject_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = draftBody,
                    onValueChange = { draftBody = it },
                    label = { Text("Message / Post / Call Talking Points") },
                    minLines = 3,
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanCore,
                        unfocusedBorderColor = CyanCore.copy(alpha = 0.35f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("comm_body_input")
                )
                if (draftAiState is AiStreamState.Error) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(draftAiState.message, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onGenerateDraft(selectedChannel, recipient, subject.ifBlank { draftBody }) },
                        border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ai_draft_button")
                    ) {
                        if (draftAiState is AiStreamState.Loading) {
                            CircularProgressIndicator(color = CyanCore, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CyanCore, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Draft", color = CyanBright)
                    }
                    Button(
                        onClick = {
                            onAddCommDraft(selectedChannel, recipient, subject, draftBody)
                            subject = ""
                            draftBody = ""
                            onClearDraftAi()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanCore, contentColor = VoidNavy),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("save_draft_button")
                    ) {
                        Text("Queue Approval")
                    }
                }
            }
        }

        items(drafts, key = { it.id }) { draft ->
            val status = draft.commApproval()
            val channel = draft.commChannel()
            val statusColor = when (status) {
                ApprovalStatus.PENDING_APPROVAL -> StatusWarning
                ApprovalStatus.APPROVED -> CyanCore
                ApprovalStatus.DISPATCHED -> StatusSuccess
            }
            HudPanelCard(accentColor = statusColor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = statusColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "${channel.label} · ${status.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { onDeleteCommDraft(draft.id) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete draft", tint = TextMuted)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(draft.subject, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                if (draft.recipient.isNotBlank()) {
                    Text("To: ${draft.recipient}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(draft.draftBody, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                Spacer(modifier = Modifier.height(10.dp))
                when (status) {
                    ApprovalStatus.PENDING_APPROVAL -> {
                        Button(
                            onClick = { onUpdateCommApproval(draft, ApprovalStatus.APPROVED) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanCore, contentColor = VoidNavy),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("approve_draft_${draft.id}")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Approve Draft")
                        }
                    }
                    ApprovalStatus.APPROVED -> {
                        Button(
                            onClick = {
                                when (channel) {
                                    CommChannel.EMAIL -> IntentHelper.composeEmail(context, draft.recipient, draft.subject, draft.draftBody)
                                    CommChannel.WHATSAPP -> IntentHelper.openWhatsAppOrShare(context, draft.recipient, draft.draftBody)
                                    CommChannel.CALL_PREP -> IntentHelper.dialPhone(context, draft.recipient)
                                    else -> IntentHelper.shareText(context, "${draft.subject}\n\n${draft.draftBody}")
                                }
                                onUpdateCommApproval(draft, ApprovalStatus.DISPATCHED)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess, contentColor = VoidNavy),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("dispatch_draft_${draft.id}")
                        ) {
                            Icon(
                                imageVector = if (channel == CommChannel.CALL_PREP) Icons.Rounded.Phone else Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (channel == CommChannel.CALL_PREP) "Open Dialer & Mark Done"
                                else "Open ${channel.label} & Dispatch"
                            )
                        }
                    }
                    ApprovalStatus.DISPATCHED -> {
                        Text(
                            text = "Dispatched with your approval.",
                            style = MaterialTheme.typography.labelMedium,
                            color = StatusSuccess
                        )
                    }
                }
            }
        }
    }
}
