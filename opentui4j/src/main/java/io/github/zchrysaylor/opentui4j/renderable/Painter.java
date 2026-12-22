package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Buffer;
import io.github.zchrysaylor.opentui4j.nativeapi.Context;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.PaintCell;
import io.github.zchrysaylor.opentui4j.nativeapi.PaintSlot;
import io.github.zchrysaylor.opentui4j.nativeapi.RecordPhase;
import io.github.zchrysaylor.opentui4j.nativeapi.Recorder;
import io.github.zchrysaylor.opentui4j.nativeapi.WidthMethod;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Sides;
import io.github.zchrysaylor.opentui4j.style.Style;
import java.util.Objects;

/**
 * Records drawing for one paint phase of one renderable during a frame.
 *
 * <p>Coordinates are local cells: {@code (0, 0)} is the renderable's top-left corner. Drawing is clipped to the
 * renderable and its ancestors' clips. Only valid inside the paint callback it is passed to.
 */
public final class Painter {
    private final Recorder recorder;
    private final PaintSlot slot;
    private final RecordPhase phase;
    private final Context context;
    private final WidthMethod widthMethod;
    private boolean started;
    private int scissors;
    private int opacities;

    /** A painter for the latest phase of {@code slot} that {@code ownHooks} registers. */
    public Painter(Recorder recorder, PaintSlot slot, Hooks ownHooks, Context context, WidthMethod widthMethod) {
        this(recorder, slot, latestPhase(slot, ownHooks), context, widthMethod);
    }

    /** A painter for one phase of one slot of a frame's record request. */
    public Painter(Recorder recorder, PaintSlot slot, RecordPhase phase, Context context, WidthMethod widthMethod) {
        this.recorder = Objects.requireNonNull(recorder, "recorder");
        this.slot = Objects.requireNonNull(slot, "slot");
        this.phase = Objects.requireNonNull(phase, "phase");
        this.context = context;
        this.widthMethod = Objects.requireNonNullElse(widthMethod, WidthMethod.UNICODE);
    }

    private static RecordPhase latestPhase(PaintSlot slot, Hooks ownHooks) {
        int ownBits = ownHooks == null ? 0 : ownHooks.bits() & slot.hooks().bits();
        Hooks hooks = ownBits == 0 ? slot.hooks() : new Hooks(ownBits);
        return hooks.contains(Hooks.RENDER_AFTER)
                ? RecordPhase.AFTER
                : hooks.contains(Hooks.RENDER_SELF) ? RecordPhase.BODY : RecordPhase.BEFORE;
    }

    /** The paint phase this painter records. */
    public RecordPhase phase() {
        return phase;
    }

    /** The renderable's width in cells. */
    public int width() {
        return (int) Math.max(0, slot.paint().width());
    }

    /** The renderable's height in cells. */
    public int height() {
        return (int) Math.max(0, slot.paint().height());
    }

    /** The renderable's paint geometry in screen cells. */
    public Rect rect() {
        return slot.paint();
    }

    /** The slot this painter records for. */
    public PaintSlot slot() {
        return slot;
    }

    /** The renderable's top-left screen column. */
    public int originX() {
        return (int) Math.floor(slot.paint().screenX());
    }

    /** The renderable's top-left screen row. */
    public int originY() {
        return (int) Math.floor(slot.paint().screenY());
    }

    /** The display width of {@code text} in cells, as native drawing measures it. */
    public int textWidth(String text) {
        Objects.requireNonNull(text, "text");
        if (context == null) {
            return text.codePointCount(0, text.length());
        }
        try {
            return context.textWidth(text, widthMethod);
        } catch (RuntimeException error) {
            return text.codePointCount(0, text.length());
        }
    }

    /** Whether anything was recorded. */
    public boolean hasRecorded() {
        return started;
    }

