package io.github.zchrysaylor.opentui4j.style;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An immutable run of styled {@link Span}s, with composable helpers for building them, as {@code @opentui/core}'s
 * {@code StyledText} and {@code t} template do:
 *
 * <pre>{@code
 * import static io.github.zchrysaylor.opentui4j.style.StyledText.*;
 *
 * StyledText.of("Hello ", bold(fg("#0ff", "world")), " ", link("https://opentui.com", underline(cyan("docs"))));
 * }</pre>
 *
 * <p>A helper applied to a span patches it: attributes add up, and an outer color or link replaces an inner one.
 *
 * @param chunks the spans in order
 */
public record StyledText(List<Span> chunks) {
    private static final StyledText EMPTY = new StyledText(List.of());

    public StyledText {
        chunks = List.copyOf(chunks);
    }

    public static StyledText empty() {
        return EMPTY;
    }

    /**
     * Joins parts: a {@link Span} or {@link StyledText} keeps its styles, and anything else becomes plain text with
     * {@link String#valueOf(Object)}. Empty plain text adds nothing.
     */
    public static StyledText of(Object... parts) {
        Objects.requireNonNull(parts, "parts");
        List<Span> chunks = new ArrayList<>(parts.length);
        for (Object part : parts) {
            switch (part) {
                case Span span -> chunks.add(span);
                case StyledText text -> chunks.addAll(text.chunks);
                case null, default -> {
                    String text = String.valueOf(part);
                    if (!text.isEmpty()) {
                        chunks.add(Span.plain(text));
                    }
                }
            }
        }
        return chunks.isEmpty() ? EMPTY : new StyledText(chunks);
    }

    /** Alias for {@link #of(Object...)}, matching {@code @opentui/core}'s {@code t} template tag. */
    public static StyledText t(Object... parts) {
        return of(parts);
    }

    /** The text without its styles. */
    public String plainText() {
        StringBuilder text = new StringBuilder();
        for (Span chunk : chunks) {
            text.append(chunk.text());
        }
        return text.toString();
    }

    /** Whether there is no text. */
    public boolean isEmpty() {
        return chunks.stream().allMatch(Span::isEmpty);
    }

    /** This text followed by {@code other}. */
    public StyledText concat(StyledText other) {
        Objects.requireNonNull(other, "other");
        if (other.chunks.isEmpty()) {
            return this;
        }
        if (chunks.isEmpty()) {
            return other;
        }
        List<Span> joined = new ArrayList<>(chunks);
        joined.addAll(other.chunks);
        return new StyledText(joined);
    }

    // ---- colors and links -------------------------------------------------------------------------------------------

    public static Span fg(Color color, Span input) {
        return input.fg(Objects.requireNonNull(color, "color"));
    }

    public static Span fg(Color color, String input) {
        return fg(color, Span.plain(input));
    }

    /** Colors the text with a color {@link Color#parse(String)} reads, such as {@code "#0ff"} or {@code "red"}. */
    public static Span fg(String color, Span input) {
        return fg(Color.parse(color), input);
    }

    public static Span fg(String color, String input) {
        return fg(Color.parse(color), input);
    }

    public static Span bg(Color color, Span input) {
        return input.bg(Objects.requireNonNull(color, "color"));
    }

    public static Span bg(Color color, String input) {
        return bg(color, Span.plain(input));
    }

    /** Fills behind the text with a color {@link Color#parse(String)} reads. */
    public static Span bg(String color, Span input) {
        return bg(Color.parse(color), input);
    }

    public static Span bg(String color, String input) {
        return bg(Color.parse(color), input);
    }

    /** Makes the text an OSC 8 hyperlink to {@code url}. */
    public static Span link(String url, Span input) {
        return input.link(Objects.requireNonNull(url, "url"));
    }

    public static Span link(String url, String input) {
        return link(url, Span.plain(input));
    }

    // ---- attributes -------------------------------------------------------------------------------------------------

    public static Span bold(Span input) {
        return input.bold();
    }

    public static Span bold(String input) {
        return bold(Span.plain(input));
    }

    public static Span italic(Span input) {
        return input.italic();
    }

    public static Span italic(String input) {
        return italic(Span.plain(input));
    }

    public static Span underline(Span input) {
        return input.underline();
    }

    public static Span underline(String input) {
        return underline(Span.plain(input));
    }

    public static Span strikethrough(Span input) {
        return input.strikethrough();
    }

    public static Span strikethrough(String input) {
        return strikethrough(Span.plain(input));
    }

    public static Span dim(Span input) {
        return input.dim();
    }

    public static Span dim(String input) {
        return dim(Span.plain(input));
    }

    /** Swaps foreground and background: {@link Attributes#INVERSE}. */
    public static Span reverse(Span input) {
        return input.inverse();
    }

