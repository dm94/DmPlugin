package com.deeme.behaviours.defense;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * The defense classes check the plugin signature and authentication in their
 * constructors, which can't run in a unit test. These helpers allocate them
 * without a constructor and reach their internal decision methods directly.
 */
final class DefenseTestSupport {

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

    private DefenseTestSupport() {
    }

    @SuppressWarnings("unchecked")
    static <T> T newInstance(Class<T> type) {
        try {
            return (T) UNSAFE.allocateInstance(type);
        } catch (InstantiationException e) {
            throw new IllegalStateException("Cannot allocate " + type.getName(), e);
        }
    }

    static void set(Object target, String field, Object value) {
        try {
            Field declared = target.getClass().getDeclaredField(field);
            declared.setAccessible(true);
            declared.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot set " + field, e);
        }
    }

    static Object get(Object target, String field) {
        try {
            Field declared = target.getClass().getDeclaredField(field);
            declared.setAccessible(true);
            return declared.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot read " + field, e);
        }
    }

    static boolean callBoolean(Object target, String method, Class<?>[] parameterTypes, Object... args) {
        try {
            Method declared = target.getClass().getDeclaredMethod(method, parameterTypes);
            declared.setAccessible(true);
            return (Boolean) declared.invoke(target, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot call " + method, e);
        }
    }
}
