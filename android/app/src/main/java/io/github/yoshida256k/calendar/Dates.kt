package io.github.yoshida256k.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

// 日付の計算と表示用の文字列

val WEEKDAYS = listOf("日", "月", "火", "水", "木", "金", "土")

/** 日曜 = 0 … 土曜 = 6 */
val LocalDate.weekIndex: Int get() = dayOfWeek.value % 7

val LocalDate.isSunday: Boolean get() = dayOfWeek == DayOfWeek.SUNDAY
val LocalDate.isSaturday: Boolean get() = dayOfWeek == DayOfWeek.SATURDAY

/** 保存データのキー "YYYY-MM-DD"（PWA 版と同じ） */
fun LocalDate.key(): String = toString()

/** 月ごとのメモのキー "YYYY-MM" */
fun YearMonth.key(): String = toString()

fun monthLabel(m: YearMonth) = "${m.year}年 ${m.monthValue}月"
fun dayLabel(d: LocalDate) = "${d.monthValue}月${d.dayOfMonth}日（${WEEKDAYS[d.weekIndex]}）"
fun fullDateLabel(d: LocalDate) = "${d.year}年${d.monthValue}月${d.dayOfMonth}日"

/** 日曜始まりで、その月を含む 6 週間（42 日）の日付 */
fun monthGrid(month: YearMonth): List<LocalDate> {
    val first = month.atDay(1)
    val start = first.minusDays(first.weekIndex.toLong())
    return List(42) { start.plusDays(it.toLong()) }
}
