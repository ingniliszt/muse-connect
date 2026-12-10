# Muse Connect

ADB の固定ポート（デフォルト TCP 5555）を、端末側で開閉するだけのアプリです。
ポートを開くと、Tailscale 経由などで相手側（PC / VM）からペアリングコードなしで
`adb connect <Tailscale IP>:5555` できます。

UI は Miuix と Material3 の 2 スタイル切り替え対応で、Miuix 側は KernelSU
マネージャーのホーム画面（ステータスカード＋情報カード）と設定画面
（Preference コンポーネント）の構成に寄せています。

## できること

- ホームのステータスカードで接続状態（待ち受け中／未接続）を表示
- 大きなアクションカードで接続の開閉
  - 開く：root で `service.adb.tcp.port=<ポート>` を設定し adbd を再起動
  - 閉じる：root で `service.adb.tcp.port=-1` に戻し adbd を再起動（確認ダイアログ付き）
- root 取得可否、Tailscale IP（100.x）、接続先、ワイヤレスデバッグ状態、
  `service.adb.tcp.port` の現在値を表示（5 秒ごとの自動更新＋手動再確認）
- 設定タブ：UI Style（Miuix / Material）とカラー（KernelSU 緑 / Material
  Monet）を別軸で切り替え（デフォルト Miuix ＋ KernelSU 緑）、テーマ
  （システム／ライト／ダーク）、ADB ポート番号の変更（1024〜65535、競合チェック付き）
- ヘルプタブ：使い方、Tailscale 連携手順、root と KernelSU 許可の手順、
  セキュリティ注意
- 日本語／英語対応

## 操作範囲（自動化しないこと）

このアプリがやるのは「ポートの開閉と状態表示」だけです。次は自動化しません。

- Tailscale のインストール／ログイン／ON・OFF
- root の取得（temp root 環境では One-click root が手動）
- ペアリング、相手側（PC / VM）の接続操作
- ワイヤレスデバッグの切り替え（状態表示のみ。Shizuku Next 等と共存できます）

## 注意

- temp root 環境前提です。再起動すると root と一緒に開いたポートも消えるため、
  One-click root のあとにこのアプリで開き直してください。
- root が無い状態では開閉できません。初回は KernelSU の root 許可プロンプトが
  出ます。出ない場合は KernelSU マネージャーの「スーパーユーザー」で
  Muse Connect に許可を付けてください。
- 切り替えの瞬間、既存の ADB 接続は一度切れます（adbd 再起動のため）。
- classic ADB（固定ポート）は平文です。Tailscale の中でのみ届く運用を前提にし、
  公共 Wi-Fi 等で開いたままにしないでください。使わないときは閉じるのが安全です。

## ライセンス

- Miuix（top.yukonga.miuix.kmp）：Apache License 2.0
- Jetpack Compose / Material3 / Material Icons（AndroidX）：Apache License 2.0
- Kotlin / kotlinx-coroutines：Apache License 2.0
- UI 構成は KernelSU マネージャーのデザインを参考にしていますが、コードは
  流用していません（KernelSU は GPL-3.0）。
- Android ロボットは Google の商標です。本アプリは Google、Meta とは無関係の
  非公式ツールです。

## ビルド

- Miuix 0.9.4（miuix-ui-android / miuix-preference-android）、Jetpack Compose、
  Material3 1.4.0
- compileSdk / targetSdk 37、minSdk 31、R8 有効（release）
- `source ~/workspace/tools/android-env.sh && ~/workspace/tools/gradle-9.9.1/bin/gradle assembleRelease`

## 変更履歴

- v1.1.1：UI Style（Miuix / Material）とカラー（KernelSU 緑 / Material Monet）を
  別軸の設定に分離。デフォルトは Miuix UI ＋ KernelSU 緑（ステータスカードの
  淡緑・緑バッジを Monet 動的カラーで上書きしない）

- v1.1：UI Style 切り替え（Miuix / Material）、設定・ヘルプタブ、メイン操作の
  アクションカード化（閉じる時の確認ダイアログ）、ポート変更（競合チェック付き）、
  ワイヤレスデバッグ表示修正、su タイムアウト、adbd 再起動後の判定リトライ、
  状態自動更新、英語対応、ライセンス表記、R8 有効化
- v1.0：初版（Miuix UI、5555 開閉スイッチ、状態表示）

---
<sub>Published with the help of Muse — このリポジトリの整備と公開作業には Muse を利用しました。</sub>
