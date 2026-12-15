package dev.tmp.handback.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import dev.tmp.handback.domain.engine.DomainError
import dev.tmp.handback.domain.engine.Engine
import dev.tmp.handback.domain.engine.Outcome
import dev.tmp.handback.domain.engine.Reducer
import dev.tmp.handback.domain.event.Event
import dev.tmp.handback.domain.event.EventJson
import dev.tmp.handback.domain.event.ItemEdited
import dev.tmp.handback.domain.event.ItemField
import dev.tmp.handback.domain.archive.Snapshot
import dev.tmp.handback.domain.model.JobKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.domain.query.JobStatus
import dev.tmp.handback.domain.query.Queries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

/** A job as the UI sees it: replayed state plus the event history used for undo. */
data class JobDoc(val state: JobState, val history: List<Event>)

data class JobRow(
    val id: String,
    val kind: JobKind,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val example: Boolean,
    val importedAt: Long?,
    val importedCreatedAt: Long?,
    val importedVersion: String?,
    val left: Int,
    val blocked: Int,
    val status: JobStatus,
    val coverPhotoId: String?,
)

/** Thrown when an event list loaded from disk no longer replays (corruption); surfaced as a recoverable error. */
class JobUnreadable(val jobId: String, cause: Throwable?) : Exception(cause)

/**
 * Serializes all writes through one mutex. A command is validated against the in-memory state by the engine,
 * then its events are appended in one SQLite transaction (INSERT OR IGNORE on the per-job event id, so a retried
 * write can never double-apply), and only after the commit does the in-memory state advance.
 */
class JobRepository(private val db: Db, val engine: Engine = Engine()) {

    private val mutex = Mutex()
    private val docs = HashMap<String, MutableStateFlow<JobDoc?>>()
    private val _jobs = MutableStateFlow<List<JobRow>>(emptyList())
    val jobs: StateFlow<List<JobRow>> = _jobs.asStateFlow()

    suspend fun refreshList() = withContext(Dispatchers.IO) { _jobs.value = readRows() }

