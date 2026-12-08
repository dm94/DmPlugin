package com.deeme.testutil;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Allocates plugin classes without running their signature-checked
 * constructors, then lets a test set fields and call private methods.
 */
public final class ReflectionSupport {

    private static final sun.misc.Unsafe UNSAFE;

    static {
        try {
            Field field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            UNSAFE = (sun.misc.Unsafe) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private ReflectionSupport() {
    }

    @SuppressWarnings("unchecked")
    public static <T> T newInstance(Class<T> type) {
        try {
            return (T) UNSAFE.allocateInstance(type);
        } catch (InstantiationException e) {
            throw new IllegalStateException("Cannot allocate " + type.getName(), e);
        }
    }

    public static void set(Object target, String field, Object value) {
        try {
            Field declared = findField(target.getClass(), field);
            declared.setAccessible(true);
            declared.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot set " + field, e);
        }
    }

    public static Object get(Object target, String field) {
        try {
            Field declared = findField(target.getClass(), field);
            declared.setAccessible(true);
            return declared.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot read " + field, e);
        }
    }

    public static Object call(Object target, String method, Class<?>[] parameterTypes, Object... args) {
        try {
            Method declared = target.getClass().getDeclaredMethod(method, parameterTypes);
            declared.setAccessible(true);
            return declared.invoke(target, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot call " + method, e);
        }
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        Class<?> current = type;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
