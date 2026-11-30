package com.menumod.boot;

import com.menumod.api.PanelCallbacks;
import com.menumod.api.PanelModel;
import com.menumod.api.PanelView;
import com.menumod.api.ComposeView;
import net.neoforged.fml.loading.FMLPaths;
import org.tukaani.xz.XZInputStream;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.Locale;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class Bootstrap {
    private static final String RESOURCE_ROOT = "/composemc-payload/";
    private static Runtime runtime;
    private static String targetPlatform;

    private Bootstrap() {}

    /** 隔离类加载器与模组之间的 Java 接口。 */
    public interface Runtime {
        PanelView createView(PanelModel model, PanelCallbacks callbacks);
        ComposeView createComposableView(Class<?> anchor, String implementation);
        void close();
    }

    public static synchronized Runtime runtime() {
        if (runtime != null) return runtime;

        long start = System.nanoTime();
        String platform = validatePlatform();
        try {
            String jvmHash = readText("libs-hash.txt");
            String nativeHash = readText("native-hash.txt");
            if (!jvmHash.matches("[0-9a-f]{64}") || !nativeHash.matches("[0-9a-f]{64}")) {
                throw new IOException("Compose MC 载荷哈希无效");
            }

            Path root = FMLPaths.GAMEDIR.get().resolve(".composemc-cache");
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest((jvmHash + nativeHash).getBytes(StandardCharsets.US_ASCII)));
            Path dir = root.resolve(hash + "-" + platform);
            boolean extracted = prepare(root, dir);
            URL[] urls;
            try (var jars = Files.list(dir.resolve("libs"))) {
                var files = jars.filter(path -> path.toString().endsWith(".jar")).sorted().toList();
                urls = new URL[files.size()];
                for (int i = 0; i < files.size(); i++) urls[i] = files.get(i).toUri().toURL();
            }
            var loader = new PayloadLoader(urls);
            try {
                Class<?> entry = loader.loadClass("com.menumod.runtime.PanelRuntime");
                runtime = entry.asSubclass(Runtime.class).getConstructor(Path.class).newInstance(dir.resolve("native"));
            } catch (ReflectiveOperationException | LinkageError e) {
                loader.close();
                throw e;
            }
            System.out.printf("[composemc-boot] payload %s %s in %.0f ms (%s)%n", hash.substring(0, 12),
                    extracted ? "extracted" : "cached", (System.nanoTime() - start) / 1e6, platform);
            return runtime;
        } catch (IOException | NoSuchAlgorithmException | ReflectiveOperationException | LinkageError e) {
            throw new IllegalStateException("无法初始化 Compose MC，平台 " + platform, e);
        }
    }

    public static synchronized void close() {
        if (runtime != null) runtime.close();
    }

    public static synchronized String validatePlatform() {
        if (targetPlatform != null) return targetPlatform;

        String arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String cpu = switch (arch) {
            case "amd64", "x86_64" -> "x64";
            case "aarch64", "arm64" -> "arm64";
            default -> null;
        };
        String system = os.startsWith("linux") ? "linux" : os.startsWith("windows") ? "windows"
                : os.startsWith("mac") ? "macos" : null;
        String actual = system != null && cpu != null ? system + "-" + cpu : os + "/" + arch;
        try {
            String target = readText("platform.txt");
            if (!target.equals(actual)) {
                throw new IllegalStateException("Compose MC 平台不匹配。当前 JVM 为 " + actual
                        + "，此 jar 的目标是 " + target + "。请安装与当前 JVM 匹配的 Compose MC jar。");
            }
            targetPlatform = target;
            return target;
        } catch (IOException e) {
            throw new IllegalStateException("Compose MC 缺少平台元数据，请安装带平台后缀的发行 jar。", e);
        }
    }

    private static String readText(String name) throws IOException {
        try (InputStream in = open(name)) {
            return new String(in.readAllBytes(), StandardCharsets.US_ASCII).strip();
        }
    }

    private static InputStream open(String name) throws IOException {
        InputStream in = Bootstrap.class.getResourceAsStream(RESOURCE_ROOT + name);
        if (in == null) throw new FileNotFoundException(RESOURCE_ROOT + name);
        return in;
    }

    private static boolean prepare(Path root, Path dir) throws IOException {
        Files.createDirectories(root);
        // 同一游戏目录可由多个客户端同时使用。旧版本有可能仍在运行。
        try (var channel = FileChannel.open(root.resolve("extract.lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var lock = channel.lock()) {
            if (Files.isRegularFile(dir.resolve(".ok"))) return false;
            deleteTree(dir);
            Path tmp = Files.createTempDirectory(root, "extract-");
            try {
                unpack("libs.bin.xz", tmp.resolve("libs"));
                unpack("native.bin.xz", tmp.resolve("native"));
                try {
                    Files.move(tmp, dir, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException ignored) {
                    Files.move(tmp, dir);
                }
                Files.createFile(dir.resolve(".ok"));
                return true;
            } finally {
                deleteTree(tmp);
            }
        }
    }

    private static void unpack(String name, Path output) throws IOException {
        Files.createDirectories(output);
        try (var data = new DataInputStream(new BufferedInputStream(new XZInputStream(open(name))))) {
            int count = data.readInt();
            if (count < 1 || count > 256) throw new IOException("Invalid payload entry count: " + count);
            byte[] buffer = new byte[65536];
            for (int i = 0; i < count; i++) {
                String entry = data.readUTF();
                int length = data.readInt();
                if (!entry.matches("[A-Za-z0-9][A-Za-z0-9._-]*") || length < 0) {
                    throw new IOException("Invalid payload entry: " + entry);
                }
                try (var stream = Files.newOutputStream(output.resolve(entry), StandardOpenOption.CREATE_NEW)) {
                    for (int left = length; left > 0; ) {
                        int chunk = data.read(buffer, 0, Math.min(buffer.length, left));
                        if (chunk < 0) throw new EOFException("Truncated payload: " + entry);
                        stream.write(buffer, 0, chunk);
                        left -= chunk;
                    }
                }
            }
            if (data.read() != -1) throw new IOException("Trailing data in " + name);
        }
    }

    private static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) return;
        try (var paths = Files.walk(root)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
        }
    }

    private static final class PayloadLoader extends URLClassLoader {
        PayloadLoader(URL[] urls) {
            super("composemc-runtime", urls, Bootstrap.class.getClassLoader());
        }

        @Override
        protected synchronized Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            Class<?> type = findLoadedClass(name);
            if (type == null) {
                try {
                    type = findClass(name);
                } catch (ClassNotFoundException absent) {
                    // Minecraft、NeoForge、LWJGL 和 Java 桥接接口由上层加载。
                    return super.loadClass(name, resolve);
                }
            }
            if (resolve) resolveClass(type);
            return type;
        }

        @Override
        public URL getResource(String name) {
            URL resource = findResource(name);
            return resource != null ? resource : super.getResource(name);
        }
    }
}
