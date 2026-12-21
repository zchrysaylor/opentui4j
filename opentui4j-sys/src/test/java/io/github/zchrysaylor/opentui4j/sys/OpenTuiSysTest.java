package io.github.zchrysaylor.opentui4j.sys;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenTuiSysTest {

    @Test
    void loadsNativeLibraryAndRendersSimpleScene() {
        int abi = OpenTuiSymbols.ot_context_abi_version();
        assertEquals(OpenTuiConstants.OT_CONTEXT_ABI_VERSION, abi);

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment ctxOpts = OpenTuiStructs.OtContextOptions.allocate(arena);
            OpenTuiStructs.OtContextOptions.objectCapacity(ctxOpts, 1024);
            OpenTuiStructs.OtContextOptions.renderCellsMax(ctxOpts, 64 * 64);

            MemorySegment ctxOut = arena.allocate(ValueLayout.ADDRESS);
            assertEquals(OpenTuiConstants.OT_OK, OpenTuiSymbols.ot_context_create(ctxOpts, ctxOut));
            MemorySegment ctx = ctxOut.get(ValueLayout.ADDRESS, 0);
            assertNotEquals(0L, ctx.address());

            try {
                MemorySegment sessOpts = OpenTuiStructs.OtSessionOptions.allocate(arena);
                OpenTuiStructs.OtSessionOptions.chunkSize(sessOpts, 64 * 1024);
                OpenTuiStructs.OtSessionOptions.spanCapacity(sessOpts, 16);
                OpenTuiStructs.OtSessionOptions.maxBytes(sessOpts, 256L * 1024L);
                OpenTuiStructs.OtSessionOptions.controlCapacity(sessOpts, OpenTuiConstants.OT_SESSION_CONTROL_PACKET_BYTES);

                MemorySegment session = OpenTuiStructs.OtHandle.allocate(arena);
                assertEquals(OpenTuiConstants.OT_OK, OpenTuiSymbols.ot_session_create(ctx, sessOpts, session));

                try {
                    MemorySegment rendererOpts = OpenTuiStructs.OtSessionRendererEnvOptions.allocate(arena);
                    OpenTuiStructs.OtSessionRendererEnvOptions.width(rendererOpts, 40);
                    OpenTuiStructs.OtSessionRendererEnvOptions.height(rendererOpts, 10);
                    OpenTuiStructs.OtSessionRendererEnvOptions.remoteMode(rendererOpts, OpenTuiConstants.OT_SESSION_REMOTE_LOCAL);
                    assertEquals(
                        OpenTuiConstants.OT_OK,
                        OpenTuiSymbols.ot_session_attach_renderer_with_env(ctx, session, rendererOpts, MemorySegment.NULL)
                    );

                    MemorySegment root = OpenTuiStructs.OtHandle.allocate(arena);
                    assertEquals(
                        OpenTuiConstants.OT_OK,
                        OpenTuiSymbols.ot_scene_create_node(ctx, session, OpenTuiConstants.OT_SCENE_ROOT, 1, root)
                    );
                    MemorySegment text = OpenTuiStructs.OtHandle.allocate(arena);
                    assertEquals(
                        OpenTuiConstants.OT_OK,
                        OpenTuiSymbols.ot_scene_create_node(ctx, session, OpenTuiConstants.OT_SCENE_TEXT, 2, text)
                    );
                    assertEquals(OpenTuiConstants.OT_OK, OpenTuiSymbols.ot_scene_move_node(ctx, text, root, 0));

                    byte[] msg = "Hello Java 27 OpenTUI!".getBytes(StandardCharsets.UTF_8);
                    MemorySegment msgBuf = arena.allocate(msg.length);
                    msgBuf.copyFrom(MemorySegment.ofArray(msg));
                    assertEquals(OpenTuiConstants.OT_OK, OpenTuiSymbols.ot_scene_set_text(ctx, text, msgBuf, msg.length));

                    MemorySegment bg = arena.allocate(ValueLayout.JAVA_SHORT, 4);
                    MemorySegment frameReq = OpenTuiStructs.OtSceneFrameRequest.allocate(arena);
                    assertEquals(
                        OpenTuiConstants.OT_OK,
                        OpenTuiSymbols.ot_scene_paint(ctx, session, bg, 1, 0, frameReq)
                    );

                    // Verify layout was computed for the text node
                    MemorySegment layout = OpenTuiStructs.OtSceneLayout.allocate(arena);
                    assertEquals(
                        OpenTuiConstants.OT_OK,
                        OpenTuiSymbols.ot_scene_get_layout(ctx, text, OpenTuiConstants.OT_LAYOUT_PUBLIC, layout)
                    );
                    assertEquals(40.0f, OpenTuiStructs.OtSceneLayout.width(layout), 0.01f);
                    assertEquals(1.0f, OpenTuiStructs.OtSceneLayout.height(layout), 0.01f);

                    // Acquire buffer lease and read rendered cells from native memory
                    MemorySegment lease = OpenTuiStructs.OtBufferLeaseSnapshot.allocate(arena);
                    assertEquals(
                        OpenTuiConstants.OT_OK,
                        OpenTuiSymbols.ot_scene_frame_acquire_buffer_lease(
                            ctx, session, frameReq, OpenTuiConstants.OT_SESSION_BUFFER_NEXT, lease
                        )
                    );
                    try {
                        int width = OpenTuiStructs.OtBufferLeaseSnapshot.width(lease);
                        int height = OpenTuiStructs.OtBufferLeaseSnapshot.height(lease);
                        assertEquals(40, width);
                        assertEquals(10, height);
                        long charsAddr = OpenTuiStructs.OtBufferLeaseSnapshot.charPtr(lease);
                        MemorySegment chars = MemorySegment.ofAddress(charsAddr).reinterpret((long) width * height * 4L);
                        StringBuilder firstLine = new StringBuilder();
                        for (int x = 0; x < 22; x++) {
                            firstLine.appendCodePoint(chars.get(ValueLayout.JAVA_INT_UNALIGNED, x * 4L));
                        }
                        assertEquals("Hello Java 27 OpenTUI!", firstLine.toString());
                    } finally {
                        assertEquals(
                            OpenTuiConstants.OT_OK,
                            OpenTuiSymbols.ot_buffer_lease_release(ctx, OpenTuiStructs.OtBufferLeaseSnapshot.lease(lease))
                        );
                    }

                    assertEquals(
                        OpenTuiConstants.OT_OK,
                        OpenTuiSymbols.ot_scene_frame_cancel(ctx, session, OpenTuiStructs.OtSceneFrameRequest.frameId(frameReq))
                    );

                    assertEquals(OpenTuiConstants.OT_OK, OpenTuiSymbols.ot_scene_destroy_node(ctx, text));
                    assertEquals(OpenTuiConstants.OT_OK, OpenTuiSymbols.ot_scene_destroy_node(ctx, root));
                } finally {
                    OpenTuiSymbols.ot_session_cancel(ctx, session);
                    assertEquals(OpenTuiConstants.OT_OK, OpenTuiSymbols.ot_session_destroy(ctx, session));
                }
            } finally {
                assertEquals(OpenTuiConstants.OT_OK, OpenTuiSymbols.ot_context_destroy(ctx));
            }
        }
    }

    @Test
    void bundledHeaderHashMatchesTheClasspathResource() throws Exception {
        String expected = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bundledHeader()));
        assertEquals(expected, OpenTuiLibrary.bundledHeaderSha256());
    }

    @Test
    void verifyHeaderAcceptsTheBundledHeaderAndRejectsAnother(@TempDir Path dir) throws Exception {
        Path same = Files.write(dir.resolve("same.h"), bundledHeader());
        assertDoesNotThrow(() -> OpenTuiLibrary.verifyHeader(same));

        Path other = Files.writeString(dir.resolve("other.h"), "/* a different ABI */\n");
        UnsatisfiedLinkError error = assertThrows(UnsatisfiedLinkError.class, () -> OpenTuiLibrary.verifyHeader(other));
        assertTrue(error.getMessage().contains("does not match"), error.getMessage());

        assertThrows(UnsatisfiedLinkError.class, () -> OpenTuiLibrary.verifyHeader(dir.resolve("missing.h")));
    }

    @Test
    void loadedNativeHeaderMatchesWhenPresent() {
        OpenTuiSymbols.ot_context_abi_version();
        Path loaded = OpenTuiLibrary.loadedPath();
        if (loaded != null && Files.isRegularFile(loaded.resolveSibling("opentui.h"))) {
            assertDoesNotThrow(() -> OpenTuiLibrary.verifyHeader(loaded.resolveSibling("opentui.h")));
        }
    }

    @Test
    void hostNativeLibraryAndItsHashAreOnTheClasspath() throws Exception {
        byte[] library = resource(hostNativeResource());
        String hash = new String(resource(hostNativeResource() + ".sha256"), StandardCharsets.US_ASCII).trim();
        assertTrue(hash.matches("[0-9a-f]{64}"), hash);
        assertEquals(sha256(library), hash);
    }

    @Test
    void extractsTheClasspathLibraryOnceAndReusesIt(@TempDir Path tempRoot) throws Exception {
        String hash = sha256(resource(hostNativeResource()));
        Path extracted = extractHost(OpenTuiLibrary.class.getClassLoader(), tempRoot);
        assertEquals(
            tempRoot.resolve("opentui4j-" + hash.substring(0, 16), OpenTuiLibrary.detectPlatformDir(),
                OpenTuiLibrary.sharedLibraryFileName()),
            extracted
        );
        assertEquals(hash, sha256(Files.readAllBytes(extracted)));

        // A rewritten file would lose this timestamp
        FileTime marker = FileTime.fromMillis(1_000_000_000_000L);
        Files.setLastModifiedTime(extracted, marker);
        assertEquals(extracted, extractHost(OpenTuiLibrary.class.getClassLoader(), tempRoot));
        assertEquals(marker, Files.getLastModifiedTime(extracted));
        try (Stream<Path> files = Files.list(extracted.getParent())) {
            assertEquals(List.of(extracted), files.toList(), "no temp files left behind");
        }
    }

    @Test
    void cacheKeyFollowsTheLibraryHashAndFallsBackToTheHeaderHash(@TempDir Path classpath) throws Exception {
        Path library = classpath.resolve(hostNativeResource());
        Path hash = library.resolveSibling(library.getFileName() + ".sha256");
        Files.createDirectories(library.getParent());
        Files.writeString(library, "library");
        String fallback = OpenTuiLibrary.bundledHeaderSha256().substring(0, 16);

        // No parent, so the real natives JAR is not visible
        try (URLClassLoader loader = new URLClassLoader(new URL[] {classpath.toUri().toURL()}, null)) {
            assertEquals(fallback, OpenTuiLibrary.cacheKey(loader, hostNativeResource()));
            Files.writeString(hash, "../../not-a-hash-value");
            assertEquals(fallback, OpenTuiLibrary.cacheKey(loader, hostNativeResource()));
            Files.writeString(hash, "0123456789ABCDEF0123\n");
            assertEquals("0123456789abcdef", OpenTuiLibrary.cacheKey(loader, hostNativeResource()));
        }
    }

    @Test
    void extractReturnsNullWhenTheClasspathHasNoLibrary(@TempDir Path tempRoot) throws Exception {
        try (URLClassLoader empty = new URLClassLoader(new URL[0], null)) {
            assertNull(extractHost(empty, tempRoot));
        }
    }

    @Test
    void linuxAlsoSearchesTheMuslBuild() {
        assertEquals(List.of("linux-x64", "linux-x64-musl"), OpenTuiLibrary.classpathPlatformDirs("linux-x64", false));
        assertEquals(List.of("linux-x64-musl", "linux-x64"), OpenTuiLibrary.classpathPlatformDirs("linux-x64", true));
        assertEquals(List.of("darwin-arm64"), OpenTuiLibrary.classpathPlatformDirs("darwin-arm64", false));
    }

    private static Path extractHost(ClassLoader loader, Path tempRoot) {
        return OpenTuiLibrary.extractResource(
            loader, OpenTuiLibrary.detectPlatformDir(), OpenTuiLibrary.sharedLibraryFileName(), tempRoot);
    }

    private static String hostNativeResource() {
        return OpenTuiLibrary.nativeResource(
            OpenTuiLibrary.detectPlatformDir(), OpenTuiLibrary.sharedLibraryFileName());
    }

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static byte[] bundledHeader() throws IOException {
        return resource(OpenTuiLibrary.BUNDLED_HEADER);
    }

    private static byte[] resource(String name) throws IOException {
        try (InputStream in = OpenTuiSysTest.class.getClassLoader().getResourceAsStream(name)) {
            assertNotNull(in, name);
            return in.readAllBytes();
        }
    }
}
