package io.github.yoshida256k.calendar

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.AtomicFile
import android.util.Log
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/**
 * 予定・会社の休み・月のメモの保存先（端末内のファイル calendar.json）。
 *
 * 変更はすぐメモリに反映し、ファイルへの書き込みとウィジェットの更新は
 * 少しまとめてから行います（入力のたびに書き込まないため）。
 * 画面を離れるときは flush() で確実に書き込みます。
 */
class CalendarStore private constructor(private val context: Context) {

    private val file = AtomicFile(File(context.filesDir, FILE_NAME))
    private val handler = Handler(Looper.getMainLooper())

    private val notes = HashMap<String, String>()
    private val offDays = HashSet<String>()
    private val memos = HashMap<String, String>()

    private var dirty = false
    private val writeTask = Runnable { flush() }

    init { load() }

    // ---------- 読み出し ----------
    fun note(date: LocalDate): String = notes[date.key()] ?: ""
    fun isOff(date: LocalDate): Boolean = date.key() in offDays
    fun memo(month: YearMonth): String = memos[month.key()] ?: ""

    fun snapshot() = CalendarData(HashMap(notes), HashSet(offDays), HashMap(memos))

    // ---------- 書き込み ----------
    fun setNote(date: LocalDate, text: String) {
        if (text.isBlank()) notes.remove(date.key()) else notes[date.key()] = text
        changed()
    }

    fun setOff(date: LocalDate, off: Boolean) {
        if (off) offDays.add(date.key()) else offDays.remove(date.key())
        changed()
    }

    fun setMemo(month: YearMonth, text: String) {
        if (text.isBlank()) memos.remove(month.key()) else memos[month.key()] = text
        changed()
    }

    /** バックアップを取り込む。同じ日の予定・同じ月のメモはバックアップ側で置き換え、会社の休みは追加 */
    fun restore(incoming: CalendarData) {
        keepCopy("before-restore")
        notes.putAll(incoming.notes)
        offDays.addAll(incoming.offDays)
        memos.putAll(incoming.memos)
        changed()
        flush()
    }

    private fun changed() {
        dirty = true
        handler.removeCallbacks(writeTask)
        handler.postDelayed(writeTask, WRITE_DELAY_MS)
    }

    /** 未保存の変更をファイルに書き込み、ウィジェットを更新する */
    fun flush() {
        handler.removeCallbacks(writeTask)
        if (!dirty) return
        val text = Backup.serialize(snapshot())
        val out = try { file.startWrite() } catch (e: Exception) {
            Log.e(TAG, "保存に失敗", e); return
        }
        try {
            out.write(text.toByteArray(Charsets.UTF_8))
            file.finishWrite(out)
            dirty = false
        } catch (e: Exception) {
            file.failWrite(out)
            Log.e(TAG, "保存に失敗", e)
            return
        }
        CalendarWidget.updateAll(context)
    }

    private fun load() {
        val f = file.baseFile
        if (!f.exists() && !File(f.path + ".new").exists()) return
        val text = try { String(file.readFully(), Charsets.UTF_8) } catch (e: Exception) { return }
        try {
            val data = Backup.parse(text)
            notes.putAll(data.notes); offDays.addAll(data.offDays); memos.putAll(data.memos)
        } catch (e: Backup.FormatException) {
            // 壊れたファイルは上書きせずに別名で残す
            f.copyTo(File(context.filesDir, "calendar-broken-${System.currentTimeMillis()}.json"), overwrite = true)
        }
    }

    private fun keepCopy(suffix: String) {
        try {
            File(context.filesDir, "calendar-$suffix.json").writeText(Backup.serialize(snapshot()))
        } catch (_: Exception) { /* 続行 */ }
    }

    companion object {
        private const val TAG = "CalendarStore"
        private const val FILE_NAME = "calendar.json"
        private const val WRITE_DELAY_MS = 400L

        @Volatile private var instance: CalendarStore? = null

        fun get(context: Context): CalendarStore =
            instance ?: synchronized(this) {
                instance ?: CalendarStore(context.applicationContext).also { instance = it }
            }
    }
}
