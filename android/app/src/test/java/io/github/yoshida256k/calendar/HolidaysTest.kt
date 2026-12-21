package io.github.yoshida256k.calendar

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** 内閣府の「国民の祝日」一覧と照合 */
class HolidaysTest {
    private fun list(year: Int) = Holidays.of(year).toSortedMap()
        .map { (d, n) -> "${d.monthValue}/${d.dayOfMonth}$n" }.joinToString(" ")

    @Test fun y2019() = assertEquals(
        "1/1元日 1/14成人の日 2/11建国記念の日 3/21春分の日 4/29昭和の日 4/30国民の休日 5/1即位の日 5/2国民の休日 " +
            "5/3憲法記念日 5/4みどりの日 5/5こどもの日 5/6振替休日 7/15海の日 8/11山の日 8/12振替休日 9/16敬老の日 " +
            "9/23秋分の日 10/14体育の日 10/22即位礼正殿の儀 11/3文化の日 11/4振替休日 11/23勤労感謝の日",
        list(2019),
    )

    @Test fun y2021() = assertEquals(
        "1/1元日 1/11成人の日 2/11建国記念の日 2/23天皇誕生日 3/20春分の日 4/29昭和の日 5/3憲法記念日 5/4みどりの日 " +
            "5/5こどもの日 7/22海の日 7/23スポーツの日 8/8山の日 8/9振替休日 9/20敬老の日 9/23秋分の日 11/3文化の日 11/23勤労感謝の日",
        list(2021),
    )

    @Test fun y2026() = assertEquals(
        "1/1元日 1/12成人の日 2/11建国記念の日 2/23天皇誕生日 3/20春分の日 4/29昭和の日 5/3憲法記念日 5/4みどりの日 " +
            "5/5こどもの日 5/6振替休日 7/20海の日 8/11山の日 9/21敬老の日 9/22国民の休日 9/23秋分の日 10/12スポーツの日 " +
            "11/3文化の日 11/23勤労感謝の日",
        list(2026),
    )

    @Test fun y2027() = assertEquals(
        "1/1元日 1/11成人の日 2/11建国記念の日 2/23天皇誕生日 3/21春分の日 3/22振替休日 4/29昭和の日 5/3憲法記念日 " +
            "5/4みどりの日 5/5こどもの日 7/19海の日 8/11山の日 9/20敬老の日 9/23秋分の日 10/11スポーツの日 11/3文化の日 11/23勤労感謝の日",
        list(2027),
    )

    @Test fun outOfRange() = assertEquals(null, Holidays.name(LocalDate.of(2100, 1, 1)))

    @Test fun grid() {
        val g = monthGrid(java.time.YearMonth.of(2026, 9))
        assertEquals(42, g.size)
        assertEquals(LocalDate.of(2026, 8, 30), g.first()) // 日曜始まり
    }
}
