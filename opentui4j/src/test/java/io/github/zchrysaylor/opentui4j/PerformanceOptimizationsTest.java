package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.layout.Edge;
import io.github.zchrysaylor.opentui4j.layout.LayoutProperty;
import io.github.zchrysaylor.opentui4j.layout.Length;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.Context;
import io.github.zchrysaylor.opentui4j.nativeapi.ContextOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.Draft;
import io.github.zchrysaylor.opentui4j.nativeapi.FrameOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.HostRequest;
import io.github.zchrysaylor.opentui4j.nativeapi.NativeHandle;
import io.github.zchrysaylor.opentui4j.nativeapi.Node;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.Paint;
import io.github.zchrysaylor.opentui4j.nativeapi.PaintSlot;
import io.github.zchrysaylor.opentui4j.nativeapi.RemoteMode;
import io.github.zchrysaylor.opentui4j.nativeapi.Session;
import io.github.zchrysaylor.opentui4j.nativeapi.SessionOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.CodeRenderable;
import io.github.zchrysaylor.opentui4j.renderable.CustomRenderable;
import io.github.zchrysaylor.opentui4j.renderable.MarkdownRenderable;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Sides;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Verifies correctness and invariants of the idiomatic FFM / scene / renderable performance optimizations:
 * {@code Scratch} + handle pooling, {@code SceneStaging} ({@code ot_scene_flush}), layout revision caching,
 * zero-copy off-heap {@code Recorder}, incremental {@link MarkdownRenderable} streaming, and native-layer
 * {@link CodeRenderable}.
 */
class PerformanceOptimizationsTest {
    private static final Color BLACK = Color.rgb(0, 0, 0);

    private static Session headlessSession(Context context, int width, int height) {
        int packet = OpenTuiConstants.OT_SESSION_CONTROL_PACKET_BYTES;
        Session session = Session.create(context, new SessionOptions(packet, 2, 2L * packet, packet));
        session.attachRenderer(width, height, RemoteMode.REMOTE);
        return session;
    }

    @Test
    void sceneStagingBatchesOverMutationLimitAndDiffsPaintFields() {
        try (Context context = Context.create(new ContextOptions(256, 8192))) {
            Session session = headlessSession(context, 40, 10);
            Node root = Node.create(session, NodeKind.ROOT, 1);
            Node box = Node.create(session, NodeKind.BOX, 2);
            box.insertInto(root, 0);

            // Stage > OT_SCENE_MUTATIONS_MAX (4096) mutations to exercise automatic mid-batch flush.
            for (int i = 0; i < 4200; i++) {
                box.setLayout(LayoutProperty.width(10 + (i % 20)));
            }
            box.setLayout(LayoutProperty.width(24), LayoutProperty.height(4), LayoutProperty.padding(Edge.LEFT, 1));
            // layoutLength flushes staged updates before querying native.
            assertEquals(Length.cells(24), box.layoutLength(LayoutProperty.width(Length.UNDEFINED)));
            assertEquals(Length.cells(4), box.layoutLength(LayoutProperty.height(Length.UNDEFINED)));

            Color bg = Color.rgb(10, 20, 30);
            Color border = Color.rgb(200, 100, 50);
            box.setPaint(Paint.DEFAULT.withBackground(bg));
            box.setPaint(Paint.DEFAULT.withBackground(bg).withBorder(Sides.ALL).withBorderStyle(BorderStyle.ROUNDED)
                    .withBorderColor(border));
            // Identical paint is a no-op.
            box.setPaint(Paint.DEFAULT.withBackground(bg).withBorder(Sides.ALL).withBorderStyle(BorderStyle.ROUNDED)
                    .withBorderColor(border));

            try (Draft draft = session.paint(BLACK, true, 0)) {
                Capture capture = draft.capture();
                assertEquals("╭", capture.cell(0, 0).symbol());
                assertEquals(border, capture.cell(0, 0).fg());
                assertEquals(bg, capture.cell(1, 1).bg());
            }

            // Invalid paint falls back to native validation and throws immediately.
            OpenTuiException err = assertThrows(OpenTuiException.class,
                    () -> box.setPaint(Paint.DEFAULT.withOpacity(Float.NaN)));
            assertEquals(Status.INVALID_ARGUMENT, err.status());
        }
    }

