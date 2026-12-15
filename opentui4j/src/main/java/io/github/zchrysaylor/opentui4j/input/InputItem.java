package io.github.zchrysaylor.opentui4j.input;

import java.util.Arrays;
import java.util.Objects;

/** What the native input parser yields: an input event, or a terminal reply to a query. */
public sealed interface InputItem permits InputItem.EventItem, InputItem.ReplyItem {

    record EventItem(Event event) implements InputItem {
        public EventItem {
            Objects.requireNonNull(event, "event");
        }
    }

    /** A complete terminal reply, such as a capability report; see {@link TerminalReply}. */
    record ReplyItem(byte[] bytes) implements InputItem {
        public ReplyItem {
            bytes = bytes.clone();
        }

        @Override
        public byte[] bytes() {
            return bytes.clone();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ReplyItem reply && Arrays.equals(reply.bytes, bytes);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(bytes);
        }

        @Override
        public String toString() {
            StringBuilder builder = new StringBuilder("ReplyItem[");
            for (byte value : bytes) {
                int b = value & 0xff;
                if (b == 0x1b) {
                    builder.append("\\e");
                } else if (b < 0x20 || b >= 0x7f) {
                    builder.append(String.format("\\x%02x", b));
                } else {
                    builder.append((char) b);
                }
            }
            return builder.append(']').toString();
        }
    }
}
