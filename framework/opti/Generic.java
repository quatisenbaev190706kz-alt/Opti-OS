package opti;

import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.GenericDeclaration;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.Arrays;

/** Reads the signature with type arguments that the compiler leaves in an annotation. */
public final class Generic {
    private static final Type[] NONE = {};

    public TypeVariable<?>[] variables = new Variable[0];
    /** Of a class what it extends and implements, of a method the parameters. */
    public Type[] types = NONE;
    public Type result;

    private final String s;
    private int at;
    /** Where the names of type variables are looked up. */
    private final GenericDeclaration scope;

    private Generic(Note[] notes, GenericDeclaration scope) {
        this.scope = scope;
        StringBuilder b = null;
        for (Note n : notes) {
            if (!n.type.equals("Ldalvik/annotation/Signature;")) continue;
            b = new StringBuilder();
            for (Object o : (Object[]) n.get("value")) b.append(o);
        }
        s = b == null ? "" : b.toString();
    }

    public static Generic of(Class<?> c) {
        Generic g = new Generic(Mirror.notes(c, -1, 0), c);
        if (g.s.isEmpty()) return g;
        g.variables();
        g.types = g.until('\0');
        return g;
    }

    public static Generic of(Field f) {
        Generic g = new Generic(f.opti$notes(), f.getDeclaringClass());
        if (!g.s.isEmpty()) g.types = new Type[] {g.type()};
        return g;
    }

    public static Generic of(Executable e) {
        Generic g = new Generic(e.opti$notes(), e);
        if (g.s.isEmpty()) return g;
        g.variables();
        g.at++;
        g.types = g.until(')');
        g.at++;
        g.result = g.type();
        return g;
    }

    private char peek() {
        return at < s.length() ? s.charAt(at) : '\0';
    }

    private Type[] until(char end) {
        ArrayList<Type> l = new ArrayList<Type>();
        while (peek() != end && peek() != '\0') l.add(type());
        return l.toArray(NONE);
    }

    private void variables() {
        if (peek() != '<') return;
        at++;
        ArrayList<Variable> l = new ArrayList<Variable>();
        while (peek() != '>') {
            int colon = s.indexOf(':', at);
            Variable v = new Variable(s.substring(at, colon), scope);
            l.add(v);
            // They may mention each other.
            variables = l.toArray(new Variable[0]);
            at = colon;
            ArrayList<Type> bounds = new ArrayList<Type>();
            while (peek() == ':') {
                at++;
                if (peek() != ':') bounds.add(type());
            }
            v.bounds = bounds.isEmpty() ? new Type[] {Object.class} : bounds.toArray(NONE);
        }
        at++;
    }

    private Type type() {
        char c = s.charAt(at++);
        if (c == '[') {
            Type t = type();
            return t instanceof Class ? ((Class<?>) t).newArray(0).getClass() : new ArrayOf(t);
        }
        if (c == 'T') {
            int end = s.indexOf(';', at);
            String n = s.substring(at, end);
            at = end + 1;
            return find(n);
        }
        if (c != 'L') return Mirror.type(String.valueOf(c));
        StringBuilder name = new StringBuilder();
        Type outer = null;
        Type[] args = null;
        while (true) {
            char d = s.charAt(at++);
            if (d == '<') {
                ArrayList<Type> l = new ArrayList<Type>();
                while (peek() != '>') l.add(argument());
                at++;
                args = l.toArray(NONE);
            } else if (d == '.' || d == ';') {
                Class<?> k = Mirror.type("L" + name + ";");
                Type t = args == null && !(outer instanceof ParameterizedType) ? k : new Parameterized(k, args == null ? NONE : args, outer != null ? outer : k.getDeclaringClass());
                if (d == ';') return t;
                outer = t;
                args = null;
                name.append('$');
            } else name.append(d);
        }
    }

    private Type argument() {
        char c = peek();
        if (c != '*' && c != '+' && c != '-') return type();
        at++;
        if (c == '*') return new Wildcard(new Type[] {Object.class}, NONE);
        Type t = type();
        return c == '+' ? new Wildcard(new Type[] {t}, NONE) : new Wildcard(new Type[] {Object.class}, new Type[] {t});
    }

