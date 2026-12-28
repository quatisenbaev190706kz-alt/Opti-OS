package java.lang.reflect;

import java.lang.annotation.Annotation;

public interface AnnotatedElement {
    <A extends Annotation> A getAnnotation(Class<A> type);
    Annotation[] getAnnotations();
    Annotation[] getDeclaredAnnotations();

    default boolean isAnnotationPresent(Class<? extends Annotation> type) {
        return getAnnotation(type) != null;
    }
}
