package com.example.timer

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MedicationDatabase(context: Context) :
    SQLiteOpenHelper(context, "medications.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        createMedicationsTable(db)
        createPreferencesTable(db)
    }

    private fun createMedicationsTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE medications (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                dose TEXT NOT NULL,
                daily INTEGER NOT NULL,
                dateMillis INTEGER,
                timeText TEXT,
                frequencyHours INTEGER,
                nextMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun createPreferencesTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE user_preferences (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                name TEXT NOT NULL,
                favoriteColor TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createPreferencesTable(db)
        }
    }

    fun insert(medication: Medication): Long {
        val values = ContentValues().apply {
            put("name", medication.name)
            put("dose", medication.dose)
            put("daily", if (medication.daily) 1 else 0)
            put("dateMillis", medication.dateMillis)
            put("timeText", medication.timeText)
            put("frequencyHours", medication.frequencyHours)
            put("nextMillis", medication.nextMillis)
        }
        return writableDatabase.insert("medications", null, values)
    }

    fun getAll(): List<Medication> {
        val medications = mutableListOf<Medication>()
        readableDatabase.query(
            "medications",
            null,
            null,
            null,
            null,
            null,
            "id ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                medications.add(cursor.toMedication())
            }
        }
        return medications
    }

    fun delete(id: Long): Boolean {
        return writableDatabase.delete(
            "medications",
            "id = ?",
            arrayOf(id.toString())
        ) == 1
    }

    fun getPreferences(): UserPreferences? {
        readableDatabase.query(
            "user_preferences",
            arrayOf("name", "favoriteColor"),
            "id = 1",
            null,
            null,
            null,
            null
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return UserPreferences(
                name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                favoriteColor = cursor.getString(cursor.getColumnIndexOrThrow("favoriteColor"))
            )
        }
    }

    fun savePreferences(preferences: UserPreferences): Boolean {
        val values = ContentValues().apply {
            put("id", 1)
            put("name", preferences.name)
            put("favoriteColor", preferences.favoriteColor)
        }
        return writableDatabase.insertWithOnConflict(
            "user_preferences",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        ) != -1L
    }

    fun findById(id: Long): Medication? =
        readableDatabase.query(
            "medications",
            null,
            "id = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.toMedication() else null
        }

    private fun Cursor.toMedication() = Medication(
        id = getLong(getColumnIndexOrThrow("id")),
        name = getString(getColumnIndexOrThrow("name")),
        dose = getString(getColumnIndexOrThrow("dose")),
        daily = getInt(getColumnIndexOrThrow("daily")) == 1,
        dateMillis = getColumnIndex("dateMillis")
            .takeIf { it >= 0 }
            ?.let { index -> if (isNull(index)) null else getLong(index) },
        timeText = getColumnIndex("timeText")
            .takeIf { it >= 0 }
            ?.let { index -> if (isNull(index)) null else getString(index) },
        frequencyHours = getColumnIndex("frequencyHours")
            .takeIf { it >= 0 }
            ?.let { index -> if (isNull(index)) null else getInt(index) },
        nextMillis = getLong(getColumnIndexOrThrow("nextMillis"))
    )

    fun updateNextMillis(id: Long, nextMillis: Long) {
        val values = ContentValues().apply {
            put("nextMillis", nextMillis)
        }
        writableDatabase.update("medications", values, "id = ?", arrayOf(id.toString()))
    }
}
