package io.github.zchrysaylor.opentui4j.theme;

import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The colors a terminal reported for its palette (OSC 4) and its special colors (OSC 10-17 and 19). A color the terminal
 * did not report is {@code null}.
 *
 * @param palette always {@link #PALETTE_SIZE} slots, unmodifiable; shorter lists are padded with {@code null}
 */
public record TerminalColors(List<Color> palette, Color defaultForeground, Color defaultBackground, Color cursorColor,
        Color mouseForeground, Color mouseBackground, Color tekForeground, Color tekBackground,
        Color highlightBackground, Color highlightForeground) {
    public static final int PALETTE_SIZE = 256;
    /** No color reported. */
    public static final TerminalColors EMPTY =
            new TerminalColors(null, null, null, null, null, null, null, null, null, null);

    public TerminalColors {
        List<Color> slots = new ArrayList<>(Objects.requireNonNullElse(palette, List.of()));
        if (slots.size() > PALETTE_SIZE) {
            throw new IllegalArgumentException("a terminal palette has at most " + PALETTE_SIZE + " colors, got "
                    + slots.size());
        }
        slots.addAll(Collections.nCopies(PALETTE_SIZE - slots.size(), null));
        palette = Collections.unmodifiableList(slots);
    }

    /** The reported color of palette slot {@code index}, 0 through 255, or {@code null}. */
    public Color color(int index) {
        return palette.get(Objects.checkIndex(index, PALETTE_SIZE));
    }

    /** As {@link #color(int)}, with the standard xterm color for a slot the terminal did not report. */
    public Color colorOrDefault(int index) {
        Color color = color(index);
        return color != null ? color : Color.hex(Color.ansi256(index));
    }

    /** Whether the terminal reported no color at all. */
    public boolean isEmpty() {
        return equals(EMPTY);
    }
}
