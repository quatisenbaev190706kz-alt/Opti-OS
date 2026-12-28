package opti;

import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.*;
import java.util.ArrayList;

/** Text with tags: strings of the resources and small pieces of HTML. */
public final class Html {
    private Html() {}

    /** A string of the resources with its looks, if it has any. */
    public static CharSequence resource(String s) {
        String[] v = Native.spans(s);
        if (v == null) return s;
        SpannableString t = new SpannableString(s);
        for (int i = 0; i < v.length; i += 3) {
            int semi = v[i].indexOf(';');
            String tag = semi < 0 ? v[i] : v[i].substring(0, semi), rest = semi < 0 ? "" : v[i].substring(semi + 1);
            mark(t, tag, rest, Integer.parseInt(v[i + 1]), Integer.parseInt(v[i + 2]));
        }
        return t;
    }

    /** One of name=value;name=value or name="value" name="value". */
    private static String attr(String s, String name) {
        int i = s.indexOf(name + "=");
        if (i < 0 || i > 0 && Character.isLetter(s.charAt(i - 1))) return null;
        i += name.length() + 1;
        char q = i < s.length() ? s.charAt(i) : 0;
        if (q == '"' || q == '\'') return s.substring(i + 1, Math.max(i + 1, s.indexOf(q, i + 1)));
        int e = i;
        while (e < s.length() && s.charAt(e) != ';' && s.charAt(e) != ' ') e++;
        return s.substring(i, e);
    }

    private static void mark(Spannable t, String tag, String rest, int from, int to) {
        Object o = null;
        switch (tag) {
            case "b": case "strong": case "h1": case "h2": case "h3": case "h4": case "h5": case "h6": o = new StyleSpan(Typeface.BOLD); break;
            case "i": case "em": case "cite": case "dfn": o = new StyleSpan(Typeface.ITALIC); break;
            case "u": case "ins": o = new UnderlineSpan(); break;
            case "s": case "strike": case "del": o = new StrikethroughSpan(); break;
            case "tt": case "code": case "pre": o = new TypefaceSpan("monospace"); break;
            case "big": o = new RelativeSizeSpan(1.25f); break;
            case "small": o = new RelativeSizeSpan(0.8f); break;
            case "sup": o = new SuperscriptSpan(); break;
            case "sub": o = new SubscriptSpan(); break;
            case "li": o = new BulletSpan(10); break;
            case "blockquote": o = new QuoteSpan(); break;
            case "a": {
                String url = attr(rest, "href");
                if (url != null) o = new URLSpan(url);
                break;
            }
            case "font": case "span": {
                String c = attr(rest, "color"), fg = attr(rest, "fgcolor"), size = attr(rest, "size"), face = attr(rest, "face"), style = attr(rest, "style");
                if (style != null && style.contains("color:")) c = style.substring(style.indexOf("color:") + 6).split(";")[0].trim();
                try {
                    if (c != null || fg != null) o = new ForegroundColorSpan(android.graphics.Color.parseColor(c != null ? c : fg));
                } catch (IllegalArgumentException e) {
                    // An unknown colour changes nothing.
                }
                if (size != null && Character.isDigit(size.charAt(0))) t.setSpan(new AbsoluteSizeSpan(Integer.parseInt(size), true), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                if (face != null) t.setSpan(new TypefaceSpan(face), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                break;
            }
        }
        if (o != null && from < to) t.setSpan(o, from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (tag.length() == 2 && tag.charAt(0) == 'h' && tag.charAt(1) < '4' && from < to) t.setSpan(new RelativeSizeSpan(1.6f - 0.1f * (tag.charAt(1) - '0')), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private static final String BLOCKS = " p div ul ol li h1 h2 h3 h4 h5 h6 blockquote table tr ";

    private static void line(SpannableStringBuilder out, int want) {
        int have = 0;
        while (have < out.length() && out.charAt(out.length() - 1 - have) == '\n') have++;
        if (out.length() > 0) while (have++ < want) out.append("\n");
    }

    public static Spanned parse(String s, android.text.Html.ImageGetter images) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        ArrayList<String> tags = new ArrayList<String>(), rests = new ArrayList<String>();
        ArrayList<Integer> starts = new ArrayList<Integer>();
        for (int i = 0; i < s.length(); ) {
            char c = s.charAt(i);
            if (c == '<' && i + 1 < s.length() && (Character.isLetter(s.charAt(i + 1)) || s.charAt(i + 1) == '/' || s.charAt(i + 1) == '!')) {
                boolean comment = s.startsWith("<!--", i);
                int e = comment ? s.indexOf("-->", i) : s.indexOf('>', i);
                if (e < 0) break;
                String t = s.substring(i + 1, e).trim();
                i = e + (comment ? 3 : 1);
                if (t.startsWith("!")) continue;
                boolean end = t.startsWith("/");
                if (end) t = t.substring(1);
                if (t.endsWith("/")) t = t.substring(0, t.length() - 1).trim();
                int sp = 0;
                while (sp < t.length() && t.charAt(sp) > ' ') sp++;
                String tag = t.substring(0, sp).toLowerCase(), rest = t.substring(sp).trim();
                if (tag.equals("br")) {
                    out.append("\n");
                    continue;
                }
                if (tag.equals("img")) {
                    Drawable d = images == null ? null : images.getDrawable(attr(rest, "src"));
                    if (d == null) continue;
                    out.append("￼", new ImageSpan(d), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    continue;
                }
                boolean block = BLOCKS.contains(" " + tag + " ");
                if (!end) {
                    if (block) line(out, tag.equals("li") || tag.equals("div") || tag.equals("tr") ? 1 : 2);
                    tags.add(tag);
                    rests.add(rest);
                    starts.add(out.length());
                    continue;
                }
                int at = tags.lastIndexOf(tag);
                if (at < 0) continue;
                mark(out, tag, rests.remove(at), starts.remove(at), out.length());
                tags.remove(at);
                if (block) line(out, tag.equals("li") || tag.equals("div") || tag.equals("tr") ? 1 : 2);
                continue;
            }
            if (c == '&') {
                int e = s.indexOf(';', i);
                String t = e > i && e - i < 10 ? entity(s.substring(i + 1, e)) : null;
                if (t != null) {
                    out.append(t);
                    i = e + 1;
                    continue;
                }
            }
            i++;
            if (c == '\n' || c == '\r' || c == '\t' || c == ' ') {
                char last = out.length() == 0 ? '\n' : out.charAt(out.length() - 1);
                if (last != ' ' && last != '\n') out.append(" ");
                continue;
            }
            int from = i - 1;
            while (i < s.length() && "<& \n\r\t".indexOf(s.charAt(i)) < 0) i++;
            out.append(s.substring(from, i));
        }
        return out;
    }

    private static String entity(String e) {
        if (e.startsWith("#")) {
            try {
                int n = e.startsWith("#x") || e.startsWith("#X") ? Integer.parseInt(e.substring(2), 16) : Integer.parseInt(e.substring(1));
                return new String(Character.toChars(n));
            } catch (NumberFormatException x) {
                return null;
            }
        }
        switch (e) {
            case "lt": return "<";
            case "gt": return ">";
            case "amp": return "&";
            case "quot": return "\"";
            case "apos": return "'";
            case "nbsp": return "\u00a0";
            case "copy": return "©";
            case "reg": return "®";
            case "trade": return "™";
            case "mdash": return "—";
            case "ndash": return "–";
            case "laquo": return "«";
            case "raquo": return "»";
            case "hellip": return "…";
            case "bull": return "•";
            case "middot": return "·";
            case "deg": return "°";
            case "euro": return "€";
        }
        return null;
    }
}
