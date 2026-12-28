package android.view;

import android.os.Parcel;
import android.os.Parcelable;

public abstract class AbsSavedState implements Parcelable {
    public static final AbsSavedState EMPTY_STATE = new AbsSavedState() {};

    private final Parcelable above;

    private AbsSavedState() {
        above = null;
    }

    protected AbsSavedState(Parcelable p) {
        if (p == null) throw new IllegalArgumentException("superState must not be null");
        above = p == EMPTY_STATE ? null : p;
    }

    protected AbsSavedState(Parcel p) {
        this(p, null);
    }

    protected AbsSavedState(Parcel p, ClassLoader l) {
        Parcelable s = p.readParcelable(l);
        above = s;
    }

    public final Parcelable getSuperState() {
        return above == null ? EMPTY_STATE : above;
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel p, int flags) {
        p.writeParcelable(above, flags);
    }

    public static final Creator<AbsSavedState> CREATOR = new Creator<AbsSavedState>() {
        public AbsSavedState createFromParcel(Parcel p) {
            p.readParcelable(null);
            return EMPTY_STATE;
        }

        public AbsSavedState[] newArray(int n) {
            return new AbsSavedState[n];
        }
    };
}
