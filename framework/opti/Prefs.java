package opti;

import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** One text file per set of preferences: a type letter, the key, a tab, the value. */
public class Prefs implements SharedPreferences {
    private static final HashMap<String, Prefs> OPEN = new HashMap<String, Prefs>();

    private final String file;
    private HashMap<String, Object> map = new HashMap<String, Object>();
    private final ArrayList<OnSharedPreferenceChangeListener> listeners = new ArrayList<OnSharedPreferenceChangeListener>();

    public static Prefs open(String name) {
        Prefs p = OPEN.get(name);
        if (p == null) OPEN.put(name, p = new Prefs("prefs-" + name));
        return p;
    }

    private Prefs(String file) {
        this.file = file;
        String s = Native.readFile(file);
        if (s == null) return;
        for (String l : s.split("\n")) {
            int tab = l.indexOf('\t');
            if (tab < 1) continue;
            String k = unescape(l.substring(1, tab)), v = l.substring(tab + 1);
            switch (l.charAt(0)) {
                case 's': map.put(k, unescape(v)); break;
                case 'i': map.put(k, Integer.valueOf(v)); break;
                case 'l': map.put(k, Long.valueOf(v)); break;
                case 'f': map.put(k, Float.valueOf(v)); break;
                case 'b': map.put(k, v.equals("true")); break;
                case 'S': {
                    HashSet<String> set = new HashSet<String>();
                    for (String x : v.split("\t", -1)) if (!x.isEmpty()) set.add(unescape(x.substring(1)));
                    map.put(k, set);
                    break;
                }
            }
        }
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t").replace("\r", "\\r");
    }

    private static String unescape(String s) {
        if (s.indexOf('\\') < 0) return s;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && ++i < s.length()) {
                c = s.charAt(i);
                c = c == 'n' ? '\n' : c == 't' ? '\t' : c == 'r' ? '\r' : c;
            }
            b.append(c);
        }
        return b.toString();
    }

    private boolean write() {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Object> e : map.entrySet()) {
            Object v = e.getValue();
            b.append(v instanceof String ? 's' : v instanceof Integer ? 'i' : v instanceof Long ? 'l' : v instanceof Float ? 'f' : v instanceof Boolean ? 'b' : 'S');
            b.append(escape(e.getKey()));
            // The value starts after the first tab; items of a set follow one each.
            if (v instanceof Set) {
                b.append('\t');
                for (Object o : (Set<?>) v) b.append('=').append(escape((String) o)).append('\t');
            } else {
                b.append('\t').append(escape(v.toString()));
            }
            b.append('\n');
        }
        return Native.writeFile(file, b.toString());
    }

    public Map<String, ?> getAll() {
        return new HashMap<String, Object>(map);
    }

    @SuppressWarnings("unchecked")
    private <T> T get(String k, T other) {
        Object v = map.get(k);
        return v == null ? other : (T) v;
    }

    public String getString(String k, String other) {
        return get(k, other);
    }

    public Set<String> getStringSet(String k, Set<String> other) {
        return get(k, other);
    }

    public int getInt(String k, int other) {
        return get(k, other);
    }

    public long getLong(String k, long other) {
        return get(k, other);
    }

    public float getFloat(String k, float other) {
        return get(k, other);
    }

    public boolean getBoolean(String k, boolean other) {
        return get(k, other);
    }

    public boolean contains(String k) {
        return map.containsKey(k);
    }

    public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {
        if (!listeners.contains(l)) listeners.add(l);
    }

    public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {
        listeners.remove(l);
    }

    public Editor edit() {
        return new Edit();
    }

    private class Edit implements Editor {
        private final HashMap<String, Object> changes = new HashMap<String, Object>();
        private boolean clear;

        private Editor put(String k, Object v) {
            changes.put(k, v);
            return this;
        }

        public Editor putString(String k, String v) {
            return put(k, v);
        }

        public Editor putStringSet(String k, Set<String> v) {
            return put(k, v == null ? null : new HashSet<String>(v));
        }

        public Editor putInt(String k, int v) {
            return put(k, v);
        }

        public Editor putLong(String k, long v) {
            return put(k, v);
        }

        public Editor putFloat(String k, float v) {
            return put(k, v);
        }

        public Editor putBoolean(String k, boolean v) {
            return put(k, v);
        }

        public Editor remove(String k) {
            return put(k, null);
        }

        public Editor clear() {
            clear = true;
            return this;
        }

        public boolean commit() {
            if (clear) map.clear();
            for (Map.Entry<String, Object> e : changes.entrySet()) {
                if (e.getValue() == null) map.remove(e.getKey());
                else map.put(e.getKey(), e.getValue());
            }
            boolean ok = write();
            for (OnSharedPreferenceChangeListener l : new ArrayList<OnSharedPreferenceChangeListener>(listeners)) {
                for (String k : changes.keySet()) l.onSharedPreferenceChanged(Prefs.this, k);
            }
            changes.clear();
            clear = false;
            return ok;
        }

        public void apply() {
            commit();
        }
    }
}
