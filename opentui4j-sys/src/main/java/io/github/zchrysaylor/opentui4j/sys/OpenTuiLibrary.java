package io.github.zchrysaylor.opentui4j.sys;

import java.io.IOException;
import java.io.InputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.SymbolLookup;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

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
 *   <li>Classpath resource {@code META-INF/opentui/native/<platform>/<library>} (a platform JAR), extracted once into
 *       {@code ${java.io.tmpdir}/opentui4j-<sha256 prefix>/<platform>/}</li>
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
            String resource = NATIVE_RESOURCE_ROOT + "/" + platformDir + "/" + libName;
            searched.add("classpath:" + resource);
            Path extracted = extractResource(resource, platformDir, libName);
            if (extracted != null) {
                return bind(extracted);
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
                        + ". Set OPENTUI_LIB_DIR or -Dopentui.lib.dir=<dir>, or run ./scripts/fetch-native.sh."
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

    /**
     * Extracts a classpath native library into a version-addressed temp folder, atomically, and returns its path, or
     * {@code null} when the classpath has no such resource. On warm runs, an already-extracted file is reused in O(1)
     * without reading or re-hashing the embedded library bytes.
     */
    private static Path extractResource(String resource, String platformDir, String libName) {
        ClassLoader loader = OpenTuiLibrary.class.getClassLoader();
        if (loader.getResource(resource) == null) {
            return null;
        }
        String key = bundledHeaderSha256().substring(0, 16);
        Path dir = Path.of(System.getProperty("java.io.tmpdir"), "opentui4j-" + key, platformDir);
        Path target = dir.resolve(libName);
        try {
            if (Files.isRegularFile(target) && Files.size(target) > 0) {
                return target;
            }
            Files.createDirectories(dir);
            Path temp = Files.createTempFile(dir, libName, ".tmp");
            try (InputStream in = loader.getResourceAsStream(resource)) {
                if (in == null) {
                    throw new IOException("resource disappeared from the classpath");
                }
                Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
            return target;
        } catch (IOException error) {
            throw linkError("cannot extract " + resource + " to " + target + ": " + error.getMessage());
        }
    }
}
