# マイカレンダー（PWA）

日曜始まり・自動保存のシンプルな月間カレンダー。GitHub Pages で公開し、Android の Chrome からホーム画面にインストールして使います。

> **Android アプリ版があります**（`android/`）。ウィジェットと月ごとのメモ欄はアプリ版だけの機能です。
> ダウンロード: https://yoshida256k.github.io/pwa-calender/download/ ／ 詳しくは [android/README.md](android/README.md)

公開URL: https://yoshida256k.github.io/pwa-calender/

## ファイル構成

```
index.html              画面の骨組み
manifest.webmanifest    PWA の設定（名前・アイコン・表示モード）
sw.js                   Service Worker（オフライン対応・更新）
css/style.css           見た目
js/app.js               起動処理。各部品をつなぐ
js/calendar-view.js     月間カレンダーの描画
js/editor.js            予定の入力画面
js/menu.js              メニュー（インストール・データ保護・バックアップ）
js/store.js             予定データの保存（localStorage）
js/backup.js            バックアップの書き出し・読み込み
js/pwa.js               インストール・永続化・Service Worker 登録
js/modal.js             ダイアログ開閉（Android の戻るボタン対応）
js/swipe.js             左右スワイプで月移動
js/dates.js             日付の計算
js/holidays.js          日本の祝日の計算（2000〜2099年）
icons/                  アプリアイコン（maskable は Android 用）
download/               Android アプリ版のダウンロードページと APK
android/                Android アプリ版（Kotlin）のソース
```

## データの保持について

- 予定は端末の localStorage に `my-month-calendar-v1` というキーで保存されます。**このキーと形式は変えないでください**（既存の予定が読めなくなります）。
- 起動時にブラウザへ「データを自動削除しない」よう依頼します（`navigator.storage.persist()`）。ホーム画面にインストールすると許可されやすくなります。
- 会社の休みは別のキー `my-month-calendar-offdays-v1` に日付の一覧として保存されます。
- メニューからバックアップ（JSON）を保存・復元できます。機種変更のときはこれで移せます。

## 更新するとき

1. ファイルを修正する
2. `sw.js` の `CACHE_VERSION` を上げる（例: `v3` → `v4`）。ファイルを追加・削除したら `APP_FILES` も直す
3. コミットして `main` にプッシュ（1〜2分で公開に反映されます）
