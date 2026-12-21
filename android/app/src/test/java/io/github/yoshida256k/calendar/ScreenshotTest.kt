package io.github.yoshida256k.calendar

import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** 画面とウィジェットの見た目を画像に書き出して確認する（app/build/outputs/roborazzi/） */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
class ScreenshotTest {
    private fun sampleData() {
        val store = CalendarStore.get(ApplicationProvider.getApplicationContext())
        val today = LocalDate.now()
        store.setNote(today, "病院 10時")
        store.setNote(today.withDayOfMonth(3), "ゴミ出し\n買い物")
        store.setOff(today.withDayOfMonth(26), true)
        store.setOff(today.withDayOfMonth(27), true)
        store.setMemo(java.time.YearMonth.from(today), "年賀状を出す\n灯油を買う\n大掃除は28日")
        store.flush()
    }

    @Test fun mainScreen() {
        sampleData()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.window.decorView.captureRoboImage("build/screenshots/main.png")
    }

    @Test fun editor() {
        sampleData()
        val intent = android.content.Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_DATE, LocalDate.of(2026, 9, 23).toString())
        Robolectric.buildActivity(MainActivity::class.java, intent).setup()
        com.github.takahirom.roborazzi.captureScreenRoboImage("build/screenshots/editor.png")
    }

    @Test fun widget() {
        sampleData()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val parent = FrameLayout(context)
        val view = CalendarWidget.buildViews(context, LocalDate.now()).apply(context, parent)
        val d = context.resources.displayMetrics.density
        view.measure(
            View.MeasureSpec.makeMeasureSpec((360 * d).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((380 * d).toInt(), View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
        // ホーム画面の壁紙の代わりに灰色の背景に描く
        val bitmap = android.graphics.Bitmap.createBitmap(view.width + 40, view.height + 40, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(0xFF7A8A99.toInt())
        canvas.translate(20f, 20f)
        view.draw(canvas)
        java.io.File("build/screenshots").mkdirs()
        java.io.File("build/screenshots/widget.png").outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