    @Test
    void layoutCacheReusesRectUntilInvalidatedByTranslateMoveOrFrame() {
        try (Context context = Context.create(new ContextOptions(64, 4096))) {
            Session session = headlessSession(context, 40, 10);
            Node root = Node.create(session, NodeKind.ROOT, 1);
            Node box = Node.create(session, NodeKind.BOX, 2);
            box.insertInto(root, 0);
            box.setLayout(LayoutProperty.width(10), LayoutProperty.height(3));

            try (Draft draft = session.paint(BLACK, true, 0)) {
                assertTrue(draft.isLive());
            }

            Rect first = box.layout();
            Rect second = box.layout(Observation.PUBLIC);
            assertSame(first, second, "repeated public layout reads within the same revision reuse cached Rect");
            assertEquals(0f, first.screenX());

            Rect paintFirst = box.layout(Observation.PAINT);
            assertSame(paintFirst, box.layout(Observation.PAINT),
                    "repeated PAINT layout reads within the same revision reuse cached Rect");
            Rect yogaFirst = box.layout(Observation.YOGA);
            assertSame(yogaFirst, box.layout(Observation.YOGA),
                    "repeated YOGA layout reads within the same revision reuse cached Rect");
            assertEquals(10f, yogaFirst.width());
            assertEquals(3f, yogaFirst.height());

            // Changing translate invalidates layoutRevision and updates observed coordinates.
            box.setPaint(Paint.DEFAULT.withTranslate(5, 2));
            Rect translated = box.layout();
            assertNotSame(first, translated);
            assertEquals(5f, translated.screenX());
            assertEquals(2f, translated.screenY());
            assertSame(translated, box.layout());
            assertNotSame(paintFirst, box.layout(Observation.PAINT));
            assertNotSame(yogaFirst, box.layout(Observation.YOGA));

            // Resizing session invalidates revision.
            session.resize(50, 12);
            Rect afterResize = box.layout();
            assertNotSame(translated, afterResize);
        }
    }

    @Test
    void frameGeometryAndPaintSlotsPreSeedNodeLayoutCaches() {
        try (Context context = Context.create(new ContextOptions(64, 4096))) {
            Session session = headlessSession(context, 40, 10);
            Node root = Node.create(session, NodeKind.ROOT, 1);
            Node box = Node.create(session, NodeKind.BOX, 2);
            box.insertInto(root, 0);
            box.setLayout(LayoutProperty.width(12), LayoutProperty.height(4), LayoutProperty.margin(Edge.LEFT, 3));
            box.setHooks(Hooks.UPDATE.or(Hooks.RESIZE).or(Hooks.RENDER_SELF));

            boolean[] sawUpdate = {false};
            boolean[] sawResize = {false};
            boolean[] sawRecord = {false};
            try (Draft draft = session.frame(FrameOptions.DEFAULT, request -> {
                switch (request) {
                    case HostRequest.Update ignored -> {
                        sawUpdate[0] = true;
                        Rect pub = box.layout(Observation.PUBLIC);
                        Rect paint = box.layout(Observation.PAINT);
                        assertEquals(12f, pub.width());
                        assertEquals(4f, pub.height());
                        assertEquals(3.0, pub.screenX());
                        assertSame(pub, box.layout(Observation.PUBLIC));
                        assertSame(paint, box.layout(Observation.PAINT));
                    }
                    case HostRequest.Resize ignored -> {
                        sawResize[0] = true;
                        Rect pub = box.layout(Observation.PUBLIC);
                        assertEquals(12f, pub.width());
                        assertEquals(4f, pub.height());
                        assertSame(pub, box.layout(Observation.PUBLIC));
                    }
                    case HostRequest.Record record -> {
                        sawRecord[0] = true;
                        assertEquals(1, record.slots().size());
                        PaintSlot slot = record.slots().getFirst();
                        assertSame(slot.paint(), box.layout(Observation.PAINT),
                                "RECORD paint slot should pre-seed Observation.PAINT with the exact PaintSlot Rect");
                        Rect pub = box.layout(Observation.PUBLIC);
                        assertEquals(slot.paint(), pub);
                        assertSame(pub, box.layout(Observation.PUBLIC));
                    }
                    default -> {
                    }
                }
            })) {
                assertTrue(draft.isLive());
            }
            assertTrue(sawUpdate[0], "expected UPDATE hook");
            assertTrue(sawResize[0], "expected RESIZE hook");
            assertTrue(sawRecord[0], "expected RECORD hook");
        }
    }

    @Test
    void handlePoolRecyclesAcrossManyLifecyclesAndScratchHandlesSpills() {
        try (Context context = Context.create(new ContextOptions(64, 4096))) {
            Session session = headlessSession(context, 40, 10);
            Node root = Node.create(session, NodeKind.ROOT, 1);

            // Create and destroy > 256 nodes (exceeding one handle slab) to verify pooling & snapshot preservation.
            for (int i = 0; i < 400; i++) {
                Node temp = Node.create(session, NodeKind.BOX, i + 2);
                NativeHandle beforeClose = temp.nativeHandle();
                temp.setLayout(LayoutProperty.width(5));
                temp.close();
                assertEquals(beforeClose, temp.nativeHandle(), "nativeHandle() stays valid after close");
            }

            // Spill > 16 KiB scratch slab with a large string and verify exact round-trip.
            Node text = Node.create(session, NodeKind.TEXT, 999);
            text.insertInto(root, 0);
            String large = "abcdefghij".repeat(3000); // 30 KB > 16 KB scratch slab
            text.setText(large);
            assertEquals(large, text.text());

            // Direct Buffer drawing after spill still works cleanly.
            try (Buffer buf = Buffer.create(context, 10, 2, WidthMethod.UNICODE)) {
                buf.clear(BLACK);
                buf.setCell(3, 1, 'Z', Color.rgb(0, 255, 0), BLACK, Attributes.BOLD);
                Capture cap = buf.capture();
                assertEquals("Z", cap.cell(3, 1).symbol());
                assertEquals(Color.rgb(0, 255, 0), cap.cell(3, 1).fg());
            }
        }
    }

