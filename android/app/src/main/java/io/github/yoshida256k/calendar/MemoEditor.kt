package io.github.yoshida256k.calendar

import android.app.Activity
import android.app.Dialog
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.TextView
import java.time.YearMonth

/** 月のメモの入力窓（ウィジェットのメモ欄をタップすると開く） */
class MemoEditor(
    private val activity: Activity,
    private val store: CalendarStore,
    private val onClose: () -> Unit,
) {
    fun open(month: YearMonth): Dialog {
        val dialog = Dialog(activity, R.style.EditorDialog).apply {
            setContentView(R.layout.dialog_memo)
            setCanceledOnTouchOutside(true)
            setOnDismissListener { store.flush(); onClose() }
        }
        dialog.findViewById<TextView>(R.id.memoTitle).text = "${month.monthValue}月のメモ"
        dialog.findViewById<TextView>(R.id.memoDone).setOnClickListener { dialog.dismiss() }

        val text: EditText = dialog.findViewById(R.id.memoText)
        text.setText(store.memo(month))
        text.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = store.setMemo(month, s?.toString() ?: "")
        })
        dialog.window?.placeEditor(activity, showKeyboard = true)
        dialog.show()
        text.requestFocus()
        text.setSelection(text.text.length)
        return dialog
    }
}
