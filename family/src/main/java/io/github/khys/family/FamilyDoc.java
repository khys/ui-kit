package io.github.khys.family;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Firestore ドキュメント1件（id とフィールド Map）。 */
public final class FamilyDoc {
    public final String id;
    public final Map<String, Object> data;

    public FamilyDoc(String id, Map<String, Object> data) {
        this.id = id == null ? "" : id;
        this.data = data == null ? Collections.emptyMap() : data;
    }

    public String getString(String field) {
        Object v = data.get(field);
        return v instanceof String ? (String) v : "";
    }

    public long getLong(String field) {
        Object v = data.get(field);
        return v instanceof Number ? ((Number) v).longValue() : 0L;
    }

    public boolean getBool(String field) {
        Object v = data.get(field);
        return v instanceof Boolean && (Boolean) v;
    }

    public List<String> getStringList(String field) {
        List<String> out = new ArrayList<>();
        Object v = data.get(field);
        if (v instanceof List) {
            for (Object item : (List<?>) v) {
                if (item instanceof String) out.add((String) item);
            }
        }
        return out;
    }
}
