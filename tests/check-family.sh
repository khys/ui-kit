#!/bin/sh
# family ガード: 公式SDK方式のみ。自前OAuth・カスタムスキーム・
# 既定の送信先/プロジェクトをライブラリに置かない。
set -eu
src="family/src/main/java/io/github/khys/family"

# ブラウザOAuth / カスタムスキームの痕跡を禁止する。
# （Android型クライアントではカスタムスキームが許可されず事故になった）
if grep -rE "oauth2redirect|accounts\.google\.com/o/oauth2|code_challenge|code_verifier|com\.googleusercontent\.apps|signInWithIdp|identitytoolkit" family/ >/dev/null; then
  echo "custom OAuth / custom scheme trace found in family" >&2; exit 1
fi
# Google API キーの形（AIza...）が混入したら止める。
if grep -rE "AIza[0-9A-Za-z_-]{20,}" family/ >/dev/null; then
  echo "API key-like string found in family" >&2; exit 1
fi
# 公式経路が残っていること。
grep -q "CredentialManager" "$src/FamilyAuth.java" \
  || { echo "CredentialManager missing" >&2; exit 1; }
grep -q "FirebaseAuth" "$src/FamilyAuth.java" \
  || { echo "FirebaseAuth missing" >&2; exit 1; }
grep -q "default_web_client_id" "$src/FamilyAuth.java" \
  || { echo "web client id resource lookup missing" >&2; exit 1; }
# UI部品と混ぜない: family は Compose に依存しない。
if grep -qi "compose" family/build.gradle; then
  echo "family must not depend on Compose" >&2; exit 1
fi
# settings にモジュールが入っていること。
grep -q '":family"' settings.gradle \
  || { echo ":family not included in settings.gradle" >&2; exit 1; }
echo "family guards OK"
