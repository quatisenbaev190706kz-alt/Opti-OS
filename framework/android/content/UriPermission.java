package android.content;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;

public final class UriPermission implements Parcelable {
    public static final long INVALID_TIME = Long.MIN_VALUE;
    public static final Creator<UriPermission> CREATOR = new Creator<UriPermission>() {
        public UriPermission createFromParcel(Parcel p) {
            return new UriPermission((Uri) p.readParcelable(null), p.readInt(), p.readLong());
        }

        public UriPermission[] newArray(int n) {
            return new UriPermission[n];
        }
    };

    private final Uri uri;
    private final int flags;
    private final long time;

    UriPermission(Uri u, int flags, long time) {
        uri = u;
        this.flags = flags;
        this.time = time;
    }

    public Uri getUri() {
        return uri;
    }

    public boolean isReadPermission() {
        return (flags & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0;
    }

    public boolean isWritePermission() {
        return (flags & Intent.FLAG_GRANT_WRITE_URI_PERMISSION) != 0;
    }

    public long getPersistedTime() {
        return time;
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel p, int f) {
        p.writeParcelable(uri, f);
        p.writeInt(flags);
        p.writeLong(time);
    }
}
