package dev.tmp.handback.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Local event store. Every job is an append-only list of immutable events; state is always rebuilt by replay.
 * Schema changes are explicit forward migrations. There is no destructive fallback: an unknown version or a
 * downgrade fails loudly instead of wiping the user's jobs.
 */
class Db(context: Context, name: String? = NAME) : SQLiteOpenHelper(context, name, null, VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        for (v in 1..VERSION) MIGRATIONS.getValue(v)(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        for (v in (oldVersion + 1)..newVersion) {
            val step = MIGRATIONS[v] ?: throw IllegalStateException("No migration to schema $v")
            step(db)
        }
    }

    companion object {
        const val NAME = "handback.db"
        const val VERSION = 1

        /** Migration to version N creates or alters what version N needs. Never drop user data. */
        val MIGRATIONS: Map<Int, (SQLiteDatabase) -> Unit> = mapOf(
            1 to { db ->
                db.execSQL(
                    """CREATE TABLE job(
                        id TEXT PRIMARY KEY NOT NULL,
                        kind TEXT NOT NULL,
                        title TEXT NOT NULL,
                        created_at INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL,
                        example INTEGER NOT NULL DEFAULT 0,
                        imported_at INTEGER,
                        imported_created_at INTEGER,
                        imported_version TEXT,
                        left_count INTEGER NOT NULL DEFAULT 0,
                        blocked_count INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL DEFAULT 'EMPTY',
                        cover_photo TEXT)"""
                )
                db.execSQL(
                    """CREATE TABLE event(
                        job_id TEXT NOT NULL REFERENCES job(id) ON DELETE CASCADE,
                        seq INTEGER NOT NULL,
                        event_id TEXT NOT NULL,
                        body TEXT NOT NULL,
                        PRIMARY KEY(job_id, seq),
                        UNIQUE(job_id, event_id))"""
                )
                db.execSQL(
                    """CREATE TABLE photo(
                        id TEXT PRIMARY KEY NOT NULL,
                        ext TEXT NOT NULL,
                        width INTEGER NOT NULL,
                        height INTEGER NOT NULL,
                        bytes INTEGER NOT NULL,
                        sha256 TEXT NOT NULL,
                        created_at INTEGER NOT NULL)"""
                )
                db.execSQL("CREATE INDEX photo_sha ON photo(sha256)")
                db.execSQL(
                    """CREATE TABLE photo_ref(
                        photo_id TEXT NOT NULL REFERENCES photo(id),
                        job_id TEXT NOT NULL REFERENCES job(id) ON DELETE CASCADE,
                        PRIMARY KEY(photo_id, job_id))"""
                )
            },
        )
    }
}
