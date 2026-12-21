package io.github.zchrysaylor.opentui4j.sys;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.foreign.Arena;
import java.lang.foreign.SymbolLookup;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Loads the OpenTUI native shared library ({@code libopentui.dylib}, {@code libopentui.so},
 * or {@code opentui.dll}) via the Java 27 Foreign Function &amp; Memory API.
 *
 * <p>Resolution order ({@code <platform>} is {@link #detectPlatformDir()}, e.g. {@code darwin-arm64}, and
 * {@code <library>} is {@link #sharedLibraryFileName()}):
 * <ol>
 *   <li>Explicit path configured via {@link #load(Path)} before first symbol access</li>
 *   <li>System property {@code opentui.lib.path} (direct path to shared library file)</li>
 *   <li>System property {@code opentui.lib.dir} (directory containing the shared library)</li>
 *   <li>Environment variable {@code OPENTUI_LIB_DIR}</li>
 *   <li>The directory of the running executable, then its {@code lib/} subdirectory (for a GraalVM native image or a
 *       {@code jlink}ed runtime, this is the image or {@code java} launcher's folder)</li>
 *   <li>{@code ./native/lib/<platform>/<library>}, relative to the working directory</li>
 *   <li>{@code ../native/lib/<platform>/<library>}, relative to the working directory (a module of this repo)</li>
 *   <li>Classpath resource {@code META-INF/opentui/native/<platform>/<library>} (an {@code opentui4j-natives}
 *       platform JAR), extracted once into {@code ${java.io.tmpdir}/opentui4j-<sha256 prefix>/<platform>/}. On Linux,
 *       {@code <platform>-musl} is also searched: first when the process runs on musl libc, otherwise last</li>
 *   <li>System dynamic linker search path ({@code <library>})</li>
 * </ol>
 *
 * <p>When a library on disk has an {@code opentui.h} beside it, as release archives do, that header must be
 * byte-identical to the one these bindings were generated from ({@value #BUNDLED_HEADER}); otherwise loading fails
 * with an {@link UnsatisfiedLinkError} instead of calling into a mismatched ABI. {@code -D}{@value #SKIP_HEADER_CHECK}
 * {@code =true} disables the check.
 */
public final class OpenTuiLibrary {
    /** The classpath resource holding the header {@code opentui4j-sys} was generated from. */
    public static final String BUNDLED_HEADER = "META-INF/opentui/opentui.h";
    /** The classpath folder holding per-platform native libraries, as {@code <folder>/<platform>/<library>}. */
    public static final String NATIVE_RESOURCE_ROOT = "META-INF/opentui/native";
    /** The system property that, set to {@code true}, skips the header check. */
    public static final String SKIP_HEADER_CHECK = "opentui.skip.header.check";

    private static volatile SymbolLookup cachedLookup;
    private static volatile Path loadedPath;
    private static final Object LOCK = new Object();

    private OpenTuiLibrary() {}

    /**
     * Explicitly loads the native library from a file path or directory containing it.
     * Must be called before any {@link OpenTuiSymbols} call if overriding auto-discovery.
     */
    public static SymbolLookup load(Path fileOrDir) {
        synchronized (LOCK) {
            Path resolved = resolveLibraryFile(fileOrDir);
            if (!Files.isRegularFile(resolved)) {
                throw new UnsatisfiedLinkError("OpenTUI native library not found at: " + resolved);
            }
            return bind(resolved);
        }
    }

    /** Returns the loaded {@link SymbolLookup}, discovering and loading the native library on first call. */
    public static SymbolLookup lookup() {
        SymbolLookup lookup = cachedLookup;
        if (lookup != null) {
            return lookup;
        }
        synchronized (LOCK) {
            if (cachedLookup != null) {
                return cachedLookup;
            }
            List<String> searched = new ArrayList<>();
            String explicitFile = System.getProperty("opentui.lib.path");
            if (nonBlank(explicitFile)) {
                Path p = Path.of(explicitFile);
                searched.add(p.toString());
                if (Files.isRegularFile(p)) {
                    return bind(p);
                }
            }

            List<Path> candidateDirs = new ArrayList<>();
            String propDir = System.getProperty("opentui.lib.dir");
            if (nonBlank(propDir)) {
                candidateDirs.add(Path.of(propDir));
            }
            String envDir = System.getenv("OPENTUI_LIB_DIR");
            if (nonBlank(envDir)) {
                candidateDirs.add(Path.of(envDir));
            }
            ProcessHandle.current().info().command().ifPresent(cmd -> {
                Path parent = Path.of(cmd).toAbsolutePath().getParent();
                if (parent != null) {
                    candidateDirs.add(parent);
                    candidateDirs.add(parent.resolve("lib"));
                }
            });
            String platformDir = detectPlatformDir();
            Path cwd = Path.of("").toAbsolutePath();
            candidateDirs.add(cwd.resolve("native/lib").resolve(platformDir));
            candidateDirs.add(cwd.resolve("..").normalize().resolve("native/lib").resolve(platformDir));

            for (Path dir : candidateDirs) {
                Path file = resolveLibraryFile(dir);
                searched.add(file.toString());
                if (Files.isRegularFile(file)) {
                    return bind(file);
                }
            }

            String libName = sharedLibraryFileName();
            Path tempRoot = Path.of(System.getProperty("java.io.tmpdir"));
            for (String classpathDir : classpathPlatformDirs(platformDir, isMuslLibc())) {
                String resource = nativeResource(classpathDir, libName);
                searched.add("classpath:" + resource);
                Path extracted = extractResource(
                    OpenTuiLibrary.class.getClassLoader(), classpathDir, libName, tempRoot);
                if (extracted != null) {
                    return bind(extracted);
                }
            }

            // Fallback to OS dynamic loader search path
            searched.add("system:" + libName);
            try {
                SymbolLookup sys = SymbolLookup.libraryLookup(libName, Arena.global());
                cachedLookup = sys;
                return sys;
            } catch (IllegalArgumentException e) {
                throw new UnsatisfiedLinkError(
                    "Could not load OpenTUI native library (" + libName + "). Searched: " + searched
                        + ". Add the io.github.zchrysaylor:opentui4j-natives dependency with your platform's classifier"
                        + " (e.g. " + platformDir + "), set OPENTUI_LIB_DIR or -Dopentui.lib.dir=<dir>, or run"
                        + " ./scripts/fetch-native.sh."
                );
            }
        }
    }

    /** Returns the filesystem path of the loaded native library, if loaded from disk. */
    public static Path loadedPath() {
        return loadedPath;
    }

    /** Returns the platform directory name used by OpenTUI native release archives (e.g. {@code darwin-arm64}). */
    public static String detectPlatformDir() {
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        String cpu = switch (arch) {
            case "aarch64", "arm64" -> "arm64";
            case "x86_64", "amd64" -> "x64";
            default -> arch;
        };
        return osFamily() + "-" + cpu;
    }

    /** Returns the OS-specific shared library filename for OpenTUI. */
    public static String sharedLibraryFileName() {
        return switch (osFamily()) {
            case "darwin" -> "libopentui.dylib";
            case "windows" -> "opentui.dll";
            default -> "libopentui.so";
        };
    }

    /** {@code darwin}, {@code windows}, or {@code linux} (the default for any other OS), from {@code os.name}. */
    private static String osFamily() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("mac") || os.contains("darwin")) {
            return "darwin";
        }
        return os.contains("win") ? "windows" : "linux";
    }

    private static boolean nonBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static Path resolveLibraryFile(Path fileOrDir) {
        if (Files.isRegularFile(fileOrDir)) {
            return fileOrDir.toAbsolutePath().normalize();
        }
        return fileOrDir.resolve(sharedLibraryFileName()).toAbsolutePath().normalize();
    }

    private static SymbolLookup bind(Path file) {
        Path header = file.resolveSibling("opentui.h");
        if (Files.isRegularFile(header) && !Boolean.getBoolean(SKIP_HEADER_CHECK)) {
            verifyHeader(header);
        }
        SymbolLookup lookup = SymbolLookup.libraryLookup(file, Arena.global());
        cachedLookup = lookup;
        loadedPath = file;
        return lookup;
    }

    // ---- header guard ------------------------------------------------------------------------------------------------

    /** The SHA-256 of the bundled {@value #BUNDLED_HEADER}, as lowercase hex. */
    public static String bundledHeaderSha256() {
        return OpenTuiConstants.OPENTUI_HEADER_SHA256;
    }

    /**
     * Checks that {@code header} is byte-identical to the bundled {@value #BUNDLED_HEADER}.
     *
     * @throws UnsatisfiedLinkError when it differs or cannot be read
     */
    public static void verifyHeader(Path header) {
        byte[] actual;
        try {
            actual = Files.readAllBytes(header);
        } catch (IOException error) {
            throw linkError("cannot read " + header + ": " + error.getMessage());
        }
        String expected = bundledHeaderSha256();
        String found = HexFormat.of().formatHex(sha256(actual));
        if (!expected.equals(found)) {
            throw linkError("the native archive's opentui.h (" + header + ", sha256 " + found
                    + ") does not match the opentui.h opentui4j-sys was generated from (sha256 " + expected
                    + "). Use the native release these bindings were built for, or set -D" + SKIP_HEADER_CHECK
                    + "=true to load it anyway.");
        }
    }

    private static UnsatisfiedLinkError linkError(String message) {
        return new UnsatisfiedLinkError("OpenTUI ABI check failed: " + message);
    }

    private static byte[] sha256(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    // ---- classpath extraction ----------------------------------------------------------------------------------------

    /** The classpath resource of a platform's native library. */
    static String nativeResource(String platformDir, String libName) {
        return NATIVE_RESOURCE_ROOT + "/" + platformDir + "/" + libName;
    }

    /**
     * The platform folders to search on the classpath, in order. Linux has a glibc and a musl build; the one matching
     * the running libc comes first.
     */
    static List<String> classpathPlatformDirs(String platformDir, boolean musl) {
        if (!platformDir.startsWith("linux-")) {
            return List.of(platformDir);
        }
        String muslDir = platformDir + "-musl";
        return musl ? List.of(muslDir, platformDir) : List.of(platformDir, muslDir);
    }

    /**
     * Whether this process runs on musl libc. The mapped loader is authoritative, since a glibc distribution can have
     * musl installed beside it; {@code /lib/ld-musl-*} is the fallback when the mappings are unreadable.
     */
    private static boolean isMuslLibc() {
        if (!osFamily().equals("linux")) {
            return false;
        }
        try (Stream<String> maps = Files.lines(Path.of("/proc/self/maps"), StandardCharsets.ISO_8859_1)) {
            return maps.anyMatch(line -> line.contains("/ld-musl-"));
        } catch (IOException | UncheckedIOException unreadable) {
            try (DirectoryStream<Path> loaders = Files.newDirectoryStream(Path.of("/lib"), "ld-musl-*.so*")) {
                return loaders.iterator().hasNext();
            } catch (IOException | DirectoryIteratorException absent) {
                return false;
            }
        }
    }

    /**
     * Extracts a classpath native library into a content-addressed folder under {@code tempRoot} and returns its path,
     * or {@code null} when the classpath has no such resource. On warm runs, an already-extracted file is reused in
     * O(1) without reading or re-hashing the embedded library bytes.
     */
    static Path extractResource(ClassLoader loader, String platformDir, String libName, Path tempRoot) {
        String resource = nativeResource(platformDir, libName);
        if (loader.getResource(resource) == null) {
            return null;
        }
        Path target = tempRoot.resolve("opentui4j-" + cacheKey(loader, resource), platformDir, libName);
        try {
            if (isExtracted(target)) {
                return target;
            }
            Files.createDirectories(target.getParent());
            Path temp = Files.createTempFile(target.getParent(), libName, ".tmp");
            try {
                try (InputStream in = loader.getResourceAsStream(resource)) {
                    if (in == null) {
                        throw new IOException("resource disappeared from the classpath");
                    }
                    Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
                }
                moveIntoPlace(temp, target);
            } finally {
                Files.deleteIfExists(temp);
            }
            return target;
        } catch (IOException error) {
            throw linkError("cannot extract " + resource + " to " + target + ": " + error.getMessage());
        }
    }

    /**
     * The first 16 hex digits of the library's SHA-256, from its {@code .sha256} companion resource, so that a changed
     * binary is never served from an old cache. Falls back to the header's hash when there is no valid companion.
     */
    static String cacheKey(ClassLoader loader, String resource) {
        try (InputStream in = loader.getResourceAsStream(resource + ".sha256")) {
            if (in != null) {
                String hash = new String(in.readAllBytes(), StandardCharsets.US_ASCII).trim().toLowerCase(Locale.ROOT);
                if (hash.matches("[0-9a-f]{16,}")) {
                    return hash.substring(0, 16);
                }
            }
        } catch (IOException unreadable) {
            // Fall through to the header's hash
        }
        return bundledHeaderSha256().substring(0, 16);
    }

    /** Moves {@code temp} to {@code target}, accepting a target that a concurrent first run put there instead. */
    private static void moveIntoPlace(Path temp, Path target) throws IOException {
        try {
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            // Windows refuses to replace a library that another process has already loaded
            if (!isExtracted(target)) {
                throw error;
            }
        }
    }

    private static boolean isExtracted(Path target) throws IOException {
        return Files.isRegularFile(target) && Files.size(target) > 0;
    }
}
