package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSessionCursorUpdate;
import java.lang.foreign.MemorySegment;

/**
 * A partial cursor update for {@link Session#setCursor(CursorUpdate)}. {@code null} fields keep their current value.
 * Takes effect with the next accepted frame.
 */
public record CursorUpdate(CursorPosition position, CursorStyle style, Boolean blinking, Color color,
        MousePointer mousePointer) {
    public static final CursorUpdate NONE = new CursorUpdate(null, null, null, null, null);

    /**
     * Positions the terminal cursor at 1-based coordinates {@code (x, y)} (native code clamps values below 1 to 1 and
     * rejects values above 65536).
     */
    public static CursorUpdate at(int x, int y, boolean visible) {
        return NONE.withPosition(new CursorPosition(x, y, visible));
    }

    public CursorUpdate withPosition(CursorPosition value) {
        return new CursorUpdate(value, style, blinking, color, mousePointer);
    }

    public CursorUpdate withStyle(CursorStyle value) {
        return new CursorUpdate(position, value, blinking, color, mousePointer);
    }

    public CursorUpdate withBlinking(boolean value) {
        return new CursorUpdate(position, style, value, color, mousePointer);
    }

    public CursorUpdate withColor(Color value) {
        return new CursorUpdate(position, style, blinking, value, mousePointer);
    }

    public CursorUpdate withMousePointer(MousePointer value) {
        return new CursorUpdate(position, style, blinking, color, value);
    }

    void encode(MemorySegment raw) {
        int fields = 0;
        if (position != null) {
            fields |= OpenTuiConstants.OT_CURSOR_POSITION;
            raw.set(Native.U32, OtSessionCursorUpdate.X_OFFSET, position.x());
            raw.set(Native.U32, OtSessionCursorUpdate.Y_OFFSET, position.y());
            raw.set(Native.U8, OtSessionCursorUpdate.VISIBLE_OFFSET, (byte) (position.visible() ? 1 : 0));
        }
        if (style != null) {
            fields |= OpenTuiConstants.OT_CURSOR_STYLE;
            raw.set(Native.U8, OtSessionCursorUpdate.STYLE_OFFSET, (byte) style.raw());
        }
        if (blinking != null) {
            fields |= OpenTuiConstants.OT_CURSOR_BLINKING;
            raw.set(Native.U8, OtSessionCursorUpdate.BLINKING_OFFSET, (byte) (blinking ? 1 : 0));
        }
        if (color != null) {
            fields |= OpenTuiConstants.OT_CURSOR_COLOR;
            Native.color(raw, OtSessionCursorUpdate.COLOR_OFFSET, color);
        }
        if (mousePointer != null) {
            fields |= OpenTuiConstants.OT_CURSOR_MOUSE_POINTER;
            raw.set(Native.U8, OtSessionCursorUpdate.MOUSE_POINTER_OFFSET, (byte) mousePointer.raw());
        }
        raw.set(Native.U32, OtSessionCursorUpdate.FIELDS_OFFSET, fields);
    }
}
