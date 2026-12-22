package io.github.zchrysaylor.opentui4j.testing;

import io.github.zchrysaylor.opentui4j.nativeapi.Capture;
import io.github.zchrysaylor.opentui4j.nativeapi.Cell;
import io.github.zchrysaylor.opentui4j.nativeapi.CursorPosition;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A captured screen as styled spans; see {@link TestApp#captureSpans()}.
 *
 * @param cols the screen's width in cells
 * @param rows the screen's height in cells
 * @param cursorX the cursor's one-based column, as native code reports it
 * @param cursorY the cursor's one-based row
 * @param lines the rows from top to bottom
 */
public record CapturedFrame(int cols, int rows, int cursorX, int cursorY, List<CapturedLine> lines) {
    public CapturedFrame {
        lines = List.copyOf(lines);
    }

    /** Every row's text joined with newlines, with trailing spaces removed from each row, as {@link Capture#text()}. */
    public String text() {
        return lines.stream().map(line -> line.text().stripTrailing()).collect(Collectors.joining("\n"));
    }

    static CapturedFrame of(Capture capture, CursorPosition cursor) {
        List<CapturedLine> lines = new ArrayList<>(capture.height());
        for (int y = 0; y < capture.height(); y++) {
            lines.add(line(capture, y));
        }
        return new CapturedFrame(capture.width(), capture.height(), cursor.x(), cursor.y(), lines);
    }

    private static CapturedLine line(Capture capture, int y) {
        List<CapturedSpan> spans = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        Cell first = null;
        int width = 0;
        boolean prevCouldBeWide = false;
        for (int x = 0; x < capture.width(); x++) {
            Cell cell = capture.cell(x, y);
            String sym = cell.symbol();
            // The trailing cell of a wide character has an empty symbol and belongs to its span regardless of style;
            // unwritten empty cells still split across style boundaries.
            boolean continuation = prevCouldBeWide && sym.isEmpty();
            boolean continues = first != null && (continuation || sameStyle(first, cell));
            if (!continues) {
                if (first != null) {
                    spans.add(span(first, text, width));
                }
                first = cell;
                text.setLength(0);
                width = 0;
            }
            text.append(sym);
            width++;
            prevCouldBeWide = !continuation && !sym.isEmpty() && (sym.length() > 1 || sym.charAt(0) > 0x7f);
        }
        if (first != null) {
            spans.add(span(first, text, width));
        }
        return new CapturedLine(spans);
    }

    private static boolean sameStyle(Cell a, Cell b) {
        return a.fg().equals(b.fg()) && a.bg().equals(b.bg()) && a.attributes().equals(b.attributes());
    }

    private static CapturedSpan span(Cell style, StringBuilder text, int width) {
        return new CapturedSpan(text.toString(), style.fg(), style.bg(), style.attributes(), width);
    }
}
