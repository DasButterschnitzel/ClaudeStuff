package dev.tmp.handback.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.tmp.handback.AppGraph
import dev.tmp.handback.R
import dev.tmp.handback.data.AppSettings
import dev.tmp.handback.data.ArchiveImporter
import dev.tmp.handback.data.ExampleSeeder
import dev.tmp.handback.data.JobDoc
import dev.tmp.handback.data.JobUnreadable
import dev.tmp.handback.data.PhotoStore
import dev.tmp.handback.domain.engine.DomainError
import dev.tmp.handback.domain.engine.Engine
import dev.tmp.handback.domain.engine.Outcome
import dev.tmp.handback.domain.model.PhotoRef
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

val LocalGraph = staticCompositionLocalOf<AppGraph> { error("AppGraph not provided") }

/** A one-off message for the snackbar; [undo] adds an Undo action that appends a compensating event. */
class UiMessage(val undo: Boolean = false, val render: (Context) -> String)

fun msg(res: Int, vararg args: Any, undo: Boolean = false) = UiMessage(undo) { it.getString(res, *args) }

fun errorText(ctx: Context, e: DomainError): String = when (e) {
    DomainError.JobIsClosed -> ctx.getString(R.string.error_closed)
    is DomainError.NotEnough -> ctx.getString(R.string.error_not_enough, e.available)
    is DomainError.BelowAccounted -> ctx.getString(R.string.qty_below_accounted, e.accounted)
    DomainError.BlankName -> ctx.getString(R.string.item_label_required)
    DomainError.NothingToUndo -> ctx.getString(R.string.nothing_to_undo)
    DomainError.EmptyJob -> ctx.getString(R.string.close_empty)
    DomainError.SplitHasCounts -> ctx.getString(R.string.item_split_counts)
    else -> ctx.getString(R.string.error_generic)
}

fun importFailureText(ctx: Context, f: PhotoStore.Failure): String = ctx.getString(
    when (f) {
        PhotoStore.Failure.ACCESS_LOST -> R.string.import_access_lost
        PhotoStore.Failure.NOT_AN_IMAGE -> R.string.import_not_image
        PhotoStore.Failure.DAMAGED -> R.string.import_damaged
        PhotoStore.Failure.TOO_LARGE -> R.string.import_too_large
        PhotoStore.Failure.NO_SPACE -> R.string.import_no_space
        PhotoStore.Failure.UNSUPPORTED -> R.string.import_unsupported
    }
)

class AppViewModel(val graph: AppGraph) : ViewModel() {
    val settings: StateFlow<AppSettings?> = graph.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val jobs = graph.repo.jobs
    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            graph.repo.refreshList()
            val s = graph.settings.settings.stateIn(viewModelScope).value
            if (!s.exampleSeeded) {
                runCatching { ExampleSeeder(graph).seed() }
                graph.settings.setExampleSeeded(true)
            }
        }
    }

    fun say(m: UiMessage) { _messages.tryEmit(m) }

    fun restoreExample() = viewModelScope.launch {
        runCatching { ExampleSeeder(graph).seed() }.onSuccess { say(msg(R.string.settings_example_done)) }
            .onFailure { say(msg(R.string.error_generic)) }
    }

    suspend fun stageArchive(uri: Uri): ArchiveImporter.StageResult = graph.importer.stage(uri)

    suspend fun commitArchive(stagingId: String): String? = graph.importer.commit(stagingId)

    suspend fun deleteJob(jobId: String) {
        graph.repo.delete(jobId)
        graph.photos.collectGarbage(graceMs = 0)
        graph.photos.cleanTemporary()
    }

    suspend fun deleteAll() {
        graph.repo.deleteAll()
        graph.photos.collectGarbage(graceMs = 0)
        graph.photos.cleanTemporary()
        graph.settings.setExampleSeeded(true)
    }

    fun resetSettings() = viewModelScope.launch {
        graph.settings.reset(); graph.settings.setExampleSeeded(true); say(msg(R.string.settings_reset_done))
    }
}

class JobViewModel(val graph: AppGraph, val jobId: String) : ViewModel() {
    val doc: StateFlow<JobDoc?> = graph.repo.observe(jobId)
    val missing = MutableStateFlow(false)
    val unreadable = MutableStateFlow(false)
    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    init { reload() }

    fun reload() = viewModelScope.launch {
        try {
            if (graph.repo.load(jobId) == null) missing.value = true
        } catch (e: JobUnreadable) {
            unreadable.value = true
        }
    }

    fun say(m: UiMessage) { _messages.tryEmit(m) }

    /** Runs a command; shows [ok] on success (with Undo if requested) or a plain-language error. */
    fun run(ok: UiMessage? = null, cmd: (Engine, JobDoc) -> Outcome) = viewModelScope.launch { runAwait(ok, cmd) }

    suspend fun runAwait(ok: UiMessage? = null, cmd: (Engine, JobDoc) -> Outcome): DomainError? {
        val err = graph.repo.execute(jobId, cmd)
        if (err != null) _messages.emit(UiMessage { errorText(it, err) }) else ok?.let { _messages.emit(it) }
        return err
    }

    fun undo() = viewModelScope.launch {
        val err = graph.repo.undo(jobId)
        _messages.emit(if (err == null) msg(R.string.undone) else UiMessage { errorText(it, err) })
    }

    /** Imports one picture; failures are reported in plain language and nothing else changes. */
    suspend fun importPhoto(uri: Uri): PhotoRef? = when (val r = graph.photos.importUri(uri)) {
        is PhotoStore.Imported.Ok -> r.ref
        is PhotoStore.Imported.Failed -> { _messages.emit(UiMessage { importFailureText(it, r.why) }); null }
    }

    suspend fun importPhotos(uris: List<Uri>): List<PhotoRef> {
        val out = ArrayList<PhotoRef>()
        var failed = 0
        for (u in uris) when (val r = graph.photos.importUri(u)) {
            is PhotoStore.Imported.Ok -> out += r.ref
            is PhotoStore.Imported.Failed -> { failed++; if (r.why == PhotoStore.Failure.NO_SPACE) break }
        }
        if (failed > 0) _messages.emit(UiMessage { it.resources.getQuantityString(R.plurals.import_some_failed, failed, failed) })
        return out
    }
}

@Composable
fun jobViewModel(graph: AppGraph, jobId: String): JobViewModel =
    viewModel(key = "job-$jobId", factory = viewModelFactory { initializer { JobViewModel(graph, jobId) } })

@Composable
fun appViewModel(graph: AppGraph): AppViewModel =
    viewModel(key = "app", factory = viewModelFactory { initializer { AppViewModel(graph) } })
