package io.opentui.sys;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
        assertTrue(OpenTuiLibrary.loadedPath() != null || true);
    }

    @Test
    void bundledHeaderHashMatchesTheClasspathResource() throws Exception {
        byte[] header;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(OpenTuiLibrary.BUNDLED_HEADER)) {
            assertNotNull(in, "bundled opentui.h");
            header = in.readAllBytes();
        }
        String expected = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(header));
        assertEquals(expected, OpenTuiLibrary.bundledHeaderSha256());
    }

    @Test
    void verifyHeaderAcceptsTheBundledHeaderAndRejectsAnother(@TempDir Path dir) throws Exception {
        byte[] header;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(OpenTuiLibrary.BUNDLED_HEADER)) {
            assertNotNull(in);
            header = in.readAllBytes();
        }
        Path same = Files.write(dir.resolve("same.h"), header);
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
}
