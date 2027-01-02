package io.github.khys.diagnostics;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** 状態行と旧世代再送待ち形式の解釈の検査。 */
public class ReportDispatchTest {

    @Test
    public void statusLineNeverSent() {
        String s = ReportDispatch.formatStatus(0, false, null, null,
                false, false);
        assertTrue(s.contains("最終送信：まだありません"));
        assertTrue(s.contains("未送信のクラッシュ記録：ありません"));
    }

    @Test
    public void statusLineCrashFailureWithPending() {
        String s = ReportDispatch.formatStatus(1700000000000L, false,
                "crash", "送信に失敗しました (HTTP 403)", true, true);
        assertTrue(s.contains("失敗"));
        assertTrue(s.contains("HTTP 403"));
        assertTrue(s.contains("クラッシュ記録の自動送信"));
        assertTrue(s.contains("未送信のクラッシュ記録：あります"));
        assertTrue(s.contains("再送待ちのレポート：あります"));
    }

    @Test
    public void legacyPendingKindFromPrefs() {
        assertArrayEquals(new String[]{"crash", "本文1行目\n本文"},
                ReportDispatch.parseLegacyPending("本文1行目\n本文", "crash"));
    }

    @Test
    public void legacyPendingKindFromFirstLine() {
        assertArrayEquals(new String[]{"crash", "本文"},
                ReportDispatch.parseLegacyPending("crash\n本文", null));
    }

    @Test
    public void legacyPendingBodyOnlyIsManual() {
        assertArrayEquals(new String[]{"manual", "見出し\n本文"},
                ReportDispatch.parseLegacyPending("見出し\n本文", null));
    }

    @Test
    public void legacyPendingEmpty() {
        assertNull(ReportDispatch.parseLegacyPending("", null));
        assertNull(ReportDispatch.parseLegacyPending(null, null));
        assertNull(ReportDispatch.parseLegacyPending("  \n", "manual"));
    }
}
