package io.github.khys.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

/** 送信形式（必須フィールド集合・型）と純ロジックの検査。 */
public class ReportSenderTest {

    private static String payload() {
        return ReportSender.buildPayload(
                "example-project", "io.github.khys.example", "例アプリ",
                "1.2", 12, "manual", "uid123", "body \"quoted\"",
                1700000000000L);
    }

    @Test
    public void payloadHasExactlyRequiredFields() {
        String payload = payload();
        // fields オブジェクト内のキー集合を拾う。createdAt は
        // updateTransforms 側で入るため、そちらも集合に含める。
        Set<String> found = new HashSet<>();
        Matcher m = Pattern.compile(
                "\"(app|appName|versionName|versionCode|kind|uid|body|expireAt)\""
                        + ":\\{\"").matcher(payload);
        while (m.find()) found.add(m.group(1));
        assertTrue(payload.contains("\"fieldPath\":\"createdAt\""));
        found.add("createdAt");
        Set<String> required = new HashSet<>();
        for (String f : ReportSender.REQUIRED_FIELDS) required.add(f);
        assertEquals(required, found);
    }

    @Test
    public void payloadFieldTypesAndPath() {
        String payload = payload();
        assertTrue(payload.contains(
                "projects/example-project/databases/(default)"
                        + "/documents/reports/"));
        assertTrue(payload.contains(
                "\"app\":{\"stringValue\":\"io.github.khys.example\"}"));
        assertTrue(payload.contains(
                "\"appName\":{\"stringValue\":\"例アプリ\"}"));
        assertTrue(payload.contains(
                "\"versionName\":{\"stringValue\":\"1.2\"}"));
        assertTrue(payload.contains(
                "\"versionCode\":{\"integerValue\":\"12\"}"));
        assertTrue(payload.contains("\"kind\":{\"stringValue\":\"manual\"}"));
        assertTrue(payload.contains("\"uid\":{\"stringValue\":\"uid123\"}"));
        assertTrue(payload.contains("body \\\"quoted\\\""));
        assertTrue(payload.contains("\"expireAt\":{\"timestampValue\":\""));
        assertTrue(payload.contains("\"setToServerValue\":\"REQUEST_TIME\""));
    }

    @Test
    public void expireIsThirtyDaysAfterNow() {
        long now = 1700000000000L;
        String payload = payload();
        Matcher m = Pattern.compile(
                "\"timestampValue\":\"([^\"]+)\"").matcher(payload);
        assertTrue(m.find());
        assertEquals(ReportSender.rfc3339(now + 30L * 24 * 60 * 60 * 1000),
                m.group(1));
    }

    @Test
    public void jsonEscapeAndString() {
        assertEquals("a\\\"b", ReportSender.jsonEscape("a\"b"));
        assertEquals("a\\\\b", ReportSender.jsonEscape("a\\b"));
        assertEquals("a\\nb", ReportSender.jsonEscape("a\nb"));
        assertEquals("\\u0001", ReportSender.jsonEscape(""));
        assertEquals("診断", ReportSender.jsonEscape("診断"));
        assertEquals("abc",
                ReportSender.jsonString("{\"idToken\":\"abc\"}", "idToken"));
        assertNull(ReportSender.jsonString("{\"x\":1}", "idToken"));
        assertNull(ReportSender.jsonString(null, "idToken"));
    }

    @Test
    public void trimBodyKeepsTailWithinLimit() {
        assertEquals("", ReportSender.trimBody(null));
        assertEquals("abc", ReportSender.trimBody("abc"));
        StringBuilder longBody = new StringBuilder();
        for (int i = 0; i < 100000; i++) {
            longBody.append("line").append(i).append('\n');
        }
        String trimmed = ReportSender.trimBody(longBody.toString());
        assertTrue(trimmed.length() <= ReportSender.BODY_MAX_CHARS);
        assertTrue(longBody.toString().endsWith(trimmed));
    }

    @Test
    public void docIdAndRfc3339Shape() {
        assertTrue(ReportSender.docId(123L, "a/b-c!d").startsWith("123-abcd-"));
        assertTrue(ReportSender.rfc3339(0L).matches(
                "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}Z"));
    }

    @Test
    public void unconfiguredWhenAnyValueMissing() {
        assertFalse(ReportConfig.of("", "key", "app").configured());
        assertFalse(ReportConfig.of("proj", "", "app").configured());
        assertFalse(ReportConfig.of("proj", "key", "").configured());
        assertFalse(ReportConfig.of(null, null, null).configured());
        assertTrue(ReportConfig.of("proj", "key", "app").configured());
        assertFalse(new ReportSender(null).configured());
    }
}