    private Recorder start() {
        if (!started) {
            recorder.begin(slot.index(), phase);
            recorder.pushScissor(originX(), originY(), width(), height());
            started = true;
        }
        return recorder;
    }

    /** Fills the whole renderable with {@code background}. */
    public void clear(Color background) {
        fillRect(0, 0, width(), height(), background);
    }

    public void fillRect(int x, int y, int width, int height, Color background) {
        if (width <= 0 || height <= 0) {
            return;
        }
        start().fillRect(originX() + x, originY() + y, width, height, background);
    }

    /**
     * Draws one row of text. A {@code null} foreground uses the terminal's default; a {@code null} background keeps
     * the cells' existing background.
     */
    public void drawText(String text, int x, int y, Color fg, Color bg, Attributes attributes) {
        if (text == null || text.isEmpty()) {
            return;
        }
        start().drawText(text, originX() + x, originY() + y, fg, bg,
                Objects.requireNonNullElse(attributes, Attributes.NONE));
    }

    public void drawText(String text, int x, int y, Color fg) {
        drawText(text, x, y, fg, null, Attributes.NONE);
    }

    public void drawText(String text, int x, int y, Style style) {
        if (text == null || text.isEmpty()) {
            return;
        }
        start().drawText(text, originX() + x, originY() + y, style);
    }

    /** Draws one single-cell character. */
    public void drawCell(int x, int y, int codePoint, Style style) {
        start().drawCell(originX() + x, originY() + y, codePoint, style, true);
    }

    public void drawBox(int x, int y, int width, int height, BorderStyle style, Color borderColor) {
        drawBox(x, y, width, height, Sides.ALL, style, borderColor, Color.TRANSPARENT, false, "", Alignment.LEFT);
    }

    public void drawBox(int x, int y, int width, int height, Sides sides, BorderStyle style, Color borderColor,
            Color background, boolean fill, String title, Alignment titleAlignment) {
        if (width <= 0 || height <= 0) {
            return;
        }
        start().drawBox(originX() + x, originY() + y, width, height, sides, style, borderColor, background, fill,
                Objects.requireNonNullElse(title, ""), Objects.requireNonNullElse(titleAlignment, Alignment.LEFT));
    }

    /** Draws cells in rows of {@code width}, row-major, each a blended single-cell character. */
    public void drawCells(int x, int y, int width, int height, PaintCell[] cells) {
        if (width <= 0 || height <= 0 || cells == null || cells.length == 0) {
            return;
        }
        start().drawCells(originX() + x, originY() + y, width, height, cells);
    }

    /** Copies an offscreen buffer's cells with its top-left cell at a local position. */
    public void drawBuffer(Buffer buffer, int x, int y) {
        start().drawBuffer(buffer, originX() + x, originY() + y);
    }

    /** Clips later drawing to a local rectangle until {@link #popScissor()}. */
    public void pushScissor(int x, int y, int width, int height) {
        start().pushScissor(originX() + x, originY() + y, Math.max(0, width), Math.max(0, height));
        scissors++;
    }

    public void popScissor() {
        if (scissors == 0) {
            throw new IllegalStateException("popScissor without a matching pushScissor");
        }
        scissors--;
        start().popScissor();
    }

    /** Multiplies the opacity of later drawing until {@link #popOpacity()}. */
    public void pushOpacity(float opacity) {
        start().pushOpacity(opacity);
        opacities++;
    }

    public void popOpacity() {
        if (opacities == 0) {
            throw new IllegalStateException("popOpacity without a matching pushOpacity");
        }
        opacities--;
        start().popOpacity();
    }

    /** Unwinds any scissors or opacities left open by an earlier callback in the same phase. */
    void unwindStacks() {
        while (scissors > 0) {
            popScissor();
        }
        while (opacities > 0) {
            popOpacity();
        }
    }

    /** The recorder, for drawing this class does not wrap. Coordinates there are absolute screen cells. */
    public Recorder recorder() {
        return start();
    }
}
