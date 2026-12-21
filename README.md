# MineSweeper

元の Windows / Siv3D 版（`MineSweeper/`）に加えて、Android 版（`android/`）を追加しています。

## Android 版

- **盤面**: 8×8（爆弾 8 個）
- **操作**
  - タイトル画面 / クリア / ゲームオーバー: 画面タップで開始・リスタート
  - マスをタップ: マスを開く（初手は必ず安全＆周囲の爆弾 0 の位置になるよう再配置）
  - マスを長押し（または上部の「旗」ボタンで旗モード切替）: 旗を立てる／外す
  - 「Reset」ボタン: ゲームをリセット
- **ビルド方法**
  - Android Studio で `android/` ディレクトリを開いて実行、またはコマンドラインで:
    ```bash
    cd android
    gradle assembleDebug
    ```
  - 生成 APK: `android/app/build/outputs/apk/debug/app-debug.apk`
