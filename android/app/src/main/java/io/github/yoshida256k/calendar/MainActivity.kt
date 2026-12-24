package io.github.yoshida256k.calendar

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs

class MainActivity : Activity() {

    private lateinit var store: CalendarStore
    private lateinit var editor: DayEditor

    private lateinit var title: TextView
    private lateinit var todayBtn: TextView
    private lateinit var grid: LinearLayout
    private lateinit var memo: EditText
    private val cells = ArrayList<Cell>(42)

    private var shownMonth: YearMonth = YearMonth.now()
    private var rendering = false

    private class Cell(val root: LinearLayout, val num: TextView, val holiday: TextView, val note: TextView) {
        var date: LocalDate = LocalDate.now()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = CalendarStore.get(this)
        setContentView(R.layout.activity_main)
        setupEdgeToEdge()

        title = findViewById(R.id.monthTitle)
        todayBtn = findViewById(R.id.todayBtn)
        grid = findViewById(R.id.calendar)
        memo = findViewById(R.id.memo)

        buildWeekdays()
        buildGrid()

        editor = DayEditor(this, store, onChange = ::render, onNavigate = { date ->
            // 入力画面で前日・翌日へ移動して月をまたいだら、背景のカレンダーも追従
            if (YearMonth.from(date) != shownMonth) { shownMonth = YearMonth.from(date); render() }
        })

        findViewById<View>(R.id.prevMonth).setOnClickListener { goToMonth(shownMonth.minusMonths(1)) }
        findViewById<View>(R.id.nextMonth).setOnClickListener { goToMonth(shownMonth.plusMonths(1)) }
        todayBtn.setOnClickListener { goToMonth(YearMonth.now()) }
        findViewById<View>(R.id.menuBtn).setOnClickListener(::showMenu)

