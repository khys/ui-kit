#!/bin/sh
# 影なしガード: elevation に 0.dp 以外が入ったら止める。
set -eu
src="ui-kit/src/main/java/io/github/khys/uikit/FlatTheme.kt"
if grep -E "Elevation\([^)]*[1-9]" "$src" >/dev/null; then
  echo "non-zero elevation found" >&2; exit 1
fi
grep -q "safeDrawingPadding" "$src" || { echo "insets missing" >&2; exit 1; }
# チップ／タブ高さ固定ガード: 日本語と英語でフォント行高が違い、
# 内容依存の高さだとチップの高さが揃わない（メディアリーダーで実機確認）。
# 固定高さ・固定行高・fontPadding無効の3点が揃っていることを守る。
grep -q "height(FlatChipHeight)" "$src" || { echo "FlatChip fixed height missing" >&2; exit 1; }
grep -q "height(FlatTabHeight)" "$src" || { echo "FlatTab fixed height missing" >&2; exit 1; }
grep -q "includeFontPadding = false" "$src" || { echo "includeFontPadding=false missing" >&2; exit 1; }
grep -q "LineHeightStyle.Trim.Both" "$src" || { echo "line height trim missing" >&2; exit 1; }
echo "ui-kit guards OK"
# 線画アイコンは ui-kit 側に置く（絵文字アイコンへ戻らないための入口）。
grep -q "enum class FlatIconKind" ui-kit/src/main/java/io/github/khys/uikit/FlatIcons.kt \
  || { echo "FlatIcons missing" >&2; exit 1; }
# 主ボタン文字色ガード: 暗テーマで明るくなった accent 上の白文字は
# 弱いため、FlatButton は flatOnAccent で選ぶこと（白固定に戻らない）。
grep -q "contentColor = flatOnAccent(accent)" "$src" \
  || { echo "FlatButton on-accent text color missing" >&2; exit 1; }
# 歯車アイコンの外形ガード: 歯が長いと下端だけ他アイコンより下へ出て、
# 下部タブで「設定」のラベルが下がって見える（ヘルスケア記録で実機指摘）。
grep -q "12f + 8.2f \* cos" ui-kit/src/main/java/io/github/khys/uikit/FlatIcons.kt \
  || { echo "settings icon outer extent regressed" >&2; exit 1; }