    @Test
    void markdownStreamsIncrementallyWithoutRebuildingUnchangedBlocks() {
        try (TestApp t = TestApp.create(40, 30)) {
            MarkdownRenderable md = new MarkdownRenderable(t.app()).width(40);
            t.root().add(md);

            md.append("# Heading\n\nFirst paragraph.\n\n");
            t.render();
            BoxRenderable body = (BoxRenderable) md.children().getFirst();
            assertEquals(2, body.children().size());
            Renderable<?> headingWidget = body.children().get(0);
            Renderable<?> firstParaWidget = body.children().get(1);

            // Stream a second paragraph, a code fence, a list, and a table incrementally.
            md.append("Second ");
            md.append("paragraph.\n\n```java\nint a = 1;\n");
            assertSame(headingWidget, body.children().get(0), "committed heading widget must not be rebuilt");
            assertSame(firstParaWidget, body.children().get(1), "committed paragraph widget must not be rebuilt");

            Renderable<?> codeWrapper = body.children().get(3);
            md.append("int b = 2;\n```\n\n");
            assertSame(codeWrapper, body.children().get(3), "streaming code fence updates in place");

            // Stream an ordered list past 10 items so marker width widens cleanly in place.
            for (int i = 1; i <= 10; i++) {
                md.append(i + ". item " + i + "\n");
            }
            md.append("\n| A | B |\n|---|---|\n| 1 | 2 |\n");
            md.finish();

            assertSame(headingWidget, body.children().get(0));
            assertSame(firstParaWidget, body.children().get(1));

            Capture cap = t.render();
            String screen = cap.text();
            assertTrue(screen.contains("Heading"), screen);
            assertTrue(screen.contains("First paragraph."), screen);
            assertTrue(screen.contains("Second paragraph."), screen);
            assertTrue(screen.contains("int a = 1;"), screen);
            assertTrue(screen.contains("int b = 2;"), screen);
            assertTrue(screen.contains("10. item 10"), screen);
            assertTrue(screen.lines().anyMatch(line -> line.contains("│A") && line.contains("│B")),
                    "tables render as bordered TextTables: " + screen);
            assertTrue(screen.lines().anyMatch(line -> line.contains("│1") && line.contains("│2")), screen);

            // Replacing with empty content clears everything cleanly.
            md.content("");
            assertTrue(md.blocks().isEmpty());
            assertTrue(body.children().isEmpty());
        }
    }

    @Test
    void codeHighlightsUnicodeByteOffsetsAndRestylesInO1() {
        try (TestApp t = TestApp.create(60, 4)) {
            String src = "// 日本語 😀\npublic int count = 42;\n";
            CodeRenderable code = new CodeRenderable(t.app(), src, "java").size(60, 4);
            t.root().add(code);

            Capture first = t.render();
            Color initialKeyword = code.tokenStyle("keyword").fg();
            assertEquals(code.tokenStyle("comment").fg(), first.cell(0, 0).fg(), "comment on line 0");
            assertEquals(initialKeyword, first.cell(0, 1).fg(), "keyword after multibyte comment");
            assertEquals(code.tokenStyle("number").fg(), first.cell(19, 1).fg(), "number offset after multibyte line");

            // Restyling tokenStyle and fg updates rendered output via native SyntaxStyle without re-tokenizing.
            Color customKeyword = Color.rgb(255, 80, 120);
            Color customFg = Color.rgb(180, 220, 250);
            code.tokenStyle("keyword", Style.of(customKeyword).bold());
            code.fg(customFg);
            Capture restyled = t.render();
            assertNotEquals(initialKeyword, customKeyword);
            assertEquals(customKeyword, restyled.cell(0, 1).fg());
            assertEquals(customFg, restyled.cell(11, 1).fg(), "plain identifier uses updated default fg");
        }
    }

    @Test
    void zeroCopyRecorderAndPaintSlotsGrowAcrossManyCustomWidgets() {
        try (TestApp t = TestApp.create(40, 24)) {
            BoxRenderable col = new BoxRenderable(t.app()).column().size(40, 24);
            // 20 custom renderables (> initial 16 paint-slot buffer capacity) to verify buffer growth + reuse.
            List<CustomRenderable> rows = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                final int idx = i;
                CustomRenderable c = new CustomRenderable(t.app(), p -> p.drawText("row-" + idx, 0, 0, Color.rgb(100, 200, 150)))
                        .height(1);
                rows.add(c);
                col.add(c);
            }
            t.root().add(col);

            for (int frame = 0; frame < 3; frame++) {
                Capture cap = t.render();
                assertEquals("row-0", cap.row(0).stripTrailing());
                assertEquals("row-19", cap.row(19).stripTrailing());
                t.app().requestRender();
            }
            assertEquals(20, rows.size());
        }
    }
}
