package io.github.yoshida256k.calendar

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * ホーム画面のウィジェット: 今月のカレンダー表と月のメモ。
 * 日付やメモ欄をタップすると、ホーム画面の上に入力窓が開く（OverlayActivity）。
 * 年月の見出しをタップするとアプリ本体が開く。
 * 予定を変えたとき・日付が変わったときに自動で書き直す。
 */
class CalendarWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_REFRESH,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            -> updateAll(context)
            else -> super.onReceive(context, intent)
        }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(refreshIntent(context))
    }

    companion object {
        private const val ACTION_REFRESH = "io.github.yoshida256k.calendar.WIDGET_REFRESH"

        private val CELL_IDS = IntArray(42) { idOf("w_cell_$it") }
        private val NUM_IDS = IntArray(42) { idOf("w_num_$it") }
        private val NOTE_IDS = IntArray(42) { idOf("w_note_$it") }

        private fun idOf(name: String): Int = R.id::class.java.getField(name).getInt(null)

        /** ホーム画面に置かれているウィジェットをすべて書き直す */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, CalendarWidget::class.java))
            if (ids.isEmpty()) return
            manager.updateAppWidget(ids, buildViews(context, LocalDate.now()))
            scheduleMidnightRefresh(context)
        }

        fun buildViews(context: Context, today: LocalDate): RemoteViews {
            val store = CalendarStore.get(context)
            val month = YearMonth.from(today)
            val views = RemoteViews(context.packageName, R.layout.widget_calendar)

            views.setTextViewText(R.id.w_title, monthLabel(month))
            views.setOnClickPendingIntent(R.id.w_title, activity(context, 0,
                Intent(context, MainActivity::class.java)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)))

            monthGrid(month).forEachIndexed { i, date ->
                val other = YearMonth.from(date) != month
                val holiday = Holidays.name(date)
                val off = store.isOff(date)
                val isToday = date == today

                views.setInt(CELL_IDS[i], "setBackgroundResource",
                    MainActivity.cellBackground(off, other, isToday))

                views.setTextViewText(NUM_IDS[i], date.dayOfMonth.toString())
                if (isToday) {
                    views.setInt(NUM_IDS[i], "setBackgroundResource", R.drawable.today_num)
                    views.setTextColor(NUM_IDS[i], context.getColor(android.R.color.white))
                    views.setViewPadding(NUM_IDS[i], dp(context, 3), 0, dp(context, 3), 0)
                } else {
                    views.setInt(NUM_IDS[i], "setBackgroundResource", 0)
                    views.setTextColor(NUM_IDS[i], context.getColor(MainActivity.dayNumberColor(date, holiday, other)))
                    views.setViewPadding(NUM_IDS[i], 0, 0, 0, 0)
                }

                views.setTextViewText(NOTE_IDS[i], noteText(context, holiday, store.note(date), other))
                views.setOnClickPendingIntent(CELL_IDS[i], activity(context, i + 1, OverlayActivity.forDay(context, date)))
            }

            val memo = store.memo(month)
            views.setTextViewText(R.id.w_memo, memo.ifEmpty { "${month.monthValue}月のメモ（タップして入力）" })
            views.setTextColor(R.id.w_memo, context.getColor(if (memo.isEmpty()) R.color.hint else R.color.fg))
            views.setOnClickPendingIntent(R.id.w_memo, activity(context, 0, OverlayActivity.forMemo(context, month)))
            return views
        }

        /** マスの中の文字: 祝日名（赤）と予定 */
        private fun noteText(context: Context, holiday: String?, note: String, other: Boolean): CharSequence {
            val sb = SpannableStringBuilder()
            if (holiday != null) {
                sb.append(holiday)
                sb.setSpan(ForegroundColorSpan(context.getColor(if (other) R.color.other_fg else R.color.sun)),
                    0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(StyleSpan(Typeface.BOLD), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if (note.isNotEmpty()) sb.append('\n')
            }
            val start = sb.length
            sb.append(note)
            if (other && note.isNotEmpty()) {
                sb.setSpan(ForegroundColorSpan(context.getColor(R.color.other_fg)),
                    start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            return sb
        }

        private fun activity(context: Context, requestCode: Int, intent: Intent): PendingIntent =
            PendingIntent.getActivity(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        private fun refreshIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(context, 0,
                Intent(context, CalendarWidget::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        /** 日付が変わったら「今日」の印を動かすため、次の 0 時過ぎに書き直しを予約する */
        private fun scheduleMidnightRefresh(context: Context) {
            val alarm = context.getSystemService(AlarmManager::class.java) ?: return
            val nextMidnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault())
                .toInstant().toEpochMilli() + 30_000
            alarm.set(AlarmManager.RTC, nextMidnight, refreshIntent(context))
        }

        private fun dp(context: Context, v: Int) = (v * context.resources.displayMetrics.density).toInt()
    }
}
