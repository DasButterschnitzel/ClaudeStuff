package dev.tmp.handback

import android.content.Context
import dev.tmp.handback.data.ArchiveImporter
import dev.tmp.handback.data.Assist
import dev.tmp.handback.data.Db
import dev.tmp.handback.data.JobRepository
import dev.tmp.handback.data.PhotoStore
import dev.tmp.handback.data.SettingsRepository
import dev.tmp.handback.export.Exporter

/** Hand-wired dependencies. One instance per process, created lazily by [HandbackApp]. */
class AppGraph(context: Context, dbName: String? = Db.NAME) {
    val app: Context = context.applicationContext
    val db = Db(app, dbName)
    val repo = JobRepository(db)
    val photos = PhotoStore(app, db)
    val settings = SettingsRepository(app)
    val exporter = Exporter(app, photos)
    val importer = ArchiveImporter(app, photos, repo)
    val assist = Assist(app, photos)
}
