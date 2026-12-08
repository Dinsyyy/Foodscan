package com.dinsy.foodscan.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class ScanEntity(
    val timestamp: Long,
    val rawText: String,
    val source: String,
    val productName: String?,
    val barcode: String?,
    val nutriScore: String?,
    val novaGroup: Int?,
    val hasIngredients: Boolean,
    val matchesJson: String,
)

class ScanDatabase private constructor(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "foodscan.db",
    null,
    VERSION,
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE scans (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp INTEGER NOT NULL,
                rawText TEXT NOT NULL,
                source TEXT NOT NULL,
                productName TEXT,
                barcode TEXT,
                nutriScore TEXT,
                novaGroup INTEGER,
                hasIngredients INTEGER NOT NULL,
                matchesJson TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE off_products (
                barcode TEXT PRIMARY KEY,
                body TEXT NOT NULL,
                savedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS scans")
        db.execSQL("DROP TABLE IF EXISTS off_products")
        onCreate(db)
    }

    fun loadOffProduct(barcode: String, maxAgeMs: Long): String? {
        readableDatabase.query(
            "off_products", arrayOf("body"),
            "barcode = ? AND savedAt >= ?",
            arrayOf(barcode, (System.currentTimeMillis() - maxAgeMs).toString()),
            null, null, null,
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    fun saveOffProduct(barcode: String, body: String) {
        writableDatabase.insertWithOnConflict(
            "off_products", null,
            ContentValues().apply {
                put("barcode", barcode)
                put("body", body)
                put("savedAt", System.currentTimeMillis())
            },
            SQLiteDatabase.CONFLICT_REPLACE,
        )
    }

    fun loadAll(): List<ScanEntity> {
        val rows = ArrayList<ScanEntity>()
        readableDatabase.query(
            "scans", null, null, null, null, null, "timestamp DESC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows.add(
                    ScanEntity(
                        timestamp = cursor.getLong(cursor.getColumnIndexOrThrow("timestamp")),
                        rawText = cursor.getString(cursor.getColumnIndexOrThrow("rawText")),
                        source = cursor.getString(cursor.getColumnIndexOrThrow("source")),
                        productName = cursor.getStringOrNull("productName"),
                        barcode = cursor.getStringOrNull("barcode"),
                        nutriScore = cursor.getStringOrNull("nutriScore"),
                        novaGroup = cursor.getIntOrNull("novaGroup"),
                        hasIngredients = cursor.getInt(cursor.getColumnIndexOrThrow("hasIngredients")) == 1,
                        matchesJson = cursor.getString(cursor.getColumnIndexOrThrow("matchesJson")),
                    )
                )
            }
        }
        return rows
    }

    fun insert(entity: ScanEntity) {
        writableDatabase.insert(
            "scans", null,
            ContentValues().apply {
                put("timestamp", entity.timestamp)
                put("rawText", entity.rawText)
                put("source", entity.source)
                put("productName", entity.productName)
                put("barcode", entity.barcode)
                put("nutriScore", entity.nutriScore)
                put("novaGroup", entity.novaGroup)
                put("hasIngredients", if (entity.hasIngredients) 1 else 0)
                put("matchesJson", entity.matchesJson)
            },
        )
    }

    fun clear() {
        writableDatabase.delete("scans", null, null)
    }

    companion object {
        private const val VERSION = 1

        @Volatile
        private var instance: ScanDatabase? = null

        fun get(context: Context): ScanDatabase =
            instance ?: synchronized(this) {
                instance ?: ScanDatabase(context).also { instance = it }
            }
    }
}

private fun android.database.Cursor.getStringOrNull(column: String): String? {
    val index = getColumnIndexOrThrow(column)
    return if (isNull(index)) null else getString(index)
}

private fun android.database.Cursor.getIntOrNull(column: String): Int? {
    val index = getColumnIndexOrThrow(column)
    return if (isNull(index)) null else getInt(index)
}
