package io.opentui.widget;

import io.opentui.layout.Rect;
import io.opentui.nativeapi.Buffer;
import io.opentui.nativeapi.Context;
import io.opentui.nativeapi.Hooks;
import io.opentui.nativeapi.PaintCell;
import io.opentui.nativeapi.PaintSlot;
import io.opentui.nativeapi.RecordPhase;
import io.opentui.nativeapi.Recorder;
import io.opentui.nativeapi.WidthMethod;
import io.opentui.style.Alignment;
import io.opentui.style.Attributes;
import io.opentui.style.BorderStyle;
import io.opentui.style.Color;
import io.opentui.style.Sides;
import io.opentui.style.Style;
import java.util.Objects;

/**
 * Records drawing for one widget during a frame, as the Rust binding's {@code Painter} does.
 *
 * <p>Coordinates are local cells: {@code (0, 0)} is the widget's top-left corner. Drawing is clipped to the widget and
 * its ancestors' clips. Only valid inside the paint callback it is passed to.
 */
public final class Painter {
    private final Recorder recorder;
    private final PaintSlot slot;
    private final Hooks ownHooks;
    private final Context context;
    private final WidthMethod widthMethod;
    private boolean started;
    private int scissors;

    /** A painter for one slot of a frame's record request. */
    public Painter(Recorder recorder, PaintSlot slot, Hooks ownHooks, Context context, WidthMethod widthMethod) {
        this.recorder = Objects.requireNonNull(recorder, "recorder");
        this.slot = Objects.requireNonNull(slot, "slot");
        this.ownHooks = Objects.requireNonNullElse(ownHooks, Hooks.NONE);
        this.context = context;
        this.widthMethod = Objects.requireNonNullElse(widthMethod, WidthMethod.UNICODE);
    }

    /** The widget's width in cells. */
    public int width() {
        return (int) Math.max(0, slot.paint().width());
    }

    /** The widget's height in cells. */
    public int height() {
        return (int) Math.max(0, slot.paint().height());
    }

    /** The widget's paint geometry in screen cells. */
    public Rect rect() {
        return slot.paint();
    }

    /** The slot this painter records for. */
    public PaintSlot slot() {
        return slot;
    }

    /** The widget's top-left screen column. */
    public int originX() {
        return (int) Math.floor(slot.paint().screenX());
    }

    /** The widget's top-left screen row. */
    public int originY() {
        return (int) Math.floor(slot.paint().screenY());
    }

    /** The display width of {@code text} in cells, as native drawing measures it. */
    public int textWidth(String text) {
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
            // Native paint order: before the body, the body, then after. Use the latest phase the widget registered.
            int ownBits = ownHooks.bits() & slot.hooks().bits();
            Hooks hooks = ownBits == 0 ? slot.hooks() : new Hooks(ownBits);
            RecordPhase phase = hooks.contains(Hooks.RENDER_AFTER)
                    ? RecordPhase.AFTER
                    : hooks.contains(Hooks.RENDER_SELF) ? RecordPhase.BODY : RecordPhase.BEFORE;
            recorder.begin(slot.index(), phase);
            recorder.pushScissor(originX(), originY(), width(), height());
            started = true;
        }
        return recorder;
    }

    /** Fills the whole widget with {@code background}. */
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
        if (width <= 0 || height <= 0 || cells.length == 0) {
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
    }

    public void popOpacity() {
        start().popOpacity();
    }

    /** The recorder, for drawing this class does not wrap. Coordinates there are absolute screen cells. */
    public Recorder recorder() {
        return start();
    }
}
