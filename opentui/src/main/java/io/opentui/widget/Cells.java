package io.opentui.widget;

import io.opentui.style.Alignment;

/** Cell-width helpers for custom-painted widgets. Counts one cell per code point. */
final class Cells {
    private Cells() {}

    static int width(String text) {
        return text.codePointCount(0, text.length());
    }

    /** {@code text} cut to {@code width} cells, ending in an ellipsis when cut. */
    static String truncate(String text, int width) {
        if (width <= 0) {
            return "";
        }
        int length = width(text);
        if (length <= width) {
            return text;
        }
        if (width == 1) {
            return "…";
        }
        return text.substring(0, text.offsetByCodePoints(0, width - 1)) + "…";
    }

    /** {@code text} fitted into {@code width} cells with {@code align}, padded with spaces. */
    static String fit(String text, int width, Alignment align) {
        String cut = truncate(text, width);
        int room = width - width(cut);
        if (room <= 0) {
            return cut;
        }
        return switch (align) {
            case RIGHT -> " ".repeat(room) + cut;
            case CENTER -> " ".repeat(room / 2) + cut + " ".repeat(room - room / 2);
            default -> cut + " ".repeat(room);
        };
    }
}