    public static Span reverse(String input) {
        return reverse(Span.plain(input));
    }

    public static Span blink(Span input) {
        return input.blink();
    }

    public static Span blink(String input) {
        return blink(Span.plain(input));
    }

    public static Span hidden(Span input) {
        return input.hidden();
    }

    public static Span hidden(String input) {
        return hidden(Span.plain(input));
    }

    // ---- foreground colors -------------------------------------------------------------------------------------------

    public static Span black(Span input) {
        return input.fg(Color.BLACK);
    }

    public static Span black(String input) {
        return black(Span.plain(input));
    }

    public static Span red(Span input) {
        return input.fg(Color.RED);
    }

    public static Span red(String input) {
        return red(Span.plain(input));
    }

    public static Span green(Span input) {
        return input.fg(Color.GREEN);
    }

    public static Span green(String input) {
        return green(Span.plain(input));
    }

    public static Span yellow(Span input) {
        return input.fg(Color.YELLOW);
    }

    public static Span yellow(String input) {
        return yellow(Span.plain(input));
    }

    public static Span blue(Span input) {
        return input.fg(Color.BLUE);
    }

    public static Span blue(String input) {
        return blue(Span.plain(input));
    }

    public static Span magenta(Span input) {
        return input.fg(Color.MAGENTA);
    }

    public static Span magenta(String input) {
        return magenta(Span.plain(input));
    }

    public static Span cyan(Span input) {
        return input.fg(Color.CYAN);
    }

    public static Span cyan(String input) {
        return cyan(Span.plain(input));
    }

    public static Span white(Span input) {
        return input.fg(Color.WHITE);
    }

    public static Span white(String input) {
        return white(Span.plain(input));
    }

    public static Span brightBlack(Span input) {
        return input.fg(Color.BRIGHT_BLACK);
    }

    public static Span brightBlack(String input) {
        return brightBlack(Span.plain(input));
    }

    public static Span brightRed(Span input) {
        return input.fg(Color.BRIGHT_RED);
    }

    public static Span brightRed(String input) {
        return brightRed(Span.plain(input));
    }

    public static Span brightGreen(Span input) {
        return input.fg(Color.BRIGHT_GREEN);
    }

    public static Span brightGreen(String input) {
        return brightGreen(Span.plain(input));
    }

    public static Span brightYellow(Span input) {
        return input.fg(Color.BRIGHT_YELLOW);
    }

    public static Span brightYellow(String input) {
        return brightYellow(Span.plain(input));
    }

    public static Span brightBlue(Span input) {
        return input.fg(Color.BRIGHT_BLUE);
    }

    public static Span brightBlue(String input) {
        return brightBlue(Span.plain(input));
    }

    public static Span brightMagenta(Span input) {
        return input.fg(Color.BRIGHT_MAGENTA);
    }

    public static Span brightMagenta(String input) {
        return brightMagenta(Span.plain(input));
    }

    public static Span brightCyan(Span input) {
        return input.fg(Color.BRIGHT_CYAN);
    }

    public static Span brightCyan(String input) {
        return brightCyan(Span.plain(input));
    }

    public static Span brightWhite(Span input) {
        return input.fg(Color.BRIGHT_WHITE);
    }

    public static Span brightWhite(String input) {
        return brightWhite(Span.plain(input));
    }

    // ---- background colors -------------------------------------------------------------------------------------------

    public static Span bgBlack(Span input) {
        return input.bg(Color.BLACK);
    }

    public static Span bgBlack(String input) {
        return bgBlack(Span.plain(input));
    }

    public static Span bgRed(Span input) {
        return input.bg(Color.RED);
    }

    public static Span bgRed(String input) {
        return bgRed(Span.plain(input));
    }

    public static Span bgGreen(Span input) {
        return input.bg(Color.GREEN);
    }

    public static Span bgGreen(String input) {
        return bgGreen(Span.plain(input));
    }

    public static Span bgYellow(Span input) {
        return input.bg(Color.YELLOW);
    }

    public static Span bgYellow(String input) {
        return bgYellow(Span.plain(input));
    }

    public static Span bgBlue(Span input) {
        return input.bg(Color.BLUE);
    }

    public static Span bgBlue(String input) {
        return bgBlue(Span.plain(input));
    }

    public static Span bgMagenta(Span input) {
        return input.bg(Color.MAGENTA);
    }

    public static Span bgMagenta(String input) {
        return bgMagenta(Span.plain(input));
    }

    public static Span bgCyan(Span input) {
        return input.bg(Color.CYAN);
    }

    public static Span bgCyan(String input) {
        return bgCyan(Span.plain(input));
    }

    public static Span bgWhite(Span input) {
        return input.bg(Color.WHITE);
    }

    public static Span bgWhite(String input) {
        return bgWhite(Span.plain(input));
    }
}
