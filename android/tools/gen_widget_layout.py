#!/usr/bin/env python3
"""ウィジェットのレイアウト（6 週 × 7 日 = 42 マスと、下の月のメモ欄）を生成する。

RemoteViews ではマスをコードで増やせないため、42 マス分を XML に書き出す。
文字の大きさ（TextSize.kt）ごとに 1 ファイルずつ作る。
使い方: python3 tools/gen_widget_layout.py
"""
from pathlib import Path

OUT_DIR = Path(__file__).resolve().parent.parent / 'app/src/main/res/layout'
# ファイル名: (日付の数字, 予定, 曜日, メモ, メモ欄の高さ) 単位は sp。メモ欄は日本語 4 行分
SIZES = {
    'widget_calendar_small': (10, 7, 9, 10, 66),
    'widget_calendar': (11, 8, 10, 11, 72),
    'widget_calendar_large': (12.5, 10, 11, 13, 84),
    'widget_calendar_xlarge': (14, 12, 12, 15, 96),
}
WEEKDAYS = ['日', '月', '火', '水', '木', '金', '土']
COLORS = ['@color/sun'] + ['@color/fg'] * 5 + ['@color/sat']


def layout(num, note, weekday, memo, memo_height):
    out = ['''<?xml version="1.0" encoding="utf-8"?>
<!-- 自動生成（android/tools/gen_widget_layout.py）。手で直さないこと -->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/w_root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/widget_bg"
    android:orientation="vertical"
    android:padding="6dp">

    <LinearLayout android:layout_width="match_parent" android:layout_height="36dp"
        android:gravity="center_vertical" android:orientation="horizontal">
        <TextView android:id="@+id/w_this_month" style="@style/WidgetButton"
            android:background="@drawable/btn_bg" android:text="今月" android:visibility="invisible" />
        <TextView android:id="@+id/w_prev" style="@style/WidgetButton"
            android:contentDescription="前の月" android:text="‹" android:textSize="26sp" />
        <TextView android:id="@+id/w_title"
            android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1"
            android:gravity="center" android:maxLines="1"
            android:autoSizeTextType="uniform" android:autoSizeMinTextSize="9sp" android:autoSizeMaxTextSize="16sp"
            android:textColor="@color/fg" android:textStyle="bold" />
        <TextView android:id="@+id/w_next" style="@style/WidgetButton"
            android:contentDescription="次の月" android:text="›" android:textSize="26sp" />
        <TextView android:id="@+id/w_text_size" style="@style/WidgetButton"
            android:background="@drawable/btn_bg" android:contentDescription="文字の大きさ" android:text="文字" />
    </LinearLayout>

    <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content"
        android:orientation="horizontal">''']
    for i in range(7):
        out.append(f'''        <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1"
            android:gravity="center" android:text="{WEEKDAYS[i]}" android:textColor="{COLORS[i]}"
            android:textSize="{weekday}sp" android:textStyle="bold" />''')
    out.append('    </LinearLayout>')
    for r in range(6):
        out.append(f'''
    <LinearLayout android:id="@+id/w_week_{r}"
        android:layout_width="match_parent" android:layout_height="0dp" android:layout_weight="1"
        android:orientation="horizontal">''')
        for c in range(7):
            n = r * 7 + c
            out.append(f'''        <LinearLayout android:id="@+id/w_cell_{n}"
            android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1"
            android:layout_margin="1dp" android:background="@drawable/cell_normal"
            android:orientation="vertical" android:paddingStart="2dp" android:paddingEnd="1dp">
            <TextView android:id="@+id/w_num_{n}" android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:textColor="@color/fg" android:textSize="{num}sp" android:textStyle="bold" />
            <TextView android:id="@+id/w_note_{n}" android:layout_width="match_parent" android:layout_height="match_parent"
                android:textColor="@color/fg" android:textSize="{note}sp" android:lineSpacingMultiplier="0.95" />
        </LinearLayout>''')
        out.append('    </LinearLayout>')
    # 月のメモ。アプリ本体と同じく 4 行分の固定の高さ
    # （行数で指定すると、日本語の有無で行の高さが変わり、欄の大きさが動いてしまう）
    out.append(f'''
    <TextView android:id="@+id/w_memo"
        android:layout_width="match_parent" android:layout_height="{memo_height}sp"
        android:layout_marginStart="1dp" android:layout_marginEnd="1dp" android:layout_marginTop="3dp"
        android:background="@drawable/memo_bg"
        android:paddingStart="6dp" android:paddingEnd="6dp" android:paddingTop="3dp" android:paddingBottom="3dp"
        android:gravity="top|start" android:maxLines="4" android:ellipsize="end" android:includeFontPadding="false"
        android:textColor="@color/fg" android:textSize="{memo}sp" />''')
    out.append('</LinearLayout>\n')
    return '\n'.join(out)


for name, sizes in SIZES.items():
    path = OUT_DIR / f'{name}.xml'
    path.write_text(layout(*sizes), encoding='utf-8')
    print('wrote', path.name)
