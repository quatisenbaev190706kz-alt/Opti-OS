package org.json;

/** Conversions JSONObject and JSONArray share. Null means that it cannot be done. */
final class JSON {
    private JSON() {}

    static double check(double d) throws JSONException {
        if (Double.isInfinite(d) || Double.isNaN(d)) throw new JSONException("Forbidden numeric value: " + d);
        return d;
    }

    static Boolean toBoolean(Object v) {
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof String) {
            if ("true".equalsIgnoreCase((String) v)) return true;
            if ("false".equalsIgnoreCase((String) v)) return false;
        }
        return null;
    }

    static Double toDouble(Object v) {
        if (v instanceof Number) return ((Number) v).doubleValue();
        if (v instanceof String) {
            try {
                return Double.valueOf((String) v);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    static Integer toInteger(Object v) {
        if (v instanceof Number) return ((Number) v).intValue();
        Double d = toDouble(v);
        return d == null ? null : (Integer) (int) (double) d;
    }

    static Long toLong(Object v) {
        if (v instanceof Number) return ((Number) v).longValue();
        Double d = toDouble(v);
        return d == null ? null : (Long) (long) (double) d;
    }

    static String toString(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    static JSONException mismatch(Object where, Object v, String type) throws JSONException {
        if (v == null) throw new JSONException("Value at " + where + " is null.");
        throw new JSONException("Value " + v + " at " + where + " of type " + v.getClass().getName() + " cannot be converted to " + type);
    }

    static JSONException mismatch(Object v, String type) throws JSONException {
        if (v == null) throw new JSONException("Value is null.");
        throw new JSONException("Value " + v + " of type " + v.getClass().getName() + " cannot be converted to " + type);
    }
}
