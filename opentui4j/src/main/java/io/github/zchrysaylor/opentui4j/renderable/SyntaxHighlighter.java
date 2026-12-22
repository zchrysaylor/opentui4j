package io.github.zchrysaylor.opentui4j.renderable;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Finds the syntax highlights of a source text. {@link CodeRenderable}, {@link DiffRenderable} and
 * {@link MarkdownRenderable} accept any implementation; {@link BuiltinSyntaxHighlighter} is the default.
 *
 * <p>{@link #highlightOnce} is called on the UI thread and must not block it: start the work elsewhere and complete
 * the returned future from any thread.
 */
@FunctionalInterface
public interface SyntaxHighlighter {
    /** The {@link Highlight#hlRef()} of a highlight that refers to no engine-side style. */
    int NO_REF = 0;

    /**
     * A highlighted range of a source text.
     *
     * <p>Where highlights overlap, their styles compose: a higher {@code priority} wins, then a more specific group
     * (more dot-separated parts), then the later highlight. A group without a registered style falls back to its first
     * dot-separated part, so {@code keyword.control} uses {@code keyword}. A group named {@code conceal} or starting
     * with {@code conceal.} hides its range while concealment is on.
     *
     * @param start the first UTF-16 index of the range
     * @param end the UTF-16 index after the range
     * @param group the capture name, such as {@code keyword}, {@code string} or {@code markup.heading}
     * @param priority the precedence over overlapping highlights, {@code 0} by default
     * @param hlRef an engine-specific reference such as a query pattern index, or {@link #NO_REF}
     */
    record Highlight(int start, int end, String group, int priority, int hlRef) {
        public Highlight {
            Objects.requireNonNull(group, "group");
        }

        public Highlight(int start, int end, String group) {
            this(start, end, group, 0, NO_REF);
        }

        public Highlight(int start, int end, String group, int priority) {
            this(start, end, group, priority, NO_REF);
        }
    }

    /**
     * Highlights a whole source text once.
     *
     * @param content the source
     * @param filetype the language name or file extension, such as {@code java} or {@code ts}
     * @return the highlights, in any order; empty for a language this highlighter does not know
     */
    CompletableFuture<List<Highlight>> highlightOnce(String content, String filetype);

    /** Highlights on the calling thread, waiting for the result. */
    default List<Highlight> highlightSync(String content, String filetype) {
        List<Highlight> highlights = highlightOnce(content, filetype).join();
        return highlights == null ? List.of() : highlights;
    }
}
