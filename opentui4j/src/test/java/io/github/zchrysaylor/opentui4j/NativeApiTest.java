package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.layout.Edge;
import io.github.zchrysaylor.opentui4j.layout.LayoutProperty;
import io.github.zchrysaylor.opentui4j.layout.Length;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.Cell;
import io.github.zchrysaylor.opentui4j.nativeapi.Context;
import io.github.zchrysaylor.opentui4j.nativeapi.ContextOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.Draft;
import io.github.zchrysaylor.opentui4j.nativeapi.EditBuffer;
import io.github.zchrysaylor.opentui4j.nativeapi.EditCommand;
import io.github.zchrysaylor.opentui4j.nativeapi.EditInfo;
import io.github.zchrysaylor.opentui4j.nativeapi.EditorView;
import io.github.zchrysaylor.opentui4j.nativeapi.FrameOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.HostRequest;
import io.github.zchrysaylor.opentui4j.nativeapi.MarkdownBlock;
import io.github.zchrysaylor.opentui4j.nativeapi.MarkdownDoc;
import io.github.zchrysaylor.opentui4j.nativeapi.MeasureCallback;
import io.github.zchrysaylor.opentui4j.nativeapi.Node;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.OutputTicket;
import io.github.zchrysaylor.opentui4j.nativeapi.Paint;
import io.github.zchrysaylor.opentui4j.nativeapi.PaintCell;
import io.github.zchrysaylor.opentui4j.nativeapi.PaintSlot;
import io.github.zchrysaylor.opentui4j.nativeapi.PumpResult;
import io.github.zchrysaylor.opentui4j.nativeapi.RecordPhase;
import io.github.zchrysaylor.opentui4j.nativeapi.Recorder;
import io.github.zchrysaylor.opentui4j.nativeapi.RemoteMode;
import io.github.zchrysaylor.opentui4j.nativeapi.RenderOutcome;
import io.github.zchrysaylor.opentui4j.nativeapi.Session;
import io.github.zchrysaylor.opentui4j.nativeapi.SessionOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.SessionState;
import io.github.zchrysaylor.opentui4j.nativeapi.SliderOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.SliderThumb;
import io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.TerminalState;
import io.github.zchrysaylor.opentui4j.nativeapi.TextBuffer;
import io.github.zchrysaylor.opentui4j.nativeapi.TextInfo;
import io.github.zchrysaylor.opentui4j.nativeapi.TextView;
import io.github.zchrysaylor.opentui4j.nativeapi.BoxDetails;
import io.github.zchrysaylor.opentui4j.nativeapi.EmbeddedTerminal;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Sides;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NativeApiTest {
    private static final int OUTPUT_BYTES = OpenTuiConstants.OT_SESSION_CONTROL_PACKET_BYTES;
    private static final Color BLACK = Color.rgb(0, 0, 0);

    private Context context;

    @BeforeEach
    void openContext() {
        context = Context.create(new ContextOptions(64, 4096));
    }

    @AfterEach
    void closeContext() {
        context.close();
    }

    private Session session(int width, int height) {
        Session session = Session.create(context,
                new SessionOptions(OUTPUT_BYTES, 2, 2L * OUTPUT_BYTES, OUTPUT_BYTES));
        Map<String, String> environment = new LinkedHashMap<>();
        environment.put("TERM", "xterm-kitty");
        environment.put("COLORTERM", "truecolor");
        session.attachRenderer(width, height, RemoteMode.REMOTE, environment);
        return session;
    }

    /** Delivers output in 13-byte copies, so escape sequences split across tickets, until the session is quiet. */
    private static byte[] pumpUntilQuiet(Session session) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        long now = 0;
        byte[] chunk = new byte[13];
        for (int i = 0; i < 4096; i++) {
            PumpResult result = session.pump(now, 1);
            switch (result.kind()) {
                case IDLE, CLOSED -> {
                    return output.toByteArray();
                }
                case AGAIN -> { }
                case WAIT_UNTIL -> now = result.deadlineNs();
                case OUTPUT_PENDING -> {
                    OutputTicket ticket = session.copyOutput(chunk);
                    assertNotNull(ticket, "pending output");
                    output.write(chunk, 0, ticket.length());
                    session.completeOutput(ticket, true);
                }
            }
        }
        throw new AssertionError("pump exceeded its work bound");
    }

    /** Paints, copies the cells, and cancels the draft so the next paint can start. */
    private static Capture capture(Session session) {
        try (Draft draft = session.paint(BLACK, true, 0)) {
            return draft.capture();
        }
    }

    /** Creates a root (number 1) and one {@code kind} node under it, numbered {@code num}. */
    private static Node child(Session session, NodeKind kind, int num) {
        Node root = Node.create(session, NodeKind.ROOT, 1);
        Node node = Node.create(session, kind, num);
        node.insertInto(root, 0);
        return node;
    }

    /** Sets a node's layout width and height in cells. */
    private static void size(Node node, int width, int height) {
        node.setLayout(LayoutProperty.width(width), LayoutProperty.height(height));
    }

    private static boolean contains(byte[] haystack, String needle) {
        return new String(haystack, StandardCharsets.UTF_8).contains(needle);
    }

    // ---- Context ----------------------------------------------------------------------------------------------------

    @Test
    void contextMeasuresTextAndDrainsDiagnostics() {
        assertFalse(context.isClosed());
        assertNotNull(context.raw());
        assertEquals(5, context.textWidth("hello", WidthMethod.UNICODE));
        assertEquals(0, context.textWidth("", WidthMethod.UNICODE));
        assertEquals(4, context.textWidth("世界", WidthMethod.UNICODE));
        assertEquals(9, context.textWidth("wide 世界", WidthMethod.UNICODE));
        assertEquals(1, context.textWidth("é", WidthMethod.UNICODE));
        // Width methods differ on joined emoji.
        String family = "👩‍👧";
        assertEquals(2, context.textWidth(family, WidthMethod.UNICODE));
        assertEquals(4, context.textWidth(family, WidthMethod.NO_ZWJ));
        assertNotNull(context.drainDiagnostics());
        assertTrue(context.drainDiagnostics().isEmpty(), "a second drain finds nothing new");
        assertNotNull(context.lastError());
    }

    @Test
    void closedOwnersRejectUseAndCloseIdempotently() {
        Context other = Context.create();
        Buffer buffer = Buffer.create(other, 2, 1, WidthMethod.UNICODE);
        other.close();
        other.close();
        assertTrue(other.isClosed());
        // Closing a resource after its Context is closed destroys nothing and never throws.
        buffer.close();
        buffer.close();
        assertTrue(buffer.isClosed());
        OpenTuiException error = assertThrows(OpenTuiException.class, () -> buffer.clear(BLACK));
        assertTrue(error.isUsage());
        assertThrows(OpenTuiException.class, other::raw);
    }

    @Test
    void nativeFailuresCarryTheirStatus() {
        Session session = session(8, 1);
        // Other nodes need the scene, which the root creates.
        OpenTuiException error = assertThrows(OpenTuiException.class, () -> Node.create(session, NodeKind.BOX, 2));
        assertEquals(Status.INVALID_PHASE, error.status());
        assertEquals("ot_scene_create_node", error.operation());
        OpenTuiException env = assertThrows(OpenTuiException.class,
                () -> Session.create(context).attachRenderer(0, 1, RemoteMode.LOCAL));
        assertEquals(Status.INVALID_ARGUMENT, env.status());
    }

    // ---- Session, scene, and capture --------------------------------------------------------------------------------

    @Test
    void capturedFramesShowBordersTitlesPaddingAndText() {
        Session session = session(12, 3);
        assertEquals(SessionState.OPEN, session.sessionState());
        assertEquals(TerminalState.UNINITIALIZED, session.terminalState());
        assertEquals(12, session.rendererState().width());
        Node root = Node.create(session, NodeKind.ROOT, 1);
        Node panel = Node.create(session, NodeKind.BOX, 2);
        Node label = Node.create(session, NodeKind.TEXT, 3);
        panel.insertInto(root, 0);
        label.insertInto(panel, 0);
        size(panel, 12, 3);
        panel.setPaint(Paint.DEFAULT.withBorder(Sides.ALL));
        label.setText("Hello");
        assertEquals("Hello", label.text());

        try (Draft draft = session.paint(BLACK, true, 0)) {
            assertTrue(draft.isLive());
            assertEquals("┌──────────┐\n│Hello     │\n└──────────┘", draft.capture().text());
        }
        Rect rect = label.layout(Observation.PUBLIC);
        assertEquals(1f, rect.left());
        assertEquals(1f, rect.top());
        assertEquals(10f, rect.width());
        assertEquals(1f, rect.height());
        assertEquals(Length.cells(12), panel.layoutLength(LayoutProperty.width(Length.UNDEFINED)));

        // Rounded border, title, padding, and a background fill.
        Color navy = Color.rgb(0, 0, 128);
        label.setText("Ready");
        panel.setPaint(Paint.DEFAULT.withBorder(Sides.ALL).withBorderStyle(BorderStyle.ROUNDED).withBackground(navy));
        panel.setBoxDetails(BoxDetails.title("Hi"));
        panel.setLayout(LayoutProperty.padding(Edge.LEFT, 1));
        Capture capture = capture(session);
        assertTrue(capture.row(0).startsWith("╭") && capture.row(0).contains("Hi"), capture.row(0));
        assertEquals("│ Ready    │", capture.row(1));
        assertTrue(capture.row(2).startsWith("╰"), capture.row(2));
        assertEquals(navy, capture.cell(1, 1).bg());
        assertEquals(navy, capture.cell(8, 1).bg());
        assertNull(capture.cell(12, 0));
        assertEquals("R", capture.cell(2, 1).symbol());
    }

    @Test
    void styledSpansCarryColorsAttributesAndLinks() {
        Session session = session(10, 1);
        Node text = child(session, NodeKind.TEXT, 2);
        Color red = Color.rgb(255, 0, 0);
        text.setSpans(Span.of("Open", red).bold(), Span.plain("TUI").underline().link("https://x.test"));
        assertEquals("OpenTUI", text.text());
        TextInfo info = text.textInfo();
        assertEquals(7, info.byteCount());
        assertEquals(1, info.lineCount());
        Capture capture = session.paint(BLACK, true, 0).capture();
        assertEquals("OpenTUI", capture.text());
        Cell open = capture.cell(0, 0);
        assertEquals(red, open.fg());
        assertEquals(Attributes.BOLD, open.attributes());
        Cell link = capture.cell(4, 0);
        assertTrue(link.attributes().contains(Attributes.UNDERLINE));
        assertTrue(link.linkId() != 0, "linked cells carry a link id");
        assertEquals("https://x.test", context.linkUrl(link.linkId()));
        text.setSpans(List.of());
        assertEquals("", text.text());
    }

    @Test
    void wideGlyphsTakeTwoCellsInCaptures() {
        Session session = session(20, 2);
        Node text = child(session, NodeKind.TEXT, 2);
        text.setText("héllo\r\nwide 世界 👍");
        assertEquals("héllo\nwide 世界 👍", text.text());
        TextInfo info = text.textInfo();
        assertEquals(2, info.lineCount());
        Capture capture = session.paint(BLACK, true, 0).capture();
        assertEquals("héllo", capture.row(0).stripTrailing());
        assertEquals("wide 世界 👍", capture.row(1).stripTrailing());
        assertEquals("世", capture.cell(5, 1).symbol());
        assertEquals("", capture.cell(6, 1).symbol(), "continuation cell of a wide glyph");
        assertEquals("界", capture.cell(7, 1).symbol());
        assertEquals("👍", capture.cell(10, 1).symbol());
        assertEquals(2, text.textLines(0, 10).size());
        assertEquals(1, text.textLines(1, 10).size());
    }

    @Test
    void committedFramesReachTheOutputQueueAndHitTests() {
        Session session = session(8, 1);
        Node text = child(session, NodeKind.TEXT, 7);
        text.setText("owned");
        Draft draft = session.paint(BLACK, true, 0);
        assertEquals(RenderOutcome.PENDING, draft.commit(true));
        assertFalse(draft.isLive());
        assertThrows(OpenTuiException.class, draft::capture);
        assertTrue(contains(pumpUntilQuiet(session), "owned"));
        assertEquals(7, session.hitTest(0, 0));
        assertTrue(session.hitTestExcluding(0, 0, 7) != 7, "the excluded node is skipped");
        assertEquals(1, session.rendererState().frameCount());

        text.setText("again");
        assertEquals(RenderOutcome.PENDING, session.paint(BLACK, true, 0).commit(true));
        byte[] drained = session.drainOutputBytes(1 << 20);
        assertTrue(contains(drained, "again"), new String(drained, StandardCharsets.UTF_8));
        assertEquals("again", session.capturePresented().text());
    }

    @Test
    void drainOutputRethrowsWriterFailuresAfterNativeReturns() {
        Session session = session(8, 1);
        Node text = child(session, NodeKind.TEXT, 2);
        text.setText("boom");
        session.paint(BLACK, true, 0).commit(true);
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> session.drainOutput((bytes, offset, length) -> {
                    throw new IllegalStateException("transport gone");
                }, 4096));
        assertEquals("transport gone", failure.getMessage());
    }

    @Test
    void sessionShutdownAndDestroyAreIdempotent() {
        Session session = session(4, 1);
        Node root = Node.create(session, NodeKind.ROOT, 1);
        session.closeSession();
        assertTrue(pumpUntilQuiet(session).length >= 0);
        root.close();
        session.close();
        session.close();
        assertTrue(session.isClosed());
        assertTrue(root.isClosed());
    }

    @Test
    void measuredLeavesReportTheirSize() {
        Session session = session(20, 4);
        Node root = Node.create(session, NodeKind.ROOT, 1);
        Node leaf = Node.create(session, NodeKind.CUSTOM, 2);
        leaf.insertInto(root, 0);
        leaf.setLayout(LayoutProperty.alignSelf(Align.START));
        List<MeasureCallback.Mode> modes = new ArrayList<>();
        leaf.setMeasure((width, widthMode, height, heightMode) -> {
            modes.add(widthMode);
            return new MeasureCallback.Size(7, 2);
        });
        assertTrue(leaf.hasMeasure());
        session.measureLayout(root);
        Rect rect = leaf.layout(Observation.YOGA);
        assertEquals(7f, rect.width());
        assertEquals(2f, rect.height());
        assertFalse(modes.isEmpty());

        leaf.setMeasure((width, widthMode, height, heightMode) -> {
            throw new IllegalArgumentException("measure failed");
        });
        leaf.markDirty();
        IllegalArgumentException failure =
                assertThrows(IllegalArgumentException.class, () -> session.measureLayout(root));
        assertEquals("measure failed", failure.getMessage());
        leaf.setMeasure(null);
        assertFalse(leaf.hasMeasure());
    }

    // ---- Editor -----------------------------------------------------------------------------------------------------

    @Test
    void editBuffersEditMoveUndoAndSelect() {
        try (EditBuffer buffer = EditBuffer.create(context, WidthMethod.UNICODE)) {
            buffer.setText("hello world");
            buffer.setCursor(0, 5);
            buffer.insertText(",");
            assertEquals("hello, world", buffer.getText());
            EditInfo info = buffer.info();
            assertEquals(0, info.cursorRow());
            assertEquals(6, info.cursorCol());
            assertEquals(1, info.lineCount());
            assertTrue(info.canUndo());
            buffer.command(EditCommand.MOVE_LEFT);
            assertEquals(5, buffer.info().cursorCol());
            buffer.command(EditCommand.NEW_LINE);
            assertEquals("hello\n, world", buffer.getText());
            assertEquals(2, buffer.info().lineCount());
            assertTrue(buffer.undo());
            assertEquals("hello, world", buffer.getText());
            assertTrue(buffer.redo());
            assertEquals("hello\n, world", buffer.getText());
            assertTrue(buffer.undo());
            assertEquals("hello", buffer.getRange(0, 5));

            try (EditorView view = EditorView.create(buffer, 20, 3)) {
                view.setSelection(0, 5);
                assertEquals("hello", view.selectedText());
                assertEquals(0, view.selection().start());
                assertEquals(5, view.selection().end());
                view.replaceSelection("howdy");
                assertEquals("howdy, world", buffer.getText());
                view.resetSelection();
                assertNull(view.selection());
                view.setCursorOffset(3);
                assertEquals(3, view.cursorPosition().logicalCol());
                assertEquals(1, view.lines().size());
            }
        }
    }

    @Test
    void editorNodesPaintTheirView() {
        Session session = session(20, 3);
        Node editor = child(session, NodeKind.EDITOR, 2);
        size(editor, 20, 3);
        try (EditBuffer buffer = EditBuffer.create(context, WidthMethod.UNICODE);
                EditorView view = EditorView.create(buffer, 20, 3);
                SyntaxStyle style = SyntaxStyle.create(context)) {
            buffer.setText("let x = 1;\nprint(x)");
            int keyword = style.register("keyword", Color.rgb(255, 0, 255), null, Attributes.BOLD);
            assertEquals(keyword, style.resolve("keyword"));
            assertEquals(0, style.resolve("missing"));
            assertEquals(1, style.count());
            buffer.setSyntaxStyle(style);
            buffer.addHighlight(0, 3, keyword, 1, 7);
            editor.setEditorView(view);
            Capture capture = capture(session);
            assertEquals("let x = 1;", capture.row(0).stripTrailing());
            assertEquals("print(x)", capture.row(1).stripTrailing());
            assertEquals(Color.rgb(255, 0, 255), capture.cell(0, 0).fg());
            assertTrue(capture.cell(0, 0).attributes().contains(Attributes.BOLD));
            buffer.clearHighlights();
            editor.setEditorView(null);
        }
    }

    // ---- Buffers and recorded paint ---------------------------------------------------------------------------------

    @Test
    void offscreenBuffersDrawAndShowAsSurfaces() {
        Session session = session(10, 2);
        Node custom = child(session, NodeKind.CUSTOM, 2);
        size(custom, 10, 2);
        try (Buffer buffer = Buffer.create(context, 10, 2, WidthMethod.UNICODE)) {
            buffer.clear(BLACK);
            buffer.drawText("hello", 1, 0, Color.rgb(0, 255, 0), null, Attributes.NONE);
            buffer.setCell(0, 1, '#', Color.rgb(255, 255, 0), BLACK, Attributes.NONE);
            Capture own = buffer.capture();
            assertEquals(" hello    ", own.row(0));
            assertEquals(Color.rgb(0, 255, 0), own.cell(1, 0).fg());
            assertEquals("#", own.cell(0, 1).symbol());

            buffer.drawBox(4, 0, 6, 2, Sides.ALL, BorderStyle.SINGLE, Color.rgb(255, 255, 255), BLACK, false, "",
                    Alignment.LEFT);
            custom.setSurface(buffer);
            Capture scene = capture(session);
            assertEquals(" hel┌────┐", scene.row(0));
            assertEquals("#   └────┘", scene.row(1));
            custom.setSurface(null);
        }
    }

    @Test
    void frameHooksRecordCustomPaintIntoTheFrame() {
        Session session = session(12, 2);
        Node custom = child(session, NodeKind.CUSTOM, 7);
        custom.setLayout(LayoutProperty.flexGrow(1));
        custom.setHooks(Hooks.UPDATE.or(Hooks.RENDER_SELF), 1, 0, 0);
        OpenTuiException unsupported = assertThrows(OpenTuiException.class, () -> session.paint(BLACK, true, 0));
        assertEquals(Status.UNSUPPORTED_RESOURCE, unsupported.status());

        Color red = Color.rgb(255, 0, 0);
        Color blue = Color.rgb(0, 0, 255);
        int[] updates = {0};
        int[] slotsSeen = {0};
        Draft draft = session.frame(FrameOptions.DEFAULT, request -> {
            switch (request) {
                case HostRequest.Update update -> {
                    assertEquals(7, update.num());
                    updates[0]++;
                }
                case HostRequest.Record record -> {
                    slotsSeen[0] = record.slots().size();
                    Recorder recorder = record.recorder();
                    for (PaintSlot slot : record.slots()) {
                        assertEquals(7, slot.num());
                        assertTrue(slot.hooks().contains(Hooks.RENDER_SELF));
                        recorder.begin(slot.index(), RecordPhase.BODY);
                        recorder.drawText("hook", slot.x(), slot.y(), red, null, Attributes.BOLD);
                        recorder.fillRect(slot.x(), slot.y() + 1, 3, 1, blue);
                        recorder.drawCells(slot.x() + 5, slot.y(), 2, 1,
                                new PaintCell[] {PaintCell.of('A', red, blue), PaintCell.of('B', red, blue)});
                        recorder.pushOpacity(1f);
                        recorder.drawText("!", slot.x() + 8, slot.y(), Style.of(red));
                        recorder.popOpacity();
                    }
                }
                default -> { }
            }
        });
        assertEquals(1, updates[0]);
        assertEquals(1, slotsSeen[0]);
        Capture capture = draft.capture();
        assertEquals("hook AB !", capture.row(0).stripTrailing());
        assertEquals(red, capture.cell(0, 0).fg());
        assertTrue(capture.cell(0, 0).attributes().contains(Attributes.BOLD));
        assertEquals(blue, capture.cell(2, 1).bg());
        assertEquals(blue, capture.cell(5, 0).bg());
        draft.close();
        assertFalse(draft.isLive());

        // A hook that records nothing draws nothing in place of the node's body.
        try (Draft empty = session.frame(FrameOptions.DEFAULT, request -> { })) {
            assertEquals("\n", empty.capture().text());
        }

        // A handler failure cancels the attempt and propagates.
        assertThrows(IllegalStateException.class, () -> session.frame(FrameOptions.DEFAULT, request -> {
            throw new IllegalStateException("host failed");
        }));
        try (Draft again = session.frame(FrameOptions.DEFAULT, request -> { })) {
            assertTrue(again.isLive());
        }
    }

    @Test
    void recordersPadRecordsAndEnforceOrder() {
        Recorder recorder = new Recorder();
        assertThrows(OpenTuiException.class, () -> recorder.fillRect(0, 0, 1, 1, BLACK));
        recorder.begin(0, RecordPhase.BODY);
        recorder.drawText("abc", 1, 2, Style.empty());
        assertEquals(0, recorder.size() % 8);
        // SLOT record (16 bytes), then a DRAW record of 32 + 48 + 3 bytes padded to 88.
        assertEquals(16 + 88, recorder.size());
        assertThrows(OpenTuiException.class, () -> recorder.begin(0, RecordPhase.BEFORE));
        assertThrows(OpenTuiException.class, () -> recorder.drawCells(0, 0, 0, 1, new PaintCell[1]));
        recorder.begin(0, RecordPhase.AFTER);
        recorder.begin(1, RecordPhase.BEFORE);
        recorder.reset();
        assertTrue(recorder.isEmpty());
        recorder.begin(0, RecordPhase.BEFORE);
    }

    // ---- Text buffers, markdown, sliders, terminals -----------------------------------------------------------------

    @Test
    void textViewsWrapSharedText() {
        Session session = session(10, 3);
        Node node = child(session, NodeKind.TEXT_VIEW, 2);
        size(node, 10, 3);
        try (TextBuffer text = TextBuffer.create(context, WidthMethod.UNICODE);
                TextView view = TextView.create(text)) {
            text.setText("alpha beta gamma");
            view.setWrapMode(io.github.zchrysaylor.opentui4j.nativeapi.WrapMode.WORD);
            assertEquals("alpha beta gamma", text.text());
            assertEquals(1, text.info().lineCount());
            node.setTextView(view);
            Capture capture = capture(session);
            assertEquals("alpha beta\ngamma\n", capture.text());
            node.setTextView(null);
        }
    }

    @Test
    void markdownDocumentsParseBlocks() {
        try (MarkdownDoc doc = MarkdownDoc.create(context)) {
            doc.append("# Title\n\nSome *text* here.\n");
            doc.finish();
            assertEquals("# Title\n\nSome *text* here.\n", doc.source());
            List<MarkdownBlock> blocks = doc.readChanges();
            assertTrue(blocks.size() >= 2, blocks.toString());
            MarkdownBlock heading = blocks.stream().filter(b -> b.kind() == OpenTuiConstants.OT_MD_HEADING)
                    .findFirst().orElseThrow();
            assertEquals(1, heading.number());
            MarkdownBlock paragraph = blocks.stream().filter(b -> b.kind() == OpenTuiConstants.OT_MD_PARAGRAPH)
                    .findFirst().orElseThrow();
            assertTrue(doc.readSource(paragraph.index()).contains("Some *text* here."));
            assertTrue(doc.readLeaf(paragraph.index()).text().contains("text"));
            assertTrue(doc.readChanges().isEmpty(), "reading acknowledges the changes");
        }
    }

    @Test
    void slidersReportTheirThumb() {
        Session session = session(10, 1);
        Node slider = child(session, NodeKind.SLIDER, 2);
        size(slider, 10, 1);
        slider.setSlider(SliderOptions.DEFAULT.withRange(0, 100).withValue(50).withViewportSize(20));
        capture(session);
        SliderThumb thumb = slider.sliderThumb();
        assertTrue(thumb.size() > 0, thumb.toString());
        assertTrue(thumb.start() > 0, thumb.toString());
        slider.setSlider(SliderOptions.DEFAULT.withValue(0));
        session.paint(BLACK, true, 0).close();
        assertEquals(0.0, slider.sliderThumb().start());
    }

    @Test
    void embeddedTerminalsAnswerQueriesAndCompose() {
        try (EmbeddedTerminal terminal = EmbeddedTerminal.create(context, 20, 2, 0);
                Buffer buffer = Buffer.create(context, 20, 2, WidthMethod.UNICODE)) {
            terminal.write("\u001b[6n");
            assertEquals("\u001b[1;1R", new String(terminal.drainResponses(), StandardCharsets.UTF_8));
            terminal.write("hi there");
            terminal.compose(buffer, 0, 0);
            assertEquals("hi there", buffer.capture().row(0).stripTrailing());
            assertTrue(terminal.cursor().hasPosition());
            assertEquals(8, terminal.cursor().x());
            assertTrue(terminal.viewport().atLive());
        }
    }
}
