package android.app;

import android.content.ComponentName;
import android.os.Bundle;

public class SearchManager {
    public static final String QUERY = "query", USER_QUERY = "user_query", APP_DATA = "app_data", EXTRA_DATA_KEY = "intent_extra_data_key";
    public static final String SUGGEST_COLUMN_TEXT_1 = "suggest_text_1", SUGGEST_COLUMN_TEXT_2 = "suggest_text_2", SUGGEST_COLUMN_ICON_1 = "suggest_icon_1", SUGGEST_COLUMN_INTENT_DATA = "suggest_intent_data";
    public static final String SUGGEST_COLUMN_INTENT_DATA_ID = "suggest_intent_data_id", SUGGEST_COLUMN_QUERY = "suggest_intent_query", SUGGEST_URI_PATH_QUERY = "search_suggest_query", SUGGEST_URI_PATH_SHORTCUT = "search_suggest_shortcut";
    public static final String SUGGEST_MIME_TYPE = "vnd.android.cursor.dir/vnd.android.search.suggest", SHORTCUT_MIME_TYPE = "vnd.android.cursor.item/vnd.android.search.suggest";

    public interface OnDismissListener {
        void onDismiss();
    }

    public interface OnCancelListener {
        void onCancel();
    }

    /** There is no search over all apps, and none of the system's making inside one. */
    public void startSearch(String query, boolean select, ComponentName c, Bundle data, boolean global) {}
    public void stopSearch() {}

    public boolean isVisible() {
        return false;
    }

    public SearchableInfo getSearchableInfo(ComponentName c) {
        return null;
    }

    public void setOnDismissListener(OnDismissListener l) {}
    public void setOnCancelListener(OnCancelListener l) {}
}
