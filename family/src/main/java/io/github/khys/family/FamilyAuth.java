package io.github.khys.family;

import android.app.Activity;
import android.content.Context;
import android.os.CancellationSignal;

import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

import java.util.concurrent.Executors;

/**
 * Google ログイン（公式 SDK 方式のみ）。
 *
 * Credential Manager（Google ID）でアカウントを選び、Firebase Auth SDK
 * でセッションを持つ。ブラウザリダイレクトやカスタム URI スキームは
 * 使わない（Android 型 OAuth クライアントではカスタムスキームが
 * 許可されず、過去にログイン不能事故があったため、ここには入れない）。
 *
 * Web 型クライアント ID はアプリ側の default_web_client_id リソース
 * （google-services プラグインが google-services.json から生成）を読む。
 * ライブラリに既定値は置かない。未設定ならログインは無効。
 */
public final class FamilyAuth {
    public interface Callback {
        void onResult(boolean ok, String message);
    }

    private final Context context;
    private final FirebaseAuth firebaseAuth;

    public FamilyAuth(Context context) {
        this.context = context.getApplicationContext();
        this.firebaseAuth = FirebaseAuth.getInstance();
    }

    public String webClientId() {
        int resId = context.getResources().getIdentifier(
                "default_web_client_id", "string", context.getPackageName());
        if (resId != 0) {
            String value = context.getString(resId);
            if (value != null && !value.isEmpty()) return value;
        }
        return "";
    }

    public boolean configured() {
        return !webClientId().isEmpty();
    }

    public boolean loggedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }

    public String uid() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null ? user.getUid() : "";
    }

    public String email() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null && user.getEmail() != null
                ? FamilyLogic.normalizeEmail(user.getEmail()) : "";
    }

    public void logout() {
        firebaseAuth.signOut();
    }

    /** Credential Manager のアカウント選択を出す。UI スレッドから呼ぶ。 */
    public void login(Activity activity, Callback callback) {
        if (!configured()) {
            callback.onResult(false, "ログイン設定が未完了です");
            return;
        }
        GetGoogleIdOption option = new GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId())
                .build();
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build();
        CredentialManager manager = CredentialManager.create(activity);
        manager.getCredentialAsync(activity, request, new CancellationSignal(),
                Executors.newSingleThreadExecutor(),
                new CredentialManagerCallback<GetCredentialResponse,
                        GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        signInWith(response.getCredential(), activity, callback);
                    }

                    @Override
                    public void onError(GetCredentialException e) {
                        String message = e instanceof NoCredentialException
                                ? "利用できるGoogleアカウントがありません"
                                : "ログインがキャンセルされました";
                        activity.runOnUiThread(
                                () -> callback.onResult(false, message));
                    }
                });
    }

    private void signInWith(Credential credential, Activity activity,
                            Callback callback) {
        try {
            GoogleIdTokenCredential google =
                    GoogleIdTokenCredential.createFrom(credential.getData());
            firebaseAuth.signInWithCredential(
                            GoogleAuthProvider.getCredential(
                                    google.getIdToken(), null))
                    .addOnCompleteListener(task -> activity.runOnUiThread(() ->
                            callback.onResult(task.isSuccessful(),
                                    task.isSuccessful()
                                            ? "ログインしました"
                                            : "ログインできませんでした")));
        } catch (Exception e) {
            activity.runOnUiThread(
                    () -> callback.onResult(false, "ログインできませんでした"));
        }
    }
}
