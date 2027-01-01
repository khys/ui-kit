#!/bin/sh
# 影なしガード: elevation に 0.dp 以外が入ったら止める。
set -eu
src="ui-kit/src/main/java/io/github/khys/uikit/FlatTheme.kt"
if grep -E "Elevation\([^)]*[1-9]" "$src" >/dev/null; then
  echo "non-zero elevation found" >&2; exit 1
fi
grep -q "safeDrawingPadding" "$src" || { echo "insets missing" >&2; exit 1; }
echo "ui-kit guards OK"