    private Type find(String name) {
        for (TypeVariable<?> v : variables) if (v.getName().equals(name)) return v;
        Class<?> c;
        if (scope instanceof Class) {
            c = ((Class<?>) scope);
            // A field or a method asks for the variables of its class.
            if (variables.length == 0) for (TypeVariable<?> v : c.getTypeParameters()) if (v.getName().equals(name)) return v;
            Method m = c.getEnclosingMethod();
            if (m != null) for (TypeVariable<?> v : m.getTypeParameters()) if (v.getName().equals(name)) return v;
            c = c.getEnclosingClass();
        } else c = ((Executable) scope).getDeclaringClass();
        for (; c != null; c = c.getEnclosingClass()) for (TypeVariable<?> v : c.getTypeParameters()) if (v.getName().equals(name)) return v;
        return new Variable(name, scope);
    }

    private static final class Variable implements TypeVariable<GenericDeclaration> {
        private final String name;
        private final GenericDeclaration of;
        Type[] bounds = {Object.class};

        Variable(String name, GenericDeclaration of) {
            this.name = name;
            this.of = of;
        }

        public Type[] getBounds() {
            return bounds.clone();
        }

        public GenericDeclaration getGenericDeclaration() {
            return of;
        }

        public String getName() {
            return name;
        }

        public boolean equals(Object o) {
            return o instanceof Variable && ((Variable) o).name.equals(name) && ((Variable) o).of.equals(of);
        }

        public int hashCode() {
            return 31 * name.hashCode() + of.hashCode();
        }

        public String toString() {
            return name;
        }
    }

    private static final class Parameterized implements ParameterizedType {
        private final Class<?> raw;
        private final Type[] args;
        private final Type owner;

        Parameterized(Class<?> raw, Type[] args, Type owner) {
            this.raw = raw;
            this.args = args;
            this.owner = owner;
        }

        public Type[] getActualTypeArguments() {
            return args.clone();
        }

        public Type getOwnerType() {
            return owner;
        }

        public Type getRawType() {
            return raw;
        }

        public boolean equals(Object o) {
            if (!(o instanceof ParameterizedType)) return false;
            ParameterizedType p = (ParameterizedType) o;
            return raw.equals(p.getRawType()) && (owner == null ? p.getOwnerType() == null : owner.equals(p.getOwnerType())) && Arrays.equals(args, p.getActualTypeArguments());
        }

        public int hashCode() {
            return Arrays.hashCode(args) ^ raw.hashCode() ^ (owner == null ? 0 : owner.hashCode());
        }

        public String toString() {
            StringBuilder b = new StringBuilder(owner == null ? raw.getName() : name(owner) + "$" + raw.getSimpleName());
            for (int i = 0; i < args.length; i++) b.append(i == 0 ? "<" : ", ").append(name(args[i]));
            return b.append(args.length > 0 ? ">" : "").toString();
        }
    }

    private static final class ArrayOf implements GenericArrayType {
        private final Type of;

        ArrayOf(Type t) {
            of = t;
        }

        public Type getGenericComponentType() {
            return of;
        }

        public boolean equals(Object o) {
            return o instanceof GenericArrayType && ((GenericArrayType) o).getGenericComponentType().equals(of);
        }

        public int hashCode() {
            return of.hashCode();
        }

        public String toString() {
            return name(of) + "[]";
        }
    }

    private static final class Wildcard implements WildcardType {
        private final Type[] upper, lower;

        Wildcard(Type[] upper, Type[] lower) {
            this.upper = upper;
            this.lower = lower;
        }

        public Type[] getUpperBounds() {
            return upper.clone();
        }

        public Type[] getLowerBounds() {
            return lower.clone();
        }

        public boolean equals(Object o) {
            return o instanceof WildcardType && Arrays.equals(upper, ((WildcardType) o).getUpperBounds()) && Arrays.equals(lower, ((WildcardType) o).getLowerBounds());
        }

        public int hashCode() {
            return Arrays.hashCode(lower) ^ Arrays.hashCode(upper);
        }

        public String toString() {
            if (lower.length > 0) return "? super " + name(lower[0]);
            return upper[0] == Object.class ? "?" : "? extends " + name(upper[0]);
        }
    }

    private static String name(Type t) {
        return t instanceof Class ? ((Class<?>) t).getTypeName() : t.toString();
    }
}
