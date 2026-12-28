package android.accounts;

import android.os.Parcel;
import android.os.Parcelable;

public class Account implements Parcelable {
    public static final Creator<Account> CREATOR = new Creator<Account>() {
        public Account createFromParcel(Parcel p) {
            return new Account(p);
        }

        public Account[] newArray(int n) {
            return new Account[n];
        }
    };

    public final String name, type;

    public Account(String name, String type) {
        if (name == null || name.isEmpty()) throw new IllegalArgumentException("the name must not be empty: " + name);
        if (type == null || type.isEmpty()) throw new IllegalArgumentException("the type must not be empty: " + type);
        this.name = name;
        this.type = type;
    }

    public Account(Parcel p) {
        this(p.readString(), p.readString());
    }

    public boolean equals(Object o) {
        return o instanceof Account && ((Account) o).name.equals(name) && ((Account) o).type.equals(type);
    }

    public int hashCode() {
        return 31 * name.hashCode() + type.hashCode();
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel p, int flags) {
        p.writeString(name);
        p.writeString(type);
    }

    public String toString() {
        return "Account {name=" + name + ", type=" + type + "}";
    }
}
