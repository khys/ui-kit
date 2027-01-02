#!/bin/sh
# diagnostics ガード: 送信先の既定値・実APIキーをライブラリに置かない。
# 送信先はアプリ側から ReportConfig で注入し、未設定なら送信無効が約束。
set -eu
src="diagnostics/src/main/java/io/github/khys/diagnostics"

# Google API キーの形（AIza...）が混入したら止める。
if grep -rE "AIza[0-9A-Za-z_-]{20,}" diagnostics/ >/dev/null; then
  echo "API key-like string found in diagnostics" >&2; exit 1
fi
# 既定の送信先プロジェクト名を置かない。
if grep -rE "app-rep[o]rts" diagnostics/ >/dev/null; then
  echo "default report project found in diagnostics" >&2; exit 1
fi
# PROJECT_ID / API_KEY 定数（値の直書き）を持たない。
if grep -rE "(PROJECT_ID|API_KEY)\s*=" "$src" >/dev/null; then
  echo "hardcoded PROJECT_ID/API_KEY found in diagnostics" >&2; exit 1
fi
# 未設定で送信無効の入口が残っていること。
grep -q "configured()" "$src/ReportConfig.java" \
  || { echo "ReportConfig.configured missing" >&2; exit 1; }
grep -q "レポート送信は未設定です" "$src/ReportSender.java" \
  || { echo "not-configured path missing" >&2; exit 1; }
# 必須フィールド集合が Firestore ルールの hasOnly/hasAll と一致すること。
for f in app appName versionName versionCode kind uid body createdAt expireAt; do
  grep -q "\"$f\"" "$src/ReportSender.java" \
    || { echo "required field $f missing" >&2; exit 1; }
done
# UI部品と混ぜない: diagnostics は Compose に依存しない。
if grep -qi "compose" diagnostics/build.gradle; then
  echo "diagnostics must not depend on Compose" >&2; exit 1
fi
# settings にモジュールが入っていること。
grep -q '":diagnostics"' settings.gradle \
  || { echo ":diagnostics not included in settings.gradle" >&2; exit 1; }
echo "diagnostics guards OK"
