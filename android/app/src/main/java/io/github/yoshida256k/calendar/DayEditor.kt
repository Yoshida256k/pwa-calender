package io.github.yoshida256k.calendar

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import java.time.LocalDate
import kotlin.math.min

/** 予定の入力画面（日付をタップすると開く） */
class DayEditor(
    private val activity: Activity,
    private val store: CalendarStore,
    private val onChange: () -> Unit = {},
    private val onNavigate: (LocalDate) -> Unit = {},
    private val onClose: () -> Unit = {},
) {
    private val dialog = Dialog(activity, R.style.EditorDialog).apply {
        setContentView(R.layout.dialog_editor)
        setCanceledOnTouchOutside(true)
    }
    private val title: TextView = dialog.findViewById(R.id.editorTitle)
    private val holiday: TextView = dialog.findViewById(R.id.editorHoliday)
    private val offDay: CheckBox = dialog.findViewById(R.id.editorOffDay)
    private val text: EditText = dialog.findViewById(R.id.editorText)

    private var current: LocalDate = LocalDate.now()
    private var showing = false

    init {
        text.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (showing) return
                store.setNote(current, s?.toString() ?: "")
                onChange()
            }
        })

        offDay.setOnCheckedChangeListener { _, checked ->
            if (showing) return@setOnCheckedChangeListener
            store.setOff(current, checked)
            onChange()
        }

        dialog.findViewById<TextView>(R.id.editorPrev).setOnClickListener { navigate(-1) }
        dialog.findViewById<TextView>(R.id.editorNext).setOnClickListener { navigate(1) }
        dialog.findViewById<TextView>(R.id.editorDone).setOnClickListener { dialog.dismiss() }
        dialog.findViewById<TextView>(R.id.editorClear).setOnClickListener {
            if (text.text.isEmpty()) return@setOnClickListener focusText()
            AlertDialog.Builder(activity)
                .setMessage("${dayLabel(current)}の予定を消去しますか？")
                .setNegativeButton("やめる", null)
                .setPositiveButton("消去する") { _, _ ->
                    text.setText("")
                    focusText()
                }
                .show()
        }
        dialog.setOnDismissListener { store.flush(); onClose() }
    }

    fun open(date: LocalDate): Dialog {
        show(date)
        // 空の日はすぐ入力できるようにキーボードを出す。予定がある日はまず内容を見せる。
        dialog.window?.placeEditor(activity, showKeyboard = text.text.isEmpty())
        dialog.show()
        if (text.text.isEmpty()) focusText() else text.clearFocus()
        return dialog
    }

    private fun show(date: LocalDate) {
        showing = true
        current = date
        val name = Holidays.name(date)
        title.text = dayLabel(date)
        title.setTextColor(activity.getColor(if (name != null || date.isSunday) R.color.sun else R.color.fg))
        holiday.text = name ?: ""
        offDay.isChecked = store.isOff(date)
        text.setText(store.note(date))
        showing = false
    }

    private fun navigate(days: Long) {
        show(current.plusDays(days))
        onNavigate(current)
    }

    private fun focusText() {
        text.requestFocus()
        text.setSelection(text.text.length)
    }
}

/** 入力窓を画面の上寄りに置く（下はキーボードが出るため） */
internal fun Window.placeEditor(activity: Activity, showKeyboard: Boolean) {
    val metrics = activity.resources.displayMetrics
    val width = min((560 * metrics.density).toInt(), metrics.widthPixels - (16 * metrics.density).toInt())
    setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
    setGravity(Gravity.TOP or Gravity.CENTER_HORIZONTAL)
    attributes = attributes.apply { y = (40 * metrics.density).toInt() }
    setSoftInputMode(
        WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
            if (showKeyboard) WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
            else WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN,
    )
}
