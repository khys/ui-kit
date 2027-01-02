# ui-kit

影なしフラットな共通UI部品（Jetpack Compose）。

- 土台（背景・カード・文字・枠）は共通、主ボタン・選択状態・印だけアプリ色（accent）
- 明暗テーマ（システムに従う／明るい／暗い）と役割別パレット
- insets 内蔵の画面土台、影なしのカード／ボタン／入力欄／チェック／スイッチ
- 高さ固定のチップ／下部タブ（ラベルが日本語でも英語でも高さが揃う）

## 使い方

アプリ側で版を固定して参照し、画面を `FlatTheme` で包みます。
選択した明暗モードの保存はアプリ側で行い、`mode` へ渡してください。

```kotlin
FlatTheme(accent = Color(0xFF00796B), mode = FlatThemeMode.System) {
    FlatScreen {
        SectionTitle("見出し")
        FlatButton("保存", onClick = { /* ... */ })
    }
}
```

チップと下部タブは高さが固定されているため、ラベルの文字種によって
高さが変わることはありません。

```kotlin
Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    FlatChip("すべて", selected = true, onClick = { /* ... */ })
    FlatChip("Smart FLASH", selected = false, onClick = { /* ... */ })
}

FlatTabBar {
    FlatTab("ホーム", selected = true, onClick = { /* ... */ }, modifier = Modifier.weight(1f))
    FlatTab("設定", selected = false, onClick = { /* ... */ }, modifier = Modifier.weight(1f))
}
```

## アイコン

線画アイコン（`FlatIcon` / `FlatIconKind`）は ui-kit 側に置きます。
絵柄は既製の線画セット Lucide（ISC License）の約束（24 の格子、
線の太さ 2、端と角は丸く、塗りなし）に合わせ、必要な分だけを
取り込みます。足りない絵柄は同じ約束で足してください。
アイコン自体は色を持たず、未選択は補助文字色・選択中はアプリ色
のように、呼び出し側が役割で色を決めます。絵文字フォントに
依存しないため、暗テーマでも色が追従します。

```kotlin
FlatIcon(FlatIconKind.Sun, tint = flatAccent())
FlatIcon(FlatIconKind.Settings) // 省略時は補助文字色
```

## 診断レポート送信（diagnostics モジュール）

UI部品とは別モジュール `:diagnostics`（Javaのみ、Compose依存なし）。
必要なアプリだけが依存します。仕組みだけを提供し、送信先はアプリ側から
注入します。ライブラリに既定値はなく、未設定なら送信は無効です。

```java
ReportConfig config = ReportConfig.of(
        "<FirebaseプロジェクトID>", "<APIキー>", "<アプリ表示名>");
ReportDispatch dispatch = new ReportDispatch(config);

// 手動送信（診断カードの「レポートを送信」ボタンから）
dispatch.send(context, "manual", body, (ok, message) -> { /* 状態行更新 */ });

// クラッシュ記録は次回起動時に kind="crash" で自動送信し、
// 成功したらアプリ側のクラッシュ記録を消す。失敗時は再送待ちに残る。
```

- 匿名認証＋Firestore REST（SDKなし）。ドキュメントのフィールド集合は
  `ReportSender.REQUIRED_FIELDS` で固定
- 本文の生成（機微データの除外を含む）とクラッシュ記録はアプリ側の責務
- 診断カードの見た目はアプリ側で ui-kit の部品（`FlatCard` /
  `FlatButton` 等）を使って組む。説明文・再送ボタンの表示条件・
  状態行の配線がアプリごとに違うため、カード自体は共通化しない
- 実パッケージ名が送信先ルールの形式に合わないアプリは
  `config.withAppId("<代用ID>")` を使う
- 送信結果をアプリ側ログへ残したい場合は `config.withLogger(...)`

## 家族共有（family モジュール）

UI部品とは別モジュール `:family`（Javaのみ、Compose依存なし）。
必要なアプリだけが依存します。Googleログインは公式SDK方式のみ
（Firebase Auth + Credential Manager）で、ブラウザリダイレクトや
カスタムURIスキームは使いません。Android型OAuthクライアントでは
カスタムスキームが許可されず、過去にログイン不能事故があったためです。

```java
FamilyAuth auth = new FamilyAuth(context);
FamilyStore store = new FamilyStore();
FamilySharing sharing = new FamilySharing(context, auth, store);

auth.login(activity, (ok, message) -> { /* 状態行更新 */ });
sharing.ensureFamily((ok, message) -> { /* 同期開始・再表示 */ });
sharing.invite(email, (ok, message) -> { /* 招待結果 */ });
```

- Web型クライアントIDはアプリ側の `default_web_client_id` リソース
  （google-servicesプラグイン生成）から読みます。ライブラリに
  既定のプロジェクト・キーはありません
- 家族は2人固定、メール招待（メールは送らずアプリ内承認）。
  Firestore構造は `families/` と `invites/`（既存アプリと互換）
- ログイン後は `ensureFamily()` を呼ぶこと。家族未所属で招待も
  なければ1人家族を自動作成し、同一アカウントの複数端末間で
  すぐ同期できる。他者からの招待が届いている間は自動作成せず
  承認/辞退を提示し（勝手に承認しない）、辞退したら自動作成する。
  自分が自分宛てに出した招待は承認待ちとして扱わず自動で
  取り消す（同一アカウントの別端末に承認を求めない。
  2027-01-02実機報告で修正、v0.1.11）。既に所属していれば
  招待があっても同期は止めない。招待は後から追加できる
  （1人家族から招待して2人になる）
- 同期データ形式・セキュリティルール・画面はアプリ側の責務
- ガード: `tests/check-family.sh`（自前OAuth・カスタムスキーム禁止）
- **必須確認**: 配布経路ごとの署名SHA-1をすべてFirebase
  （Android OAuthクライアント）へ登録すること。統一鍵
  （ローカル/adb配布）とPlay署名鍵（Play配布。Play App Signingで
  再署名されるため証明書が異なる）の2件。未登録だとGoogleログインが
  NoCredentialExceptionになる（2027-01-02事故）。確認は
  generatedApks APIで取得した実配布APKの証明書で行い
  （Play Consoleのコピー値は鍵系譜証明書の場合がある）、
  google-services.json の certificate_hash 一覧と照合する
- **必須確認（Firestoreルール）**: `createDoc` はトランザクション内で
  存在確認の get を行うため、アプリ側ルールは families と invites の
  両方で get と list を分け、存在しないドキュメントの get
  （`allow get: if signedIn() && resource == null;`）を許可すること。
  `resource.data` を参照する read ルールだけだと、1人家族の自動作成と
  招待作成が権限拒否になる（2027-01-02事故、v0.1.12で明記）。
  存在確認をやめて set 上書きにはしないこと（相手メンバーや保留中
  招待を消してしまう）
- 診断レポート用に `sharing.diagnosticLine()`（ログイン有無、家族所属、
  招待件数、直近エラー種別。メール・uid・家族IDは含めない）がある
