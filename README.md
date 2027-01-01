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
