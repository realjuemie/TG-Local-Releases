package com.tgdownloader.app.ui

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.tgdownloader.app.domain.model.DownloadTask
import org.json.JSONObject

/** Incremental, transaction-backed history. Legacy preferences remain available until migration commits. */
internal class TaskHistoryStore(context: Context) : SQLiteOpenHelper(context, "task-history.db", null, 1) {
    private var previous: Map<String, DownloadTask> = emptyMap()
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE tasks (id TEXT PRIMARY KEY, position INTEGER NOT NULL, payload TEXT NOT NULL)")
        db.execSQL("CREATE TABLE metadata (name TEXT PRIMARY KEY, value INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    @Synchronized fun readAll(): List<JSONObject>? {
        val db = readableDatabase
        db.rawQuery("SELECT value FROM metadata WHERE name='migrated'", null).use { if (!it.moveToFirst()) return null }
        return db.rawQuery("SELECT payload FROM tasks ORDER BY position", null).use { cursor ->
            buildList { while (cursor.moveToNext()) runCatching { JSONObject(cursor.getString(0)) }.getOrNull()?.let(::add) }
        }
    }

    @Synchronized fun save(tasks: List<DownloadTask>, encode: (DownloadTask) -> JSONObject) {
        val db = writableDatabase
        val next = tasks.associateBy(DownloadTask::id)
        db.beginTransaction()
        try {
            // Read persisted ids too, so removals work on the first save after process restart.
            val oldIds = db.rawQuery("SELECT id FROM tasks", null).use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
            }
            oldIds.filterNot(next::containsKey).forEach { db.delete("tasks", "id=?", arrayOf(it)) }
            tasks.forEachIndexed { index, task ->
                if (previous[task.id] != task) {
                    db.insertWithOnConflict("tasks", null, ContentValues().apply {
                        put("id", task.id); put("position", index); put("payload", encode(task).toString())
                    }, SQLiteDatabase.CONFLICT_REPLACE)
                } else {
                    db.update("tasks", ContentValues().apply { put("position", index) }, "id=? AND position<>?", arrayOf(task.id, index.toString()))
                }
            }
            db.execSQL("INSERT OR REPLACE INTO metadata(name,value) VALUES('migrated',1)")
            db.setTransactionSuccessful()
            previous = next
        } finally { db.endTransaction() }
    }
}
