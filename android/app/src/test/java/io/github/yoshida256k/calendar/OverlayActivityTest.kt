package io.github.yoshida256k.calendar

import android.content.Context
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import java.time.LocalDate
import java.time.YearMonth

/** ウィジェットの操作（入力窓・月の移動・文字の大きさ） */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OverlayActivityTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val today = LocalDate.now()
    private val month = YearMonth.from(today)

    private fun widget(): View =
        CalendarWidget.buildViews(context, today).apply(context, FrameLayout(context))

    private fun tap(id: Int) = shadowOf(context as android.app.Application).run {
        widget().findViewById<View>(id).performClick()
        nextStartedActivity
    }

    @Test fun memoIsEditedWithoutOpeningTheApp() {
        val intent = tap(R.id.w_memo)
        assertEquals(OverlayActivity::class.java.name, intent.component!!.className)

        val activity = Robolectric.buildActivity(OverlayActivity::class.java, intent).setup().get()
        val dialog = ShadowDialog.getLatestDialog()
        dialog.findViewById<EditText>(R.id.memoText).setText("灯油を買う")
        assertFalse(activity.isFinishing)
        dialog.findViewById<View>(R.id.memoDone).performClick()
        shadowOf(android.os.Looper.getMainLooper()).idle()

        assertTrue(activity.isFinishing)
        assertEquals("灯油を買う", CalendarStore.get(context).memo(month))
        assertEquals("灯油を買う", widget().findViewById<TextView>(R.id.w_memo).text.toString())
    }

    @Test fun dayIsEditedWithoutOpeningTheApp() {
        val intent = tap(R.id.w_cell_10)
        assertEquals(OverlayActivity::class.java.name, intent.component!!.className)

        val activity = Robolectric.buildActivity(OverlayActivity::class.java, intent).setup().get()
        val dialog = ShadowDialog.getLatestDialog()
        dialog.findViewById<EditText>(R.id.editorText).setText("歯医者")
        dialog.findViewById<View>(R.id.editorDone).performClick()
        shadowOf(android.os.Looper.getMainLooper()).idle()

        assertTrue(activity.isFinishing)
        assertEquals("歯医者", CalendarStore.get(context).note(monthGrid(month)[10]))
        assertEquals("歯医者", widget().findViewById<TextView>(R.id.w_note_10).text.toString())
    }

    @Test fun titleOpensTheApp() {
        assertEquals(MainActivity::class.java.name, tap(R.id.w_title).component!!.className)
    }

    /** ボタンを押し、送られた操作をウィジェットに届ける */
    private fun press(id: Int) {
        val app = shadowOf(context as android.app.Application)
        app.clearBroadcastIntents()
        widget().findViewById<View>(id).performClick()
        CalendarWidget().onReceive(context, app.broadcastIntents.single())
    }

    private fun titleText() = widget().findViewById<TextView>(R.id.w_title).text.toString()

    @Test fun monthButtonsMoveTheWidget() {
        CalendarStore.get(context).setMemo(month.plusMonths(2), "再来月のメモ")
        assertEquals(View.INVISIBLE, widget().findViewById<View>(R.id.w_this_month).visibility)

        press(R.id.w_next)
        press(R.id.w_next)
        assertEquals(monthLabel(month.plusMonths(2)), titleText())
        assertEquals("再来月のメモ", widget().findViewById<TextView>(R.id.w_memo).text.toString())
        assertEquals(View.VISIBLE, widget().findViewById<View>(R.id.w_this_month).visibility)

        press(R.id.w_prev)
        assertEquals(monthLabel(month.plusMonths(1)), titleText())
        // 見出しから開いたアプリも同じ月
        val main = Robolectric.buildActivity(MainActivity::class.java, tap(R.id.w_title)).setup().get()
        assertEquals(monthLabel(month.plusMonths(1)), main.findViewById<TextView>(R.id.monthTitle).text.toString())

        // 次の日になったら今月に戻る
        val tomorrow = today.plusDays(1)
        assertEquals(YearMonth.from(tomorrow), CalendarWidget.shownMonth(context, tomorrow))

        press(R.id.w_this_month)
        assertEquals(monthLabel(month), titleText())
    }

    @Test fun textSizeChangesTheWidget() {
        fun noteSize() = widget().findViewById<TextView>(R.id.w_note_10).textSize
        val before = noteSize()
        Robolectric.buildActivity(OverlayActivity::class.java, tap(R.id.w_text_size)).setup()
        val dialog = ShadowDialog.getLatestDialog() as android.app.AlertDialog
        dialog.listView.performItemClick(null, TextSize.XLARGE.ordinal, 0)
        assertEquals(TextSize.XLARGE, TextSize.get(context))
        assertEquals(before * 1.5f, noteSize(), 0.5f)
    }

    /** 隠す週に、その月の日が含まれていないこと */
    @Test fun hiddenWeeksHaveNoDaysOfTheMonth() {
        for (m in listOf(YearMonth.of(2026, 2), YearMonth.of(2026, 8), YearMonth.of(2026, 12))) {
            val view = CalendarWidget.buildViews(context, m.atDay(1)).apply(context, FrameLayout(context))
            val weeks = listOf(R.id.w_week_0, R.id.w_week_1, R.id.w_week_2, R.id.w_week_3, R.id.w_week_4, R.id.w_week_5)
            weeks.forEachIndexed { i, id ->
                val expected = monthGrid(m).subList(i * 7, i * 7 + 7).any { YearMonth.from(it) == m }
                assertEquals("$m week $i", expected, view.findViewById<View>(id).visibility == View.VISIBLE)
            }
        }
    }

    @Test fun leavingTheScreenSavesAndCloses() {
        val controller = Robolectric.buildActivity(
            OverlayActivity::class.java, OverlayActivity.forMemo(context, YearMonth.of(2027, 1))).setup()
        ShadowDialog.getLatestDialog().findViewById<EditText>(R.id.memoText).setText("初詣")
        controller.pause().stop()
        assertTrue(controller.get().isFinishing)
        controller.destroy()
        assertEquals("初詣", CalendarStore.get(context).memo(YearMonth.of(2027, 1)))
    }
}
