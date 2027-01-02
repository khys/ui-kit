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
 * 家族が成立するまではアプリ側は端末内だけに置く。成立後の同期は
 * アプリ側が families/{familyId}/ 配下で行う。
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

    /** 自分宛ての保留中招待（キャッシュ）。 */
    public List<Invite> invitesToMe() {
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
                        callback.onResult(false,
                                "家族情報を取得できませんでした: " + error);
                        return;
                    }
                    String familyId = "";
                    List<String> emails = new ArrayList<>();
                    if (docs != null && !docs.isEmpty()) {
                        FamilyDoc family = docs.get(0);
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

    /** 招待を承認して家族に入る。 */
    public void acceptInvite(Invite invite, Callback callback) {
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
                refresh((ok2, message2) ->
                        callback.onResult(true, "招待を辞退しました"));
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
