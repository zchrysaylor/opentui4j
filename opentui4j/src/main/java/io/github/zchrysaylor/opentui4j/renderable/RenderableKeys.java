package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.Modifiers;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

/** Key and wheel handling shared by custom-painted renderables. */
final class RenderableKeys {
    private RenderableKeys() {}

    /** Whether {@code key} is a press or repeat with no modifier other than Shift and the locks. */
    static boolean plainKey(KeyEvent key) {
        return !key.isRelease() && key.modifiers().withoutLocks().without(Modifiers.SHIFT).isEmpty();
    }

    /**
     * Line scrolling by key: Down / j and Up / k scroll a line, PageUp / PageDown {@code page} lines, Home / End to 0
     * and {@code max}. Returns whether the key was one of these.
     */
    static boolean lineScrollKey(KeyEvent key, int page, IntPredicate scrollBy, IntConsumer scrollTo, int max) {
        if (key.code() instanceof KeyCode.Char character) {
            switch (character.codePoint()) {
                case 'j' -> scrollBy.test(1);
                case 'k' -> scrollBy.test(-1);
                default -> {
                    return false;
                }
            }
            return true;
        }
        if (key.code() instanceof KeyCode.Special special) {
            switch (special) {
                case UP -> scrollBy.test(-1);
                case DOWN -> scrollBy.test(1);
                case PAGE_UP -> scrollBy.test(-page);
                case PAGE_DOWN -> scrollBy.test(page);
                case HOME -> scrollTo.accept(0);
                case END -> scrollTo.accept(max);
                default -> {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    /** Scrolls {@link ScrollBoxRenderable#WHEEL_ROWS} lines per wheel step; returns whether the offset moved. */
    static boolean wheelScroll(MouseEvent event, IntPredicate scrollBy) {
        int dy = event.scrollDeltaY();
        return dy != 0 && scrollBy.test(dy * ScrollBoxRenderable.WHEEL_ROWS);
    }
}
