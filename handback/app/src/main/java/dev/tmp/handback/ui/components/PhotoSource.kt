package dev.tmp.handback.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.res.stringResource
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import dev.tmp.handback.R
import dev.tmp.handback.ui.LocalGraph
import java.io.File
import java.util.UUID

class PhotoSource(val pick: () -> Unit, val pickMany: () -> Unit, val take: () -> Unit, val canTake: Boolean)

/**
 * Photo Picker (no storage permission) and the user's own camera app writing to a scoped file this app owns
 * (no camera permission). The pending capture path is saved so a result still arrives after process death.
 * [onPicked] receives content URIs; the caller imports them and [onDone] cleans the camera copy afterwards.
 */
@Composable
fun rememberPhotoSource(
    maxMany: Int = 8,
    onMessage: (String) -> Unit,
    onPicked: (uris: List<Uri>, cleanup: () -> Unit) -> Unit,
): PhotoSource {
    val ctx = LocalContext.current
    val graph = LocalGraph.current
    val cancelled = stringResource(R.string.photo_cancelled)
    val noCamera = stringResource(R.string.photo_no_camera)
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }

    val pickOne = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) onMessage(cancelled) else onPicked(listOf(uri)) {}
    }
    val pickMany = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxMany.coerceAtLeast(2))) { uris ->
        if (uris.isEmpty()) onMessage(cancelled) else onPicked(uris) {}
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = pendingPath?.let(::File)
        pendingPath = null
        if (!ok || f == null || !f.isFile || f.length() == 0L) {
            f?.delete(); onMessage(cancelled)
        } else {
            onPicked(listOf(Uri.fromFile(f))) { f.delete() }
        }
    }
    val canTake = remember { Intent(MediaStore.ACTION_IMAGE_CAPTURE).resolveActivity(ctx.packageManager) != null }
    val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    return PhotoSource(
        pick = { pickOne.launch(request) },
        pickMany = { if (maxMany <= 1) pickOne.launch(request) else pickMany.launch(request) },
        take = {
            val f = File(graph.photos.cameraDir, "capture-${UUID.randomUUID()}.jpg")
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
            pendingPath = f.path
            try { camera.launch(uri) } catch (e: ActivityNotFoundException) {
                pendingPath = null; onMessage(noCamera)
            } catch (e: SecurityException) {
                pendingPath = null; onMessage(noCamera)
            }
        },
        canTake = canTake,
    )
}
