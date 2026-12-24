# マイカレンダー（Android アプリ）

PWA 版（リポジトリ直下）を Kotlin のネイティブアプリにしたものです。
PWA 版の機能（予定・祝日・会社の休み・バックアップ）に加えて、次の機能があります。

- 月ごとのメモ欄（カレンダーの下、4 行分の固定の高さ）
- ホーム画面のウィジェット（月のカレンダー表とメモ。日付やメモ欄をタップすると、アプリ本体を開かずにホーム画面の上で入力できる。「‹」「›」で月を移動）
- 文字の大きさの変更（小・標準・大・特大。アプリとウィジェットの両方に反映）
- バックアップの書き出し・読み込み（テキストファイル。PWA 版のバックアップも読める）

配布: ビルドした APK を `../download/mycalendar.apk` に置くと、
GitHub Pages の https://yoshida256k.github.io/pwa-calender/download/ からダウンロードできます。

## ファイル構成

```
app/src/main/java/.../MainActivity.kt    月間カレンダー・メモ欄・メニュー（バックアップ）
app/src/main/java/.../DayEditor.kt       予定の入力画面
app/src/main/java/.../MemoEditor.kt      月のメモの入力窓（ウィジェット用）
app/src/main/java/.../OverlayActivity.kt ウィジェットから入力窓だけを開くための透明な画面
app/src/main/java/.../TextSize.kt        文字の大きさの設定
app/src/main/java/.../CalendarWidget.kt  ホーム画面のウィジェット
app/src/main/java/.../CalendarStore.kt   データの保存（端末内の calendar.json）
app/src/main/java/.../Backup.kt          バックアップの形式（PWA 版と共通の JSON）
app/src/main/java/.../Holidays.kt        日本の祝日の計算（2000〜2099 年）
app/src/main/java/.../Dates.kt           日付の計算
app/src/main/res/layout/widget_calendar*.xml  ウィジェットの見た目（文字の大きさごと。tools/gen_widget_layout.py で生成）
app/src/test/                            祝日・バックアップのテスト、画面のスクリーンショット
```

## データ

- 端末内のアプリ専用領域の `calendar.json` に、バックアップと同じ形式で保存します。
- バックアップの形式: `{ "app": "my-calendar", "version": 1, "notes": {"YYYY-MM-DD": "予定"}, "offDays": ["YYYY-MM-DD"], "memos": {"YYYY-MM": "メモ"} }`
  - PWA 版のバックアップ（`memos` なし）や、初期版の `{"YYYY-MM-DD": "予定"}` だけのファイルも読めます。
  - 復元するときは、同じ日の予定・同じ月のメモはバックアップ側で置き換え、会社の休みは追加します。

## 更新するとき

1. コードを直す
2. `app/build.gradle.kts` の `versionCode` を 1 つ上げ、`versionName` も変える（`versionCode` を上げないと上書きインストールできません）
3. ビルドとテスト（JDK 17 以上と Android SDK が必要）
   ```
   ./gradlew testReleaseUnitTest assembleRelease
   ```
   画面の確認用画像は `./gradlew recordRoborazziRelease` で `app/build/screenshots/` に出ます。
4. `app/build/outputs/apk/release/app-release.apk` を `../download/mycalendar.apk` にコピーし、
   `../download/index.html` のバージョン表示を直す
5. コミットして `main` に入れる（1〜2 分でダウンロードページに反映されます）

## 署名の鍵について

アップデートを上書きインストールするには、毎回同じ鍵で署名する必要があります。
鍵（`mycalendar-release.jks`）は**リポジトリに入れず、別の安全な場所（Google ドライブなど）に保管**しています。

ビルドするときは、鍵を `android/` に置き、同じ場所に `keystore.properties` を作ります（どちらも git 管理外）。

```
storeFile=mycalendar-release.jks
storePassword=（鍵のパスワード）
keyAlias=mycalendar
keyPassword=（鍵のパスワード）
```

`keystore.properties` がないと仮の鍵で署名されます。その APK は配布しないでください
（入っているアプリに上書きインストールできません）。
**鍵をなくすと、入っているアプリに上書きインストールできなくなります**（いったん削除が必要になり、予定も消えるので、先にバックアップが必要です）。