    private fun readRows(): List<JobRow> {
        val out = ArrayList<JobRow>()
        db.readableDatabase.rawQuery(
            "SELECT id, kind, title, created_at, updated_at, example, imported_at, imported_created_at, imported_version, left_count, blocked_count, status, cover_photo FROM job ORDER BY updated_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) out += JobRow(
                c.getString(0), JobKind.valueOf(c.getString(1)), c.getString(2), c.getLong(3), c.getLong(4), c.getInt(5) == 1,
                if (c.isNull(6)) null else c.getLong(6), if (c.isNull(7)) null else c.getLong(7), c.getString(8),
                c.getInt(9), c.getInt(10), runCatching { JobStatus.valueOf(c.getString(11)) }.getOrDefault(JobStatus.EMPTY),
                c.getString(12),
            )
        }
        return out
    }

    private fun flow(jobId: String): MutableStateFlow<JobDoc?> = synchronized(docs) { docs.getOrPut(jobId) { MutableStateFlow(null) } }

    fun observe(jobId: String): StateFlow<JobDoc?> = flow(jobId)

    /** Loads (or reloads) a job by replaying its events. */
    suspend fun load(jobId: String): JobDoc? = withContext(Dispatchers.IO) {
        val events = readEvents(jobId) ?: return@withContext null
        val state = try {
            Reducer.replay(jobId, events)
        } catch (e: Exception) { throw JobUnreadable(jobId, e) }
        JobDoc(state, events).also { flow(jobId).value = it }
    }

    private fun readEvents(jobId: String): List<Event>? {
        db.readableDatabase.rawQuery("SELECT 1 FROM job WHERE id = ?", arrayOf(jobId)).use { if (!it.moveToFirst()) return null }
        val out = ArrayList<Event>()
        db.readableDatabase.rawQuery("SELECT body FROM event WHERE job_id = ? ORDER BY seq", arrayOf(jobId)).use { c ->
            while (c.moveToNext()) out += EventJson.json.decodeFromString(Event.serializer(), c.getString(0))
        }
        return out
    }

    private suspend fun current(jobId: String): JobDoc = observe(jobId).value ?: load(jobId) ?: throw NoSuchElementException(jobId)

    /** Runs a command against the latest state. Returns the domain error, or null on success. */
    suspend fun execute(jobId: String, command: (Engine, JobDoc) -> Outcome): DomainError? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val doc = current(jobId)
            when (val o = command(engine, doc)) {
                is Outcome.Err -> o.error
                is Outcome.Ok -> {
                    if (o.result.events.isNotEmpty()) {
                        persist(jobId, o.result.events, o.result.state, newJob = null, history = doc.history + o.result.events)
                        flow(jobId).value = JobDoc(o.result.state, doc.history + o.result.events)
                        _jobs.value = readRows()
                    }
                    null
                }
            }
        }
    }

    suspend fun undo(jobId: String): DomainError? = execute(jobId) { e, d -> e.undo(d.state, d.history) }

    /** Creates a job from a fresh event list (new job, imported snapshot, template, example). Never overwrites. */
    suspend fun createFromEvents(
        events: List<Event>, example: Boolean = false, imported: Triple<Long, Long, String>? = null, jobId: String = UUID.randomUUID().toString(),
    ): String = mutex.withLock {
        withContext(Dispatchers.IO) {
            val state = Reducer.replay(jobId, events)
            persist(jobId, events, state, newJob = NewJob(example, imported), history = events)
            flow(jobId).value = JobDoc(state, events)
            _jobs.value = readRows()
            jobId
        }
    }

    suspend fun createJob(title: String, kind: JobKind = JobKind.JOB, setup: (Engine, JobState) -> Outcome? = { _, _ -> null }): Result<String> =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val jobId = UUID.randomUUID().toString()
                val created = engine.createJob(jobId, title, kind)
                if (created !is Outcome.Ok) return@withContext Result.failure(IllegalStateException((created as Outcome.Err).error.toString()))
                var state = created.result.state
                val events = ArrayList(created.result.events)
                when (val more = setup(engine, state)) {
                    null -> {}
                    is Outcome.Err -> return@withContext Result.failure(IllegalStateException(more.error.toString()))
                    is Outcome.Ok -> { state = more.result.state; events += more.result.events }
                }
                persist(jobId, events, state, NewJob(false, null), history = events)
                flow(jobId).value = JobDoc(state, events)
                _jobs.value = readRows()
                Result.success(jobId)
            }
        }

    private data class NewJob(val example: Boolean, val imported: Triple<Long, Long, String>?)

    private fun persist(jobId: String, events: List<Event>, state: JobState, newJob: NewJob?, history: List<Event>) {
        val w = db.writableDatabase
        w.beginTransaction()
        try {
            val now = System.currentTimeMillis()
            val sum = Queries.summary(state)
            if (newJob != null) {
                w.insertOrThrow("job", null, ContentValues().apply {
                    put("id", jobId); put("kind", state.kind.name); put("title", state.title)
                    put("created_at", now); put("updated_at", now); put("example", if (newJob.example) 1 else 0)
                    newJob.imported?.let { (at, created, version) -> put("imported_at", at); put("imported_created_at", created); put("imported_version", version) }
                })
            }
            var seq = w.rawQuery("SELECT COALESCE(MAX(seq), 0) FROM event WHERE job_id = ?", arrayOf(jobId)).use { c -> c.moveToFirst(); c.getLong(0) }
            for (e in events) {
                val id = w.insertWithOnConflict("event", null, ContentValues().apply {
                    put("job_id", jobId); put("seq", seq + 1); put("event_id", e.id)
                    put("body", EventJson.json.encodeToString(Event.serializer(), e))
                }, SQLiteDatabase.CONFLICT_IGNORE)
                if (id != -1L) seq++
            }
            w.update("job", ContentValues().apply {
                put("title", state.title); put("kind", state.kind.name); put("updated_at", now)
                put("left_count", sum.left); put("blocked_count", sum.unitsBlocked + sum.tasksBlocked); put("status", sum.status.name)
                put("cover_photo", state.liveRooms.firstNotNullOfOrNull { r -> state.viewsOf(r.id).firstOrNull()?.current?.photo?.photoId })
            }, "id = ?", arrayOf(jobId))
            // Reference counts: every photo the state can still show or restore by undo stays referenced.
            w.delete("photo_ref", "job_id = ?", arrayOf(jobId))
            for (p in referencedPhotos(state, history)) {
                w.insertWithOnConflict("photo_ref", null, ContentValues().apply { put("photo_id", p); put("job_id", jobId) }, SQLiteDatabase.CONFLICT_IGNORE)
            }
            w.setTransactionSuccessful()
        } finally {
            w.endTransaction()
        }
    }

    /** Permanently deletes the job, its events and its photo references. Unshared photos are collected after. */
    suspend fun delete(jobId: String) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val w = db.writableDatabase
            w.beginTransaction()
            try {
                w.delete("photo_ref", "job_id = ?", arrayOf(jobId))
                w.delete("event", "job_id = ?", arrayOf(jobId))
                w.delete("job", "id = ?", arrayOf(jobId))
                w.setTransactionSuccessful()
            } finally { w.endTransaction() }
            synchronized(docs) { docs.remove(jobId)?.value = null }
            _jobs.value = readRows()
        }
    }

    suspend fun deleteAll() = mutex.withLock {
        withContext(Dispatchers.IO) {
            val w = db.writableDatabase
            w.beginTransaction()
            try {
                w.delete("photo_ref", null, null); w.delete("event", null, null); w.delete("job", null, null)
                w.setTransactionSuccessful()
            } finally { w.endTransaction() }
            synchronized(docs) { docs.values.forEach { it.value = null }; docs.clear() }
            _jobs.value = emptyList()
        }
    }

    suspend fun markExample(jobId: String) = withContext(Dispatchers.IO) {
        db.writableDatabase.update("job", ContentValues().apply { put("example", 1) }, "id = ?", arrayOf(jobId))
        _jobs.value = readRows()
    }

    fun eventCount(jobId: String): Int =
        db.readableDatabase.rawQuery("SELECT COUNT(*) FROM event WHERE job_id = ?", arrayOf(jobId)).use { it.moveToFirst(); it.getInt(0) }

    companion object {
        /** Photos the state shows plus every photo an undo could bring back. */
        fun referencedPhotos(s: JobState, history: List<Event>): Set<String> = buildSet {
            s.views.values.forEach { v -> v.revisions.forEach { add(it.photo.photoId) } }
            s.items.values.forEach { it.detailPhotoId?.let(::add); it.sourcePhotoId?.let(::add) }
            s.afterPhotos.values.forEach { add(it.photo.photoId) }
            addAll(Snapshot.referencedPhotos(history))
            history.forEach { e -> if (e is ItemEdited && (e.field == ItemField.DETAIL_PHOTO || e.field == ItemField.SOURCE_PHOTO)) e.from?.let(::add) }
        }
    }
}
