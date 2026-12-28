package android.content;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;

public class ContentProviderResult implements Parcelable {
    public static final Creator<ContentProviderResult> CREATOR = new Creator<ContentProviderResult>() {
        public ContentProviderResult createFromParcel(Parcel p) {
            return new ContentProviderResult(p);
        }

        public ContentProviderResult[] newArray(int n) {
            return new ContentProviderResult[n];
        }
    };

    public final Uri uri;
    public final Integer count;

    public ContentProviderResult(Uri u) {
        if (u == null) throw new IllegalArgumentException("uri must not be null");
        uri = u;
        count = null;
    }

    public ContentProviderResult(int n) {
        uri = null;
        count = n;
    }

    public ContentProviderResult(Parcel p) {
        uri = (Uri) p.readParcelable(null);
        count = (Integer) p.readValue(null);
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel p, int flags) {
        p.writeParcelable(uri, flags);
        p.writeValue(count);
    }

    public String toString() {
        return uri != null ? "ContentProviderResult(uri=" + uri + ")" : "ContentProviderResult(count=" + count + ")";
    }
}
