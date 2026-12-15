package io.github.zchrysaylor.opentui4j.input;

import java.util.Objects;

/** One input event from the terminal or the host. */
public sealed interface Event
        permits Event.Key, Event.Mouse, Event.Paste, Event.Focus, Event.Resize, Event.Terminate, Event.Suspended,
                Event.Resumed {

    record Key(KeyEvent key) implements Event {
        public Key {
            Objects.requireNonNull(key, "key");
        }
    }

    record Mouse(MouseEvent mouse) implements Event {
        public Mouse {
            Objects.requireNonNull(mouse, "mouse");
        }
    }

    /** Bracketed paste, delivered as one unit, never as keys. */
    record Paste(String text) implements Event {
        public Paste {
            Objects.requireNonNull(text, "text");
        }
    }

    /** The terminal window gained ({@code true}) or lost focus. */
    record Focus(boolean focused) implements Event {}

    /** The terminal changed size, in cells. */
    record Resize(int width, int height) implements Event {}

    /** The process received SIGINT, SIGTERM, or SIGHUP, or input reached end of file. */
    record Terminate() implements Event {}

    /** The process is about to stop (job control). */
    record Suspended() implements Event {}

    /** The process continued after a suspension and the terminal is set up again. Paint a new frame. */
    record Resumed() implements Event {}
}
