package io.github.yoshida256k.calendar

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import java.time.LocalDate
import java.time.YearMonth

/**
 * ウィジェットをタップしたときの入力窓。
 * 画面自体は透明で、ホーム画面の上に入力窓だけが出る。閉じるとホーム画面に戻る（アプリ本体は開かない）。
 */
class OverlayActivity : Activity() {

    private lateinit var store: CalendarStore
    private var dialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = CalendarStore.get(this)
        val date = intent.getStringExtra(EXTRA_DATE)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val month = intent.getStringExtra(EXTRA_MONTH)?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
        dialog = when {
            date != null -> DayEditor(this, store, onClose = ::finish).open(date)
            month != null -> MemoEditor(this, store, onClose = ::finish).open(month)
            intent.data == TEXT_SIZE_URI -> TextSize.showDialog(this, onClose = ::finish)
            else -> { finish(); null }
        }
    }

    override fun onStop() {
        super.onStop()
        store.flush()
        // ホームボタンなどで離れたら閉じる（入力は自動保存済み）
        if (!isChangingConfigurations) finish()
    }

    override fun onDestroy() {
        dialog?.apply {
            setOnDismissListener(null) // 画面の作り直しのときに finish() しないように
            dismiss()
        }
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_DATE = "date"
        private const val EXTRA_MONTH = "month"

        private val TEXT_SIZE_URI = Uri.parse("mycalendar://text-size")

        fun forDay(context: Context, date: LocalDate): Intent =
            intent(context, Uri.parse("mycalendar://day/${date.key()}")).putExtra(EXTRA_DATE, date.key())

        fun forMemo(context: Context, month: YearMonth): Intent =
            intent(context, Uri.parse("mycalendar://memo/${month.key()}")).putExtra(EXTRA_MONTH, month.key())

        fun forTextSize(context: Context): Intent = intent(context, TEXT_SIZE_URI)

        private fun intent(context: Context, uri: Uri) = Intent(context, OverlayActivity::class.java).apply {
            data = uri // マスごとに別の操作として区別させる
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
    }
}
