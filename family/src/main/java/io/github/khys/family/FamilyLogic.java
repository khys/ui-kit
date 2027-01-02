package io.github.khys.family;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Locale;

/** 家族共有の純ロジック（Android 非依存、単体テスト対象）。 */
public final class FamilyLogic {
    private FamilyLogic() {}

    /** ログイン後の1人家族自動作成の判定結果。 */
    public enum AutoCreateDecision {
        /** 家族未所属で招待もない。1人家族を作成して同期を始める。 */
        CREATE,
        /** 既に家族に所属している。何もしない。 */
        ALREADY_MEMBER,
        /** 承認待ち招待がある。自動作成せず承認/辞退を提示する。 */
        WAIT_FOR_INVITE,
        /** 未ログイン。何もしない。 */
        NOT_LOGGED_IN
    }

    /**
     * 自分が自分宛てに出した招待かどうか。
     * 同一アカウントの別端末で「招待が届いています。承認してください」
     * と出して同期を止めてはいけない（自分の端末に承認は不要）。
     * 旧版で自分宛て招待が作られて残っている場合も含め、
     * 承認待ちとしては扱わない。
     */
    public static boolean isSelfInvite(String fromUid, String uid) {
        return fromUid != null && !fromUid.isEmpty()
                && uid != null && !uid.isEmpty()
                && fromUid.equals(uid);
    }

    /** 自分宛て招待のうち、他者から届いたものの件数。 */
    public static int countInvitesFromOthers(List<String> fromUids,
            String uid) {
        if (fromUids == null) return 0;
        int count = 0;
        for (String fromUid : fromUids) {
            if (!isSelfInvite(fromUid, uid)) count++;
        }
        return count;
    }

    /**
     * ログインしたら自動で同期を始めるための判定。
     * 他者からの招待が届いている間は自動作成しない（承認すれば
     * 相手の家族に入るため、先に1人家族を作ると所属が二重になる）。
     * 辞退した後は招待が消えるので CREATE になる。
     * 自分が自分宛てに出した招待は数に入れないこと
     * （countInvitesFromOthers で数える）。
     * 既に家族に所属していれば、招待があっても同期は止めない。
     */
    public static AutoCreateDecision decideAutoCreate(boolean loggedIn,
            boolean hasFamily, int pendingInvitesFromOthers) {
        if (!loggedIn) return AutoCreateDecision.NOT_LOGGED_IN;
        if (hasFamily) return AutoCreateDecision.ALREADY_MEMBER;
        if (pendingInvitesFromOthers > 0) {
            return AutoCreateDecision.WAIT_FOR_INVITE;
        }
        return AutoCreateDecision.CREATE;
    }

    /** 自分宛て招待の送信者uid一覧から判定する形。 */
    public static AutoCreateDecision decideAutoCreate(boolean loggedIn,
            boolean hasFamily, List<String> inviteFromUids, String uid) {
        return decideAutoCreate(loggedIn, hasFamily,
                countInvitesFromOthers(inviteFromUids, uid));
    }

    /**
     * 1人家族のドキュメントID。uid から決定的に作ることで、
     * 同一アカウントの複数端末が同時に初回ログインしても
     * 家族が二重に作られない（後発は ALREADY_EXISTS で既存に寄る）。
     * uid そのものはIDに出さない。
     */
    public static String soloFamilyId(String uid) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                    ("family-solo:" + uid).getBytes(StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder("solo-");
            for (int i = 0; i < 16; i++) {
                out.append(String.format(Locale.ROOT, "%02x", hash[i]));
            }
            return out.toString();
        } catch (Exception e) {
            // SHA-256 は全環境で使える。万一の場合は uid をそのまま使う。
            return "solo-" + uid;
        }
    }

    /**
     * 所属家族が複数返ってきたときに選ぶ家族の添字。
     * 1人家族を持ったまま相手の招待を承認すると所属が2件になるため、
     * 2人の家族を優先する。無ければ先頭。空なら -1。
     */
    public static int preferredFamilyIndex(List<Integer> memberCounts) {
        if (memberCounts == null || memberCounts.isEmpty()) return -1;
        for (int i = 0; i < memberCounts.size(); i++) {
            Integer count = memberCounts.get(i);
            if (count != null && count >= 2) return i;
        }
        return 0;
    }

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

    /**
     * エラーメッセージを診断レポート用の種別へ寄せる。
     * メッセージ原文（メール・uid・URL等を含みうる）は残さない。
     */
    public static String errorKind(String message) {
        String m = message == null ? "" : message;
        if (m.isEmpty()) return "none";
        if (m.contains("PERMISSION_DENIED") || m.contains("権限")) {
            return "permission_denied";
        }
        if (m.contains("UNAUTHENTICATED") || m.contains("有効期限")) {
            return "unauthenticated";
        }
        if (m.contains("UNAVAILABLE") || m.contains("通信")
                || m.contains("UnknownHost") || m.contains("SocketTimeout")) {
            return "unavailable";
        }
        if (m.contains("ALREADY_EXISTS") || m.contains("すでに存在")) {
            return "already_exists";
        }
        if (m.contains("ログインしていません")) return "not_logged_in";
        return "other";
    }

    /**
     * 診断レポート用の家族共有状態1行。件数と状態だけを含み、
     * メールアドレス・uid・家族IDは含めない。
     */
    public static String diagnosticLine(boolean loggedIn, boolean hasFamily,
            boolean hasPartner, int invitesFromOthers, int selfInvites,
            int invitesFromMe, String lastErrorKind) {
        return "family: loggedIn=" + loggedIn
                + " hasFamily=" + hasFamily
                + " partner=" + hasPartner
                + " invitesFromOthers=" + invitesFromOthers
                + " selfInvites=" + selfInvites
                + " invitesFromMe=" + invitesFromMe
                + " lastError=" + (lastErrorKind == null
                        || lastErrorKind.isEmpty() ? "none" : lastErrorKind);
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