        memo.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!rendering) store.setMemo(shownMonth, s?.toString() ?: "")
            }
        })

        savedInstanceState?.getString(STATE_MONTH)?.let { shownMonth = YearMonth.parse(it) }
        render()
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        applyTextSize() // ウィジェット側で変えられていることがある
        render() // 日付が変わっていれば「今日」を更新
    }

    override fun onPause() {
        super.onPause()
        store.flush()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_MONTH, shownMonth.toString())
    }

    // ---------- 画面の組み立て ----------

    private fun setupEdgeToEdge() {
        val root = findViewById<View>(R.id.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, root).isAppearanceLightStatusBars = true
        WindowCompat.getInsetsController(window, root).isAppearanceLightNavigationBars = true
        val base = root.paddingStart
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            // ステータスバー・ナビゲーションバー・キーボードに重ならないよう余白を取る
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime(),
            )
            v.setPadding(base + bars.left, bars.top, base + bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
    }

    private fun buildWeekdays() {
        val row = findViewById<LinearLayout>(R.id.weekdays)
        WEEKDAYS.forEachIndexed { i, label ->
            row.addView(TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(getColor(when (i) { 0 -> R.color.sun; 6 -> R.color.sat; else -> R.color.fg }))
                setBackgroundResource(R.drawable.weekday_bg)
                setPadding(0, dp(4), 0, dp(4))
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(1); marginEnd = dp(1)
            })
        }
    }

    private fun buildGrid() {
        repeat(6) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            grid.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            repeat(7) {
                val cell = makeCell()
                row.addView(cell.root, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                    setMargins(dp(1), dp(1), dp(1), dp(1))
                })
                cells += cell
            }
        }
    }

    private fun makeCell(): Cell {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(2), dp(2), dp(2))
            isClickable = true
            isFocusable = true
            foreground = getDrawable(R.drawable.press_bg)
        }
        val num = TextView(this).apply {
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            minWidth = dp(20)
            setPadding(dp(2), 0, dp(2), 0)
            includeFontPadding = false
            minHeight = dp(18)
        }
        val holiday = TextView(this).apply {
            setTextColor(getColor(R.color.sun))
            maxLines = 2
            includeFontPadding = false
        }
        val note = TextView(this).apply {
            setLineSpacing(0f, 1.05f)
            includeFontPadding = false
            ellipsize = TextUtils.TruncateAt.END
        }
        root.addView(num, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(holiday, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(note, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        val cell = Cell(root, num, holiday, note)
        root.setOnClickListener { editor.open(cell.date) }
        return cell
    }

    private fun applyTextSize() {
        val scale = TextSize.get(this).scale
        fun TextView.size(sp: Float) = setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * scale)
        for (cell in cells) {
            cell.num.size(12f)
            cell.holiday.size(9f)
            cell.note.size(10.5f)
        }
        memo.size(14f)
    }

    // ---------- 描画 ----------

    private fun goToMonth(month: YearMonth) {
        memo.clearFocus()
        shownMonth = month
        render()
    }

    fun render() {
        rendering = true
        val today = LocalDate.now()
        title.text = monthLabel(shownMonth)
        val isThisMonth = shownMonth == YearMonth.from(today)
        todayBtn.isEnabled = !isThisMonth
        todayBtn.alpha = if (isThisMonth) 0.4f else 1f

        monthGrid(shownMonth).forEachIndexed { i, date ->
            val cell = cells[i]
            cell.date = date
            val other = YearMonth.from(date) != shownMonth
            val holidayName = Holidays.name(date)
            val off = store.isOff(date)
            val isToday = date == today
            val note = store.note(date)

            cell.root.setBackgroundResource(cellBackground(off, other, isToday))

            cell.num.text = date.dayOfMonth.toString()
            if (isToday) {
                cell.num.setBackgroundResource(R.drawable.today_num)
                cell.num.setTextColor(getColor(android.R.color.white))
            } else {
                cell.num.background = null
                cell.num.setTextColor(getColor(dayNumberColor(date, holidayName, other)))
            }

            cell.holiday.text = holidayName ?: ""
            cell.holiday.visibility = if (holidayName != null) View.VISIBLE else View.GONE
            cell.holiday.setTextColor(getColor(if (other) R.color.other_fg else R.color.sun))

            cell.note.text = note
            cell.note.setTextColor(getColor(if (other) R.color.other_fg else R.color.fg))

            cell.root.contentDescription = buildString {
                append("${date.monthValue}月${date.dayOfMonth}日 ${WEEKDAYS[date.weekIndex]}曜日、")
                holidayName?.let { append("$it、") }
                if (off) append("会社の休み、")
                append(if (note.isNotEmpty()) "予定: $note" else "予定なし")
            }
        }

        val memoText = store.memo(shownMonth)
        if (memo.text.toString() != memoText) memo.setText(memoText)
        memo.hint = "${shownMonth.monthValue}月のメモ（自動で保存されます）"
        rendering = false
    }

    // ---------- 左右スワイプで月を移動 ----------

    private var swipeStart: MotionEvent? = null

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                swipeStart?.recycle()
                swipeStart = if (isInside(grid, ev)) MotionEvent.obtain(ev) else null
            }
            MotionEvent.ACTION_POINTER_DOWN -> { swipeStart?.recycle(); swipeStart = null }
            MotionEvent.ACTION_UP -> {
                val start = swipeStart
                swipeStart = null
                if (start != null) {
                    val dx = ev.rawX - start.rawX
                    val dy = ev.rawY - start.rawY
                    val quick = ev.eventTime - start.eventTime <= 800
                    start.recycle()
                    if (quick && abs(dx) >= dp(60) && abs(dx) > abs(dy) * 1.5f) {
                        // スワイプだったので、マスのタップとしては扱わない
                        val cancel = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
                        super.dispatchTouchEvent(cancel)
                        cancel.recycle()
                        goToMonth(if (dx < 0) shownMonth.plusMonths(1) else shownMonth.minusMonths(1))
                        return true
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun isInside(view: View, ev: MotionEvent): Boolean {
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        return ev.rawX >= loc[0] && ev.rawX <= loc[0] + view.width &&
            ev.rawY >= loc[1] && ev.rawY <= loc[1] + view.height
    }

    // ---------- メニュー ----------

    private fun showMenu(anchor: View) {
        PopupMenu(this, anchor).apply {
            menu.add(0, 1, 0, "バックアップをファイルに保存")
            menu.add(0, 2, 1, "バックアップを送る（Googleドライブ・LINE など）")
            menu.add(0, 3, 2, "バックアップから復元")
            menu.add(0, 5, 3, "文字の大きさ")
            menu.add(0, 4, 4, "使い方・保存の状態")
            setOnMenuItemClickListener {
                when (it.itemId) {
                    1 -> exportToFile()
                    2 -> shareBackup()
                    3 -> pickBackupFile()
                    4 -> showAbout()
                    5 -> TextSize.showDialog(this@MainActivity, onChange = ::applyTextSize)
                }
                true
            }
        }.show()
    }

    private fun exportToFile() {
        store.flush()
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, Backup.fileName())
        }
        startActivityForResult(intent, REQ_EXPORT)
    }

    private fun shareBackup() {
        store.flush()
        try {
            val dir = File(cacheDir, "share").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, Backup.fileName())
            file.writeText(Backup.serialize(store.snapshot()))
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "カレンダーのバックアップ")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, "バックアップを送る"))
            markBackedUp()
        } catch (e: Exception) {
            toast("共有できませんでした。「ファイルに保存」をお試しください")
        }
    }

    private fun pickBackupFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/plain", "application/json", "application/octet-stream"))
        }
        startActivityForResult(intent, REQ_IMPORT)
    }

    @Deprecated("Activity の標準 API を使用")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) return
        when (requestCode) {
            REQ_EXPORT -> try {
                contentResolver.openOutputStream(uri, "wt")!!.use {
                    it.write(Backup.serialize(store.snapshot()).toByteArray(Charsets.UTF_8))
                }
                markBackedUp()
                toast("バックアップを保存しました")
            } catch (e: Exception) {
                toast("保存できませんでした")
            }
            REQ_IMPORT -> importFrom(uri)
        }
    }

    /** 共有やファイルを開く操作で、このアプリにバックアップが渡されたとき */
    private fun handleIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                val stream = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                when {
                    stream != null -> importFrom(stream)
                    text != null -> confirmRestore(text)
                }
                intent.action = null
            }
            Intent.ACTION_VIEW -> {
                intent.data?.let(::importFrom)
                intent.action = null
            }
        }
        // ウィジェットの見出しから開いたときは、同じ月を表示する
        intent.getStringExtra(EXTRA_MONTH)?.let { key ->
            intent.removeExtra(EXTRA_MONTH)
            // 「最近使ったアプリ」から開き直したときは、前のタップの月が残っているので使わない
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
            runCatching { YearMonth.parse(key) }.getOrNull()?.let(::goToMonth)
        }
    }

    private fun importFrom(uri: Uri) {
        val text = try {
            contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
        } catch (e: Exception) {
            toast("ファイルを読み込めませんでした"); return
        }
        confirmRestore(text)
    }

    private fun confirmRestore(text: String) {
        val data = try {
            Backup.parse(text)
        } catch (e: Backup.FormatException) {
            toast(e.message ?: "復元できませんでした"); return
        }
        if (data.isEmpty) { toast("バックアップに予定が入っていません"); return }

        val parts = buildList {
            if (data.notes.isNotEmpty()) add("予定 ${data.notes.size}日分")
            if (data.offDays.isNotEmpty()) add("会社の休み ${data.offDays.size}日")
            if (data.memos.isNotEmpty()) add("月のメモ ${data.memos.size}か月分")
        }.joinToString("、")

        AlertDialog.Builder(this)
            .setTitle("バックアップから復元")
            .setMessage("${parts}を復元します。\n同じ日に今の予定がある場合は、バックアップの内容に置き換わります。\nよろしいですか？")
            .setNegativeButton("やめる", null)
            .setPositiveButton("復元する") { _, _ ->
                store.restore(data)
                render()
                toast("${parts}を復元しました")
            }
            .show()
    }

    private fun showAbout() {
        store.flush()
        val data = store.snapshot()
        val last = settings().getLong(PREF_LAST_BACKUP, 0L)
        val lastText = if (last == 0L) "まだありません"
        else fullDateLabel(Instant.ofEpochMilli(last).atZone(ZoneId.systemDefault()).toLocalDate())
        AlertDialog.Builder(this)
            .setTitle("使い方")
            .setMessage(
                """
                ・日付をタップすると予定を入力できます。入力した内容は自動で保存されます。
                ・カレンダーを左右にスワイプすると月を移動できます。
                ・祝日は赤い数字で表示されます。
                ・入力画面の「会社の休み」にチェックを入れると、その日のマスに色が付きます。
                ・下のメモ欄は月ごとのメモです。
                ・ホーム画面を長押しして「ウィジェット」から「マイカレンダー」を選ぶと、ホーム画面にカレンダーを置けます。
                ・ウィジェットの日付やメモ欄をタップすると、アプリを開かずにそのまま入力できます。
                ・ウィジェットの「‹」「›」で月を移動できます。次の日になると今月に戻ります。
                ・文字の大きさは、このメニューかウィジェットの「文字」で変えられます。

                保存中: 予定 ${data.notes.size}日分・会社の休み ${data.offDays.size}日・月のメモ ${data.memos.size}か月分
                前回のバックアップ: $lastText

                機種変更のときは、メニューの「バックアップ」で書き出したファイルを新しい端末で「復元」してください。
                """.trimIndent(),
            )
            .setPositiveButton("閉じる", null)
            .show()
    }

    private fun markBackedUp() = settings().edit().putLong(PREF_LAST_BACKUP, System.currentTimeMillis()).apply()

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_MONTH = "showMonth"
        private const val STATE_MONTH = "month"
        private const val REQ_EXPORT = 1
        private const val REQ_IMPORT = 2
        private const val PREF_LAST_BACKUP = "lastBackupAt"

        fun cellBackground(off: Boolean, other: Boolean, today: Boolean) = when {
            off && today -> R.drawable.cell_off_today
            today -> R.drawable.cell_today
            off && other -> R.drawable.cell_off_other
            off -> R.drawable.cell_off
            other -> R.drawable.cell_other
            else -> R.drawable.cell_normal
        }

        fun dayNumberColor(date: LocalDate, holiday: String?, other: Boolean) = when {
            other -> R.color.other_fg
            holiday != null || date.isSunday -> R.color.sun
            date.isSaturday -> R.color.sat
            else -> R.color.fg
        }
    }
}
