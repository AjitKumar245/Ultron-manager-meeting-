package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(
    val code: String,
    val englishName: String,
    val nativeLabel: String,
    val localeTag: String
) {
    EN("EN", "English", "English", "en-IN"),
    HI("HI", "Hindi", "हिन्दी", "hi-IN"),
    OR("OR", "Odia", "ଓଡ଼ିଆ", "or-IN");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw || it.code == raw } ?: EN
    }
}

enum class TaskCategory(val label: String) {
    RESEARCH("Research"),
    SOCIAL("Social"),
    COMMS("Comms"),
    MEETING("Meeting"),
    GENERAL("General");

    companion object {
        fun fromName(raw: String?): TaskCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class TaskPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromName(raw: String?): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class MeetingStatus(val label: String) {
    SCHEDULED("Scheduled"),
    COMPLETED("Completed");

    companion object {
        fun fromName(raw: String?): MeetingStatus =
            entries.firstOrNull { it.name == raw } ?: SCHEDULED
    }
}

enum class ResearchDomain(val label: String) {
    AI_TECH("AI & Tech"),
    SCIENCE("Science"),
    HISTORY("History"),
    PHILOSOPHY("Philosophy"),
    POLITICS("Politics & Leadership"),
    PSYCHOLOGY("Psychology"),
    MARKET_INTEL("Product & Market"),
    INNOVATION("Future Innovation");

    companion object {
        fun fromName(raw: String?): ResearchDomain =
            entries.firstOrNull { it.name == raw } ?: AI_TECH
    }
}

enum class CommChannel(val label: String) {
    INSTAGRAM("Instagram"),
    YOUTUBE("YouTube"),
    FACEBOOK("Facebook"),
    WHATSAPP("WhatsApp"),
    EMAIL("Email"),
    CALL_PREP("Call Prep");

    companion object {
        fun fromName(raw: String?): CommChannel =
            entries.firstOrNull { it.name == raw } ?: WHATSAPP
    }
}

enum class ApprovalStatus(val label: String) {
    PENDING_APPROVAL("Pending Approval"),
    APPROVED("Approved"),
    DISPATCHED("Dispatched");

    companion object {
        fun fromName(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_APPROVAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Associate",
    val language: String = AppLanguage.EN.code,
    val biometricLockEnabled: Boolean = false,
    val voiceAutoSpeak: Boolean = true,
    val voicePitch: Double = 0.85,
    val dailyBriefing: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun appLanguage(): AppLanguage = AppLanguage.fromCode(language)
}

@Keep
@IgnoreExtraProperties
data class UltronTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = TaskCategory.GENERAL.name,
    val priority: String = TaskPriority.MEDIUM.name,
    val completed: Boolean = false,
    val dueLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun taskCategory(): TaskCategory = TaskCategory.fromName(category)
    fun taskPriority(): TaskPriority = TaskPriority.fromName(priority)
}

@Keep
@IgnoreExtraProperties
data class UltronMeeting(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val agenda: String = "",
    val scheduledLabel: String = "",
    val meetUrl: String = "",
    val venue: String = "",
    val notes: String = "",
    val status: String = MeetingStatus.SCHEDULED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun meetingStatus(): MeetingStatus = MeetingStatus.fromName(status)
}

@Keep
@IgnoreExtraProperties
data class ResearchEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val domain: String = ResearchDomain.AI_TECH.name,
    val summary: String = "",
    val nextStep: String = "",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun researchDomain(): ResearchDomain = ResearchDomain.fromName(domain)
}

@Keep
@IgnoreExtraProperties
data class CommDraft(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channel: String = CommChannel.WHATSAPP.name,
    val recipient: String = "",
    val subject: String = "",
    val draftBody: String = "",
    val approvalStatus: String = ApprovalStatus.PENDING_APPROVAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun commChannel(): CommChannel = CommChannel.fromName(channel)
    fun commApproval(): ApprovalStatus = ApprovalStatus.fromName(approvalStatus)
}

data class ModuleTeachGuide(
    val moduleTitle: String,
    val whatItDoes: String,
    val howItWorks: String,
    val whyItIsUseful: String,
    val howToOperate: String,
    val actionsPerformed: List<String>,
    val permissionsRequired: String
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)
