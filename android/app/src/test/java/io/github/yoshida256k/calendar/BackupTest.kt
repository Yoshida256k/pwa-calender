package io.github.yoshida256k.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackupTest {
    @Test fun roundTrip() {
        val data = CalendarData(
            notes = mapOf("2026-12-05" to "病院\n10時", "2026-12-24" to "クリスマス会"),
            offDays = setOf("2026-12-29", "2026-12-30"),
            memos = mapOf("2026-12" to "年賀状を出す"),
        )
        assertEquals(data, Backup.parse(Backup.serialize(data)))
    }

    /** PWA 版で書き出したバックアップ */
    @Test fun pwaBackup() {
        val text = """{"app":"my-calendar","version":1,"exportedAt":"2026-12-05T00:00:00Z",
            "notes":{"2026-09-24":"旅行","bad":"x","2026-09-25":"  "},"offDays":["2026-09-24","nope"]}"""
        assertEquals(
            CalendarData(mapOf("2026-09-24" to "旅行"), setOf("2026-09-24"), emptyMap()),
            Backup.parse(text),
        )
    }

    /** 初期版の { "YYYY-MM-DD": "予定" } だけのファイル */
    @Test fun legacyBackup() {
        assertEquals(CalendarData(notes = mapOf("2026-01-01" to "初詣")), Backup.parse("""{"2026-01-01":"初詣"}"""))
    }

    @Test fun notBackup() {
        assertThrows(Backup.FormatException::class.java) { Backup.parse("こんにちは") }
    }
}
