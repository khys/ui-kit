package io.github.khys.family;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 家族（2人固定）とメール招待。
 *
 * Firestore の置き場所（既存アプリと互換）:
 * - families/{familyId}: memberUids / memberEmails（最大2人）、
 *   createdBy / createdAt、pendingInviteId（招待中の招待ID。
 *   招待された側が家族ドキュメントを読んで承認できるよう、
 *   セキュリティルールがこの招待を参照する）
 * - invites/{inviteId}: familyId / fromUid / fromEmail / toEmail /
 *   status（pending / accepted / declined / cancelled）/ createdAt
 *   メール自体は送らず、招待された側が Google ログインして
 *   アプリ内で承認する。
 *
 * ログインしたら ensureFamily() を呼ぶこと。家族未所属で招待も
 * なければ1人家族を自動作成し、同一アカウントの複数端末間で
 * すぐ同期できる。他者からの招待が届いている間は自動作成せず、
 * 承認/辞退を提示する（辞退したら自動作成する）。
 * 自分が自分宛てに出した招待は承認待ちとして扱わず自動で
 * 取り消す（同一アカウントの別端末に承認を求めない）。
 * 招待は後から追加できる。
 * 同期はアプリ側が families/{familyId}/ 配下で行う。
 * キャッシュは SharedPreferences "family_sharing"（既存互換）。
 */
public final class FamilySharing {
    private static final String PREFS = "family_sharing";

    public interface Callback {
        void onResult(boolean ok, String message);
    }

    /** 招待1件。 */
    public static final class Invite {
        public final String id;
        public final String fromUid;
        public final String fromEmail;
        public final String toEmail;
        public final String familyId;

        public Invite(String id, String fromUid, String fromEmail,
                      String toEmail, String familyId) {
            this.id = id;
            this.fromUid = fromUid;
            this.fromEmail = fromEmail;
            this.toEmail = toEmail;
            this.familyId = familyId;
        }
    }

    private final Context context;
    private final FamilyAuth auth;
    private final FamilyStore store;

    public FamilySharing(Context context, FamilyAuth auth, FamilyStore store) {
        this.context = context.getApplicationContext();
        this.auth = auth;
        this.store = store;
    }

