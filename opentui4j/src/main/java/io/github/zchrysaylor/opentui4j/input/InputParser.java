package io.github.zchrysaylor.opentui4j.input;

import static io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants.*;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.Status;
import io.github.zchrysaylor.opentui4j.nativeapi.Context;
import io.github.zchrysaylor.opentui4j.nativeapi.ContextOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.Session;
import io.github.zchrysaylor.opentui4j.nativeapi.SessionOptions;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtInputDrain;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtInputEvent;
import java.io.ByteArrayOutputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Splits terminal input bytes into key, mouse, paste, and focus events and terminal replies with OpenTUI's native input
 * parser, as the Rust crate's {@code input::Parser} does.
 *
 * <p>The parser's state lives in its {@link Session}, so use one parser for the Session's whole life. Input may arrive
 * in fragments: a partial sequence waits across calls while its bytes keep coming within
 * {@link #ESCAPE_TIMEOUT_NS} of each other. Times are monotonic nanoseconds from any origin; an earlier time than one
 * already fed counts as that one. Confined: its native scratch memory belongs to the creating thread, and any other
 * thread gets a {@link WrongThreadException}. {@link #close()} frees that memory.
 */
public final class InputParser implements AutoCloseable {
    /** How long a partial sequence waits for its next byte. */
    public static final long ESCAPE_TIMEOUT_NS = Integer.toUnsignedLong(OT_INPUT_TIMEOUT_NS);

    static final int RECORDS = 64;
    static final int PAYLOAD_BYTES = 16 * 1024;
    static final int PASTE_BYTES_MAX = 4 * 1024 * 1024;

    private static final ValueLayout.OfByte U8 = ValueLayout.JAVA_BYTE;
    private static final ValueLayout.OfShort U16 = ValueLayout.JAVA_SHORT_UNALIGNED;
    private static final ValueLayout.OfInt U32 = ValueLayout.JAVA_INT_UNALIGNED;
    private static final ValueLayout.OfLong U64 = ValueLayout.JAVA_LONG_UNALIGNED;

    private static final byte[] EMPTY = new byte[0];

    private final Session session;
    private final Context ownedContext;
    private final Session ownedSession;
    private final Arena arena = Arena.ofConfined();
    private final int recordCount;
    private final int payloadCapacity;
    private final MemorySegment records;
    private final MemorySegment payload;
    private final MemorySegment drain;
    private final byte[] payloadCopy;
    private Expectations expectations = Expectations.NONE;
    /** The first time fed: native time counts from it. */
    private long originNs;
    private boolean hasOrigin;
    /** The latest native time fed, relative to the origin. */
    private long nowNs;
    private long deadlineNs;
    private ByteArrayOutputStream paste;
    private boolean closed;

    /** A parser whose state lives in {@code session}. */
    public InputParser(Session session) {
        this(session, null, null, RECORDS, PAYLOAD_BYTES);
    }

    InputParser(Session session, Context ownedContext, Session ownedSession, int records, int payloadBytes) {
        this.session = Objects.requireNonNull(session, "session");
        this.ownedContext = ownedContext;
        this.ownedSession = ownedSession;
        this.recordCount = Math.max(records, OT_INPUT_EVENTS_MIN);
        this.payloadCapacity = Math.max(payloadBytes, OT_INPUT_PAYLOAD_BYTES_MIN);
        this.records = OtInputEvent.allocateArray(arena, recordCount);
        this.payload = arena.allocate(payloadCapacity, 8);
        this.drain = OtInputDrain.allocate(arena);
        this.payloadCopy = new byte[payloadCapacity];
    }

    /**
     * A parser with its own small Context and Session, for input no other Session parses. Its Session has no
     * renderer, so {@link Expectations#KITTY_KEYBOARD} applies. {@link #close()} releases them.
     */
    public static InputParser standalone() {
        Context context = Context.create(new ContextOptions(4, 1));
        try {
            Session session = Session.create(context, new SessionOptions(4096, 2, 8192, 0));
            return new InputParser(session, context, session, RECORDS, PAYLOAD_BYTES);
        } catch (RuntimeException error) {
            context.close();
            throw error;
        }
    }

    /** The Session whose parser state this uses. */
    public Session session() {
        return session;
    }

    public Expectations expectations() {
        return expectations;
    }

    /**
     * Sets what the parser expects from {@code nowNs} on, then ends what is due, as {@link #expire(long, List)} does.
     */
    public void setExpectations(Expectations expectations, long nowNs, List<InputItem> out) {
        Objects.requireNonNull(expectations, "expectations");
        ensureOpen();
        if (!expectations.equals(this.expectations)) {
            try {
                session.inputExpect(expectations.bits());
            } catch (OpenTuiException error) {
                stop(error);
                return;
            }
            this.expectations = expectations;
        }
        expire(nowNs, out);
    }

    /** Parses all of {@code bytes} that arrived at {@code nowNs}. */
    public void feed(byte[] bytes, long nowNs, List<InputItem> out) {
        feed(bytes, 0, bytes.length, nowNs, out);
    }

    /**
     * Parses {@code length} bytes from {@code offset} that arrived at {@code nowNs}, appending results to {@code out}.
     * A partial sequence whose deadline passed first ends as {@link #expire(long, List)} ends it.
     */
    public void feed(byte[] bytes, int offset, int length, long nowNs, List<InputItem> out) {
        Objects.checkFromIndexSize(offset, length, bytes.length);
        Objects.requireNonNull(out, "out");
        ensureOpen();
        if (!hasOrigin) {
            hasOrigin = true;
            originNs = nowNs;
        }
        long relative = Math.max(0, nowNs - originNs);
        this.nowNs = Math.max(this.nowNs, relative);
        int position = offset;
        int rest = length;
        // At least one call, so that zero bytes still end an expired sequence.
        while (true) {
            OtInputDrain.init(drain);
            try {
                session.inputFeed(bytes, position, rest, this.nowNs, records, recordCount, payload, payloadCapacity,
                        drain);
            } catch (OpenTuiException error) {
                stop(error);
                return;
            }
            int consumed = drain.get(U32, OtInputDrain.CONSUMED_OFFSET);
            int count = drain.get(U32, OtInputDrain.COUNT_OFFSET);
            int payloadLength = Math.min(payloadCapacity, drain.get(U32, OtInputDrain.PAYLOAD_LEN_OFFSET));
            deadlineNs = drain.get(U64, OtInputDrain.DEADLINE_NS_OFFSET);
            // The next call reuses the payload, so translate the records now.
            if (count > 0 && payloadLength > 0) {
                MemorySegment.copy(payload, U8, 0, payloadCopy, 0, payloadLength);
            }
            for (int i = 0; i < Math.min(count, recordCount); i++) {
                translate(OtInputEvent.slice(records, i), payloadLength, out);
            }
            if (consumed <= 0 && count <= 0 && rest > 0) {
                throw OpenTuiException.usage("native input parser made no progress");
            }
            consumed = Math.min(Math.max(consumed, 0), rest);
            position += consumed;
            rest -= consumed;
            if (rest == 0) {
                return;
            }
        }
    }

    /**
     * Ends a partial sequence whose deadline passed by {@code nowNs}: a lone Escape is the Escape key, a cut-off UTF-8
     * character is Alt keys, and anything else is a reply.
     */
    public void expire(long nowNs, List<InputItem> out) {
        feed(EMPTY, 0, 0, nowNs, out);
    }

    /** When to call {@link #expire(long, List)}, in the time base fed, or 0 when nothing partial waits. */
    public long deadlineNs() {
        if (!hasOrigin || deadlineNs == 0) {
            return 0;
        }
        return originNs + deadlineNs;
    }

    /** Drops a partial sequence and paste, keeping the start of an expected reply, after the process resumed. */
    public void resume() {
        inputReset(OT_INPUT_RESET_KEEP_REPLY);
    }

    /** Drops everything partial. */
    public void reset() {
        inputReset(0);
    }

    private void inputReset(int flags) {
        ensureOpen();
        try {
            session.inputReset(flags);
        } catch (OpenTuiException error) {
            stop(error);
            return;
        }
        dropPartial();
    }

    /** Forgets a paste in progress and the partial sequence's deadline. */
    private void dropPartial() {
        paste = null;
        deadlineNs = 0;
    }

    /** Stops quietly once the Session is gone, as Core does; rethrows other failures. */
    private void stop(OpenTuiException error) {
        Status status = error.status();
        if (status != Status.SESSION_CLOSED && status != Status.OUTPUT_FAILED && status != Status.STALE_HANDLE
                && status != Status.WRONG_CONTEXT) {
            throw error;
        }
        dropPartial();
    }

    /** Whether {@link #close()} has run. */
    public boolean isClosed() {
        return closed;
    }

    /** Throws unless open; a closed parser's native scratch memory is gone. */
    private void ensureOpen() {
        if (closed) {
            throw OpenTuiException.usage("InputParser is closed");
        }
    }

    /**
     * Frees the parser's native scratch memory and, for a {@link #standalone()} parser, its Context and Session.
     * Idempotent; must run on the creating thread.
     */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        arena.close();
        closed = true;
        dropPartial();
        try {
            if (ownedSession != null) {
                ownedSession.close();
            }
        } finally {
            if (ownedContext != null) {
                ownedContext.close();
            }
        }
    }

    // ---- translation -------------------------------------------------------------------------------------------------

    private byte[] span(int offset, int length, int payloadLength) {
        long start = Integer.toUnsignedLong(offset);
        long len = Integer.toUnsignedLong(length);
        if (start >= payloadLength || len == 0) {
            return new byte[0];
        }
        int end = (int) Math.min(payloadLength, start + len);
        byte[] bytes = new byte[end - (int) start];
        System.arraycopy(payloadCopy, (int) start, bytes, 0, bytes.length);
        return bytes;
    }

    private void translate(MemorySegment record, int payloadLength, List<InputItem> out) {
        int kind = record.get(U8, OtInputEvent.KIND_OFFSET) & 0xff;
        byte[] text = span(record.get(U32, OtInputEvent.TEXT_OFFSET_OFFSET),
                record.get(U32, OtInputEvent.TEXT_LEN_OFFSET), payloadLength);
        switch (kind) {
            case OT_INPUT_KEY -> key(record, text, raw(record, payloadLength), out);
            case OT_INPUT_MOUSE -> out.add(new InputItem.EventItem(new Event.Mouse(mouse(record))));
            case OT_INPUT_PASTE -> {
                int flags = record.get(U8, OtInputEvent.FLAGS_OFFSET) & 0xff;
                // A paste can span several calls; only the first record starts it.
                if (paste == null) {
                    paste = new ByteArrayOutputStream();
                }
                if ((flags & OT_INPUT_PASTE_START) != 0) {
                    paste.reset();
                }
                int room = PASTE_BYTES_MAX - paste.size();
                paste.write(text, 0, Math.max(0, Math.min(text.length, room)));
                if ((flags & OT_INPUT_PASTE_END) != 0) {
                    byte[] bytes = paste.toByteArray();
                    paste = null;
                    out.add(new InputItem.EventItem(new Event.Paste(decodePaste(bytes))));
                }
            }
            case OT_INPUT_FOCUS -> out.add(new InputItem.EventItem(
                    new Event.Focus((record.get(U8, OtInputEvent.ACTION_OFFSET) & 0xff) == OT_INPUT_FOCUS_IN)));
            default -> out.add(new InputItem.ReplyItem(raw(record, payloadLength)));
        }
    }

    /** The bytes a record was parsed from. */
    private byte[] raw(MemorySegment record, int payloadLength) {
        return span(record.get(U32, OtInputEvent.RAW_OFFSET_OFFSET), record.get(U32, OtInputEvent.RAW_LEN_OFFSET),
                payloadLength);
    }

    /** Pasted bytes as text: a leading byte order mark dropped, invalid UTF-8 replaced. */
    public static String decodePaste(byte[] bytes) {
        int start = 0;
        if (bytes.length >= 3 && (bytes[0] & 0xff) == 0xEF && (bytes[1] & 0xff) == 0xBB && (bytes[2] & 0xff) == 0xBF) {
            start = 3;
        }
        return new String(bytes, start, bytes.length - start, StandardCharsets.UTF_8);
    }

    private static KeyCode character(int code, boolean shift) {
        if (code <= 0 || !Character.isValidCodePoint(code)) {
            return new KeyCode.Other(code);
        }
        if (shift) {
            String upper = Character.toString(code).toUpperCase(Locale.ROOT);
            if (upper.codePointCount(0, upper.length()) == 1) {
                return new KeyCode.Char(upper.codePointAt(0));
            }
        }
        return new KeyCode.Char(code);
    }

    /**
     * Translates a native key, whose characters come as sent: Shift applies to characters, Shift+Tab is BackTab, a
     * legacy line feed is LineFeed, and text with several characters is a key per character.
     */
    private static void key(MemorySegment record, byte[] text, byte[] raw, List<InputItem> out) {
        int code = record.get(U32, OtInputEvent.CODE_OFFSET);
        int flags = record.get(U8, OtInputEvent.FLAGS_OFFSET) & 0xff;
        Modifiers modifiers = Modifiers.fromBits(record.get(U8, OtInputEvent.MODIFIERS_OFFSET) & 0xff);
        boolean shift = modifiers.hasShift();
        boolean kitty = (flags & OT_INPUT_KEY_KITTY) != 0;
        boolean typed = (flags & OT_INPUT_KEY_TYPED) != 0;
        boolean keypadText = (code >= OT_INPUT_KEY_KP_0 && code <= OT_INPUT_KEY_KP_ADD)
                || code == OT_INPUT_KEY_KP_EQUAL || code == OT_INPUT_KEY_KP_SEPARATOR;
        boolean insertsText = code == 0 || keypadText || kitty;
        String rest = "";
        KeyCode keyCode;
        if (typed) {
            keyCode = character(code, shift);
        } else if (code == OT_INPUT_KEY_ESCAPE) {
            keyCode = KeyCode.Special.ESCAPE;
        } else if (code == OT_INPUT_KEY_ENTER && !kitty && raw.length > 0 && raw[raw.length - 1] == '\n') {
            keyCode = KeyCode.Special.LINE_FEED;
        } else if (code == OT_INPUT_KEY_ENTER || code == OT_INPUT_KEY_KP_ENTER) {
            keyCode = KeyCode.Special.ENTER;
        } else if (code == OT_INPUT_KEY_BACKSPACE) {
            keyCode = KeyCode.Special.BACKSPACE;
        } else if (code == OT_INPUT_KEY_TAB) {
            keyCode = shift ? KeyCode.Special.BACK_TAB : KeyCode.Special.TAB;
        } else if ((code >= OT_INPUT_KEY_INSERT && code <= OT_INPUT_KEY_MENU)
                || (code >= OT_INPUT_KEY_F1 && code <= OT_INPUT_KEY_F35)
                || (code >= OT_INPUT_KEY_KP_LEFT && code <= OT_INPUT_KEY_KP_DELETE)
                || code == OT_INPUT_KEY_KP_BEGIN
                || (code >= OT_INPUT_KEY_MEDIA_PLAY && code <= OT_INPUT_KEY_ISO_LEVEL5_SHIFT)) {
            keyCode = KeyCode.fromNativeCode(code);
        } else if (insertsText && text.length > 0) {
            String decoded = new String(text, StandardCharsets.UTF_8);
            int first = decoded.codePointAt(0);
            keyCode = new KeyCode.Char(first);
            rest = decoded.substring(Character.charCount(first));
        } else if (keypadText) {
            keyCode = KeyCode.fromNativeCode(code);
        } else {
            keyCode = character(code, shift);
        }
        KeyEventKind kind = KeyEventKind.fromNative(record.get(U8, OtInputEvent.ACTION_OFFSET) & 0xff);
        out.add(new InputItem.EventItem(new Event.Key(
                new KeyEvent(keyCode, kind, modifiers, KeyEvent.defaultText(keyCode, modifiers), kitty, typed))));
        rest.codePoints().forEach(cp -> {
            KeyCode next = new KeyCode.Char(cp);
            out.add(new InputItem.EventItem(new Event.Key(
                    new KeyEvent(next, kind, modifiers, KeyEvent.defaultText(next, modifiers), kitty, typed))));
        });
    }

    private static MouseEvent mouse(MemorySegment record) {
        int action = record.get(U8, OtInputEvent.ACTION_OFFSET) & 0xff;
        int code = record.get(U32, OtInputEvent.CODE_OFFSET);
        MouseEventKind kind = MouseEventKind.fromNative(action, code);
        MouseButton button = switch (kind) {
            case DOWN, UP, DRAG -> MouseButton.fromNative(code);
            default -> MouseButton.NONE;
        };
        int x = record.get(U16, OtInputEvent.X_OFFSET) & 0xffff;
        int y = record.get(U16, OtInputEvent.Y_OFFSET) & 0xffff;
        return new MouseEvent(kind, button, x, y,
                Modifiers.fromBits(record.get(U8, OtInputEvent.MODIFIERS_OFFSET) & 0xff));
    }
}
