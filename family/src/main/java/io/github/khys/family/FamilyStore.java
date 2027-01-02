package io.github.khys.family;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Firestore 読み書きの土台（SDK 経由）。
 *
 * パスは "families/xxx" や "families/xxx/recipes" のような
 * documents 配下の相対パス。オフライン時は SDK のキャッシュと
 * 書き込みキューに任せる。セキュリティルールとデータ形式は
 * アプリ側の責任で、ここには既定の送信先を持たない。
 */
public final class FamilyStore {
    public interface DocCallback {
        /** doc は取得結果（なければ null）。error が非 null なら失敗。 */
        void onResult(FamilyDoc doc, String error);
    }

    public interface ListCallback {
        void onResult(List<FamilyDoc> docs, String error);
    }

    private final FirebaseFirestore db;

    public FamilyStore() {
        this.db = FirebaseFirestore.getInstance();
    }

    private DocumentReference docRef(String path) {
        return db.document(path);
    }

    private static String errorText(Exception e) {
        if (e == null) return "不明なエラー";
        String m = e.getMessage();
        return FamilyLogic.friendlyErrorMessage(
                (m == null ? "" : m) + " " + e.getClass().getSimpleName());
    }

    public void getDoc(String path, DocCallback callback) {
        docRef(path).get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                callback.onResult(null, errorText(task.getException()));
            } else if (!task.getResult().exists()) {
                callback.onResult(null, null);
            } else {
                callback.onResult(new FamilyDoc(task.getResult().getId(),
                        task.getResult().getData()), null);
            }
        });
    }

    /** コレクション配下を一覧取得する。 */
    public void listDocs(String collectionPath, ListCallback callback) {
        db.collection(collectionPath).get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                callback.onResult(null, errorText(task.getException()));
                return;
            }
            List<FamilyDoc> out = new ArrayList<>();
            for (QueryDocumentSnapshot doc : task.getResult()) {
                out.add(new FamilyDoc(doc.getId(), doc.getData()));
            }
            callback.onResult(out, null);
        });
    }

    /** ドキュメントを作成または上書きする（フィールド全置換）。 */
    public void setDoc(String path, Map<String, Object> fields,
                       DocCallback callback) {
        docRef(path).set(fields).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                callback.onResult(new FamilyDoc(
                        docRef(path).getId(), fields), null);
            } else {
                callback.onResult(null, errorText(task.getException()));
            }
        });
    }

    /**
     * 既存ドキュメントがあると失敗する作成。
     *
     * トランザクション内で存在確認の get を行うため、アプリ側の
     * セキュリティルールは「存在しないドキュメントの get」
     * （allow get: resource == null）を許可している必要がある。
     * resource.data を参照する read ルールだけだと、存在しない
     * ドキュメントの get がルール評価エラーで権限拒否になり、
     * 作成自体が失敗する（2027-01-02 実機事故。1人家族の
     * 自動作成と招待作成の両方がこれを踏む）。
     * 存在確認をやめて set で上書きする形にはしないこと:
     * 既存の家族ドキュメントを上書きすると、相手メンバーや
     * 保留中招待を消してしまう。
     */
    public void createDoc(String collection, String documentId,
                          Map<String, Object> fields, DocCallback callback) {
        DocumentReference ref = db.collection(collection).document(documentId);
        db.runTransaction(transaction -> {
            if (transaction.get(ref).exists()) {
                throw new IllegalStateException("ALREADY_EXISTS");
            }
            transaction.set(ref, fields);
            return null;
        }).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                callback.onResult(new FamilyDoc(documentId, fields), null);
            } else {
                callback.onResult(null, errorText(task.getException()));
            }
        });
    }

    public void deleteDoc(String path, DocCallback callback) {
        docRef(path).delete().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                callback.onResult(null, null);
            } else {
                callback.onResult(null, errorText(task.getException()));
            }
        });
    }

    /** フィールドが値と等しいドキュメントを検索する。 */
    public void queryEquals(String collection, String field, String value,
                            ListCallback callback) {
        db.collection(collection).whereEqualTo(field, value).get()
                .addOnCompleteListener(task -> deliver(task, callback));
    }

    /** 配列フィールドが値を含むドキュメントを検索する。 */
    public void queryArrayContains(String collection, String field,
                                   String value, ListCallback callback) {
        db.collection(collection).whereArrayContains(field, value).get()
                .addOnCompleteListener(task -> deliver(task, callback));
    }

    private void deliver(
            com.google.android.gms.tasks.Task<
                    com.google.firebase.firestore.QuerySnapshot> task,
            ListCallback callback) {
        if (!task.isSuccessful()) {
            callback.onResult(null, errorText(task.getException()));
            return;
        }
        List<FamilyDoc> out = new ArrayList<>();
        for (QueryDocumentSnapshot doc : task.getResult()) {
            out.add(new FamilyDoc(doc.getId(), doc.getData()));
        }
        callback.onResult(out, null);
    }
}
