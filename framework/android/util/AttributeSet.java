package android.util;

public interface AttributeSet {
    int getAttributeCount();
    String getAttributeName(int i);
    String getAttributeValue(int i);
    String getAttributeValue(String namespace, String name);
    int getAttributeIntValue(String namespace, String name, int other);
    float getAttributeFloatValue(String namespace, String name, float other);
    boolean getAttributeBooleanValue(String namespace, String name, boolean other);
    int getAttributeResourceValue(String namespace, String name, int other);
}
