#!/usr/bin/env python3
"""ウィジェットのレイアウト（6 週 × 7 日 = 42 マス）を生成する。

RemoteViews ではマスをコードで増やせないため、42 マス分を XML に書き出す。
使い方: python3 tools/gen_widget_layout.py
"""
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / 'app/src/main/res/layout/widget_calendar.xml'
WEEKDAYS = ['日', '月', '火', '水', '木', '金', '土']
COLORS = ['@color/sun'] + ['@color/fg'] * 5 + ['@color/sat']

out = ['''<?xml version="1.0" encoding="utf-8"?>
<!-- 自動生成（android/tools/gen_widget_layout.py）。手で直さないこと -->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/w_root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/widget_bg"
    android:orientation="vertical"
    android:padding="6dp">

    <TextView android:id="@+id/w_title"
        android:layout_width="match_parent" android:layout_height="wrap_content"
        android:paddingStart="4dp" android:paddingBottom="2dp"
        android:textColor="@color/fg" android:textSize="15sp" android:textStyle="bold" />

    <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content"
        android:orientation="horizontal">''']
for i in range(7):
    out.append(f'''        <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1"
            android:gravity="center" android:text="{WEEKDAYS[i]}" android:textColor="{COLORS[i]}"
            android:textSize="10sp" android:textStyle="bold" />''')
out.append('    </LinearLayout>')
for r in range(6):
    out.append('''
    <LinearLayout android:layout_width="match_parent" android:layout_height="0dp" android:layout_weight="1"
        android:orientation="horizontal">''')
    for c in range(7):
        n = r * 7 + c
        out.append(f'''        <LinearLayout android:id="@+id/w_cell_{n}"
            android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1"
            android:layout_margin="1dp" android:background="@drawable/cell_normal"
            android:orientation="vertical" android:paddingStart="2dp" android:paddingEnd="1dp">
            <TextView android:id="@+id/w_num_{n}" android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:textColor="@color/fg" android:textSize="11sp" android:textStyle="bold" />
            <TextView android:id="@+id/w_note_{n}" android:layout_width="match_parent" android:layout_height="match_parent"
                android:textColor="@color/fg" android:textSize="8sp" android:lineSpacingMultiplier="0.95" />
        </LinearLayout>''')
    out.append('    </LinearLayout>')
out.append('</LinearLayout>\n')
OUT.write_text('\n'.join(out), encoding='utf-8')
print('wrote', OUT)
