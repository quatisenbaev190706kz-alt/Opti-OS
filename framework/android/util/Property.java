package android.util;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

public abstract class Property<T, V> {
    private final String name;
    private final Class<V> type;

    public Property(Class<V> type, String name) {
        this.type = type;
        this.name = name;
    }

    /** Through getX or isX and setX, or a public field. */
    public static <T, V> Property<T, V> of(Class<T> host, Class<V> type, String name) {
        return new Found<T, V>(host, type, name);
    }

    public boolean isReadOnly() {
        return false;
    }

    public void set(T o, V v) {
        throw new UnsupportedOperationException("Property " + getName() + " is read-only");
    }

    public abstract V get(T o);

    public String getName() {
        return name;
    }

    public Class<V> getType() {
        return type;
    }

    private static final class Found<T, V> extends Property<T, V> {
        private Method get, set;
        private Field field;

        Found(Class<T> host, Class<V> type, String name) {
            super(type, name);
            String big = Character.toUpperCase(name.charAt(0)) + name.substring(1);
            for (Method m : host.getMethods()) {
                String n = m.getName();
                if (get == null && m.getParameterCount() == 0 && (n.equals("get" + big) || n.equals("is" + big))) get = m;
            }
            if (get != null) {
                Class<?> t = get.getReturnType();
                if (t != type && !t.isPrimitive()) throw new NoSuchPropertyException("Underlying type (" + t + ") does not match Property type (" + type + ")");
                try {
                    set = host.getMethod("set" + big, t);
                } catch (NoSuchMethodException e) {}
                return;
            }
            try {
                field = host.getField(name);
            } catch (NoSuchFieldException e) {
                throw new NoSuchPropertyException("No accessor method or field found for property with name " + name);
            }
        }

        public boolean isReadOnly() {
            return field != null ? Modifier.isFinal(field.getModifiers()) : set == null;
        }

        @SuppressWarnings("unchecked")
        public V get(T o) {
            try {
                return (V) (get != null ? get.invoke(o) : field.get(o));
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            } catch (InvocationTargetException e) {
                throw new RuntimeException(e.getCause());
            }
        }

        public void set(T o, V v) {
            if (isReadOnly()) super.set(o, v);
            try {
                if (set != null) set.invoke(o, v);
                else field.set(o, v);
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            } catch (InvocationTargetException e) {
                throw new RuntimeException(e.getCause());
            }
        }
    }
}
