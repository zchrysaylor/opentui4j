package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.layout.LayoutProperty;
import io.github.zchrysaylor.opentui4j.layout.Length;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiCallbacks;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtHandle;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneArrowOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneBoxDetails;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneBoxSides;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneEditorOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneHooks;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneLayout;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtScenePaintOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneScrollBarOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneScrollBarState;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneScrollOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneScrollState;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneSliderOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneSliderThumb;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneStyleValue;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneTextInfo;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneTextLine;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneTextOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneTextSelectionOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtVideoInfo;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtVideoState;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.List;
import java.util.Objects;

/**
 * One native scene node. {@link #close()} destroys the native node and detaches its surviving children; tree
 * relationships control layout and painting, not lifetime.
 *
 * <p>Layout and paint property writes are staged into the owning {@link Session}'s binary {@code ot_scene_flush}
 * buffer and flushed automatically before reads, structural operations, or frames. Layout observations
 * ({@link Observation#PUBLIC}, {@link Observation#PAINT}, {@link Observation#YOGA}) are cached per {@link Session}
 * layout revision and pre-seeded from native frame geometry during {@link Session#frame}.
 */
public final class Node extends NativeResource {
    private final Session session;
    private final NodeKind kind;
    private final int num;
    private final long handleContextId;
    private final int handleSlot;
    private final int handleGeneration;
    private long hookGeneration;
    private Arena measureArena;
    private Paint stagedPaint = Paint.DEFAULT;
    private long cachedPublicRev = -1;
    private Rect cachedPublicLayout;
    private long cachedPaintRev = -1;
    private Rect cachedPaintLayout;
    private long cachedYogaRev = -1;
    private Rect cachedYogaLayout;
    private long cachedContentRev = -1;
    private Rect cachedContentLayout;

    private Node(Session session, MemorySegment handle, NodeKind kind, int num) {
        super(session.context(), handle);
        this.session = session;
        this.kind = kind;
        this.num = num;
        this.handleContextId = OtHandle.contextId(handle);
        this.handleSlot = OtHandle.slot(handle);
        this.handleGeneration = OtHandle.generation(handle);
        session.trackNode(this);
    }

    /**
     * Creates a detached node. {@code num} is the node's public number for hit tests, or zero for none. A
     * {@link NodeKind#ROOT} must exist before other nodes.
     */
    public static Node create(Session session, NodeKind kind, int num) {
        MemorySegment ctx = session.ctx();
        MemorySegment sess = session.h();
        MemorySegment handle = Native.createHandle(session.context(), "ot_scene_create_node",
                out -> OpenTuiSymbols.ot_scene_create_node(ctx, sess, kind.raw(), num, out));
        return new Node(session, handle, kind, num);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        // Flush staged updates before destroying this node so no queued record references a stale handle.
        RuntimeException flushFailure = null;
        if (!session.isClosed()) {
            try {
                session.flushStaged();
            } catch (RuntimeException error) {
                flushFailure = error;
            }
        }
        Native.cleanup("ot_scene_destroy_node", OpenTuiSymbols.ot_scene_destroy_node(ctx, handle));
        if (!session.isClosed()) {
            session.bumpLayoutRevision();
        }
        if (flushFailure != null) {
            throw flushFailure;
        }
    }

    @Override
    void released() {
        session.untrackNode(this);
        closeMeasureArena();
    }

    int handleSlot() {
        return handleSlot;
    }

    boolean matchesHandle(NativeHandle candidate) {
        return candidate.slot() == handleSlot
                && candidate.generation() == handleGeneration
                && candidate.contextId() == handleContextId;
    }

    public Session session() {
        return session;
    }

    public NodeKind kind() {
        return kind;
    }

    public int num() {
        return num;
    }

    // ---- tree --------------------------------------------------------------------------------------------------------

    /** Moves this node under {@code parent} at child position {@code index}. */
    public void insertInto(Node parent, int index) {
        OpenTuiException.check("ot_scene_move_node", OpenTuiSymbols.ot_scene_move_node(ctx(), h(), parent.h(), index));
        session.bumpLayoutRevision();
    }

    /** Detaches this node from its parent. */
    public void detach() {
        OpenTuiException.check("ot_scene_move_node",
                OpenTuiSymbols.ot_scene_move_node(ctx(), h(), MemorySegment.NULL, 0));
        session.bumpLayoutRevision();
    }

    /** Detaches every child, first to last. On error no child is detached. */
    public void clearChildren() {
        session.flushStaged();
        OpenTuiException.check("ot_scene_clear_children", OpenTuiSymbols.ot_scene_clear_children(ctx(), h()));
        session.bumpLayoutRevision();
    }

    public void markDirty() {
        session.flushStaged();
        OpenTuiException.check("ot_scene_mark_dirty", OpenTuiSymbols.ot_scene_mark_dirty(ctx(), h()));
    }

    // ---- layout ------------------------------------------------------------------------------------------------------

    public void setLayout(LayoutProperty property) {
        MemorySegment h = h();
        LayoutProperty.Encoded p = property.encode();
        if (SceneStaging.canStageStyle(p)) {
            session.staging().stageStyle(session, h, p);
            return;
        }
        session.flushStaged();
        OpenTuiException.check("ot_scene_set_style", OpenTuiSymbols.ot_scene_set_style(ctx(), h, p.group(),
                p.kind(), p.edge(), p.unit(), p.value(), p.flags()));
    }

    /** Applies several layout properties in order. */
    public void setLayout(LayoutProperty... properties) {
        for (LayoutProperty property : properties) {
            setLayout(property);
        }
    }