    private SharedPreferences prefs() {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public String familyId() {
        return prefs().getString("familyId", "");
    }

    public boolean hasFamily() {
        return !familyId().isEmpty();
    }

    /** メンバー全員のメール（自分含む、キャッシュ）。 */
    public List<String> memberEmails() {
        List<String> out = new ArrayList<>();
        String csv = prefs().getString("memberEmails", "");
        if (csv != null && !csv.isEmpty()) {
            out.addAll(Arrays.asList(csv.split("\n")));
        }
        return out;
    }

    public boolean hasPartner() {
        return memberEmails().size() >= 2;
    }

    /**
     * 自分宛ての保留中招待（キャッシュ、他者から届いたものだけ）。
     * 自分が自分宛てに出した招待は承認対象ではないので除く
     * （同一アカウントの別端末で承認を求めない）。
     */
    public List<Invite> invitesToMe() {
        List<Invite> out = new ArrayList<>();
        for (Invite invite : rawInvitesToMe()) {
            if (!FamilyLogic.isSelfInvite(invite.fromUid, auth.uid())) {
                out.add(invite);
            }
        }
        return out;
    }

    /** 自分宛ての保留中招待（キャッシュ、自分発も含む生データ）。 */
    private List<Invite> rawInvitesToMe() {
        return readInvites(prefs().getString("invitesToMe", null));
    }

    /** 自分が出した保留中招待（キャッシュ）。 */
    public List<Invite> invitesFromMe() {
        return readInvites(prefs().getString("invitesFromMe", null));
    }

    private static List<Invite> readInvites(String json) {
        List<Invite> out = new ArrayList<>();
        if (json == null) return out;
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.optJSONObject(i);
                if (o == null) continue;
                out.add(new Invite(o.optString("id", ""),
                        o.optString("fromUid", ""),
                        o.optString("fromEmail", ""),
                        o.optString("toEmail", ""),
                        o.optString("familyId", "")));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public void clearCache() {
        prefs().edit().clear().apply();
    }

    /** 直近の家族共有エラーの種別だけを残す（原文は残さない）。 */
    private void recordError(String message) {
        prefs().edit().putString("lastErrorKind",
                FamilyLogic.errorKind(message)).apply();
    }

    private void clearError() {
        prefs().edit().remove("lastErrorKind").apply();
    }

    /**
     * 診断レポート用の家族共有状態1行（件数と状態のみ。
     * メールアドレス・uid・家族IDは含めない）。
     */
    public String diagnosticLine() {
        int self = 0;
        for (Invite invite : rawInvitesToMe()) {
            if (FamilyLogic.isSelfInvite(invite.fromUid, auth.uid())) {
                self++;
            }
        }
        return FamilyLogic.diagnosticLine(auth.loggedIn(), hasFamily(),
                hasPartner(), invitesToMe().size(), self,
                invitesFromMe().size(),
                prefs().getString("lastErrorKind", ""));
    }

    private static Map<String, Object> fieldsOf(Object... keyValues) {
        Map<String, Object> fields = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            fields.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
        }
        return fields;
    }

    // ---- 状態の取得 ----

    /** 家族と招待の状態を取得してキャッシュする。 */
    public void refresh(Callback callback) {
        if (!auth.loggedIn()) {
            callback.onResult(false, "ログインしていません");
            return;
        }
        store.queryArrayContains("families", "memberUids", auth.uid(),
                (docs, error) -> {
                    if (error != null) {
                        recordError(error);
                        callback.onResult(false,
                                "家族情報を取得できませんでした: " + error);
                        return;
                    }
                    String familyId = "";
                    List<String> emails = new ArrayList<>();
                    if (docs != null && !docs.isEmpty()) {
                        // 1人家族を持ったまま招待を承認すると所属が
                        // 2件になるため、2人の家族を優先して選ぶ。
                        List<Integer> counts = new ArrayList<>();
                        for (FamilyDoc doc : docs) {
                            counts.add(doc.getStringList("memberUids")
                                    .size());
                        }
                        FamilyDoc family = docs.get(FamilyLogic
                                .preferredFamilyIndex(counts));
                        familyId = family.id;
                        emails = family.getStringList("memberEmails");
                    }
                    prefs().edit()
                            .putString("familyId", familyId)
                            .putString("memberEmails",
                                    String.join("\n", emails))
                            .apply();
                    refreshInvites(() -> callback.onResult(true,
                            "家族情報を更新しました"));
                });
    }

    private void refreshInvites(Runnable done) {
        store.queryEquals("invites", "toEmail", auth.email(), (docs, error) -> {
            if (error == null) {
                prefs().edit().putString("invitesToMe",
                        invitesJson(docs)).apply();
            }
            store.queryEquals("invites", "fromUid", auth.uid(),
                    (docs2, error2) -> {
                        if (error2 == null) {
                            prefs().edit().putString("invitesFromMe",
                                    invitesJson(docs2)).apply();
                        }
                        done.run();
                    });
        });
    }

    private static String invitesJson(List<FamilyDoc> docs) {
        JSONArray out = new JSONArray();
        try {
            if (docs != null) {
                for (FamilyDoc doc : docs) {
                    if (!"pending".equals(doc.getString("status"))) continue;
                    JSONObject o = new JSONObject();
                    o.put("id", doc.id);
                    o.put("fromUid", doc.getString("fromUid"));
                    o.put("fromEmail", doc.getString("fromEmail"));
                    o.put("toEmail", doc.getString("toEmail"));
                    o.put("familyId", doc.getString("familyId"));
                    out.put(o);
                }
            }
        } catch (Exception ignored) {
        }
        return out.toString();
    }

    // ---- ログイン後の自動作成 ----

    /**
     * ログイン後に呼ぶ。家族と招待の状態を取得し、未所属で招待も
     * なければ1人家族を自動作成して同期を開始できる状態にする。
     * 他者からの承認待ち招待がある間は作成せず、承認/辞退の
     * 提示に任せる（勝手に承認しない）。
     * 自分が自分宛てに出した招待は承認待ちとして扱わず自動で
     * 取り消してから判定する（同一アカウントの別端末で承認を
     * 求めず、そのまま同期を始める）。
     * 既に所属していれば何もしない（招待があっても同期は
     * 止めない。同一アカウントの別端末も uid 一致で同じ家族に
     * 寄る）。
     */
    public void ensureFamily(Callback callback) {
        if (!auth.loggedIn()) {
            callback.onResult(false, "ログインしていません");
            return;
        }
        refresh((ok, message) -> {
            if (!ok) {
                callback.onResult(false, message);
                return;
            }
            ensureAfterRefresh(callback);
        });
    }

    private void ensureAfterRefresh(Callback callback) {
        // 自分が自分宛てに出した招待は先に取り消す。取り消しに
        // 失敗しても無視して判定へ進む（承認待ちには数えない）。
        List<Invite> selfInvites = new ArrayList<>();
        List<String> fromUids = new ArrayList<>();
        for (Invite invite : rawInvitesToMe()) {
            fromUids.add(invite.fromUid);
            if (FamilyLogic.isSelfInvite(invite.fromUid, auth.uid())) {
                selfInvites.add(invite);
            }
        }
        cancelSelfInvites(selfInvites, 0, () -> {
            if (!selfInvites.isEmpty()) {
                // 取り消し結果をキャッシュへ反映してから判定する
                // （「自分を招待中」の表示を残さない）。
                refresh((ok, message) -> decideAndAct(fromUids, callback));
                return;
            }
            decideAndAct(fromUids, callback);
        });
    }

    private void decideAndAct(List<String> fromUids, Callback callback) {
        FamilyLogic.AutoCreateDecision decision =
                FamilyLogic.decideAutoCreate(auth.loggedIn(), hasFamily(),
                        fromUids, auth.uid());
        switch (decision) {
            case CREATE:
                createSoloFamily(callback);
                break;
            case WAIT_FOR_INVITE:
                callback.onResult(true, "家族への招待が届いています");
                break;
            case ALREADY_MEMBER:
                callback.onResult(true, "家族情報を更新しました");
                break;
            default:
                callback.onResult(false, "ログインしていません");
                break;
        }
    }

    /** 自分宛て自分発の招待を順に取り消す（失敗は無視して続行）。 */
    private void cancelSelfInvites(List<Invite> invites, int index,
            Runnable done) {
        if (index >= invites.size()) {
            done.run();
            return;
        }
        updateInviteStatus(invites.get(index), "cancelled",
                (ok, message) -> cancelSelfInvites(invites, index + 1,
                        done));
    }

    private void createSoloFamily(Callback callback) {
        // ID は uid から決定的に作る。同一アカウントの複数端末が
        // 同時に初回ログインしても家族が二重にならない。
        String soloId = FamilyLogic.soloFamilyId(auth.uid());
        Map<String, Object> fields = fieldsOf(
                "memberUids", Arrays.asList(auth.uid()),
                "memberEmails", Arrays.asList(auth.email()),
                "createdBy", auth.uid(),
                "createdAt", System.currentTimeMillis(),
                "pendingInviteId", "");
        store.createDoc("families", soloId, fields, (doc, error) -> {
            if (error != null
                    && !error.contains("すでに存在します")) {
                recordError(error);
                callback.onResult(false,
                        "同期を開始できませんでした: " + error);
                return;
            }
            clearError();
            // 既に存在する場合は別端末が先に作った家族に寄る。
            refresh((ok, message) -> callback.onResult(ok,
                    ok ? "同期を開始しました" : message));
        });
    }

    // ---- 招待 ----

    /** 相手をメールアドレスで招待する（家族がなければ作る）。 */
    public void invite(String email, Callback callback) {
        String toEmail = FamilyLogic.normalizeEmail(email);
        if (!FamilyLogic.looksLikeEmail(toEmail)) {
            callback.onResult(false, "メールアドレスの形式を確認してください");
            return;
        }
        if (toEmail.equals(auth.email())) {
            callback.onResult(false, "自分のアドレスは招待できません");
            return;
        }
        if (hasPartner()) {
            callback.onResult(false, "家族は2人までです");
            return;
        }
        String inviteId = UUID.randomUUID().toString().replace("-", "");
        String existingFamily = familyId();
        if (!existingFamily.isEmpty()) {
            createInvite(existingFamily, inviteId, toEmail, callback);
            return;
        }
        String newFamilyId = UUID.randomUUID().toString().replace("-", "");
        Map<String, Object> fields = fieldsOf(
                "memberUids", Arrays.asList(auth.uid()),
                "memberEmails", Arrays.asList(auth.email()),
                "createdBy", auth.uid(),
                "createdAt", System.currentTimeMillis(),
                "pendingInviteId", inviteId);
        store.createDoc("families", newFamilyId, fields, (doc, error) -> {
            if (error != null) {
                callback.onResult(false, "家族を作れませんでした: " + error);
                return;
            }
            prefs().edit().putString("familyId", newFamilyId)
                    .putString("memberEmails", auth.email())
                    .apply();
            createInvite(newFamilyId, inviteId, toEmail, callback);
        });
    }

    private void createInvite(String familyId, String inviteId,
                              String toEmail, Callback callback) {
        // pendingInviteId を先に家族へ書く
        // （ルールが招待を参照して承認を許可するため）。
        store.getDoc("families/" + familyId, (family, error) -> {
            if (error != null || family == null) {
                callback.onResult(false, "家族が見つかりませんでした");
                return;
            }
            Map<String, Object> familyFields = fieldsOf(
                    "memberUids", family.getStringList("memberUids"),
                    "memberEmails", family.getStringList("memberEmails"),
                    "createdBy", family.getString("createdBy"),
                    "createdAt", family.getLong("createdAt"),
                    "pendingInviteId", inviteId);
            store.setDoc("families/" + familyId, familyFields, (doc, error2) -> {
                if (error2 != null) {
                    callback.onResult(false, "招待できませんでした: " + error2);
                    return;
                }
                Map<String, Object> fields = fieldsOf(
                        "familyId", familyId,
                        "fromUid", auth.uid(),
                        "fromEmail", auth.email(),
                        "toEmail", toEmail,
                        "status", "pending",
                        "createdAt", System.currentTimeMillis());
                store.createDoc("invites", inviteId, fields, (doc2, error3) -> {
                    if (error3 != null) {
                        callback.onResult(false,
                                "招待できませんでした: " + error3);
                    } else {
                        refresh((ok, message) -> callback.onResult(true,
                                "招待しました。相手がログインして承認すると家族になります"));
                    }
                });
            });
        });
    }

    /** 招待を承認して家族に入る。自分発の招待は承認対象ではない。 */
    public void acceptInvite(Invite invite, Callback callback) {
        if (FamilyLogic.isSelfInvite(invite.fromUid, auth.uid())) {
            callback.onResult(false, "自分の招待は承認できません");
            return;
        }
        store.getDoc("families/" + invite.familyId, (family, error) -> {
            if (error != null || family == null) {
                callback.onResult(false, "家族が見つかりませんでした");
                return;
            }
            List<String> uids = new ArrayList<>(
                    family.getStringList("memberUids"));
            List<String> emails = new ArrayList<>(
                    family.getStringList("memberEmails"));
            if (!uids.contains(auth.uid())) {
                if (uids.size() >= 2) {
                    callback.onResult(false, "家族は2人までです");
                    return;
                }
                uids.add(auth.uid());
                emails.add(auth.email());
            }
            Map<String, Object> fields = fieldsOf(
                    "memberUids", uids,
                    "memberEmails", emails,
                    "createdBy", family.getString("createdBy"),
                    "createdAt", family.getLong("createdAt"),
                    "pendingInviteId", "");
            store.setDoc("families/" + invite.familyId, fields, (doc, error2) -> {
                if (error2 != null) {
                    callback.onResult(false,
                            "家族に入れませんでした: " + error2);
                    return;
                }
                updateInviteStatus(invite, "accepted",
                        (ok, message) -> refresh((ok2, message2) ->
                                callback.onResult(true, "家族になりました")));
            });
        });
    }

    public void declineInvite(Invite invite, Callback callback) {
        updateInviteStatus(invite, "declined", (ok, message) -> {
            if (!ok) {
                callback.onResult(false, "辞退できませんでした: " + message);
            } else {
                // 辞退したら、他に招待がなければ1人家族を自動作成して
                // 同期を開始する（ensureFamily が判定する）。
                ensureFamily((ok2, message2) -> callback.onResult(ok2,
                        ok2 ? "招待を辞退しました" : message2));
            }
        });
    }

    /** 自分が出した招待を取り消す。 */
    public void cancelInvite(Invite invite, Callback callback) {
        updateInviteStatus(invite, "cancelled", (ok, message) -> {
            if (!ok) {
                callback.onResult(false,
                        "招待を取り消せませんでした: " + message);
            } else {
                refresh((ok2, message2) ->
                        callback.onResult(true, "招待を取り消しました"));
            }
        });
    }

    private void updateInviteStatus(Invite invite, String status,
                                    Callback callback) {
        // createdAt は元の招待の値を保持できないため、状態変更時刻で
        // 上書きする（既存実装と同じ挙動）。
        Map<String, Object> fields = fieldsOf(
                "familyId", invite.familyId,
                "fromUid", invite.fromUid,
                "fromEmail", invite.fromEmail,
                "toEmail", invite.toEmail,
                "status", status,
                "createdAt", System.currentTimeMillis());
        store.setDoc("invites/" + invite.id, fields,
                (doc, error) -> callback.onResult(error == null,
                        error == null ? "" : error));
    }
}
