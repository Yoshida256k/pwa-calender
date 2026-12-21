package io.github.yoshida256k.calendar

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate

/** 予定・会社の休み・月のメモの一式 */
data class CalendarData(
    val notes: Map<String, String> = emptyMap(),   // "YYYY-MM-DD" → 予定
    val offDays: Set<String> = emptySet(),          // "YYYY-MM-DD"
    val memos: Map<String, String> = emptyMap(),   // "YYYY-MM" → メモ
) {
    val isEmpty get() = notes.isEmpty() && offDays.isEmpty() && memos.isEmpty()
}

/**
 * バックアップ（テキストファイル）の書き出し・読み込み。
 *
 * 中身は JSON で、PWA 版（ブラウザ版）のバックアップと同じ形式です。
 *   { "app": "my-calendar", "version": 1, "notes": {...}, "offDays": [...], "memos": {...} }
 * PWA 版で書き出したファイルも、初期版の { "YYYY-MM-DD": "予定" } だけのファイルも読み込めます。
 */
object Backup {
    private val DATE_KEY = Regex("""^\d{4}-\d{2}-\d{2}$""")
    private val MONTH_KEY = Regex("""^\d{4}-\d{2}$""")

    class FormatException(message: String) : Exception(message)

    fun fileName(today: LocalDate = LocalDate.now()) = "calendar-backup-$today.txt"

    fun serialize(data: CalendarData, exportedAt: String = java.time.Instant.now().toString()): String {
        val json = JSONObject()
        json.put("app", "my-calendar")
        json.put("version", 1)
        json.put("exportedAt", exportedAt)
        json.put("notes", JSONObject().apply { data.notes.toSortedMap().forEach { (k, v) -> put(k, v) } })
        json.put("offDays", JSONArray(data.offDays.sorted()))
        json.put("memos", JSONObject().apply { data.memos.toSortedMap().forEach { (k, v) -> put(k, v) } })
        return json.toString(2)
    }

    /** バックアップの中身を検証して読み込む。形式が違えば FormatException */
    fun parse(text: String): CalendarData {
        val root = try {
            JSONObject(text.trim().removePrefix("\uFEFF"))
        } catch (e: JSONException) {
            throw FormatException("バックアップファイルではないようです")
        }

        val source = root.optJSONObject("notes") ?: root
        val notes = buildMap {
            for (key in source.keys()) {
                val value = source.opt(key)
                if (DATE_KEY.matches(key) && value is String && value.isNotBlank()) put(key, value)
            }
        }

        val offDays = buildSet {
            val arr = root.optJSONArray("offDays") ?: return@buildSet
            for (i in 0 until arr.length()) {
                val v = arr.opt(i)
                if (v is String && DATE_KEY.matches(v)) add(v)
            }
        }

        val memos = buildMap {
            val obj = root.optJSONObject("memos") ?: return@buildMap
            for (key in obj.keys()) {
                val value = obj.opt(key)
                if (MONTH_KEY.matches(key) && value is String && value.isNotBlank()) put(key, value)
            }
        }

        return CalendarData(notes, offDays, memos)
    }
}
