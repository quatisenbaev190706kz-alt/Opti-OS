package android.content.pm;

public class Signature implements android.os.Parcelable {
    private final byte[] data;

    public Signature(byte[] b) {
        data = b.clone();
    }

    public Signature(String hex) {
        data = new byte[hex.length() / 2];
        for (int i = 0; i < data.length; i++) data[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
    }

    public byte[] toByteArray() {
        return data.clone();
    }

    public String toCharsString() {
        StringBuilder b = new StringBuilder();
        for (byte i : data) b.append(Character.forDigit(i >> 4 & 15, 16)).append(Character.forDigit(i & 15, 16));
        return b.toString();
    }

    public boolean equals(Object o) {
        return o instanceof Signature && java.util.Arrays.equals(((Signature) o).data, data);
    }

    public int hashCode() {
        return java.util.Arrays.hashCode(data);
    }
}
