package io.github.khys.family;

import java.util.Locale;

/** 家族共有の純ロジック（Android 非依存、単体テスト対象）。 */
public final class FamilyLogic {
    private FamilyLogic() {}

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean looksLikeEmail(String email) {
        if (email == null) return false;
        String e = email.trim();
        int at = e.indexOf('@');
        return at > 0 && at == e.lastIndexOf('@')
                && at < e.length() - 1
                && e.indexOf('.', at) > at + 1
                && e.indexOf(' ') < 0;
    }

    /** 例外メッセージを画面に出せる短い文へ寄せる。 */
    public static String friendlyErrorMessage(String raw) {
        String m = raw == null ? "" : raw;
        if (m.contains("PERMISSION_DENIED")) return "権限がありません";
        if (m.contains("UNAUTHENTICATED")) return "ログインの有効期限が切れています";
        if (m.contains("UNAVAILABLE") || m.contains("UnknownHost")
                || m.contains("SocketTimeout")) {
            return "通信できませんでした";
        }
        if (m.contains("ALREADY_EXISTS")) return "すでに存在します";
        return m.length() > 80 ? m.substring(0, 80) : m;
    }
}
