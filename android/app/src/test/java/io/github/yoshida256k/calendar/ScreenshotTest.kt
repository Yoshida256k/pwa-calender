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
import java.time.YearMonth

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
        store.setMemo(YearMonth.from(today), "年賀状を出す\n灯油を買う\n大掃除は28日\n母の薬をもらう\n5行目は省略")
        store.flush()
    }

    @Test fun mainScreen() {
        sampleData()
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.window.decorView.captureRoboImage("build/screenshots/main.png")
    }

    @Test fun editor() {
        sampleData()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        Robolectric.buildActivity(OverlayActivity::class.java, OverlayActivity.forDay(context, LocalDate.of(2026, 9, 23))).setup()
        com.github.takahirom.roborazzi.captureScreenRoboImage("build/screenshots/editor.png")
    }

    @Test fun memoEditor() {
        sampleData()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        Robolectric.buildActivity(OverlayActivity::class.java, OverlayActivity.forMemo(context, YearMonth.now())).setup()
        com.github.takahirom.roborazzi.captureScreenRoboImage("build/screenshots/memo-editor.png")
    }

    @Test fun widget() {
        sampleData()
        drawWidget("widget", 360, 380)
        drawWidget("widget-narrow", 250, 300)
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        for (size in TextSize.entries) {
            TextSize.set(context, size)
            drawWidget("widget-$size", 360, 380)
            drawWidget("widget-tall-$size", 360, 520, LocalDate.of(2026, 9, 23))
        }
    }

    @Test fun mainScreenXLarge() {
        sampleData()
        TextSize.set(ApplicationProvider.getApplicationContext(), TextSize.XLARGE)
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.window.decorView.captureRoboImage("build/screenshots/main-xlarge.png")
    }

    @Test fun textSizeDialog() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        Robolectric.buildActivity(OverlayActivity::class.java, OverlayActivity.forTextSize(context)).setup()
        com.github.takahirom.roborazzi.captureScreenRoboImage("build/screenshots/text-size.png")
    }

    @Test fun widgetEmptyMemo() {
        CalendarStore.get(ApplicationProvider.getApplicationContext()).setMemo(YearMonth.now(), "")
        drawWidget("widget-empty-memo", 360, 380)
    }

    private fun drawWidget(name: String, widthDp: Int, heightDp: Int, today: LocalDate = LocalDate.now()) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val parent = FrameLayout(context)
        val view = CalendarWidget.buildViews(context, today).apply(context, parent)
        val d = context.resources.displayMetrics.density
        view.measure(
            View.MeasureSpec.makeMeasureSpec((widthDp * d).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((heightDp * d).toInt(), View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
        // ホーム画面の壁紙の代わりに灰色の背景に描く
        val bitmap = android.graphics.Bitmap.createBitmap(view.width + 40, view.height + 40, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(0xFF7A8A99.toInt())
        canvas.translate(20f, 20f)
        view.draw(canvas)
        java.io.File("build/screenshots").mkdirs()
        java.io.File("build/screenshots/$name.png").outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
