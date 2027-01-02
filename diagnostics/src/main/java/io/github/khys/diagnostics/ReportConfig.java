package io.github.khys.diagnostics;

/**
 * 診断レポート送信先の設定。値はアプリ側から注入する。
 *
 * このライブラリには送信先の既定値を置かない。projectId / apiKey /
 * appName のいずれかが空なら未設定として送信を無効化する
 * （ReportSender がその旨を呼び出し側へ返す。無言失敗なし）。
 *
 * apiKey は google-services.json 相当の公開情報で、アクセス制御は
 * Firestore セキュリティルールと API キー制限側で行う前提。
 * それでも実値はアプリ側にだけ置き、ライブラリ・ログ・報告へ出さない。
 */
public final class ReportConfig {
    /** 送信結果などをアプリ側ログへ残すための受け口（任意）。 */
    public interface Logger {
        void log(String message);
    }

    final String projectId;
    final String apiKey;
    final String appName;
    /** app フィールドの代用ID。null なら実パッケージ名を使う。 */
    final String appId;
    final Logger logger;

    private ReportConfig(String projectId, String apiKey, String appName,
                         String appId, Logger logger) {
        this.projectId = projectId == null ? "" : projectId.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.appName = appName == null ? "" : appName.trim();
        this.appId = appId == null || appId.trim().isEmpty()
                ? null : appId.trim();
        this.logger = logger;
    }

    public static ReportConfig of(String projectId, String apiKey,
                                  String appName) {
        return new ReportConfig(projectId, apiKey, appName, null, null);
    }

    /**
     * 実パッケージ名が Firestore ルールの app 形式に合わないアプリ用に、
     * app フィールドへ入れる代用IDを指定する（実パッケージは本文側に
     * 記載する運用）。
     */
    public ReportConfig withAppId(String appId) {
        return new ReportConfig(projectId, apiKey, appName, appId, logger);
    }

    /**
     * 送信結果の記録先。指定がなければ android.util.Log へ出す。
     * 例外メッセージは渡さない（分類名だけ）。
     */
    public ReportConfig withLogger(Logger logger) {
        return new ReportConfig(projectId, apiKey, appName, appId, logger);
    }

    public boolean configured() {
        return !projectId.isEmpty() && !apiKey.isEmpty() && !appName.isEmpty();
    }
}
