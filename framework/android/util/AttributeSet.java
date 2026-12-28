package android.util;

public interface AttributeSet {
    int getAttributeCount();
    String getAttributeName(int i);
    String getAttributeValue(int i);
    String getAttributeValue(String namespace, String name);
    String getPositionDescription();
    int getAttributeNameResource(int i);
    int getAttributeIntValue(String namespace, String name, int other);
    int getAttributeIntValue(int i, int other);
    int getAttributeUnsignedIntValue(String namespace, String name, int other);
    float getAttributeFloatValue(String namespace, String name, float other);
    boolean getAttributeBooleanValue(String namespace, String name, boolean other);
    boolean getAttributeBooleanValue(int i, boolean other);
    int getAttributeResourceValue(String namespace, String name, int other);
    int getAttributeResourceValue(int i, int other);
    int getAttributeListValue(String namespace, String name, String[] options, int other);
    String getIdAttribute();
    String getClassAttribute();
    int getIdAttributeResourceValue(int other);
    int getStyleAttribute();
}