    /** Reads a requested length, such as {@code LayoutProperty.width(Length.UNDEFINED)} for the width. */
    public Length layoutLength(LayoutProperty property) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        LayoutProperty.Encoded p = property.encode();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment value = OtSceneStyleValue.allocate(scratch);
            OpenTuiException.check("ot_scene_get_style",
                    OpenTuiSymbols.ot_scene_get_style(ctx, h, p.group(), p.kind(), p.edge(), value));
            return Length.decode(value.get(Native.U32, OtSceneStyleValue.UNIT_OFFSET),
                    value.get(Native.F32, OtSceneStyleValue.VALUE_OFFSET));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Reads stored geometry without running layout. */
    public Rect layout(Observation observation) {
        Objects.requireNonNull(observation, "observation");
        ensureOpen();
        long rev = session.layoutRevision();
        if (rev >= 0) {
            Rect cached = cachedLayout(observation, rev);
            if (cached != null) {
                return cached;
            }
        }
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneLayout.allocate(scratch);
            OpenTuiException.check("ot_scene_get_layout",
                    OpenTuiSymbols.ot_scene_get_layout(ctx, h, observation.raw(), raw));
            Rect rect = Rect.fromSegment(raw);
            if (rev >= 0) {
                seedLayout(observation, rev, rect);
            }
            return rect;
        } finally {
            scratch.reset(mark);
        }
    }

    private Rect cachedLayout(Observation observation, long rev) {
        return switch (observation) {
            case PUBLIC -> rev == cachedPublicRev ? cachedPublicLayout : null;
            case PAINT -> rev == cachedPaintRev ? cachedPaintLayout : null;
            case YOGA -> rev == cachedYogaRev ? cachedYogaLayout : null;
            case CONTENT -> rev == cachedContentRev ? cachedContentLayout : null;
        };
    }

    void seedLayout(Observation observation, long rev, Rect rect) {
        if (rev < 0 || rect == null) {
            return;
        }
        switch (observation) {
            case PUBLIC -> {
                cachedPublicRev = rev;
                cachedPublicLayout = rect;
            }
            case PAINT -> {
                cachedPaintRev = rev;
                cachedPaintLayout = rect;
            }
            case YOGA -> {
                cachedYogaRev = rev;
                cachedYogaLayout = rect;
            }
            case CONTENT -> {
                cachedContentRev = rev;
                cachedContentLayout = rect;
            }
        }
    }

    public Rect layout() {
        return layout(Observation.PUBLIC);
    }

    /**
     * Measures this leaf with {@code callback} during layout, or restores no measurement with {@code null}. The upcall
     * stub lives in an arena this node owns until the callback is replaced, cleared, or the node is closed. Leaves
     * with a measurer cannot have children.
     */
    public void setMeasure(MeasureCallback callback) {
        session.flushStaged();
        if (callback == null) {
            OpenTuiException.check("ot_scene_set_measure",
                    OpenTuiSymbols.ot_scene_set_measure(ctx(), h(), MemorySegment.NULL));
            closeMeasureArena();
            return;
        }
        Arena arena = Arena.ofShared();
        MemorySegment stub;
        try {
            stub = OpenTuiCallbacks.sceneMeasureStub((contextId, slot, generation, width, widthMode, height,
                    heightMode, out) -> {
                float w = 0;
                float hgt = 0;
                MeasureSupport.enterMeasure();
                try {
                    MeasureCallback.Size size = callback.measure(width, MeasureCallback.Mode.fromRaw(widthMode),
                            height, MeasureCallback.Mode.fromRaw(heightMode));
                    if (size != null) {
                        w = size.width();
                        hgt = size.height();
                    }
                } catch (Throwable error) {
                    MeasureSupport.record(error);
                } finally {
                    MeasureSupport.exitMeasure();
                }
                out.set(Native.F32, 0, w);
                out.set(Native.F32, 4, hgt);
            }, arena);
            OpenTuiException.check("ot_scene_set_measure", OpenTuiSymbols.ot_scene_set_measure(ctx(), h(), stub));
        } catch (RuntimeException | Error error) {
            arena.close();
            throw error;
        }
        closeMeasureArena();
        measureArena = arena;
    }

    /** Whether native code has a measure callback for this node. */
    public boolean hasMeasure() {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.queryU32(context, "ot_scene_has_measure",
                out -> OpenTuiSymbols.ot_scene_has_measure(ctx, h, out)) != 0;
    }

    private void closeMeasureArena() {
        if (measureArena != null) {
            measureArena.close();
            measureArena = null;
        }
    }

    // ---- paint -------------------------------------------------------------------------------------------------------

    /** Registers frame hooks with an explicit generation, which must be nonzero and increase on every change. */
    public void setHooks(Hooks hooks, long generation, double initialWidth, double initialHeight) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneHooks.allocate(scratch);
            raw.set(Native.U32, OtSceneHooks.FLAGS_OFFSET, hooks.bits());
            raw.set(Native.U64, OtSceneHooks.GENERATION_OFFSET, generation);
            raw.set(Native.F64, OtSceneHooks.INITIAL_WIDTH_OFFSET, initialWidth);
            raw.set(Native.F64, OtSceneHooks.INITIAL_HEIGHT_OFFSET, initialHeight);
            OpenTuiException.check("ot_scene_set_hooks", OpenTuiSymbols.ot_scene_set_hooks(ctx, h, raw));
            hookGeneration = Math.max(hookGeneration, generation);
        } finally {
            scratch.reset(mark);
        }
    }

    /** Registers frame hooks with the next generation. */
    public void setHooks(Hooks hooks) {
        setHooks(hooks, hookGeneration + 1, 0, 0);
    }

    public void setPaint(Paint paint) {
        Objects.requireNonNull(paint, "paint");
        MemorySegment h = h();
        if (SceneStaging.canStagePaint(paint)) {
            if (paint.equals(stagedPaint)) {
                return;
            }
            boolean translated = Double.doubleToRawLongBits(paint.translateX())
                    != Double.doubleToRawLongBits(stagedPaint.translateX())
                    || Double.doubleToRawLongBits(paint.translateY())
                    != Double.doubleToRawLongBits(stagedPaint.translateY());
            session.staging().stagePaintDiff(session, h, stagedPaint, paint);
            stagedPaint = paint;
            if (translated) {
                session.bumpLayoutRevision();
            }
            return;
        }
        session.flushStaged();
        MemorySegment ctx = ctx();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtScenePaintOptions.allocate(scratch);
            raw.set(Native.U32, OtScenePaintOptions.Z_INDEX_OFFSET, paint.zIndex());
            raw.set(Native.F32, OtScenePaintOptions.OPACITY_OFFSET, paint.opacity());
            raw.set(Native.F64, OtScenePaintOptions.TRANSLATE_X_OFFSET, paint.translateX());
            raw.set(Native.F64, OtScenePaintOptions.TRANSLATE_Y_OFFSET, paint.translateY());
            raw.set(Native.U32, OtScenePaintOptions.BORDER_SIDES_OFFSET, paint.border().bits());
            raw.set(Native.U32, OtScenePaintOptions.SHOULD_FILL_OFFSET, Native.bool(paint.fill()));
            Native.color(raw, OtScenePaintOptions.BACKGROUND_OFFSET, paint.background());
            Native.color(raw, OtScenePaintOptions.BORDER_COLOR_OFFSET, paint.borderColor());
            raw.set(Native.U32, OtScenePaintOptions.BORDER_STYLE_OFFSET, paint.borderStyle().raw());
            raw.set(Native.U32, OtScenePaintOptions.FOCUSABLE_OFFSET, Native.bool(paint.focusable()));
            Native.color(raw, OtScenePaintOptions.FOCUSED_BORDER_COLOR_OFFSET, paint.focusedBorderColor());
            OpenTuiException.check("ot_scene_set_paint", OpenTuiSymbols.ot_scene_set_paint(ctx, h, raw));
            stagedPaint = paint;
            session.bumpLayoutRevision();
        } finally {
            scratch.reset(mark);
        }
    }

    public void setBoxDetails(BoxDetails details) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneBoxDetails.allocate(scratch);
            raw.set(Native.U32, OtSceneBoxDetails.TITLE_ALIGNMENT_OFFSET, details.titleAlignment().raw());
            raw.set(Native.U32, OtSceneBoxDetails.BOTTOM_TITLE_ALIGNMENT_OFFSET, details.bottomTitleAlignment().raw());
            int flags = 0;
            if (details.titleColor() != null) {
                flags |= 1;
                Native.color(raw, OtSceneBoxDetails.TITLE_COLOR_OFFSET, details.titleColor());
            }
            int[] chars = details.borderChars();
            if (chars != null) {
                flags |= 2;
                for (int i = 0; i < 11; i++) {
                    raw.set(Native.U32, OtSceneBoxDetails.BORDER_CHARACTERS_OFFSET + 4L * i, chars[i]);
                }
            }
            raw.set(Native.U32, OtSceneBoxDetails.FLAGS_OFFSET, flags);
            byte[] title = Native.utf8(details.title());
            byte[] bottom = Native.utf8(details.bottomTitle());
            OpenTuiException.check("ot_scene_set_box_details", OpenTuiSymbols.ot_scene_set_box_details(ctx, h, raw,
                    Native.bytes(scratch, title), title.length, Native.bytes(scratch, bottom), bottom.length));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Replaces a {@link NodeKind#BOX} node's per-side border overrides; {@link BoxSides#NONE} clears them. */
    public void setBoxSides(BoxSides sides) {
        Objects.requireNonNull(sides, "sides");
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneBoxSides.allocate(scratch);
            boxSide(raw, 0, sides.leftStyle(), sides.leftColor());
            boxSide(raw, 1, sides.bottomStyle(), sides.bottomColor());
            boxSide(raw, 2, sides.rightStyle(), sides.rightColor());
            boxSide(raw, 3, sides.topStyle(), sides.topColor());
            OpenTuiException.check("ot_scene_set_box_sides", OpenTuiSymbols.ot_scene_set_box_sides(ctx, h, raw));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Writes the overrides of the side whose {@code OT_BORDER_*} bit is {@code 1 << side}. */
    private static void boxSide(MemorySegment raw, int side, BorderStyle style, Color color) {
        if (style != null) {
            OtSceneBoxSides.styleSides(raw, OtSceneBoxSides.styleSides(raw) | 1 << side);
            raw.set(Native.U32, OtSceneBoxSides.STYLES_OFFSET + 4L * side, style.raw());
        }
        if (color != null) {
            OtSceneBoxSides.colorSides(raw, OtSceneBoxSides.colorSides(raw) | 1 << side);
            Native.color(raw, OtSceneBoxSides.LEFT_COLOR_OFFSET + 8L * side, color);
        }
    }

    /** Stores this node as the scene's focus target, or clears it if it is the target. */
    public void setFocus(boolean focused) {
        session.flushStaged();
        OpenTuiException.check("ot_scene_set_focus", OpenTuiSymbols.ot_scene_set_focus(ctx(), h(), Native.bool(focused)));
    }

    /** Shows a buffer's cells at a {@link NodeKind#CUSTOM} node's position each frame, or stops with {@code null}. */
    public void setSurface(Buffer buffer) {
        session.flushStaged();
        OpenTuiException.check("ot_scene_set_surface", OpenTuiSymbols.ot_scene_set_surface(ctx(), h(), opt(buffer)));
    }

    /** Paints only the direct children that overlap {@code viewport}; {@code null} disables filtering. */
    public void setViewport(Node viewport) {
        session.flushStaged();
        OpenTuiException.check("ot_scene_set_viewport", OpenTuiSymbols.ot_scene_set_viewport(ctx(), h(), opt(viewport)));
    }

    // ---- text --------------------------------------------------------------------------------------------------------

    /** Replaces the text of a text node. */
    public void setText(String text) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Native.withText(context, "ot_scene_set_text", text,
                (bytes, length) -> OpenTuiSymbols.ot_scene_set_text(ctx, h, bytes, length));
    }

    /** Replaces the text with styled spans; links become OSC 8 hyperlinks. */
    public void setSpans(List<Span> spans) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            SpanEncoding encoded = SpanEncoding.encode(scratch, spans, true);
            if (encoded.chunkCount == 0) {
                setText("");
                return;
            }
            OpenTuiException.check("ot_scene_set_styled_text", OpenTuiSymbols.ot_scene_set_styled_text(ctx, h,
                    encoded.bytes, encoded.byteLength, encoded.chunks, encoded.chunkCount, encoded.urls,
                    encoded.urlLength));
        } finally {
            scratch.reset(mark);
        }
    }

    public void setSpans(Span... spans) {
        setSpans(List.of(spans));
    }

    /** The text, with line endings normalized to LF. */
    public String text() {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.readString(context, "ot_scene_get_text",
                (bytes, capacity, length) -> OpenTuiSymbols.ot_scene_get_text(ctx, h, bytes, capacity, length));
    }

    public void setTextOptions(TextOptions options) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneTextOptions.allocate(scratch);
            Native.color(raw, OtSceneTextOptions.FOREGROUND_OFFSET, options.fg());
            Native.color(raw, OtSceneTextOptions.BACKGROUND_OFFSET, options.bg());
            raw.set(Native.U32, OtSceneTextOptions.ATTRIBUTES_OFFSET, DrawRecords.attrs(options.attributes()));
            raw.set(Native.U32, OtSceneTextOptions.WRAP_MODE_OFFSET, options.wrap().raw());
            raw.set(Native.U32, OtSceneTextOptions.TRUNCATE_OFFSET, Native.bool(options.truncate()));
            raw.set(Native.U32, OtSceneTextOptions.FIRST_LINE_OFFSET_OFFSET, options.firstLineOffset());
            raw.set(Native.F64, OtSceneTextOptions.SCROLL_X_OFFSET, options.scrollX());
            raw.set(Native.F64, OtSceneTextOptions.SCROLL_Y_OFFSET, options.scrollY());
            raw.set(Native.U32, OtSceneTextOptions.TAB_INDICATOR_OFFSET, options.tabIndicator());
            if (options.tabColor() != null) {
                raw.set(Native.U32, OtSceneTextOptions.TAB_COLOR_SET_OFFSET, 1);
                Native.color(raw, OtSceneTextOptions.TAB_COLOR_OFFSET, options.tabColor());
            }
            raw.set(Native.U32, OtSceneTextOptions.TEXT_ALIGN_OFFSET, options.align().raw());
            OpenTuiException.check("ot_scene_set_text_options", OpenTuiSymbols.ot_scene_set_text_options(ctx, h, raw));
        } finally {
            scratch.reset(mark);
        }
    }

    public TextInfo textInfo() {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneTextInfo.allocate(scratch);
            OpenTuiException.check("ot_scene_get_text_info", OpenTuiSymbols.ot_scene_get_text_info(ctx, h, raw));
            return new TextInfo(raw.get(Native.U32, OtSceneTextInfo.BYTE_COUNT_OFFSET),
                    raw.get(Native.U32, OtSceneTextInfo.TEXT_LENGTH_OFFSET),
                    raw.get(Native.U32, OtSceneTextInfo.LINE_COUNT_OFFSET),
                    raw.get(Native.U32, OtSceneTextInfo.VIRTUAL_LINE_COUNT_OFFSET),
                    raw.get(Native.U32, OtSceneTextInfo.WIDTH_COLS_MAX_OFFSET));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Virtual (wrapped) lines from {@code firstLine}, at most {@code maxLines} of them. */
    public List<VisualLine> textLines(int firstLine, int maxLines) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment total = Native.u32Out(scratch);
            OpenTuiException.check("ot_scene_get_text_lines",
                    OpenTuiSymbols.ot_scene_get_text_lines(ctx, h, firstLine, MemorySegment.NULL, 0, total));
            int capacity = Math.min(maxLines, Native.u32(total) - firstLine);
            if (capacity <= 0) {
                return List.of();
            }
            MemorySegment lines = OtSceneTextLine.allocateArray(scratch, capacity);
            OpenTuiException.check("ot_scene_get_text_lines",
                    OpenTuiSymbols.ot_scene_get_text_lines(ctx, h, firstLine, lines, capacity, total));
            return VisualLine.readLines(lines, Math.min(capacity, Native.u32(total) - firstLine));
        } finally {
            scratch.reset(mark);
        }
    }

    /**
     * The byte, in the text last set, where the grapheme the latest finished frame drew at screen cell
     * {@code (x, y)} starts, or -1.
     */
    public int textByteAt(int x, int y) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        // UINT32_MAX reads as -1
        return Native.queryU32(context, "ot_scene_get_text_byte_at",
                out -> OpenTuiSymbols.ot_scene_get_text_byte_at(ctx, h, x, y, out));
    }

    private boolean selection(int operation, int unit, int anchorX, int anchorY, int focusX, int focusY,
            SelectionColors colors) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneTextSelectionOptions.allocate(scratch);
            raw.set(Native.U32, OtSceneTextSelectionOptions.OPERATION_OFFSET, operation);
            raw.set(Native.U32, OtSceneTextSelectionOptions.BEHAVIOR_OFFSET, unit);
            raw.set(Native.U32, OtSceneTextSelectionOptions.ANCHOR_X_OFFSET, anchorX);
            raw.set(Native.U32, OtSceneTextSelectionOptions.ANCHOR_Y_OFFSET, anchorY);
            raw.set(Native.U32, OtSceneTextSelectionOptions.FOCUS_X_OFFSET, focusX);
            raw.set(Native.U32, OtSceneTextSelectionOptions.FOCUS_Y_OFFSET, focusY);
            int flags = 0;
            if (colors != null && colors.bg() != null) {
                flags |= OpenTuiConstants.OT_SCENE_TEXT_SELECTION_BACKGROUND;
                Native.color(raw, OtSceneTextSelectionOptions.BACKGROUND_OFFSET, colors.bg());
            }
            if (colors != null && colors.fg() != null) {
                flags |= OpenTuiConstants.OT_SCENE_TEXT_SELECTION_FOREGROUND;
                Native.color(raw, OtSceneTextSelectionOptions.FOREGROUND_OFFSET, colors.fg());
            }
            raw.set(Native.U32, OtSceneTextSelectionOptions.FLAGS_OFFSET, flags);
            MemorySegment changed = Native.u32Out(scratch);
            OpenTuiException.check("ot_scene_set_text_selection",
                    OpenTuiSymbols.ot_scene_set_text_selection(ctx, h, raw, changed));
            return Native.u32(changed) != 0;
        } finally {
            scratch.reset(mark);
        }
    }

    /** Starts a selection between two node-local cells, as a mouse press does. Returns whether it changed. */
    public boolean setTextSelection(int anchorX, int anchorY, int focusX, int focusY, SelectionUnit unit,
            SelectionColors colors) {
        return selection(OpenTuiConstants.OT_SCENE_TEXT_SELECTION_SET, unit.raw(), anchorX, anchorY, focusX, focusY,
                colors);
    }

    /** Extends the selection, keeping its anchor, as a mouse drag does. Returns whether it changed. */
    public boolean updateTextSelection(int anchorX, int anchorY, int focusX, int focusY, SelectionUnit unit,
            SelectionColors colors) {
        return selection(OpenTuiConstants.OT_SCENE_TEXT_SELECTION_UPDATE, unit.raw(), anchorX, anchorY, focusX,
                focusY, colors);
    }

    public boolean resetTextSelection() {
        return selection(OpenTuiConstants.OT_SCENE_TEXT_SELECTION_RESET, 0, 0, 0, 0, 0, null);
    }

    /** Changes only the selection's colors. */
    public boolean setTextSelectionColors(SelectionColors colors) {
        return selection(OpenTuiConstants.OT_SCENE_TEXT_SELECTION_COLORS, 0, 0, 0, 0, 0, colors);
    }

    /** The selected range in display-column offsets, or {@code null}. */
    public TextRange textSelection() {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment out = scratch.allocate(ValueLayout.JAVA_LONG);
            OpenTuiException.check("ot_scene_get_text_selection",
                    OpenTuiSymbols.ot_scene_get_text_selection(ctx, h, out));
            long packed = out.get(ValueLayout.JAVA_LONG, 0);
            return packed == -1L ? null : new TextRange((int) (packed >>> 32), (int) packed);
        } finally {
            scratch.reset(mark);
        }
    }

    public boolean hasTextSelection() {
        return textSelection() != null;
    }

    public String getSelectedText() {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.readString(context, "ot_scene_get_selected_text", (bytes, capacity, length) ->
                OpenTuiSymbols.ot_scene_get_selected_text(ctx, h, bytes, capacity, length));
    }

    // ---- slider and arrow --------------------------------------------------------------------------------------------

    public void setSlider(SliderOptions options) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneSliderOptions.allocate(scratch);
            raw.set(Native.U32, OtSceneSliderOptions.ORIENTATION_OFFSET, Native.bool(options.vertical()));
            raw.set(Native.F64, OtSceneSliderOptions.MIN_OFFSET, options.min());
            raw.set(Native.F64, OtSceneSliderOptions.MAX_OFFSET, options.max());
            raw.set(Native.F64, OtSceneSliderOptions.VALUE_OFFSET, options.value());
            raw.set(Native.F64, OtSceneSliderOptions.VIEWPORT_SIZE_OFFSET, options.viewportSize());
            Native.color(raw, OtSceneSliderOptions.FOREGROUND_OFFSET, options.fg());
            Native.color(raw, OtSceneSliderOptions.BACKGROUND_OFFSET, options.bg());
            OpenTuiException.check("ot_scene_set_slider", OpenTuiSymbols.ot_scene_set_slider(ctx, h, raw));
        } finally {
            scratch.reset(mark);
        }
    }

    public SliderThumb sliderThumb() {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneSliderThumb.allocate(scratch);
            OpenTuiException.check("ot_scene_get_slider_thumb",
                    OpenTuiSymbols.ot_scene_get_slider_thumb(ctx, h, raw));
            return new SliderThumb(raw.get(Native.F64, OtSceneSliderThumb.SIZE_OFFSET),
                    raw.get(Native.F64, OtSceneSliderThumb.START_OFFSET));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Configures an arrow node. A non-null {@code glyph} replaces the standard triangle for the direction. */
    public void setArrow(ArrowOptions options, String glyph) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneArrowOptions.allocate(scratch);
            raw.set(Native.U32, OtSceneArrowOptions.DIRECTION_OFFSET, options.direction().raw());
            raw.set(Native.U32, OtSceneArrowOptions.ATTRIBUTES_OFFSET, DrawRecords.attrs(options.attributes()));
            Native.color(raw, OtSceneArrowOptions.FOREGROUND_OFFSET, options.fg());
            Native.color(raw, OtSceneArrowOptions.BACKGROUND_OFFSET, options.bg());
            byte[] text = Native.utf8OrNull(glyph);
            OpenTuiException.check("ot_scene_set_arrow", OpenTuiSymbols.ot_scene_set_arrow(ctx, h, raw,
                    Native.bytesOrNull(scratch, text), Native.length(text)));
        } finally {
            scratch.reset(mark);
        }
    }

    // ---- scroll ------------------------------------------------------------------------------------------------------

    public void setScroll(ScrollOptions options) {
        setScroll(options, null, null);
    }

    /**
     * Configures a scroll node with explicit bars: {@code horizontal} is the bottom bar and {@code vertical} the right
     * one. {@code null} leaves a bar at its zeroed native defaults.
     */
    public void setScroll(ScrollOptions options, ScrollBarOptions horizontal, ScrollBarOptions vertical) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneScrollOptions.allocate(scratch);
            raw.set(Native.U32, OtSceneScrollOptions.AXES_OFFSET, options.axes());
            raw.set(Native.U32, OtSceneScrollOptions.FOLLOW_OFFSET, options.follow());
            raw.set(Native.U32, OtSceneScrollOptions.CULLING_OFFSET, Native.bool(options.culling()));
            raw.set(Native.U32, OtSceneScrollOptions.FILLS_OFFSET, options.fills());
            float[] padding = options.padding();
            for (int i = 0; i < 4; i++) {
                raw.set(Native.F32, OtSceneScrollOptions.PADDING_OFFSET + 4L * i, padding[i]);
            }
            Native.color(raw, OtSceneScrollOptions.WRAPPER_BACKGROUND_OFFSET, options.wrapperBackground());
            Native.color(raw, OtSceneScrollOptions.VIEWPORT_BACKGROUND_OFFSET, options.viewportBackground());
            Native.color(raw, OtSceneScrollOptions.CONTENT_BACKGROUND_OFFSET, options.contentBackground());
            ScrollBarOptions[] bars = {horizontal, vertical};
            for (int i = 0; i < 2; i++) {
                ScrollBarOptions bar = bars[i];
                if (bar == null) {
                    continue;
                }
                MemorySegment slot = OtSceneScrollOptions.barsAt(raw, i);
                slot.set(Native.U32, OtSceneScrollBarOptions.POLICY_OFFSET, bar.policy());
                slot.set(Native.U32, OtSceneScrollBarOptions.PLACEMENT_OFFSET, bar.placement());
                slot.set(Native.U32, OtSceneScrollBarOptions.THICKNESS_OFFSET, bar.thickness());
                slot.set(Native.U32, OtSceneScrollBarOptions.GAP_OFFSET, bar.gap());
                slot.set(Native.U32, OtSceneScrollBarOptions.ARROWS_OFFSET, Native.bool(bar.arrows()));
                Native.color(slot, OtSceneScrollBarOptions.TRACK_FOREGROUND_OFFSET, bar.thumb());
                Native.color(slot, OtSceneScrollBarOptions.TRACK_BACKGROUND_OFFSET, bar.track());
            }
            OpenTuiException.check("ot_scene_set_scroll", OpenTuiSymbols.ot_scene_set_scroll(ctx, h, raw));
            session.bumpLayoutRevision();
        } finally {
            scratch.reset(mark);
        }
    }

    /** An explicit scroll; {@code flags} are {@code OT_SCENE_SCROLL_RELATIVE_X/Y} and {@code OT_SCENE_SCROLL_REAPPLY}. */
    public ScrollState scrollTo(double x, double y, int flags) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneScrollState.allocate(scratch);
            OpenTuiException.check("ot_scene_scroll_to", OpenTuiSymbols.ot_scene_scroll_to(ctx, h, x, y, flags, raw));
            session.bumpLayoutRevision();
            return readScroll(raw);
        } finally {
            scratch.reset(mark);
        }
    }

    /**
     * Submits a scroll request ({@code OT_SCENE_SCROLL_REQUEST_INTO_VIEW}, {@code ANCHOR}, or {@code LAYOUT}) for a
     * descendant {@code target} (or {@code null} to clear an anchor / request layout).
     */
    public ScrollState scrollRequest(int kind, Node target, int align, int inset) {
        if (!ScrollRequestKind.isValid(kind)) {
            throw new IllegalArgumentException("invalid scroll request kind: " + kind);
        }
        if (kind == OpenTuiConstants.OT_SCENE_SCROLL_REQUEST_INTO_VIEW) {
            Objects.requireNonNull(target, "target");
            if (!ScrollAlign.isValid(align)) {
                throw new IllegalArgumentException("invalid scroll align: " + align);
            }
            if (inset < 0) {
                throw new IllegalArgumentException("scroll inset must be non-negative: " + inset);
            }
        } else {
            if (align != 0 || inset != 0) {
                throw new IllegalArgumentException("align and inset must be 0 for ANCHOR and LAYOUT requests");
            }
            if (kind == OpenTuiConstants.OT_SCENE_SCROLL_REQUEST_LAYOUT && target != null) {
                throw new IllegalArgumentException("target must be null for LAYOUT scroll requests");
            }
        }
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        MemorySegment targetHandle = target == null ? MemorySegment.NULL : target.h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneScrollState.allocate(scratch);
            OpenTuiException.check("ot_scene_scroll_request",
                    OpenTuiSymbols.ot_scene_scroll_request(ctx, h, kind, targetHandle, align, inset, raw));
            session.bumpLayoutRevision();
            return readScroll(raw);
        } finally {
            scratch.reset(mark);
        }
    }

    /** Scrolls to bring descendant {@code target} into view using the given alignment and non-negative inset. */
    public ScrollState scrollIntoView(Node target, ScrollAlign align, int inset) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(align, "align");
        return scrollRequest(OpenTuiConstants.OT_SCENE_SCROLL_REQUEST_INTO_VIEW, target, align.raw(), inset);
    }

    /** Anchors the scroll viewport to descendant {@code target}, or clears the anchor with {@code null}. */
    public ScrollState scrollAnchor(Node target) {
        return scrollRequest(OpenTuiConstants.OT_SCENE_SCROLL_REQUEST_ANCHOR, target, 0, 0);
    }

    /** Requests a layout-driven scroll adjustment on the next frame. */
    public ScrollState requestLayoutScroll() {
        return scrollRequest(OpenTuiConstants.OT_SCENE_SCROLL_REQUEST_LAYOUT, null, 0, 0);
    }

    public ScrollState scrollState() {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneScrollState.allocate(scratch);
            OpenTuiException.check("ot_scene_get_scroll", OpenTuiSymbols.ot_scene_get_scroll(ctx, h, raw));
            return readScroll(raw);
        } finally {
            scratch.reset(mark);
        }
    }

    private static ScrollState readScroll(MemorySegment raw) {
        double[] content = new double[4];
        double[] viewport = new double[4];
        for (int i = 0; i < 4; i++) {
            content[i] = raw.get(Native.F64, OtSceneScrollState.CONTENT_OFFSET + 8L * i);
            viewport[i] = raw.get(Native.F64, OtSceneScrollState.VIEWPORT_OFFSET + 8L * i);
        }
        ScrollBarState horizontal = readScrollBar(OtSceneScrollState.barsAt(raw, 0));
        ScrollBarState vertical = readScrollBar(OtSceneScrollState.barsAt(raw, 1));
        return new ScrollState(raw.get(Native.U32, OtSceneScrollState.STUCK_OFFSET) != 0,
                raw.get(Native.U32, OtSceneScrollState.CHANGES_OFFSET),
                raw.get(Native.U64, OtSceneScrollState.GENERATION_OFFSET),
                raw.get(Native.F64, OtSceneScrollState.OFFSET_OFFSET),
                raw.get(Native.F64, OtSceneScrollState.OFFSET_OFFSET + 8),
                raw.get(Native.F64, OtSceneScrollState.MAX_OFFSET),
                raw.get(Native.F64, OtSceneScrollState.MAX_OFFSET + 8), content, viewport, horizontal, vertical);
    }

    private static ScrollBarState readScrollBar(MemorySegment bar) {
        double[] track = new double[4];
        double[] startArrow = new double[4];
        double[] endArrow = new double[4];
        for (int i = 0; i < 4; i++) {
            track[i] = OtSceneScrollBarState.trackAt(bar, i);
            startArrow[i] = OtSceneScrollBarState.startArrowAt(bar, i);
            endArrow[i] = OtSceneScrollBarState.endArrowAt(bar, i);
        }
        return new ScrollBarState(OtSceneScrollBarState.visible(bar) != 0, track, startArrow, endArrow,
                OtSceneScrollBarState.thumbStart(bar), OtSceneScrollBarState.thumbSize(bar));
    }

    // ---- bound views -------------------------------------------------------------------------------------------------

    /** Binds an editor view to a {@link NodeKind#EDITOR} node, or unbinds with {@code null}. */
    public void setEditorView(EditorView view) {
        session.flushStaged();
        OpenTuiException.check("ot_scene_set_editor_view", OpenTuiSymbols.ot_scene_set_editor_view(ctx(), h(), opt(view)));
    }

    /**
     * Sets an {@link NodeKind#EDITOR} node's cursor: whether native paint shows it while the node is the scene's focus
     * target, its shape, blinking, and color. {@code pointer} is the mouse pointer over the node, or {@code null} to
     * leave it unchanged.
     */
    public void setEditorOptions(boolean showCursor, CursorStyle style, boolean blinking, Color color,
            MousePointer pointer) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtSceneEditorOptions.allocate(scratch);
            raw.set(Native.U32, OtSceneEditorOptions.SHOW_CURSOR_OFFSET, Native.bool(showCursor));
            raw.set(Native.U32, OtSceneEditorOptions.STYLE_OFFSET,
                    Objects.requireNonNullElse(style, CursorStyle.BLOCK).raw());
            raw.set(Native.U32, OtSceneEditorOptions.BLINKING_OFFSET, Native.bool(blinking));
            Native.color(raw, OtSceneEditorOptions.COLOR_OFFSET, Objects.requireNonNullElse(color, Color.DEFAULT_FG));
            raw.set(Native.U32, OtSceneEditorOptions.MOUSE_POINTER_OFFSET,
                    pointer == null ? OpenTuiConstants.OT_MOUSE_POINTER_UNCHANGED : pointer.raw());
            OpenTuiException.check("ot_scene_set_editor_options",
                    OpenTuiSymbols.ot_scene_set_editor_options(ctx, h, raw));
        } finally {
            scratch.reset(mark);
        }
    }

    /** Binds a text view to a {@link NodeKind#TEXT_VIEW} node, or unbinds with {@code null}. */
    public void setTextView(TextView view) {
        session.flushStaged();
        OpenTuiException.check("ot_scene_set_text_view", OpenTuiSymbols.ot_scene_set_text_view(ctx(), h(), opt(view)));
    }

    /** Shows an image in a {@link NodeKind#IMAGE} node, or clears it with {@code null}. */
    public void setImage(ImageResource image, ImageDrawOptions options) {
        setImage(image, options, null);
    }

    /** As {@link #setImage(ImageResource, ImageDrawOptions)}, drawing through {@code buffer} unless it is null. */
    public void setImage(ImageResource image, ImageDrawOptions options, Buffer buffer) {
        session.flushStaged();
        ImageDrawOptions resolved = Objects.requireNonNullElse(options, ImageDrawOptions.DEFAULT);
        OpenTuiException.check("ot_scene_set_image", OpenTuiSymbols.ot_scene_set_image(ctx(), h(), opt(image),
                resolved.fit().raw(), resolved.protocol().raw(), opt(buffer)));
    }

    /**
     * Shows only a region of an {@link NodeKind#IMAGE} or {@link NodeKind#VIDEO} node's source, or all of it with
     * {@code null}. The fit applies to the region. Native code shows the whole source for a region outside it; see
     * {@link ImageCrop#checkBounds}. Changing the image or video keeps the crop.
     */
    public void setCrop(ImageCrop crop) {
        session.flushStaged();
        OpenTuiException.check("ot_scene_set_crop", crop == null
                ? OpenTuiSymbols.ot_scene_set_crop(ctx(), h(), 0, 0, 0, 0)
                : OpenTuiSymbols.ot_scene_set_crop(ctx(), h(), crop.left(), crop.top(), crop.width(), crop.height()));
    }

    // ---- video -------------------------------------------------------------------------------------------------------

    /** Sets how a {@link NodeKind#VIDEO} node fits its frames, drawing through {@code buffer} unless it is null. */
    public void setVideo(ImageFit fit, Buffer buffer) {
        session.flushStaged();
        OpenTuiException.check("ot_scene_set_video", OpenTuiSymbols.ot_scene_set_video(ctx(), h(),
                Objects.requireNonNullElse(fit, ImageFit.FIT).raw(), opt(buffer)));
    }

    /**
     * Opens a video file in a {@link NodeKind#VIDEO} node, paused, replacing its player. A {@code null} or empty path
     * closes the player and returns {@code null}. On failure {@link #videoError()} has the detail.
     *
     * <p>Keep painting frames while the video plays: each paint shows the frame due then. The other video calls fail
     * with {@code INVALID_PHASE} while no video is open.
     *
     * @param openAudio whether to play the file's audio; without it no audio device opens
     */
    public VideoInfo videoOpen(String path, boolean openAudio) {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        byte[] bytes = Native.utf8(path);
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtVideoInfo.allocate(scratch);
            OpenTuiException.check("ot_video_open", OpenTuiSymbols.ot_video_open(ctx, h,
                    bytes.length == 0 ? MemorySegment.NULL : Native.bytes(scratch, bytes), bytes.length,
                    openAudio ? 0 : OpenTuiConstants.OT_VIDEO_OPEN_NO_AUDIO, raw));
            if (bytes.length == 0) {
                return null;
            }
            return new VideoInfo(OtVideoInfo.durationUs(raw), OtVideoInfo.width(raw), OtVideoInfo.height(raw),
                    OtVideoInfo.fpsNum(raw), OtVideoInfo.fpsDen(raw), OtVideoInfo.hasAudio(raw) != 0);
        } finally {
            scratch.reset(mark);
        }
    }

    /** Closes the video, if one is open. */
    public void videoClose() {
        videoOpen(null, true);
    }

    public void videoPlay() {
        session.flushStaged();
        OpenTuiException.check("ot_video_play", OpenTuiSymbols.ot_video_play(ctx(), h()));
    }

    public void videoPause() {
        session.flushStaged();
        OpenTuiException.check("ot_video_pause", OpenTuiSymbols.ot_video_pause(ctx(), h()));
    }

    /** Moves playback to a time in microseconds. */
    public void videoSeek(long timeUs) {
        session.flushStaged();
        OpenTuiException.check("ot_video_seek", OpenTuiSymbols.ot_video_seek(ctx(), h(), timeUs));
    }

    public void videoSetLoop(boolean loop) {
        session.flushStaged();
        OpenTuiException.check("ot_video_set_loop", OpenTuiSymbols.ot_video_set_loop(ctx(), h(), Native.bool(loop)));
    }

    public void videoSetMuted(boolean muted) {
        session.flushStaged();
        OpenTuiException.check("ot_video_set_muted",
                OpenTuiSymbols.ot_video_set_muted(ctx(), h(), Native.bool(muted)));
    }

    public void videoSetVolume(float volume) {
        session.flushStaged();
        OpenTuiException.check("ot_video_set_volume", OpenTuiSymbols.ot_video_set_volume(ctx(), h(), volume));
    }

    /** Shows frames earlier (positive) or later than the media clock, by at most 60 seconds. */
    public void videoSetAvSyncOffset(long offsetUs) {
        session.flushStaged();
        OpenTuiException.check("ot_video_set_av_sync_offset",
                OpenTuiSymbols.ot_video_set_av_sync_offset(ctx(), h(), offsetUs));
    }

    /** Caps the presented frame rate, from 1 to 120. The default is 30. */
    public void videoSetMaxFps(int fps) {
        session.flushStaged();
        OpenTuiException.check("ot_video_set_max_fps", OpenTuiSymbols.ot_video_set_max_fps(ctx(), h(), fps));
    }

    /** Advances the media clock and reads the playback state. */
    public VideoState videoState() {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtVideoState.allocate(scratch);
            OpenTuiException.check("ot_video_get_state", OpenTuiSymbols.ot_video_get_state(ctx, h, raw));
            return new VideoState(OtVideoState.currentTimeUs(raw), OtVideoState.framePtsUs(raw),
                    OtVideoState.flags(raw), OtVideoState.qualityTier(raw));
        } finally {
            scratch.reset(mark);
        }
    }

    /** The detail of the last video failure; empty without one. */
    public String videoError() {
        session.flushStaged();
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        return Native.readString(context, "ot_video_get_error",
                (bytes, capacity, length) -> OpenTuiSymbols.ot_video_get_error(ctx, h, bytes, capacity, length));
    }

    @Override
    public String toString() {
        return "Node[" + kind + ", num " + num + (isClosed() ? ", closed" : "") + "]";
    }
}
