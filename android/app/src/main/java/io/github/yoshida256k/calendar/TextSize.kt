package io.github.yoshida256k.calendar

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.view.Gravity

/** 文字の大きさ。アプリのカレンダー・メモ欄と、ウィジェットの両方に使う */
enum class TextSize(val label: String, val scale: Float, val widgetLayout: Int) {
    SMALL("小", 0.87f, R.layout.widget_calendar_small),
    NORMAL("標準", 1f, R.layout.widget_calendar),
    LARGE("大", 1.2f, R.layout.widget_calendar_large),
    XLARGE("特大", 1.4f, R.layout.widget_calendar_xlarge);

    companion object {
        private const val PREF = "textSize"

        fun get(context: Context): TextSize {
            val name = context.settings().getString(PREF, null)
            return entries.find { it.name == name } ?: NORMAL
        }

        fun set(context: Context, size: TextSize) {
            context.settings().edit().putString(PREF, size.name).apply()
            CalendarWidget.updateAll(context)
        }

        /** 大きさを選ぶ窓。選ぶとすぐ反映されるので、後ろのカレンダーを見ながら選べる */
        fun showDialog(activity: Activity, onChange: () -> Unit = {}, onClose: () -> Unit = {}): Dialog =
            AlertDialog.Builder(activity)
                .setTitle("文字の大きさ")
                .setSingleChoiceItems(entries.map { it.label }.toTypedArray(), get(activity).ordinal) { _, which ->
                    set(activity, entries[which])
                    onChange()
                }
                .setPositiveButton("閉じる", null)
                .setOnDismissListener { onClose() }
                .create().apply {
                    window?.setGravity(Gravity.BOTTOM)
                    show()
                }
    }
}

/** 端末ごとの設定（バックアップには含めない） */
internal fun Context.settings() = getSharedPreferences("settings", Context.MODE_PRIVATE)
