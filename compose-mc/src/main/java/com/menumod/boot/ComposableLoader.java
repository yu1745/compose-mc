package com.menumod.boot;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 在运行时隔离层内定义下游的布局类，其他类型由上层共享。 */
public final class ComposableLoader extends ClassLoader {
    private static final Map<String, Class<?>> LIBRARIES = new ConcurrentHashMap<>();

    private final Class<?> anchor;
    private final String entryPackage;

    public static void registerPackage(Class<?> anchor, String packageName) {
        if (packageName.isBlank() || packageName.equals(anchor.getPackageName())) {
            throw new IllegalArgumentException("Composable 库应与模组入口分包: " + packageName);
        }
        Class<?> previous = LIBRARIES.putIfAbsent(packageName, anchor);
        if (previous != null && previous != anchor) {
            throw new IllegalArgumentException("Composable 包已注册: " + packageName);
        }
    }

    public ComposableLoader(ClassLoader runtime, Class<?> anchor, String implementation) {
        super(runtime);
        int lastDot = implementation.lastIndexOf('.');
        if (lastDot < 1 || implementation.substring(0, lastDot).equals(anchor.getPackageName())) {
            throw new IllegalArgumentException("Composable 入口应放在独立的命名包中: " + implementation);
        }
        this.anchor = anchor;
        this.entryPackage = implementation.substring(0, lastDot);
    }

    @Override
    protected synchronized Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        int lastDot = name.lastIndexOf('.');
        if (lastDot < 0) return super.loadClass(name, resolve);
        String packageName = name.substring(0, lastDot);
        Class<?> source = packageName.equals(entryPackage) ? anchor : LIBRARIES.get(packageName);
        if (source == null) return super.loadClass(name, resolve);
        Class<?> type = findLoadedClass(name);
        if (type == null) {
            String resource = "/" + name.replace('.', '/') + ".class";
            try (InputStream in = source.getResourceAsStream(resource)) {
                if (in == null) throw new ClassNotFoundException(name);
                byte[] bytes = in.readAllBytes();
                type = defineClass(name, bytes, 0, bytes.length);
            } catch (IOException e) {
                throw new ClassNotFoundException(name, e);
            }
        }
        if (resolve) resolveClass(type);
        return type;
    }
}
