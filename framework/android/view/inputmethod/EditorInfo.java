package android.view.inputmethod;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.InputType;

public class EditorInfo implements InputType, Parcelable {
    public static final int IME_ACTION_DONE = 6, IME_ACTION_GO = 2, IME_ACTION_NEXT = 5, IME_ACTION_NONE = 1, IME_ACTION_PREVIOUS = 7, IME_ACTION_SEARCH = 3;
    public static final int IME_ACTION_SEND = 4, IME_ACTION_UNSPECIFIED = 0, IME_FLAG_FORCE_ASCII = -2147483648, IME_FLAG_NAVIGATE_NEXT = 0x8000000, IME_FLAG_NAVIGATE_PREVIOUS = 0x4000000, IME_FLAG_NO_ACCESSORY_ACTION = 0x20000000;
    public static final int IME_FLAG_NO_ENTER_ACTION = 0x40000000, IME_FLAG_NO_EXTRACT_UI = 0x10000000, IME_FLAG_NO_FULLSCREEN = 0x2000000, IME_MASK_ACTION = 255, IME_NULL = 0;

    public int inputType, imeOptions, actionId, initialSelStart = -1, initialSelEnd = -1, initialCapsMode, fieldId;
    public String privateImeOptions, packageName, fieldName;
    public CharSequence actionLabel, hintText, label;
    public Bundle extras;

    public final void makeCompatible(int sdk) {}

    public void writeToParcel(Parcel p, int flags) {}

    public int describeContents() {
        return 0;
    }
}
