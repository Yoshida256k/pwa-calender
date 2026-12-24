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

/** ウィジェットのタップ → 入力窓 → 保存 → ウィジェットに反映、の流れ */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OverlayActivityTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val today = LocalDate.of(2026, 12, 24)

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
        assertEquals("灯油を買う", CalendarStore.get(context).memo(YearMonth.of(2026, 12)))
        assertEquals("灯油を買う", widget().findViewById<TextView>(R.id.w_memo).text.toString())
    }

    @Test fun dayIsEditedWithoutOpeningTheApp() {
        val intent = tap(R.id.w_cell_2) // 2026年12月1日
        assertEquals(OverlayActivity::class.java.name, intent.component!!.className)

        val activity = Robolectric.buildActivity(OverlayActivity::class.java, intent).setup().get()
        val dialog = ShadowDialog.getLatestDialog()
        dialog.findViewById<EditText>(R.id.editorText).setText("歯医者")
        dialog.findViewById<View>(R.id.editorDone).performClick()
        shadowOf(android.os.Looper.getMainLooper()).idle()

        assertTrue(activity.isFinishing)
        assertEquals("歯医者", CalendarStore.get(context).note(LocalDate.of(2026, 12, 1)))
        assertEquals("歯医者", widget().findViewById<TextView>(R.id.w_note_2).text.toString())
    }

    @Test fun titleOpensTheApp() {
        assertEquals(MainActivity::class.java.name, tap(R.id.w_title).component!!.className)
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
