package com.example.data.firestore

import android.content.Context
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.ApprovalStatus
import com.example.data.model.CommChannel
import com.example.data.model.CommDraft
import com.example.data.model.MeetingStatus
import com.example.data.model.ResearchDomain
import com.example.data.model.ResearchEntry
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.example.data.model.UltronMeeting
import com.example.data.model.UltronTask
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UltronRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing Ultron AI data.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in account changed; refusing cross-user access." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, displayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val cleanName = displayName.trim().take(80).ifBlank { "Associate" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "language" to AppLanguage.EN.code,
                    "biometricLockEnabled" to false,
                    "voiceAutoSpeak" to true,
                    "voicePitch" to 0.85,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        userId: String,
        displayName: String? = null,
        language: AppLanguage? = null,
        biometricLockEnabled: Boolean? = null,
        voiceAutoSpeak: Boolean? = null,
        voicePitch: Double? = null,
        dailyBriefing: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            displayName?.let {
                val clean = it.trim().take(80)
                require(clean.isNotEmpty()) { "Display name cannot be empty." }
                updates["displayName"] = clean
            }
            language?.let { updates["language"] = it.code }
            biometricLockEnabled?.let { updates["biometricLockEnabled"] = it }
            voiceAutoSpeak?.let { updates["voiceAutoSpeak"] = it }
            voicePitch?.let {
                updates["voicePitch"] = it.coerceIn(0.5, 1.5)
            }
            dailyBriefing?.let {
                updates["dailyBriefing"] = it.trim().take(4000)
            }
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeTasks(userId: String): Flow<List<UltronTask>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/tasks"
        emitAll(
            userDoc(uid).collection("tasks").snapshots()
                .map { snap ->
                    snap.toObjects(UltronTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addTask(
        userId: String,
        title: String,
        category: TaskCategory,
        priority: TaskPriority,
        dueLabel: String?
    ): Result<Unit> {
        var docPath = "users/$userId/tasks"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(160)
            require(cleanTitle.isNotEmpty()) { "Task title is required." }
            val cleanDue = dueLabel?.trim()?.take(60)?.takeIf { it.isNotEmpty() }
            val docRef = userDoc(uid).collection("tasks").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to category.name,
                "priority" to priority.name,
                "completed" to false,
                "dueLabel" to cleanDue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(userId: String, taskId: String, completed: Boolean): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "Task ID is required." }
            userDoc(uid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "Task ID is required." }
            userDoc(uid).collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeMeetings(userId: String): Flow<List<UltronMeeting>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/meetings"
        emitAll(
            userDoc(uid).collection("meetings").snapshots()
                .map { snap ->
                    snap.toObjects(UltronMeeting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMeeting(
        userId: String,
        title: String,
        agenda: String,
        scheduledLabel: String,
        meetUrl: String,
        venue: String
    ): Result<Unit> {
        var docPath = "users/$userId/meetings"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(160)
            val cleanSchedule = scheduledLabel.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Meeting title is required." }
            require(cleanSchedule.isNotEmpty()) { "Meeting schedule is required." }
            val docRef = userDoc(uid).collection("meetings").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "agenda" to agenda.trim().take(1000),
                "scheduledLabel" to cleanSchedule,
                "meetUrl" to meetUrl.trim().take(300),
                "venue" to venue.trim().take(160),
                "notes" to "",
                "status" to MeetingStatus.SCHEDULED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMeetingNotesOrComplete(
        userId: String,
        meetingId: String,
        notes: String,
        markCompleted: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/meetings/$meetingId"
        return try {
            val uid = requireUserId(userId)
            require(meetingId.isNotBlank()) { "Meeting ID is required." }
            val updates = mutableMapOf<String, Any>(
                "notes" to notes.trim().take(2000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (markCompleted) {
                updates["status"] = MeetingStatus.COMPLETED.name
            }
            userDoc(uid).collection("meetings").document(meetingId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMeeting(userId: String, meetingId: String): Result<Unit> {
        val docPath = "users/$userId/meetings/$meetingId"
        return try {
            val uid = requireUserId(userId)
            require(meetingId.isNotBlank()) { "Meeting ID is required." }
            userDoc(uid).collection("meetings").document(meetingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeResearch(userId: String): Flow<List<ResearchEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/research"
        emitAll(
            userDoc(uid).collection("research").snapshots()
                .map { snap ->
                    snap.toObjects(ResearchEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<ResearchEntry> { it.pinned }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addResearch(
        userId: String,
        title: String,
        domain: ResearchDomain,
        summary: String,
        nextStep: String
    ): Result<Unit> {
        var docPath = "users/$userId/research"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(180)
            require(cleanTitle.isNotEmpty()) { "Research title is required." }
            val docRef = userDoc(uid).collection("research").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "domain" to domain.name,
                "summary" to summary.trim().take(4000),
                "nextStep" to nextStep.trim().take(500),
                "pinned" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleResearchPinned(userId: String, researchId: String, pinned: Boolean): Result<Unit> {
        val docPath = "users/$userId/research/$researchId"
        return try {
            val uid = requireUserId(userId)
            require(researchId.isNotBlank()) { "Research ID is required." }
            userDoc(uid).collection("research").document(researchId)
                .update(
                    mapOf(
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteResearch(userId: String, researchId: String): Result<Unit> {
        val docPath = "users/$userId/research/$researchId"
        return try {
            val uid = requireUserId(userId)
            require(researchId.isNotBlank()) { "Research ID is required." }
            userDoc(uid).collection("research").document(researchId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeComms(userId: String): Flow<List<CommDraft>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/communications"
        emitAll(
            userDoc(uid).collection("communications").snapshots()
                .map { snap ->
                    snap.toObjects(CommDraft::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addCommDraft(
        userId: String,
        channel: CommChannel,
        recipient: String,
        subject: String,
        draftBody: String
    ): Result<Unit> {
        var docPath = "users/$userId/communications"
        return try {
            val uid = requireUserId(userId)
            val cleanSubject = subject.trim().take(180)
            val cleanBody = draftBody.trim().take(3000)
            require(cleanSubject.isNotEmpty()) { "Subject is required." }
            require(cleanBody.isNotEmpty()) { "Draft message body is required." }
            val docRef = userDoc(uid).collection("communications").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "channel" to channel.name,
                "recipient" to recipient.trim().take(120),
                "subject" to cleanSubject,
                "draftBody" to cleanBody,
                "approvalStatus" to ApprovalStatus.PENDING_APPROVAL.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCommApproval(
        userId: String,
        commId: String,
        newStatus: ApprovalStatus
    ): Result<Unit> {
        val docPath = "users/$userId/communications/$commId"
        return try {
            val uid = requireUserId(userId)
            require(commId.isNotBlank()) { "Communication draft ID is required." }
            userDoc(uid).collection("communications").document(commId)
                .update(
                    mapOf(
                        "approvalStatus" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCommDraft(userId: String, commId: String): Result<Unit> {
        val docPath = "users/$userId/communications/$commId"
        return try {
            val uid = requireUserId(userId)
            require(commId.isNotBlank()) { "Communication draft ID is required." }
            userDoc(uid).collection("communications").document(commId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
