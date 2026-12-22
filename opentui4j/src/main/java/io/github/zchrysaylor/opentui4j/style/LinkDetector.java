package io.github.zchrysaylor.opentui4j.style;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds bare {@code http} and {@code https} URLs in text and links them, as {@code @opentui/core}'s {@code detectLinks} does. */
public final class LinkDetector {
    private static final Pattern BARE_URL = Pattern.compile("https?://[^\\s\\x{FEFF}<>\"`]+",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern MARKDOWN_ESCAPE = Pattern.compile("\\\\([!-/:-@\\[-`{-~])");
    private static final String TRAILING_PUNCTUATION = ".,!?;:]}'";

    private LinkDetector() {}

    /**
     * A URL found in text.
     *
     * @param start index of the first {@code char}
     * @param end index after the last {@code char}
     * @param url the link target
     * @param text the text the link covers
     */
    public record DetectedLink(int start, int end, String url, String text) {
        public DetectedLink {
            Objects.requireNonNull(url, "url");
            Objects.requireNonNull(text, "text");
        }
    }

    /**
     * The URLs in {@code text}, in order. Punctuation that ends a sentence is not part of a URL, nor is a closing
     * parenthesis without an opening one inside the URL.
     */
    public static List<DetectedLink> detectLinks(String text) {
        List<DetectedLink> links = new ArrayList<>();
        Matcher matcher = BARE_URL.matcher(text);
        while (matcher.find()) {
            String url = trim(matcher.group());
            links.add(new DetectedLink(matcher.start(), matcher.start() + url.length(), url, url));
        }
        return List.copyOf(links);
    }

    private static String trim(String url) {
        int unopened = 0;
        for (int i = 0; i < url.length(); i++) {
            switch (url.charAt(i)) {
                case '(' -> unopened--;
                case ')' -> unopened++;
                default -> { }
            }
        }
        int end = url.length();
        while (end > 0) {
            char last = url.charAt(end - 1);
            if (last == ')' && unopened > 0) {
                unopened--;
            } else if (TRAILING_PUNCTUATION.indexOf(last) < 0) {
                break;
            }
            end--;
        }
        return url.substring(0, end);
    }

    /** {@code text} with every detected URL linked to itself. */
    public static StyledText linkify(String text) {
        return linkify(StyledText.of(text));
    }

    /**
     * {@code text} with every detected URL linked, including a URL whose styles split it over several spans. Spans that
     * have a link already keep it.
     */
    public static StyledText linkify(StyledText text) {
        List<DetectedLink> links = detectLinks(text.plainText());
        if (links.isEmpty()) {
            return text;
        }
        List<Span> linked = new ArrayList<>();
        int start = 0;
        int next = 0;
        for (Span chunk : text.chunks()) {
            int end = start + chunk.text().length();
            while (next < links.size() && links.get(next).end() <= start) {
                next++;
            }
            if (chunk.isEmpty() || chunk.linkUrl() != null) {
                linked.add(chunk);
                start = end;
                continue;
            }
            int position = start;
            for (int i = next; i < links.size() && links.get(i).start() < end; i++) {
                DetectedLink link = links.get(i);
                int from = Math.max(position, link.start());
                int to = Math.min(end, link.end());
                if (from > position) {
                    linked.add(slice(chunk, position - start, from - start));
                }
                linked.add(slice(chunk, from - start, to - start).link(link.url()));
                position = to;
            }
            if (position < end) {
                linked.add(slice(chunk, position - start, end - start));
            }
            start = end;
        }
        return new StyledText(linked);
    }

    private static Span slice(Span chunk, int from, int to) {
        return new Span(chunk.text().substring(from, to), chunk.style());
    }

    /** Removes the backslashes that escape punctuation in a Markdown link destination. */
    public static String normalizeMarkdownLinkTarget(String destination) {
        return MARKDOWN_ESCAPE.matcher(destination).replaceAll("$1");
    }
}
