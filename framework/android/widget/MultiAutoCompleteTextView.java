package android.widget;

import android.content.Context;
import android.text.Editable;
import android.util.AttributeSet;

/** Completes the word at the cursor instead of the whole text. */
public class MultiAutoCompleteTextView extends AutoCompleteTextView {
    public interface Tokenizer {
        int findTokenStart(CharSequence s, int cursor);
        int findTokenEnd(CharSequence s, int cursor);
        CharSequence terminateToken(CharSequence s);
    }

    public static class CommaTokenizer implements Tokenizer {
        public int findTokenStart(CharSequence s, int cursor) {
            int i = cursor;
            while (i > 0 && s.charAt(i - 1) != ',') i--;
            while (i < cursor && s.charAt(i) == ' ') i++;
            return i;
        }

        public int findTokenEnd(CharSequence s, int cursor) {
            int i = cursor;
            while (i < s.length() && s.charAt(i) != ',') i++;
            return i;
        }

        public CharSequence terminateToken(CharSequence s) {
            String t = s.toString().trim();
            return t.endsWith(",") ? s : t + ", ";
        }
    }

    private Tokenizer tokenizer;

    public MultiAutoCompleteTextView(Context c) {
        super(c);
    }

    public MultiAutoCompleteTextView(Context c, AttributeSet a) {
        super(c, a);
    }

    public MultiAutoCompleteTextView(Context c, AttributeSet a, int attr) {
        super(c, a, attr);
    }

    public MultiAutoCompleteTextView(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
    }

    public void setTokenizer(Tokenizer t) {
        tokenizer = t;
    }

    public boolean enoughToFilter() {
        int end = getSelectionEnd();
        return end >= 0 && tokenizer != null && end - tokenizer.findTokenStart(getText(), end) >= getThreshold();
    }

    protected void performFiltering(CharSequence s, int key) {
        int end = getSelectionEnd();
        performFiltering(s, tokenizer.findTokenStart(s, end), end, key);
    }

    protected void performFiltering(CharSequence s, int from, int to, int key) {
        getFilter().filter(s.subSequence(from, to), this);
    }

    protected void replaceText(CharSequence s) {
        Editable e = getText();
        int end = getSelectionEnd();
        e.replace(tokenizer.findTokenStart(e, end), end, tokenizer.terminateToken(s));
    }
}
