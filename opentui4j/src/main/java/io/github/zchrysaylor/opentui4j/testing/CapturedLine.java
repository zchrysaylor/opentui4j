package io.github.zchrysaylor.opentui4j.testing;

import java.util.List;
import java.util.stream.Collectors;

/** One captured row, as spans from left to right. */
public record CapturedLine(List<CapturedSpan> spans) {
    public CapturedLine {
        spans = List.copyOf(spans);
    }

    /** The row's text, with trailing spaces kept. */
    public String text() {
        return spans.stream().map(CapturedSpan::text).collect(Collectors.joining());
    }
}
