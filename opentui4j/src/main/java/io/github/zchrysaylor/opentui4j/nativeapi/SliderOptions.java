package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.style.Color;

/**
 * Slider options. {@link Node#setSlider(SliderOptions)} replaces all of them.
 *
 * @param viewportSize the thumb's share of the range, as a scrollbar's visible size
 * @param fg thumb color
 * @param bg track color
 */
public record SliderOptions(boolean vertical, double min, double max, double value, double viewportSize, Color fg,
        Color bg) {
    public static final SliderOptions DEFAULT =
            new SliderOptions(false, 0, 100, 0, 10, Color.hex(0x9a9ea3), Color.hex(0x252527));

    public SliderOptions withVertical(boolean v) {
        return new SliderOptions(v, min, max, value, viewportSize, fg, bg);
    }

    public SliderOptions withRange(double lo, double hi) {
        return new SliderOptions(vertical, lo, hi, value, viewportSize, fg, bg);
    }

    public SliderOptions withValue(double v) {
        return new SliderOptions(vertical, min, max, v, viewportSize, fg, bg);
    }

    public SliderOptions withViewportSize(double v) {
        return new SliderOptions(vertical, min, max, value, v, fg, bg);
    }

    public SliderOptions withColors(Color thumb, Color track) {
        return new SliderOptions(vertical, min, max, value, viewportSize, thumb, track);
    }
}
