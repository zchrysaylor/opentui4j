package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import java.text.BreakIterator;
import java.util.function.ToIntFunction;

/**
 * Display-cell width helpers for custom-painted renderables, stepping by Unicode grapheme clusters and using the
 * native terminal width method when an {@link App} or {@link Painter} is available.
 */
final class Cells {
    private Cells() {}

    static int width(String text) {
        return width(text, Cells::fallbackWidth);
    }

    static int width(App app, String text) {
        if (app == null || app.isClosed()) {
            return width(text);
        }
        return width(text, s -> measureNative(app, s));
    }

    static int width(Painter painter, String text) {
        if (painter == null) {
            return width(text);
        }
        return width(text, painter::textWidth);
    }

    private static int width(String text, ToIntFunction<String> measurer) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return measurer.applyAsInt(text);
    }

    /** {@code text} cut to {@code maxWidth} display cells on grapheme boundaries, ending in an ellipsis when cut. */
    static String truncate(String text, int maxWidth) {
        return truncate(text, maxWidth, Cells::fallbackWidth);
    }

    static String truncate(App app, String text, int maxWidth) {
        if (app == null || app.isClosed()) {
            return truncate(text, maxWidth);
        }
        return truncate(text, maxWidth, s -> measureNative(app, s));
    }

    static String truncate(Painter painter, String text, int maxWidth) {
        if (painter == null) {
            return truncate(text, maxWidth);
        }
        return truncate(text, maxWidth, painter::textWidth);
    }

    private static String truncate(String text, int maxWidth, ToIntFunction<String> measurer) {
        if (text == null || text.isEmpty() || maxWidth <= 0) {
            return "";
        }
        if (measurer.applyAsInt(text) <= maxWidth) {
            return text;
        }
        if (maxWidth == 1) {
            return "…";
        }
        int limit = maxWidth - 1;
        BreakIterator graphemes = BreakIterator.getCharacterInstance();
        graphemes.setText(text);
        int used = 0;
        int end = 0;
        int start = graphemes.first();
        for (int next = graphemes.next(); next != BreakIterator.DONE; start = next, next = graphemes.next()) {
            String cluster = text.substring(start, next);
            int w = measurer.applyAsInt(cluster);
            if (used + w > limit) {
                break;
            }
            used += w;
            end = next;
        }
        return text.substring(0, end) + "…";
    }

    /** {@code text} fitted into {@code width} display cells with {@code align}, padded with spaces. */
    static String fit(String text, int width, Alignment align) {
        return fit(text, width, align, Cells::fallbackWidth);
    }

    static String fit(App app, String text, int width, Alignment align) {
        if (app == null || app.isClosed()) {
            return fit(text, width, align);
        }
        return fit(text, width, align, s -> measureNative(app, s));
    }

    static String fit(Painter painter, String text, int width, Alignment align) {
        if (painter == null) {
            return fit(text, width, align);
        }
        return fit(text, width, align, painter::textWidth);
    }

    private static String fit(String text, int width, Alignment align, ToIntFunction<String> measurer) {
        String cut = truncate(text, width, measurer);
        int room = width - measurer.applyAsInt(cut);
        if (room <= 0) {
            return cut;
        }
        return switch (align) {
            case RIGHT -> " ".repeat(room) + cut;
            case CENTER -> " ".repeat(room / 2) + cut + " ".repeat(room - room / 2);
            default -> cut + " ".repeat(room);
        };
    }

    private static int measureNative(App app, String text) {
        try {
            return app.context().textWidth(text, app.widthMethod());
        } catch (RuntimeException ignored) {
            return fallbackWidth(text);
        }
    }

    /** Unicode-aware fallback width when no native Context is available. */
    private static int fallbackWidth(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        BreakIterator graphemes = BreakIterator.getCharacterInstance();
        graphemes.setText(text);
        int total = 0;
        int start = graphemes.first();
        for (int next = graphemes.next(); next != BreakIterator.DONE; start = next, next = graphemes.next()) {
            total += clusterWidth(text, start, next);
        }
        return total;
    }

    private static int clusterWidth(String text, int start, int end) {
        int cp = text.codePointAt(start);
        int type = Character.getType(cp);
        if (type == Character.CONTROL || type == Character.FORMAT || type == Character.NON_SPACING_MARK
                || type == Character.ENCLOSING_MARK) {
            return 0;
        }
        if (isWide(cp)) {
            return 2;
        }
        return 1;
    }

    private static boolean isWide(int cp) {
        if (cp >= 0x1F300 && cp <= 0x1FAFF) {
            return true;
        }
        if (cp >= 0x2600 && cp <= 0x27BF) {
            return true;
        }
        Character.UnicodeBlock block = Character.UnicodeBlock.of(cp);
        return block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
                || block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A
                || block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B
                || block == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS
                || block == Character.UnicodeBlock.HIRAGANA
                || block == Character.UnicodeBlock.KATAKANA
                || block == Character.UnicodeBlock.HANGUL_SYLLABLES
                || block == Character.UnicodeBlock.HALFWIDTH_AND_FULLWIDTH_FORMS && (cp >= 0xFF01 && cp <= 0xFF60 || cp >= 0xFFE0 && cp <= 0xFFE6)
                || block == Character.UnicodeBlock.CJK_SYMBOLS_AND_PUNCTUATION;
    }
}
