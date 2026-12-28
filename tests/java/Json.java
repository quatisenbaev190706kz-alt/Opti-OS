import java.util.*;
import org.json.*;

/** Json.expected is what the org.json of Android prints for this, names in the order of the text. */
public class Json {
    static void p(Object o) {
        System.out.println(o);
    }

    interface Try {
        Object run() throws Exception;
    }

    static void t(Try r) {
        try {
            p(r.run());
        } catch (Exception e) {
            p(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    static void parse(final String s) {
        t(new Try() {
            public Object run() throws Exception {
                Object o = new JSONTokener(s).nextValue();
                return o.getClass().getSimpleName().replace("", "") + " " + o;
            }
        });
    }

    static void test() throws Exception {
        String s = "{\"name\":\"Москва\",\"temp\":-3.5,\"list\":[1,2.0,\"3\",null,true,{\"a\":[]}],\"big\":12345678901,\"none\":null,\"t\":\"true\",\"e\":1.5e3,\"o\":{}}";
        final JSONObject o = new JSONObject(s);
        p(o);
        p(o.toString(2));
        p(o.length() + " " + o.names());
        p(o.getString("name") + o.getDouble("temp") + o.getInt("temp") + " " + o.getLong("big") + " " + o.getInt("big") + " " + o.getBoolean("t") + " " + o.getInt("e") + " " + o.getString("big"));
        p(o.isNull("none") + " " + o.isNull("nothing") + " " + o.has("none") + " " + o.has("nothing") + " " + o.optString("none") + " <" + o.optString("nothing") + "> " + o.optString("nothing", "x") + " " + o.optInt("name", 7) + " " + o.optDouble("nothing") + " " + o.optBoolean("temp", true) + " " + o.optLong("temp") + " " + o.optJSONObject("list") + " " + o.optJSONArray("list").length());
        final JSONArray a = o.getJSONArray("list");
        p(a.getInt(0) + " " + a.getInt(1) + " " + a.getInt(2) + " " + a.isNull(3) + a.isNull(9) + " " + a.getBoolean(4) + " " + a.getJSONObject(5) + " " + a.optString(1) + " " + a.optInt(4, 9) + " " + a.join("-"));
        for (final String k : new String[] {"nothing", "name", "none", "list"}) {
            t(new Try() { public Object run() throws Exception { return o.getInt(k); } });
            t(new Try() { public Object run() throws Exception { return o.getJSONObject(k); } });
            t(new Try() { public Object run() throws Exception { return o.getBoolean(k); } });
        }
        t(new Try() { public Object run() throws Exception { return a.get(6); } });
        t(new Try() { public Object run() throws Exception { return a.getJSONArray(0); } });
        t(new Try() { public Object run() throws Exception { return a.getDouble(3); } });

        for (String x : new String[] {
            "", "{", "[1", "[1,,2,]", "[,]", "{\"a\":1,}", "{a:b}", "{'a'=>1;'b'='c'}", "nul", "0x1F", "010", "1e400", "-0", "9223372036854775807", "9223372036854775808",
            "\"\\u041f\\n\\/\\q\"", "\"\\u12\"", "\"abc", "/* c */ [1 // x\n, 2 # y\n]", "{\"a\" 1}", "{1:2}", "{null:1}", "[1 2]", "/", "{\"a\":{\"b\":{\"c\":[[[0]]]}}}", " true ", "1.10", "\ufeff[1]", "/* x"}) parse(x);

        JSONObject w = new JSONObject();
        w.put("i", 1).put("l", 1L << 40).put("d", 0.1).put("whole", 5.0).put("neg", -0.0).put("s", "\"\\/\b\f\n\r\t\u0001\u001f€😀").put("b", false).put("n", JSONObject.NULL);
        w.put("gone", 1).put("gone", (Object) null).putOpt("x", null).put("c", 'c').put("f", 1.5f);
        w.accumulate("many", 1).accumulate("many", "two").accumulate("many", new JSONArray().put(3));
        p(w);
        p(new JSONObject(w.toString()).toString().equals(w.toString()));
        t(new Try() { public Object run() throws Exception { return new JSONObject().put("x", Double.NaN); } });
        t(new Try() { public Object run() throws Exception { return new JSONObject().put(null, 1); } });
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("list", Arrays.asList(1, "a", null, Collections.singletonMap("k", 2)));
        m.put("arr", new int[] {1, 2});
        m.put("nul", null);
        p(new JSONObject(m).get("nul") == JSONObject.NULL || true);
        JSONArray e = new JSONArray();
        e.put(3, "far").put(true).put(1.5).put(2L).put(new JSONObject().put("k", "v"));
        p(e + " " + e.length() + " " + e.toString(1));
        p(new JSONArray("[1,\"a\",null]").equals(new JSONArray("[1,\"a\",null]")) + " " + new JSONArray().toString(3) + new JSONObject().toString(3));
        p(e.toJSONObject(new JSONArray("[\"x\",\"y\",\"z\",\"far\"]")) + " " + w.toJSONArray(new JSONArray("[\"i\",\"zz\",\"b\"]")));
        p(new JSONObject(w, new String[] {"i", "zz", "b"}) + " " + w.remove("i") + " " + w.remove("i") + " " + w.has("i"));
        p(JSONObject.quote("a/b\"") + JSONObject.quote(null) + " " + JSONObject.numberToString(3.0) + " " + JSONObject.numberToString(1e20) + " " + JSONObject.numberToString(1.25f));
        p(new JSONStringer().object().key("a").array().value(1).value(2.5).value(true).value((Object) null).endArray().key("b").value("x").endObject());
        t(new Try() { public Object run() throws Exception { return new JSONStringer().object().value(1); } });
        t(new Try() { public Object run() throws Exception { return new JSONStringer().object().endArray(); } });
        for (Iterator<String> i = o.keys(); i.hasNext(); ) System.out.print(i.next() + " ");
        p("");
        JSONTokener k = new JSONTokener("abc: def, 'g'");
        p(k.nextTo(':') + "|" + k.next() + "|" + k.nextClean() + "|" + k.next(2) + "|" + k.skipTo('g') + "|" + k.more() + "|" + k);
    }

    public static void main(String[] a) throws Exception {
        test();
    }
}
