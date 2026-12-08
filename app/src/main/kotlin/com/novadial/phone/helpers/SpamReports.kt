package com.novadial.phone.helpers

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

/**
 * Numbers people reported to the FTC for unwanted calls, kept on the phone: a number is looked up
 * here, never sent anywhere. Reports are counted per number per day for the last [WINDOW_DAYS].
 */
class SpamReports private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    /** How often a number was reported, and the latest day. */
    data class Report(val count: Int, val lastDay: LocalDate)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE reports (day TEXT NOT NULL, number TEXT NOT NULL, count INTEGER NOT NULL, PRIMARY KEY (day, number))")
        db.execSQL("CREATE INDEX reports_number ON reports (number)")
        // How many of a day's reports were read (the offset to go on from), and whether that day is done.
        db.execSQL("CREATE TABLE days (day TEXT PRIMARY KEY, fetched INTEGER NOT NULL, final INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS reports")
        db.execSQL("DROP TABLE IF EXISTS days")
        onCreate(db)
    }

    fun lookup(number: String, today: LocalDate = LocalDate.now()): Report? {
        val key = normalize(number) ?: return null
        val cutoff = today.minusDays(WINDOW_DAYS - 1L).toString()
        readableDatabase.rawQuery(
            "SELECT SUM(count), MAX(day) FROM reports WHERE number = ? AND day >= ?", arrayOf(key, cutoff)
        ).use { cursor ->
            if (!cursor.moveToFirst() || cursor.isNull(0)) return null
            return Report(cursor.getInt(0), LocalDate.parse(cursor.getString(1)))
        }
    }

    /** Reports read so far for [day], and whether it is done. */
    fun progress(day: LocalDate): Pair<Int, Boolean> =
        readableDatabase.rawQuery("SELECT fetched, final FROM days WHERE day = ?", arrayOf(day.toString())).use {
            if (it.moveToFirst()) it.getInt(0) to (it.getInt(1) == 1) else 0 to false
        }

    /** Adds one page of a day's reported numbers and moves that day's offset on. */
    fun addPage(day: LocalDate, numbers: List<String>, fetched: Int, final: Boolean) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            numbers.mapNotNull(::normalize).groupingBy { it }.eachCount().forEach { (number, count) ->
                db.execSQL(
                    "INSERT INTO reports (day, number, count) VALUES (?, ?, ?) " +
                        "ON CONFLICT (day, number) DO UPDATE SET count = count + excluded.count",
                    arrayOf<Any>(day.toString(), number, count)
                )
            }
            db.insertWithOnConflict("days", null, ContentValues().apply {
                put("day", day.toString())
                put("fetched", fetched)
                put("final", if (final) 1 else 0)
            }, SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Drops days older than the window. */
    fun prune(today: LocalDate = LocalDate.now()) {
        val cutoff = today.minusDays(WINDOW_DAYS - 1L).toString()
        writableDatabase.delete("reports", "day < ?", arrayOf(cutoff))
        writableDatabase.delete("days", "day < ?", arrayOf(cutoff))
    }

    /** How many different numbers and days are stored. */
    fun stats(): Pair<Int, Int> {
        val numbers = readableDatabase.rawQuery("SELECT COUNT(DISTINCT number) FROM reports", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        val days = readableDatabase.rawQuery("SELECT COUNT(*) FROM days", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        return numbers to days
    }

    fun clear() {
        writableDatabase.delete("reports", null, null)
        writableDatabase.delete("days", null, null)
    }

    companion object {
        const val WINDOW_DAYS = 30
        private const val DB_NAME = "spam_reports.db"
        private const val DB_VERSION = 1
        private const val US_DIGITS = 10

        @Volatile
        private var instance: SpamReports? = null

        fun get(context: Context): SpamReports =
            instance ?: synchronized(this) { instance ?: SpamReports(context).also { instance = it } }

        /** A US number as its 10 digits ("+1 (202) 555-0199" is "2025550199"); null for others. */
        fun normalize(number: String): String? {
            val digits = number.filter { it.isDigit() }
            return when {
                digits.length == US_DIGITS -> digits
                digits.length == US_DIGITS + 1 && digits.startsWith("1") -> digits.substring(1)
                else -> null
            }
        }
    }
}
