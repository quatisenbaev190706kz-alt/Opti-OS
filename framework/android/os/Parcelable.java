package android.os;

public interface Parcelable {
    int PARCELABLE_WRITE_RETURN_VALUE = 1, CONTENTS_FILE_DESCRIPTOR = 1;

    // Optional here, for the classes of the framework.
    default int describeContents() {
        return 0;
    }

    default void writeToParcel(Parcel p, int flags) {}

    interface Creator<T> {
        T createFromParcel(Parcel p);
        T[] newArray(int n);
    }

    interface ClassLoaderCreator<T> extends Creator<T> {
        T createFromParcel(Parcel p, ClassLoader l);
    }
}
