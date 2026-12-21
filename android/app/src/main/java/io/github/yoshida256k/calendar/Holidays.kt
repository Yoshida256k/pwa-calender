package io.github.yoshida256k.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.floor

/**
 * 日本の祝日（「国民の祝日に関する法律」に基づき計算。ネット不要）
 *
 * 対応範囲: 2000〜2099 年。春分・秋分の日は近似式で求めます。
 * 法改正で祝日が変わったときは fixedHolidays() を直してください。
 */
object Holidays {
    private const val MIN_YEAR = 2000
    private const val MAX_YEAR = 2099

    private val cache = HashMap<Int, Map<LocalDate, String>>()

    /** 祝日なら名前、そうでなければ null */
    fun name(date: LocalDate): String? = of(date.year)[date]

    @Synchronized
    fun of(year: Int): Map<LocalDate, String> = cache.getOrPut(year) { compute(year) }

    private fun nthMonday(y: Int, month: Int, n: Int): Int =
        LocalDate.of(y, month, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(n, DayOfWeek.MONDAY)).dayOfMonth

    private fun vernalEquinox(y: Int) =
        floor(20.8431 + 0.242194 * (y - 1980) - floor((y - 1980) / 4.0)).toInt()

    private fun autumnalEquinox(y: Int) =
        floor(23.2488 + 0.242194 * (y - 1980) - floor((y - 1980) / 4.0)).toInt()

    /** 振替休日・国民の休日を除いた、その年の祝日 (月, 日, 名前) */
    private fun fixedHolidays(y: Int): List<Triple<Int, Int, String>> {
        val list = mutableListOf(
            Triple(1, 1, "元日"),
            Triple(1, nthMonday(y, 1, 2), "成人の日"),
            Triple(2, 11, "建国記念の日"),
            Triple(3, vernalEquinox(y), "春分の日"),
            Triple(4, 29, if (y >= 2007) "昭和の日" else "みどりの日"),
            Triple(5, 3, "憲法記念日"),
            Triple(5, 5, "こどもの日"),
            Triple(9, nthMonday(y, 9, 3), "敬老の日"),
            Triple(9, autumnalEquinox(y), "秋分の日"),
            Triple(11, 3, "文化の日"),
            Triple(11, 23, "勤労感謝の日"),
        )
        if (y >= 2007) list += Triple(5, 4, "みどりの日")
        if (y >= 2020) list += Triple(2, 23, "天皇誕生日")
        else if (y <= 2018) list += Triple(12, 23, "天皇誕生日")

        // 東京オリンピック・パラリンピックに伴う特例（2020・2021 年）
        when (y) {
            2020 -> list += listOf(Triple(7, 23, "海の日"), Triple(7, 24, "スポーツの日"), Triple(8, 10, "山の日"))
            2021 -> list += listOf(Triple(7, 22, "海の日"), Triple(7, 23, "スポーツの日"), Triple(8, 8, "山の日"))
            else -> {
                list += Triple(7, nthMonday(y, 7, 3), "海の日")
                list += Triple(10, nthMonday(y, 10, 2), if (y >= 2020) "スポーツの日" else "体育の日")
                if (y >= 2016) list += Triple(8, 11, "山の日")
            }
        }

        // 天皇の即位に伴う特例（2019 年）
        if (y == 2019) list += listOf(Triple(5, 1, "即位の日"), Triple(10, 22, "即位礼正殿の儀"))
        return list
    }

    private fun compute(year: Int): Map<LocalDate, String> {
        val map = HashMap<LocalDate, String>()
        if (year !in MIN_YEAR..MAX_YEAR) return map

        for ((m, d, name) in fixedHolidays(year)) map[LocalDate.of(year, m, d)] = name
        val days = map.keys.sorted()

        // 国民の休日: 祝日にはさまれた平日
        for (day in days) {
            val next = day.plusDays(1)
            if (next !in map && day.plusDays(2) in map && !next.isSunday) map[next] = "国民の休日"
        }

        // 振替休日: 祝日が日曜なら、その後で最初の祝日でない日
        for (day in days) {
            if (!day.isSunday) continue
            var d = day.plusDays(1)
            while (d in map) d = d.plusDays(1)
            map[d] = "振替休日"
        }
        return map
    }
}
