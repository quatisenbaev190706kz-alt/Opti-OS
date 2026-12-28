package java.lang.reflect;

public interface InvocationHandler {
    Object invoke(Object proxy, Method m, Object[] args) throws Throwable;
}
