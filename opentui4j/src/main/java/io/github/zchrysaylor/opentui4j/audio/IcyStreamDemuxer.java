package io.github.zchrysaylor.opentui4j.audio;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Splits an ICY (SHOUTcast or Icecast) response body into its audio bytes and the metadata blocks sent between them
 * every {@code icy-metaint} bytes. Chunks may split the stream anywhere. Not thread-safe.
 */
public final class IcyStreamDemuxer {
    /** One piece of the demuxed stream, in stream order. */
    public sealed interface Output {}

    /** Encoded audio bytes. */
    public record Audio(byte[] data) implements Output {}

    /**
     * The stream's metadata from here on.
     *
     * @param headers the response headers, with lowercase names
     * @param fields the latest metadata block's fields, such as {@code StreamTitle}
     */
    public record Metadata(Map<String, String> headers, Map<String, String> fields) implements Output {
        public Metadata {
            headers = Collections.unmodifiableMap(new LinkedHashMap<>(headers));
            fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
        }
    }

    private final long interval;
    private final Charset charset;
    private final Metadata initialMetadata;
    private long audioRemaining;
    private byte[] metadata;
    private int metadataOffset;
    private Map<String, String> fields = Map.of();

    /** A demuxer for Latin-1 metadata without response headers. */
    public IcyStreamDemuxer(long metadataInterval) {
        this(metadataInterval, null, Map.of());
    }

    /**
     * @param metadataInterval the audio bytes between metadata blocks ({@code icy-metaint}); 0 for a stream without
     *     metadata
     * @param metadataEncoding the metadata's encoding label, or {@code null} for {@code iso-8859-1}. As on the web,
     *     {@code iso-8859-1} and {@code us-ascii} decode as windows-1252.
     * @param headers the response headers to report with the metadata
     */
    public IcyStreamDemuxer(long metadataInterval, String metadataEncoding, Map<String, String> headers) {
        if (metadataInterval < 0) {
            throw new IllegalArgumentException("metadataInterval must not be negative, got " + metadataInterval);
        }
        interval = metadataInterval;
        audioRemaining = metadataInterval;
        charset = charset(metadataEncoding);
        Map<String, String> lowercase = new LinkedHashMap<>();
        if (headers != null) {
            headers.forEach((name, value) -> lowercase.put(name.toLowerCase(Locale.ROOT), value));
        }
        initialMetadata = new Metadata(lowercase, Map.of());
    }

    private static Charset charset(String label) {
        try {
            Charset charset = label == null ? StandardCharsets.ISO_8859_1 : Charset.forName(label.strip());
            boolean latin = charset.equals(StandardCharsets.ISO_8859_1) || charset.equals(StandardCharsets.US_ASCII);
            return latin ? Charset.forName("windows-1252") : charset;
        } catch (IllegalArgumentException error) {
            throw new IllegalArgumentException("unsupported metadataEncoding: " + label, error);
        }
    }

    /** The metadata before the first block: the headers and no fields. */
    public Metadata initialMetadata() {
        return initialMetadata;
    }

    /** Demuxes the next bytes of the body. Metadata is reported only when its fields change. */
    public List<Output> push(byte[] chunk) {
        if (chunk.length == 0) {
            return List.of();
        }
        if (interval == 0) {
            return List.of(new Audio(chunk.clone()));
        }
        List<Output> outputs = new ArrayList<>();
        int offset = 0;
        while (offset < chunk.length) {
            if (audioRemaining > 0) {
                int length = (int) Math.min(audioRemaining, chunk.length - offset);
                outputs.add(new Audio(Arrays.copyOfRange(chunk, offset, offset + length)));
                offset += length;
                audioRemaining -= length;
                continue;
            }
            if (metadata == null) {
                // A block starts with its length in units of 16 bytes.
                int length = Byte.toUnsignedInt(chunk[offset++]) * 16;
                if (length == 0) {
                    audioRemaining = interval;
                    continue;
                }
                metadata = new byte[length];
                metadataOffset = 0;
            }
            int length = Math.min(metadata.length - metadataOffset, chunk.length - offset);
            System.arraycopy(chunk, offset, metadata, metadataOffset, length);
            offset += length;
            metadataOffset += length;
            if (metadataOffset < metadata.length) {
                continue;
            }
            Optional<Map<String, String>> parsed = parseMetadata(metadata, charset);
            metadata = null;
            audioRemaining = interval;
            if (parsed.isPresent() && !parsed.get().equals(fields)) {
                fields = parsed.get();
                outputs.add(new Metadata(initialMetadata.headers(), fields));
            }
        }
        return outputs;
    }

    /** Ends the stream. Throws {@link IllegalStateException} if it stopped where a metadata block belongs. */
    public void flush() {
        if (interval > 0 && (audioRemaining == 0 || metadata != null)) {
            throw new IllegalStateException("ICY stream ended inside a metadata block");
        }
    }

    /**
     * Parses a NUL-padded block of {@code key='value';} fields, stopping at the first malformed one. Empty when it has
     * no fields. Values may contain quotes: only {@code ';} ends one.
     */
    static Optional<Map<String, String>> parseMetadata(byte[] bytes, Charset charset) {
        String text = new String(bytes, charset);
        int nul = text.indexOf('\0');
        if (nul >= 0) {
            text = text.substring(0, nul);
        }
        // Web text decoders drop a byte order mark; Java keeps it.
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        Map<String, String> fields = new LinkedHashMap<>();
        int offset = 0;
        while (offset < text.length()) {
            int separator = text.indexOf("='", offset);
            if (separator < 0) {
                break;
            }
            String key = text.substring(offset, separator);
            if (key.isEmpty() || key.chars().anyMatch(c -> c == '\'' || c == ';' || c == '=')) {
                break;
            }
            int end = text.indexOf("';", separator + 2);
            if (end < 0) {
                break;
            }
            fields.put(key, text.substring(separator + 2, end));
            offset = end + 2;
        }
        return fields.isEmpty() ? Optional.empty() : Optional.of(Collections.unmodifiableMap(fields));
    }
}
