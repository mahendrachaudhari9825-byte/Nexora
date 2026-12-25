package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.model.AccentKey
import com.example.domain.model.AssetCategory
import com.example.domain.model.AssetItem
import com.example.domain.model.DailyTask
import com.example.domain.model.DecisionEntry
import com.example.domain.model.PlaygroundSession
import com.example.domain.model.ProjectItem
import com.example.domain.model.SolveSource
import com.example.domain.model.StuckSolveEntry
import com.example.domain.model.TimelineEvent
import com.example.domain.model.TimelineEventType
import com.example.domain.model.WorkflowTemplate
import com.example.domain.model.WorkspaceDraft
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NexoraRepository @Inject constructor(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    val isGuestMode: Boolean
        get() = auth.currentUser == null

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to access your NEXORA workspace.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    // --- In-Memory Sandbox Stores for Guest Mode (Data is not persisted to cloud) ---
    private val inMemoryProjects = MutableStateFlow<List<ProjectItem>>(seedGuestProjects())
    private val inMemoryDailyTasks = MutableStateFlow<List<DailyTask>>(seedGuestTasks())
    private val inMemoryDrafts = MutableStateFlow<List<WorkspaceDraft>>(seedGuestDrafts())
    private val inMemoryAssets = MutableStateFlow<List<AssetItem>>(seedGuestAssets())
    private val inMemoryDecisions = MutableStateFlow<List<DecisionEntry>>(seedGuestDecisions())
    private val inMemoryStuckSolves = MutableStateFlow<List<StuckSolveEntry>>(emptyList())
    private val inMemoryTimeline = MutableStateFlow<List<TimelineEvent>>(seedGuestTimeline())
    private val inMemoryPlaygroundSessions = MutableStateFlow<List<PlaygroundSession>>(emptyList())

    private fun <T> observeSubcollection(
        subcollection: String,
        clazz: Class<T>,
        orderByField: String = "updatedAt",
        descending: Boolean = true,
        limit: Long = 100L
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$subcollection"
        emitAll(
            userRoot(uid).collection(subcollection)
                .orderBy(orderByField, if (descending) Query.Direction.DESCENDING else Query.Direction.ASCENDING)
                .limit(limit)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw firestoreError ?: error
                }
        )
    }

    // --- Real-time Streams (Cloud when signed in; In-Memory Sandbox when Guest) ---
    fun observeProjects(): Flow<List<ProjectItem>> =
        if (auth.currentUser == null) inMemoryProjects.asStateFlow()
        else observeSubcollection("projects", ProjectItem::class.java, "updatedAt", descending = true, limit = 50L)

    fun observeDailyTasks(): Flow<List<DailyTask>> =
        if (auth.currentUser == null) inMemoryDailyTasks.asStateFlow()
        else observeSubcollection("daily_tasks", DailyTask::class.java, "sortOrder", descending = false, limit = 30L)

    fun observeDrafts(): Flow<List<WorkspaceDraft>> =
        if (auth.currentUser == null) inMemoryDrafts.asStateFlow()
        else observeSubcollection("drafts", WorkspaceDraft::class.java, "updatedAt", descending = true, limit = 15L)

    fun observeAssets(): Flow<List<AssetItem>> =
        if (auth.currentUser == null) inMemoryAssets.asStateFlow()
        else observeSubcollection("assets", AssetItem::class.java, "updatedAt", descending = true, limit = 100L)

    fun observeDecisions(): Flow<List<DecisionEntry>> =
        if (auth.currentUser == null) inMemoryDecisions.asStateFlow()
        else observeSubcollection("decisions", DecisionEntry::class.java, "updatedAt", descending = true, limit = 100L)

    fun observeStuckSolves(): Flow<List<StuckSolveEntry>> =
        if (auth.currentUser == null) inMemoryStuckSolves.asStateFlow()
        else observeSubcollection("stuck_solves", StuckSolveEntry::class.java, "createdAt", descending = true, limit = 50L)

    fun observeTimeline(): Flow<List<TimelineEvent>> =
        if (auth.currentUser == null) inMemoryTimeline.asStateFlow()
        else observeSubcollection("timeline", TimelineEvent::class.java, "createdAt", descending = true, limit = 100L)

    fun observePlaygroundSessions(): Flow<List<PlaygroundSession>> =
        if (auth.currentUser == null) inMemoryPlaygroundSessions.asStateFlow()
        else observeSubcollection("playground_sessions", PlaygroundSession::class.java, "updatedAt", descending = true, limit = 40L)

    // --- Projects ---
    suspend fun createProject(
        title: String,
        accent: AccentKey,
        summary: String,
        stackApps: List<String>,
        notes: String = "",
        progress: Int = 0
    ): Result<String> {
        val cleanTitle = title.trim().take(80)
        require(cleanTitle.isNotEmpty()) { "Project title is required." }
        val initials = cleanTitle.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "NX" }
            .take(3)
        val cleanApps = stackApps.map { it.trim() }.filter { it.isNotEmpty() }.take(20)
        val cleanProgress = progress.coerceIn(0, 100)

        if (auth.currentUser == null) {
            val localId = "guest_proj_${UUID.randomUUID().toString().take(8)}"
            val item = ProjectItem(
                id = localId,
                title = cleanTitle,
                initials = initials,
                accentKey = accent.name,
                progress = cleanProgress.toLong(),
                summary = summary.trim().take(300),
                stackApps = cleanApps,
                notes = notes.trim().take(4000)
            )
            inMemoryProjects.value = listOf(item) + inMemoryProjects.value
            logGuestTimeline(
                eventType = TimelineEventType.PROJECT,
                title = "Created project $cleanTitle",
                detail = "${cleanApps.size} apps attached (Sandbox)",
                accent = accent
            )
            return Result.success(localId)
        }

        var path = "users/unknown/projects"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("projects").document()
            path = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "initials" to initials,
                "accentKey" to accent.name,
                "progress" to cleanProgress,
                "summary" to summary.trim().take(300),
                "stackApps" to cleanApps,
                "notes" to notes.trim().take(4000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            saveDraftInternal(
                uid = uid,
                projectId = docRef.id,
                title = cleanTitle,
                appsCount = cleanApps.size.coerceIn(0, 50),
                progress = cleanProgress,
                snapshotNote = "Auto-saved after creating $cleanTitle"
            )
            logTimelineInternal(
                uid = uid,
                eventType = TimelineEventType.PROJECT,
                title = "Created project $cleanTitle",
                detail = "${cleanApps.size} apps attached",
                accent = accent
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProject(
        projectId: String,
        title: String,
        accent: AccentKey,
        progress: Int,
        summary: String,
        stackApps: List<String>,
        notes: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(80)
        require(cleanTitle.isNotEmpty()) { "Project title is required." }
        val initials = cleanTitle.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "NX" }
            .take(3)
        val cleanApps = stackApps.map { it.trim() }.filter { it.isNotEmpty() }.take(20)
        val cleanProgress = progress.coerceIn(0, 100)

        if (auth.currentUser == null) {
            inMemoryProjects.value = inMemoryProjects.value.map { proj ->
                if (proj.id == projectId) {
                    proj.copy(
                        title = cleanTitle,
                        initials = initials,
                        accentKey = accent.name,
                        progress = cleanProgress.toLong(),
                        summary = summary.trim().take(300),
                        stackApps = cleanApps,
                        notes = notes.trim().take(4000)
                    )
                } else proj
            }
            logGuestTimeline(
                eventType = TimelineEventType.PROJECT,
                title = "Updated $cleanTitle ($cleanProgress%)",
                detail = if (cleanApps.isNotEmpty()) cleanApps.take(3).joinToString(" · ") else "Notes & status saved",
                accent = accent
            )
            return Result.success(Unit)
        }

        var path = "users/unknown/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID is missing." }
            val docRef = userRoot(uid).collection("projects").document(projectId)
            path = docRef.path
            val update = mapOf(
                "title" to cleanTitle,
                "initials" to initials,
                "accentKey" to accent.name,
                "progress" to cleanProgress,
                "summary" to summary.trim().take(300),
                "stackApps" to cleanApps,
                "notes" to notes.trim().take(4000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(update).await()
            saveDraftInternal(
                uid = uid,
                projectId = projectId,
                title = cleanTitle,
                appsCount = cleanApps.size.coerceIn(0, 50),
                progress = cleanProgress,
                snapshotNote = "Draft saved at $cleanProgress% progress"
            )
            logTimelineInternal(
                uid = uid,
                eventType = TimelineEventType.PROJECT,
                title = "Updated $cleanTitle ($cleanProgress%)",
                detail = if (cleanApps.isNotEmpty()) cleanApps.take(3).joinToString(" · ") else "Notes & status saved",
                accent = accent
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        if (auth.currentUser == null) {
            inMemoryProjects.value = inMemoryProjects.value.filterNot { it.id == projectId }
            return Result.success(Unit)
        }

        var path = "users/unknown/projects/$projectId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("projects").document(projectId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Daily Top 3 Tasks ---
    suspend fun addDailyTask(title: String, sortOrder: Int, projectId: String? = null): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Task title is required." }

        if (auth.currentUser == null) {
            val localId = "guest_task_${UUID.randomUUID().toString().take(8)}"
            val task = DailyTask(
                id = localId,
                title = cleanTitle,
                completed = false,
                sortOrder = sortOrder.coerceIn(0, 100).toLong(),
                projectId = projectId?.takeIf { it.isNotBlank() }?.take(128)
            )
            inMemoryDailyTasks.value = inMemoryDailyTasks.value + task
            return Result.success(Unit)
        }

        var path = "users/unknown/daily_tasks"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("daily_tasks").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "completed" to false,
                "sortOrder" to sortOrder.coerceIn(0, 100),
                "projectId" to projectId?.takeIf { it.isNotBlank() }?.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDailyTask(task: DailyTask, completed: Boolean): Result<Unit> {
        if (auth.currentUser == null) {
            inMemoryDailyTasks.value = inMemoryDailyTasks.value.map {
                if (it.id == task.id) it.copy(completed = completed) else it
            }
            if (completed) {
                logGuestTimeline(
                    eventType = TimelineEventType.TASK_DONE,
                    title = "Checked off: ${task.title}",
                    detail = "Daily Top 3 (Sandbox)",
                    accent = AccentKey.MINT
                )
            }
            return Result.success(Unit)
        }

        var path = "users/unknown/daily_tasks/${task.id}"
        return try {
            val uid = requireUserId()
            require(task.id.isNotBlank()) { "Task ID is missing." }
            val docRef = userRoot(uid).collection("daily_tasks").document(task.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (completed) {
                logTimelineInternal(
                    uid = uid,
                    eventType = TimelineEventType.TASK_DONE,
                    title = "Checked off: ${task.title}",
                    detail = "Daily Top 3",
                    accent = AccentKey.MINT
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDailyTaskTitle(taskId: String, title: String): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Task title is required." }

        if (auth.currentUser == null) {
            inMemoryDailyTasks.value = inMemoryDailyTasks.value.map {
                if (it.id == taskId) it.copy(title = cleanTitle) else it
            }
            return Result.success(Unit)
        }

        var path = "users/unknown/daily_tasks/$taskId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("daily_tasks").document(taskId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearCompletedDailyTasks(tasks: List<DailyTask>): Result<Int> {
        if (auth.currentUser == null) {
            val initial = inMemoryDailyTasks.value.size
            inMemoryDailyTasks.value = inMemoryDailyTasks.value.filterNot { it.completed }
            return Result.success(initial - inMemoryDailyTasks.value.size)
        }

        var path = "users/unknown/daily_tasks"
        return try {
            val uid = requireUserId()
            val completed = tasks.filter { it.completed && it.id.isNotBlank() }
            if (completed.isEmpty()) return Result.success(0)
            path = "users/$uid/daily_tasks"
            val batch = db.batch()
            completed.forEach { task ->
                batch.delete(userRoot(uid).collection("daily_tasks").document(task.id))
            }
            batch.commit().await()
            Result.success(completed.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyTask(taskId: String): Result<Unit> {
        if (auth.currentUser == null) {
            inMemoryDailyTasks.value = inMemoryDailyTasks.value.filterNot { it.id == taskId }
            return Result.success(Unit)
        }

        var path = "users/unknown/daily_tasks/$taskId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("daily_tasks").document(taskId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Drafts ---
    suspend fun logDraftRestored(draft: WorkspaceDraft): Result<Unit> {
        if (auth.currentUser == null) {
            logGuestTimeline(
                eventType = TimelineEventType.DRAFT,
                title = "Restored draft: ${draft.title}",
                detail = "${draft.appsCount} apps · ${draft.progress}% ready (Sandbox)",
                accent = AccentKey.MINT
            )
            return Result.success(Unit)
        }

        return try {
            val uid = requireUserId()
            logTimelineInternal(
                uid = uid,
                eventType = TimelineEventType.DRAFT,
                title = "Restored draft: ${draft.title}",
                detail = "${draft.appsCount} apps · ${draft.progress}% ready",
                accent = AccentKey.MINT
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/unknown/timeline")
            Result.failure(e)
        }
    }

    private suspend fun saveDraftInternal(
        uid: String,
        projectId: String?,
        title: String,
        appsCount: Int,
        progress: Int,
        snapshotNote: String
    ) {
        try {
            val docRef = userRoot(uid).collection("drafts").document("latest")
            val existing = docRef.get().await()
            val cleanNote = snapshotNote.trim().take(500)
            if (existing.exists()) {
                val update = mutableMapOf<String, Any?>(
                    "title" to title.trim().take(80),
                    "appsCount" to appsCount.coerceIn(0, 50),
                    "progress" to progress.coerceIn(0, 100),
                    "snapshotNote" to cleanNote,
                    "hoursLeft" to 23,
                    "projectId" to projectId?.takeIf { it.isNotBlank() }?.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(update).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "title" to title.trim().take(80),
                    "appsCount" to appsCount.coerceIn(0, 50),
                    "progress" to progress.coerceIn(0, 100),
                    "snapshotNote" to cleanNote,
                    "hoursLeft" to 23,
                    "projectId" to projectId?.takeIf { it.isNotBlank() }?.take(128),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/drafts/latest")
        }
    }

    // --- Assets ---
    suspend fun createAsset(
        title: String,
        category: AssetCategory,
        content: String,
        projectId: String? = null,
        imageUri: String? = null
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Asset title is required." }

        if (auth.currentUser == null) {
            val localId = "guest_asset_${UUID.randomUUID().toString().take(8)}"
            val asset = AssetItem(
                id = localId,
                title = cleanTitle,
                category = category.name,
                content = content.trim().take(12000),
                projectId = projectId?.takeIf { it.isNotBlank() }?.take(128),
                imageUri = imageUri?.takeIf { it.isNotBlank() }?.take(1000)
            )
            inMemoryAssets.value = listOf(asset) + inMemoryAssets.value
            logGuestTimeline(
                eventType = if (category == AssetCategory.SPEC) TimelineEventType.HANDOFF else TimelineEventType.PROJECT,
                title = "Saved ${category.label.lowercase()}: $cleanTitle",
                detail = if (category == AssetCategory.SPEC) "From Handoff Bridge (Sandbox)" else "Added to Assets",
                accent = AccentKey.SKY
            )
            return Result.success(Unit)
        }

        var path = "users/unknown/assets"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("assets").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "category" to category.name,
                "content" to content.trim().take(12000),
                "projectId" to projectId?.takeIf { it.isNotBlank() }?.take(128),
                "imageUri" to imageUri?.takeIf { it.isNotBlank() }?.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            logTimelineInternal(
                uid = uid,
                eventType = if (category == AssetCategory.SPEC) TimelineEventType.HANDOFF else TimelineEventType.PROJECT,
                title = "Saved ${category.label.lowercase()}: $cleanTitle",
                detail = if (category == AssetCategory.SPEC) "From Handoff Bridge" else "Added to Assets",
                accent = AccentKey.SKY
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAsset(
        assetId: String,
        title: String,
        category: AssetCategory,
        content: String,
        projectId: String? = null,
        imageUri: String? = null
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Asset title is required." }

        if (auth.currentUser == null) {
            inMemoryAssets.value = inMemoryAssets.value.map { asset ->
                if (asset.id == assetId) {
                    asset.copy(
                        title = cleanTitle,
                        category = category.name,
                        content = content.trim().take(12000),
                        projectId = projectId?.takeIf { it.isNotBlank() }?.take(128),
                        imageUri = imageUri?.takeIf { it.isNotBlank() }?.take(1000)
                    )
                } else asset
            }
            return Result.success(Unit)
        }

        var path = "users/unknown/assets/$assetId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("assets").document(assetId)
            path = docRef.path
            val update = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "category" to category.name,
                "content" to content.trim().take(12000),
                "projectId" to projectId?.takeIf { it.isNotBlank() }?.take(128),
                "imageUri" to imageUri?.takeIf { it.isNotBlank() }?.take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAsset(assetId: String): Result<Unit> {
        if (auth.currentUser == null) {
            inMemoryAssets.value = inMemoryAssets.value.filterNot { it.id == assetId }
            return Result.success(Unit)
        }

        var path = "users/unknown/assets/$assetId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("assets").document(assetId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDraft(draftId: String): Result<Unit> {
        if (auth.currentUser == null) {
            inMemoryDrafts.value = inMemoryDrafts.value.filterNot { it.id == draftId }
            return Result.success(Unit)
        }

        var path = "users/unknown/drafts/$draftId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("drafts").document(draftId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTimelineEvent(eventId: String): Result<Unit> {
        if (auth.currentUser == null) {
            inMemoryTimeline.value = inMemoryTimeline.value.filterNot { it.id == eventId }
            return Result.success(Unit)
        }

        var path = "users/unknown/timeline/$eventId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("timeline").document(eventId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun logFocusCompleted(label: String, minutes: Int): Result<Unit> {
        if (auth.currentUser == null) {
            logGuestTimeline(
                eventType = TimelineEventType.TASK_DONE,
                title = "Focus complete: $label",
                detail = "${minutes}m deep work session (Sandbox)",
                accent = AccentKey.CORAL
            )
            return Result.success(Unit)
        }

        return try {
            val uid = requireUserId()
            logTimelineInternal(
                uid = uid,
                eventType = TimelineEventType.TASK_DONE,
                title = "Focus complete: $label",
                detail = "${minutes}m deep work session",
                accent = AccentKey.CORAL
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/timeline_focus")
            Result.failure(e)
        }
    }

    suspend fun launchTemplate(template: WorkflowTemplate): Result<String> {
        val cleanTitle = template.title.take(80)
        val initials = cleanTitle.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "NX" }
            .take(3)

        if (auth.currentUser == null) {
            val localId = "guest_tpl_${UUID.randomUUID().toString().take(8)}"
            val project = ProjectItem(
                id = localId,
                title = cleanTitle,
                initials = initials,
                accentKey = template.accent.name,
                progress = 0L,
                summary = template.summary.take(300),
                stackApps = template.stackApps.take(20),
                notes = template.notes.take(4000)
            )
            inMemoryProjects.value = listOf(project) + inMemoryProjects.value
            val tasks = template.starterTasks.mapIndexed { idx, taskTitle ->
                DailyTask(
                    id = "guest_task_${UUID.randomUUID().toString().take(8)}",
                    title = taskTitle.take(120),
                    completed = false,
                    sortOrder = idx.toLong(),
                    projectId = localId
                )
            }
            inMemoryDailyTasks.value = inMemoryDailyTasks.value + tasks
            logGuestTimeline(
                eventType = TimelineEventType.PROJECT,
                title = "Launched recipe: ${template.title}",
                detail = "${template.stackApps.size} apps · ${template.starterTasks.size} tasks (Sandbox)",
                accent = template.accent
            )
            return Result.success(localId)
        }

        var path = "users/unknown/projects"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val projectRef = userRoot(uid).collection("projects").document()
            path = projectRef.path
            batch.set(
                projectRef,
                mapOf(
                    "title" to template.title.take(80),
                    "initials" to initials,
                    "accentKey" to template.accent.name,
                    "progress" to 0,
                    "summary" to template.summary.take(300),
                    "stackApps" to template.stackApps.take(20),
                    "notes" to template.notes.take(4000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            template.starterTasks.forEachIndexed { idx, taskTitle ->
                val taskRef = userRoot(uid).collection("daily_tasks").document()
                batch.set(
                    taskRef,
                    mapOf(
                        "title" to taskTitle.take(120),
                        "completed" to false,
                        "sortOrder" to idx,
                        "projectId" to projectRef.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val draftRef = userRoot(uid).collection("drafts").document()
            batch.set(
                draftRef,
                mapOf(
                    "title" to template.title.take(80),
                    "appsCount" to template.stackApps.size,
                    "progress" to 0,
                    "snapshotNote" to "Created from ${template.title} recipe",
                    "hoursLeft" to 24,
                    "projectId" to projectRef.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val timelineRef = userRoot(uid).collection("timeline").document()
            batch.set(
                timelineRef,
                mapOf(
                    "eventType" to TimelineEventType.PROJECT.name,
                    "title" to "Launched recipe: ${template.title}",
                    "detail" to "${template.stackApps.size} apps · ${template.starterTasks.size} tasks",
                    "accentKey" to template.accent.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(projectRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Decision Log ---
    suspend fun updateDecision(
        decisionId: String,
        title: String,
        decisionMade: String,
        rationale: String,
        alternatives: String,
        projectId: String? = null,
        aiSummary: String? = null
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        val cleanDecision = decisionMade.trim().take(2000)
        val cleanRationale = rationale.trim().take(4000)
        require(cleanTitle.isNotEmpty()) { "Decision title is required." }
        require(cleanDecision.isNotEmpty()) { "Decision choice is required." }
        require(cleanRationale.isNotEmpty()) { "Decision rationale is required." }

        if (auth.currentUser == null) {
            inMemoryDecisions.value = inMemoryDecisions.value.map { entry ->
                if (entry.id == decisionId) {
                    entry.copy(
                        title = cleanTitle,
                        decisionMade = cleanDecision,
                        rationale = cleanRationale,
                        alternatives = alternatives.trim().take(2000),
                        projectId = projectId?.takeIf { it.isNotBlank() }?.take(128),
                        aiSummary = aiSummary?.takeIf { it.isNotBlank() }?.take(2000)
                    )
                } else entry
            }
            return Result.success(Unit)
        }

        var path = "users/unknown/decisions/$decisionId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("decisions").document(decisionId)
            path = docRef.path
            val update = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "decisionMade" to cleanDecision,
                "rationale" to cleanRationale,
                "alternatives" to alternatives.trim().take(2000),
                "projectId" to projectId?.takeIf { it.isNotBlank() }?.take(128),
                "aiSummary" to aiSummary?.takeIf { it.isNotBlank() }?.take(2000),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createDecision(
        title: String,
        decisionMade: String,
        rationale: String,
        alternatives: String,
        projectId: String? = null,
        aiSummary: String? = null
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        val cleanDecision = decisionMade.trim().take(2000)
        val cleanRationale = rationale.trim().take(4000)
        require(cleanTitle.isNotEmpty()) { "Decision title is required." }
        require(cleanDecision.isNotEmpty()) { "Please describe what you decided." }
        require(cleanRationale.isNotEmpty()) { "Please capture why you made this decision." }

        if (auth.currentUser == null) {
            val localId = "guest_dec_${UUID.randomUUID().toString().take(8)}"
            val entry = DecisionEntry(
                id = localId,
                title = cleanTitle,
                decisionMade = cleanDecision,
                rationale = cleanRationale,
                alternatives = alternatives.trim().take(2000),
                projectId = projectId?.takeIf { it.isNotBlank() }?.take(128),
                aiSummary = aiSummary?.takeIf { it.isNotBlank() }?.take(2000)
            )
            inMemoryDecisions.value = listOf(entry) + inMemoryDecisions.value
            logGuestTimeline(
                eventType = TimelineEventType.DECISION,
                title = "Logged decision: $cleanTitle",
                detail = cleanDecision.take(120) + " (Sandbox)",
                accent = AccentKey.AMBER
            )
            return Result.success(Unit)
        }

        var path = "users/unknown/decisions"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("decisions").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "decisionMade" to cleanDecision,
                "rationale" to cleanRationale,
                "alternatives" to alternatives.trim().take(2000),
                "projectId" to projectId?.takeIf { it.isNotBlank() }?.take(128),
                "aiSummary" to aiSummary?.takeIf { it.isNotBlank() }?.take(2000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            logTimelineInternal(
                uid = uid,
                eventType = TimelineEventType.DECISION,
                title = "Logged decision: $cleanTitle",
                detail = cleanDecision.take(120),
                accent = AccentKey.AMBER
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDecision(decisionId: String): Result<Unit> {
        if (auth.currentUser == null) {
            inMemoryDecisions.value = inMemoryDecisions.value.filterNot { it.id == decisionId }
            return Result.success(Unit)
        }

        var path = "users/unknown/decisions/$decisionId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("decisions").document(decisionId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Stuck Solver History ---
    suspend fun saveStuckSolve(
        blocker: String,
        steps: List<String>,
        source: SolveSource,
        projectId: String? = null,
        stackTitle: String? = null,
        tools: List<String> = emptyList()
    ): Result<Unit> {
        val cleanSteps = steps.map { it.trim() }.filter { it.isNotEmpty() }.take(5)
        require(cleanSteps.isNotEmpty()) { "At least one action step is required." }

        if (auth.currentUser == null) {
            val localId = "guest_solve_${UUID.randomUUID().toString().take(8)}"
            val entry = StuckSolveEntry(
                id = localId,
                blocker = blocker.trim().take(500).ifBlank { "Workflow blocker" },
                steps = cleanSteps,
                source = source.name,
                projectId = projectId?.takeIf { it.isNotBlank() }?.take(128),
                stackTitle = stackTitle?.takeIf { it.isNotBlank() }?.take(120),
                tools = tools.take(15)
            )
            inMemoryStuckSolves.value = listOf(entry) + inMemoryStuckSolves.value
            logGuestTimeline(
                eventType = TimelineEventType.SOLVE,
                title = if (source == SolveSource.COMMAND_STACK) {
                    "Built Smart Stack: ${stackTitle ?: blocker.take(40)}"
                } else {
                    "Unblocked: ${blocker.take(44)}"
                },
                detail = "${cleanSteps.size} steps generated (Sandbox)",
                accent = AccentKey.CORAL
            )
            return Result.success(Unit)
        }

        var path = "users/unknown/stuck_solves"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("stuck_solves").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "blocker" to blocker.trim().take(500).ifBlank { "Workflow blocker" },
                "steps" to cleanSteps,
                "source" to source.name,
                "projectId" to projectId?.takeIf { it.isNotBlank() }?.take(128),
                "stackTitle" to stackTitle?.takeIf { it.isNotBlank() }?.take(120),
                "tools" to if (tools.isNotEmpty()) tools.take(15) else null,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            logTimelineInternal(
                uid = uid,
                eventType = TimelineEventType.SOLVE,
                title = if (source == SolveSource.COMMAND_STACK) {
                    "Built Smart Stack: ${stackTitle ?: blocker.take(40)}"
                } else {
                    "Unblocked: ${blocker.take(44)}"
                },
                detail = "${cleanSteps.size} steps generated",
                accent = AccentKey.CORAL
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStuckSolve(solveId: String): Result<Unit> {
        if (auth.currentUser == null) {
            inMemoryStuckSolves.value = inMemoryStuckSolves.value.filterNot { it.id == solveId }
            return Result.success(Unit)
        }

        var path = "users/unknown/stuck_solves/$solveId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("stuck_solves").document(solveId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Studio Playground Sessions ---
    suspend fun savePlaygroundSession(
        sessionId: String?,
        title: String,
        projectId: String?,
        modelId: String,
        effortKey: String,
        systemInstruction: String,
        temperature: Double,
        topP: Double,
        maxOutputTokens: Long,
        toolsEnabled: List<String>,
        messagesJson: String,
        messageCount: Int
    ): Result<String> {
        val cleanTitle = title.trim().ifBlank { "Untitled prompt" }.take(120)
        val cleanProjectId = projectId?.takeIf { it.isNotBlank() }?.take(128)
        val cleanModelId = modelId.trim().ifBlank { "gemini-4-hydrogen" }.take(64)
        val cleanEffort = effortKey.uppercase().takeIf { it in setOf("LOW", "HIGH", "MAX") } ?: "LOW"
        val cleanSystem = systemInstruction.trim().take(6000)
        val cleanTemp = temperature.coerceIn(0.0, 2.0)
        val cleanTopP = topP.coerceIn(0.05, 1.0)
        val cleanMaxTokens = maxOutputTokens.coerceIn(256L, 16384L)
        val cleanTools = toolsEnabled.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(10)
        val cleanJson = messagesJson.take(60000)
        val cleanCount = messageCount.coerceIn(0, 200)

        if (auth.currentUser == null) {
            val targetId = sessionId?.takeIf { it.isNotBlank() } ?: "guest_session_${UUID.randomUUID().toString().take(8)}"
            val updatedSession = PlaygroundSession(
                id = targetId,
                title = cleanTitle,
                projectId = cleanProjectId,
                modelId = cleanModelId,
                effortKey = cleanEffort,
                systemInstruction = cleanSystem,
                temperature = cleanTemp,
                topP = cleanTopP,
                maxOutputTokens = cleanMaxTokens,
                toolsEnabled = cleanTools,
                messagesJson = cleanJson,
                messageCount = cleanCount.toLong()
            )
            val currentList = inMemoryPlaygroundSessions.value.filterNot { it.id == targetId }
            inMemoryPlaygroundSessions.value = listOf(updatedSession) + currentList
            return Result.success(targetId)
        }

        var path = "users/unknown/playground_sessions"
        return try {
            val uid = requireUserId()
            val col = userRoot(uid).collection("playground_sessions")
            val isUpdate = !sessionId.isNullOrBlank()
            val docRef = if (isUpdate) col.document(sessionId) else col.document()
            path = docRef.path

            if (isUpdate) {
                val exists = try {
                    docRef.get().await().exists()
                } catch (_: Exception) {
                    false
                }
                if (exists) {
                    val update = mutableMapOf<String, Any?>(
                        "title" to cleanTitle,
                        "projectId" to (cleanProjectId ?: FieldValue.delete()),
                        "modelId" to cleanModelId,
                        "effortKey" to cleanEffort,
                        "systemInstruction" to cleanSystem,
                        "temperature" to cleanTemp,
                        "topP" to cleanTopP,
                        "maxOutputTokens" to cleanMaxTokens,
                        "toolsEnabled" to cleanTools,
                        "messagesJson" to cleanJson,
                        "messageCount" to cleanCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    docRef.update(update).await()
                    return Result.success(docRef.id)
                }
            }

            val payload = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "projectId" to cleanProjectId,
                "modelId" to cleanModelId,
                "effortKey" to cleanEffort,
                "systemInstruction" to cleanSystem,
                "temperature" to cleanTemp,
                "topP" to cleanTopP,
                "maxOutputTokens" to cleanMaxTokens,
                "toolsEnabled" to cleanTools,
                "messagesJson" to cleanJson,
                "messageCount" to cleanCount,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaygroundSession(sessionId: String): Result<Unit> {
        if (auth.currentUser == null) {
            inMemoryPlaygroundSessions.value = inMemoryPlaygroundSessions.value.filterNot { it.id == sessionId }
            return Result.success(Unit)
        }

        var path = "users/unknown/playground_sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("playground_sessions").document(sessionId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Starter Workspace ---
    suspend fun loadStarterWorkspace(): Result<Unit> {
        if (auth.currentUser == null) {
            inMemoryProjects.value = seedGuestProjects()
            inMemoryDailyTasks.value = seedGuestTasks()
            inMemoryDrafts.value = seedGuestDrafts()
            inMemoryAssets.value = seedGuestAssets()
            inMemoryDecisions.value = seedGuestDecisions()
            inMemoryTimeline.value = seedGuestTimeline()
            return Result.success(Unit)
        }

        return try {
            val uid = requireUserId()
            val batch = db.batch()

            val projects = listOf(
                Triple("brand_film", "Brand film", AccentKey.VIOLET) to Triple(
                    "BF",
                    62,
                    listOf("Figma", "Premiere", "After Effects", "GitHub")
                ),
                Triple("app_redesign", "App redesign", AccentKey.CORAL) to Triple(
                    "AR",
                    35,
                    listOf("Figma", "Android Studio", "Linear")
                ),
                Triple("launch_site", "Launch site", AccentKey.MINT) to Triple(
                    "LS",
                    88,
                    listOf("Framer", "GitHub", "Vercel")
                )
            )
            for ((meta, details) in projects) {
                val ref = userRoot(uid).collection("projects").document(meta.first)
                batch.set(
                    ref,
                    mapOf(
                        "title" to meta.second,
                        "initials" to details.first,
                        "accentKey" to meta.third.name,
                        "progress" to details.second,
                        "summary" to "Active creative sprint synced in NEXORA.",
                        "stackApps" to details.third,
                        "notes" to "Double-check exports and specs before sharing.",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val tasks = listOf(
                "Export brand film v2",
                "Send specs to GitHub",
                "Reply to client notes"
            )
            tasks.forEachIndexed { idx, taskTitle ->
                val ref = userRoot(uid).collection("daily_tasks").document("starter_task_$idx")
                batch.set(
                    ref,
                    mapOf(
                        "title" to taskTitle,
                        "completed" to false,
                        "sortOrder" to idx,
                        "projectId" to if (idx == 0) "brand_film" else if (idx == 1) "app_redesign" else "launch_site",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val draftRef = userRoot(uid).collection("drafts").document("latest")
            batch.set(
                draftRef,
                mapOf(
                    "title" to "Brand film",
                    "appsCount" to 4,
                    "progress" to 62,
                    "snapshotNote" to "Auto-saved working stack with 4 active tools.",
                    "hoursLeft" to 23,
                    "projectId" to "brand_film",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val timelineRef = userRoot(uid).collection("timeline").document("starter_welcome")
            batch.set(
                timelineRef,
                mapOf(
                    "eventType" to TimelineEventType.PROJECT.name,
                    "title" to "Loaded NEXORA starter workspace",
                    "detail" to "3 projects · 3 Daily Top 3 tasks · 1 auto-draft",
                    "accentKey" to AccentKey.VIOLET.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/starter_batch")
            Result.failure(e)
        }
    }

    private fun logGuestTimeline(
        eventType: TimelineEventType,
        title: String,
        detail: String,
        accent: AccentKey
    ) {
        val event = TimelineEvent(
            id = "guest_time_${UUID.randomUUID().toString().take(8)}",
            eventType = eventType.name,
            title = title,
            detail = detail,
            accentKey = accent.name,
            createdAt = Timestamp.now()
        )
        inMemoryTimeline.value = listOf(event) + inMemoryTimeline.value
    }

    private suspend fun logTimelineInternal(
        uid: String,
        eventType: TimelineEventType,
        title: String,
        detail: String,
        accent: AccentKey
    ) {
        try {
            val docRef = userRoot(uid).collection("timeline").document()
            docRef.set(
                mapOf(
                    "eventType" to eventType.name,
                    "title" to title.trim().take(120),
                    "detail" to detail.trim().take(400),
                    "accentKey" to accent.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/timeline")
        }
    }

    companion object {
        fun seedGuestProjects(): List<ProjectItem> = listOf(
            ProjectItem(
                id = "sandbox_proj_1",
                title = "Cyberpunk Web App",
                initials = "CW",
                accentKey = AccentKey.VIOLET.name,
                progress = 68L,
                summary = "Full-stack real-time creative web dashboard with multi-AI synthesis.",
                stackApps = listOf("Jetpack Compose", "Gemini 4", "Groq Llama 3.3", "Figma"),
                notes = "AgentForge council approved core design spec. Testing liquid glass controls."
            ),
            ProjectItem(
                id = "sandbox_proj_2",
                title = "AI Council System",
                initials = "AC",
                accentKey = AccentKey.MINT.name,
                progress = 85L,
                summary = "Four specialized AI models collaborating in round-table consensus.",
                stackApps = listOf("OpenRouter", "Groq", "Firebase AI Logic", "Android Studio"),
                notes = "Chief Architect, Speed Challenger, Deep Reasoner, and Master Arbiter active."
            ),
            ProjectItem(
                id = "sandbox_proj_3",
                title = "Design System Tokens",
                initials = "DS",
                accentKey = AccentKey.AMBER.name,
                progress = 42L,
                summary = "WCAG AAA compliant neo-brutalist palette and tactile physical widgets.",
                stackApps = listOf("Material 3", "Canvas", "AudioTrack", "Space Grotesk"),
                notes = "Animated hanging lamp, brass focus gong, and kinetic aura orb verified."
            )
        )

        fun seedGuestTasks(): List<DailyTask> = listOf(
            DailyTask(
                id = "sandbox_task_1",
                title = "Pull the hanging lamp to toggle light & dark mode",
                completed = false,
                sortOrder = 0L,
                projectId = "sandbox_proj_3"
            ),
            DailyTask(
                id = "sandbox_task_2",
                title = "Launch AgentForge to run a 4-agent synthesis mission",
                completed = false,
                sortOrder = 1L,
                projectId = "sandbox_proj_2"
            ),
            DailyTask(
                id = "sandbox_task_3",
                title = "Test liquid glass effort bar in AI Studio Playground",
                completed = true,
                sortOrder = 2L,
                projectId = "sandbox_proj_1"
            )
        )

        fun seedGuestDrafts(): List<WorkspaceDraft> = listOf(
            WorkspaceDraft(
                id = "latest",
                title = "Cyberpunk Web App",
                appsCount = 4L,
                progress = 68L,
                snapshotNote = "Guest sandbox in-memory snapshot with active multi-AI stack",
                hoursLeft = 24L,
                projectId = "sandbox_proj_1"
            )
        )

        fun seedGuestAssets(): List<AssetItem> = listOf(
            AssetItem(
                id = "sandbox_asset_1",
                title = "Multi-Agent Council Architecture",
                category = AssetCategory.SPEC.name,
                content = "# AgentForge Council Architecture\n\n1. **Chief Architect (Gemini 4 Hydrogen)**: System decomposition & master spec.\n2. **Speed Challenger (Groq Llama 3.3)**: Low-latency stress-testing & counter-proposals.\n3. **Deep Reasoner (OpenRouter DeepSeek R1)**: Chain-of-thought mathematical proof & edge cases.\n4. **Master Arbiter (Gemini 4 Max)**: Unifying final synthesis.\n",
                projectId = "sandbox_proj_2"
            ),
            AssetItem(
                id = "sandbox_asset_2",
                title = "Neo-Brutalist Color Tokens",
                category = AssetCategory.CODE.name,
                content = "val BrandViolet = Color(0xFF8B7CFF)\nval BrandMint = Color(0xFF00E5A3)\nval BrandAmber = Color(0xFFFFC24D)\nval BrandCoral = Color(0xFFFF5252)\nval InkBlack = Color(0xFF14121A)",
                projectId = "sandbox_proj_3"
            )
        )

        fun seedGuestDecisions(): List<DecisionEntry> = listOf(
            DecisionEntry(
                id = "sandbox_dec_1",
                title = "Multi-Provider AI Architecture with Guest Sandbox",
                decisionMade = "Support Gemini, Groq, and OpenRouter with non-compulsory in-memory guest mode.",
                rationale = "Allows users to explore the complete app with zero sign-in barrier, while preserving zero-trust cloud sync for signed-in creators.",
                alternatives = "Forced Google sign-in only; or local SQLite without cloud sync.",
                projectId = "sandbox_proj_1",
                aiSummary = "Maximum adoption with clean security boundaries."
            )
        )

        fun seedGuestTimeline(): List<TimelineEvent> = listOf(
            TimelineEvent(
                id = "sandbox_time_1",
                eventType = TimelineEventType.PROJECT.name,
                title = "Welcome to NEXORA Sandbox",
                detail = "Explore without sign-in · In-memory mode active",
                accentKey = AccentKey.VIOLET.name,
                createdAt = Timestamp.now()
            ),
            TimelineEvent(
                id = "sandbox_time_2",
                eventType = TimelineEventType.SOLVE.name,
                title = "AgentForge Council Ready",
                detail = "Gemini, Groq, OpenRouter primed for missions",
                accentKey = AccentKey.MINT.name,
                createdAt = Timestamp.now()
            )
        )
    }
}
