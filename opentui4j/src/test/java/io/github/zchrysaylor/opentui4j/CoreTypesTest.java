package io.github.zchrysaylor.opentui4j;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.zchrysaylor.opentui4j.animation.Easing;
import io.github.zchrysaylor.opentui4j.animation.Timeline;
import io.github.zchrysaylor.opentui4j.animation.Tween;
import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.layout.BoxSizing;
import io.github.zchrysaylor.opentui4j.layout.Direction;
import io.github.zchrysaylor.opentui4j.layout.Display;
import io.github.zchrysaylor.opentui4j.layout.Edge;
import io.github.zchrysaylor.opentui4j.layout.FlexDirection;
import io.github.zchrysaylor.opentui4j.layout.Gutter;
import io.github.zchrysaylor.opentui4j.layout.Justify;
import io.github.zchrysaylor.opentui4j.layout.LayoutMode;
import io.github.zchrysaylor.opentui4j.layout.LayoutProperty;
import io.github.zchrysaylor.opentui4j.layout.Length;
import io.github.zchrysaylor.opentui4j.layout.Overflow;
import io.github.zchrysaylor.opentui4j.layout.PositionType;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.layout.Wrap;
import io.github.zchrysaylor.opentui4j.post.Channels;
import io.github.zchrysaylor.opentui4j.post.ColorMatrix;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Sides;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSceneLayout;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import io.github.zchrysaylor.opentui4j.theme.ThemeMode;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.Test;

class CoreTypesTest {
    private static final int SHIFT = OpenTuiConstants.OT_COLOR_META_SHIFT;

    // ---- status & errors ------------------------------------------------------------------------------------------

    @Test
    void everyNegativeHeaderStatusHasAName() {
        for (int code = -64; code < 0; code++) {
            Status status = Status.fromCode(code);
            boolean known = (code >= -28) || (code >= -47 && code <= -40) || (code >= -62 && code <= -60);
            assertEquals(known, status != Status.UNKNOWN, "status " + code);
            if (known) {
                assertEquals(code, status.code());
            }
        }
        assertEquals(Status.OK, Status.fromCode(0));
        assertEquals(Status.UNKNOWN, Status.fromCode(-999));
    }

    @Test
    void everyStatusConstantIsMapped() throws ReflectiveOperationException {
        for (Status status : Status.values()) {
            if (status == Status.UNKNOWN) {
                continue;
            }
            Field field = OpenTuiConstants.class.getField("OT_" + status.name());
            assertTrue(Modifier.isStatic(field.getModifiers()) && field.getType() == int.class, field.getName());
            assertEquals(field.getInt(null), status.code(), field.getName());
            assertSame(status, Status.fromCode(field.getInt(null)));
        }
    }

    @Test
    void layoutEnumsRoundTripThroughRaw() {
        assertRawRoundTrip(Align.values(), Align::raw, Align::fromRaw, "Align");
        assertRawRoundTrip(BoxSizing.values(), BoxSizing::raw, BoxSizing::fromRaw, "BoxSizing");
        assertRawRoundTrip(Direction.values(), Direction::raw, Direction::fromRaw, "Direction");
        assertRawRoundTrip(Display.values(), Display::raw, Display::fromRaw, "Display");
        assertRawRoundTrip(Edge.values(), Edge::raw, Edge::fromRaw, "Edge");
        assertRawRoundTrip(FlexDirection.values(), FlexDirection::raw, FlexDirection::fromRaw, "FlexDirection");
        assertRawRoundTrip(Gutter.values(), Gutter::raw, Gutter::fromRaw, "Gutter");
        assertRawRoundTrip(Justify.values(), Justify::raw, Justify::fromRaw, "Justify");
        assertRawRoundTrip(LayoutMode.values(), LayoutMode::raw, LayoutMode::fromRaw, "LayoutMode");
        assertRawRoundTrip(Overflow.values(), Overflow::raw, Overflow::fromRaw, "Overflow");
        assertRawRoundTrip(PositionType.values(), PositionType::raw, PositionType::fromRaw, "PositionType");
        assertRawRoundTrip(Wrap.values(), Wrap::raw, Wrap::fromRaw, "Wrap");
    }

    private static <E extends Enum<E>> void assertRawRoundTrip(E[] values, ToIntFunction<E> raw,
            IntFunction<E> fromRaw, String name) {
        for (E value : values) {
            assertSame(value, fromRaw.apply(raw.applyAsInt(value)), name);
        }
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> fromRaw.apply(Integer.MIN_VALUE));
        assertEquals("unknown " + name + " " + Integer.MIN_VALUE, error.getMessage());
    }

    @Test
    void checkThrowsWithOperationAndStatus() {
        OpenTuiException.check("ot_ok", OpenTuiConstants.OT_OK);
        OpenTuiException error = assertThrows(OpenTuiException.class,
                () -> OpenTuiException.check("ot_scene_create", OpenTuiConstants.OT_STALE_HANDLE));
        assertEquals("ot_scene_create", error.operation());
        assertEquals(Status.STALE_HANDLE, error.status());
        assertEquals(-9, error.rawCode());
        assertEquals("ot_scene_create failed: stale handle (-9)", error.getMessage());

        OpenTuiException unknown = assertThrows(OpenTuiException.class, () -> OpenTuiException.check("x", -500));
        assertEquals(Status.UNKNOWN, unknown.status());
        assertEquals(-500, unknown.rawCode());

        OpenTuiException usage = OpenTuiException.usage("too many spans");
        assertTrue(usage.isUsage());
        assertNull(usage.operation());
        assertEquals("too many spans", usage.getMessage());
    }

    // ---- colors ---------------------------------------------------------------------------------------------------

    @Test
    void colorsRoundTripThroughNativeWords() {
        for (Color color : List.of(Color.rgb(1, 2, 3), Color.rgba(250, 128, 0, 7), Color.indexed(200), Color.RED,
                Color.DEFAULT_FG, Color.DEFAULT_BG, Color.TRANSPARENT)) {
            assertEquals(color, Color.fromRaw(color.toRaw()), color.toString());
        }
        // Header example: indexed red at slot 1.
        assertArrayEquals(
                new short[] {(short) (0x80 | (1 << SHIFT)), (short) (OpenTuiConstants.OT_COLOR_INDEXED << SHIFT), 0,
                    255},
                Color.indexed(1).toRaw());
        assertArrayEquals(new short[] {255, (short) (255 | (2 << SHIFT)), 255, 255}, Color.DEFAULT_FG.toRaw());
        // Palette slot 255 sets the sign bit of word 0.
        Color last = Color.indexed(255);
        assertEquals((short) (238 | (255 << SHIFT)), last.word0());
        assertEquals(255, Color.fromRaw(last.toRaw()).paletteSlot());
        // Unknown intents decode as RGB.
        assertEquals(Color.Intent.RGB, Color.fromRaw((short) 1, (short) (2 | (9 << SHIFT)), (short) 3, (short) 4)
                .intent());
    }

    @Test
    void colorsWriteToAndReadFromMemory() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment seg = arena.allocate(16);
            Color color = Color.indexed(42).withAlpha(128);
            color.writeTo(seg, 3);
            assertEquals(color, Color.readFrom(seg, 3));
            assertEquals(color.word1(), seg.get(ValueLayout.JAVA_SHORT_UNALIGNED, 5));
        }
    }

    @Test
    void paletteSnapshotsFollowXterm() {
        assertEquals(0x800000, Color.ansi256(1));
        assertEquals(0x000000, Color.ansi256(16));
        assertEquals(0xff0000, Color.ansi256(196));
        assertEquals(0xffffff, Color.ansi256(231));
        assertEquals(0x5f87af, Color.ansi256(67));
        assertEquals(0x080808, Color.ansi256(232));
        assertEquals(0xeeeeee, Color.ansi256(255));
        assertEquals(Color.Intent.INDEXED, Color.indexed(9).intent());
        assertEquals(9, Color.indexed(9).paletteSlot());
        assertEquals(0, Color.rgb(1, 2, 3).paletteSlot());
    }

    @Test
    void parseAcceptsHexAndNames() {
        assertEquals(Color.rgb(0xff, 0xaa, 0x00), Color.parse("#fa0"));
        assertEquals(Color.rgba(255, 136, 0, 136), Color.parse("#F808"));
        assertEquals(Color.rgb(0x12, 0xab, 0x34), Color.parse("12ab34"));
        assertEquals(Color.rgba(0x12, 0xab, 0x34, 0x80), Color.parse("#12ab3480"));
        assertEquals(Color.TRANSPARENT, Color.parse("transparent"));
        assertEquals(Color.RED, Color.parse("Red"));
        assertEquals(Color.BRIGHT_BLUE, Color.parse("bright-blue"));
        assertEquals(Color.GRAY, Color.parse("grey"));
        assertEquals(Color.hex(0xffa500), Color.parse("orange"));
        for (String invalid : List.of("", "#", "#12", "#12345", "#gggggg", "+12345", "#1234567", "#red", "nope")) {
            assertTrue(Color.tryParse(invalid).isEmpty(), invalid);
            assertThrows(IllegalArgumentException.class, () -> Color.parse(invalid), invalid);
        }
    }

    @Test
    void colorOperations() {
        assertEquals(Color.rgb(128, 128, 128), Color.fromFloats(0.5f, 0.5f, 0.5f, 1f));
        assertEquals(Color.rgba(0, 255, 0, 0), Color.fromFloats(-1f, 2f, Float.NaN, 0f));
        Color base = Color.rgb(0, 0, 0);
        assertEquals(Color.rgb(128, 128, 128), base.blend(Color.rgb(255, 255, 255), 0.5));
        assertSame(base, base.blend(Color.WHITE, 0));
        assertEquals(Color.WHITE, base.blend(Color.WHITE, 1));
        // A half-transparent overlay contributes half its weight.
        assertEquals(Color.rgb(64, 64, 64), base.tint(Color.rgba(255, 255, 255, 128), 0.5));
        Color faded = Color.RED.withAlpha(10);
        assertEquals(Color.Intent.INDEXED, faded.intent());
        assertEquals(10, faded.a());
        assertTrue(Color.TRANSPARENT.isTransparent());
        assertFalse(Color.BLACK.isTransparent());
        assertThrows(IllegalArgumentException.class, () -> Color.rgb(256, 0, 0));
    }

    // ---- attributes, sides, borders, styles -----------------------------------------------------------------------

    @Test
    void attributesCombineAndPackLinks() {
        Attributes bold = Attributes.BOLD;
        Attributes both = bold.or(Attributes.UNDERLINE);
        assertEquals(OpenTuiConstants.OT_ATTR_BOLD | OpenTuiConstants.OT_ATTR_UNDERLINE, both.bits());
        assertTrue(both.contains(bold));
        assertFalse(bold.contains(both));
        assertEquals(bold, both.and(bold));
        assertEquals(Attributes.UNDERLINE, both.without(bold));
        assertTrue(Attributes.NONE.isEmpty());

        int packed = both.packWithLink(0xabcdef);
        assertEquals(both.bits() | (0xabcdef << OpenTuiConstants.OT_ATTR_LINK_SHIFT), packed);
        assertEquals(both, Attributes.fromPacked(packed));
        assertEquals(0xabcdef, Attributes.linkIdFromPacked(packed));
        assertEquals(0xffffff, Attributes.linkIdFromPacked(Attributes.STRIKETHROUGH.packWithLink(0xffffff)));
        assertThrows(IllegalArgumentException.class, () -> bold.packWithLink(1 << 24));
        // Only the low eight bits are attributes.
        assertEquals(0xff, Attributes.fromBits(0x1ff).bits());
    }

    @Test
    void sidesAndBorders() {
        assertEquals(Sides.ALL, Sides.TOP.or(Sides.BOTTOM).or(Sides.LEFT).or(Sides.RIGHT));
        assertEquals(Sides.ALL, Sides.HORIZONTAL.or(Sides.VERTICAL));
        assertTrue(Sides.ALL.contains(Sides.HORIZONTAL));
        assertFalse(Sides.TOP.contains(Sides.ALL));
        assertEquals(15, Sides.ALL.bits());

        for (BorderStyle style : BorderStyle.values()) {
            assertEquals(11, style.chars().length);
            assertEquals(style, BorderStyle.fromRaw(style.raw()));
        }
        assertEquals('╭', BorderStyle.ROUNDED.chars()[0]);
        assertEquals('┼', BorderStyle.SINGLE.chars()[10]);
        assertEquals('━', BorderStyle.HEAVY.chars()[4]);
    }

    @Test
    void stylesMergeAndSpansBuild() {
        Style base = Style.empty().fg(Color.RED).bg(Color.BLUE).bold();
        Style patched = base.merge(Style.empty().fg(Color.GREEN).underline().link("https://opentui.com"));
        assertEquals(Color.GREEN, patched.fg());
        assertEquals(Color.BLUE, patched.bg());
        assertEquals(Attributes.BOLD.or(Attributes.UNDERLINE), patched.attributes());
        assertEquals("https://opentui.com", patched.link());
        assertTrue(Style.empty().isEmpty());

        Span span = Span.plain("Open").fg(Color.RED).bold().italic().link("https://x");
        assertEquals("Open", span.text());
        assertEquals(Color.RED, span.style().fg());
        assertTrue(span.style().attributes().contains(Attributes.BOLD.or(Attributes.ITALIC)));
        assertEquals("https://x", span.linkUrl());
        assertEquals(Color.CYAN, Span.of("x", Color.CYAN).style().fg());
        assertEquals(Attributes.DIM, Span.of("x", Style.empty().dim()).style().attributes());
    }

    // ---- layout ---------------------------------------------------------------------------------------------------

    @Test
    void layoutPropertiesEncodeTheirNativeGroups() {
        LayoutProperty.Encoded grow = LayoutProperty.flexGrow(1f).encode();
        assertEquals(OpenTuiConstants.OT_STYLE_FLOAT, grow.group());
        assertEquals(OpenTuiConstants.OT_STYLE_FLOAT_FLEX_GROW, grow.kind());
        assertEquals(OpenTuiConstants.OT_EDGE_NONE, grow.edge());
        assertEquals(OpenTuiConstants.OT_UNIT_UNDEFINED, grow.unit());
        assertEquals(1f, grow.value());

        LayoutProperty.Encoded padding = LayoutProperty.padding(Edge.HORIZONTAL, 2f).encode();
        assertEquals(new LayoutProperty.Encoded(OpenTuiConstants.OT_STYLE_VALUE, OpenTuiConstants.OT_STYLE_VALUE_PADDING,
                OpenTuiConstants.OT_EDGE_HORIZONTAL, OpenTuiConstants.OT_UNIT_POINT, 2f,
                OpenTuiConstants.OT_STYLE_FLAGS_NONE), padding);

        LayoutProperty.Encoded fixed = LayoutProperty.fixedHeight(Length.percent(50f)).encode();
        assertEquals(OpenTuiConstants.OT_STYLE_DIMENSION, fixed.group());
        assertEquals(OpenTuiConstants.OT_DIMENSION_HEIGHT, fixed.kind());
        assertEquals(OpenTuiConstants.OT_STYLE_DISABLE_FLEX_SHRINK, fixed.flags());
        assertEquals(OpenTuiConstants.OT_UNIT_PERCENT, fixed.unit());

        LayoutProperty.Encoded display = LayoutProperty.display(Display.NONE).encode();
        assertEquals(OpenTuiConstants.OT_STYLE_ENUM, display.group());
        assertEquals(OpenTuiConstants.OT_STYLE_ENUM_DISPLAY, display.kind());
        assertEquals((float) OpenTuiConstants.OT_DISPLAY_NONE, display.value());

        LayoutProperty.Encoded row = LayoutProperty.flexDirection(FlexDirection.ROW).encode();
        assertEquals(OpenTuiConstants.OT_FLEX_DIRECTION_ROW, (int) row.value());

        LayoutProperty.Encoded gap = LayoutProperty.gap(Gutter.ROW, 1f).encode();
        assertEquals(OpenTuiConstants.OT_GUTTER_ROW, gap.edge());
        assertEquals(OpenTuiConstants.OT_STYLE_VALUE_GAP, gap.kind());

        LayoutProperty.Encoded auto = LayoutProperty.width(Length.auto()).encode();
        assertEquals(OpenTuiConstants.OT_UNIT_AUTO, auto.unit());
        assertTrue(Float.isNaN(auto.value()));
        assertEquals(LayoutProperty.width(10f), LayoutProperty.width(Length.cells(10f)));
    }

    @Test
    void lengthsDecode() {
        assertEquals(Length.cells(3f), Length.decode(OpenTuiConstants.OT_UNIT_POINT, 3f));
        assertEquals(Length.percent(25f), Length.decode(OpenTuiConstants.OT_UNIT_PERCENT, 25f));
        assertEquals(Length.AUTO, Length.decode(OpenTuiConstants.OT_UNIT_AUTO, 7f));
        assertEquals(Length.UNDEFINED, Length.decode(99, 7f));
        assertTrue(Length.UNDEFINED.isUndefined());
    }

    @Test
    void rectsReadLayoutStructs() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment seg = OtSceneLayout.allocate(arena);
            OtSceneLayout.left(seg, 1f);
            OtSceneLayout.top(seg, 2f);
            OtSceneLayout.width(seg, 10f);
            OtSceneLayout.height(seg, 4f);
            OtSceneLayout.screenX(seg, 5.0);
            OtSceneLayout.screenY(seg, 6.0);
            Rect rect = Rect.fromSegment(seg);
            assertEquals(new Rect(1f, 2f, 0f, 0f, 10f, 4f, 5.0, 6.0), rect);
            assertEquals(5, rect.x());
            assertEquals(6, rect.y());
            assertEquals(10, rect.intWidth());
            assertEquals(4, rect.intHeight());
            assertTrue(rect.contains(5, 6));
            assertTrue(rect.contains(14, 9));
            assertFalse(rect.contains(15, 9));
            assertFalse(rect.contains(4, 6));
            assertFalse(rect.isEmpty());
            assertTrue(Rect.EMPTY.isEmpty());
        }
    }

    // ---- animation ------------------------------------------------------------------------------------------------

    @Test
    void easingsHitTheirEnds() throws IllegalAccessException {
        int count = 0;
        for (Field field : Easing.class.getFields()) {
            if (field.getType() != Easing.class) {
                continue;
            }
            Easing easing = (Easing) field.get(null);
            assertEquals(0.0, easing.apply(0.0), field.getName());
            assertEquals(1.0, easing.apply(1.0), field.getName());
            assertEquals(0.0, easing.apply(-1.0), field.getName());
            assertEquals(1.0, easing.apply(2.0), field.getName());
            assertEquals(0.0, easing.apply(Double.NaN), field.getName());
            count++;
        }
        assertTrue(count >= 20, "easings: " + count);
        assertEquals(0.25, Easing.IN_QUAD.apply(0.5), 1e-12);
        assertEquals(0.75, Easing.OUT_QUAD.apply(0.5), 1e-12);
        assertEquals(0.5, Easing.IN_OUT_SINE.apply(0.5), 1e-12);
        assertEquals(0.125, Easing.IN_CUBIC.apply(0.5), 1e-12);
        assertEquals(0.5, Easing.IN_OUT_CUBIC.apply(0.5), 1e-12);
        assertEquals(0.5, Easing.IN_OUT_EXPO.apply(0.5), 1e-12);
        assertTrue(Easing.IN_BACK.apply(0.2) < 0, "back easings undershoot");
        assertTrue(Easing.OUT_BACK.apply(0.8) > 1, "back easings overshoot");
        assertEquals(7.5625 * 0.01, Easing.OUT_BOUNCE.apply(0.1), 1e-12);
    }

    @Test
    void timelineProgressesTweensAndCallbacks() {
        List<Double> values = new ArrayList<>();
        List<String> events = new ArrayList<>();
        Timeline timeline = new Timeline()
                .add(new Tween(0, 100).durationMs(100).onUpdate(values::add)
                        .onStart(() -> events.add("start"))
                        .onComplete(() -> events.add("complete")))
                .add(50, new Tween(0, 1).durationMs(100).delayMs(50).onComplete(() -> events.add("second")))
                .call(120, () -> events.add("call"))
                .onComplete(() -> events.add("timeline"));
        assertEquals(200.0, timeline.durationMs());
        assertFalse(timeline.isPlaying());

        timeline.update(50); // paused: nothing happens
        assertTrue(values.isEmpty());

        timeline.play();
        timeline.update(0);
        assertEquals(List.of(0.0), values);
        timeline.update(25);
        assertEquals(25.0, values.getLast(), 1e-9);
        timeline.update(25);
        assertEquals(50.0, values.getLast(), 1e-9);
        timeline.pause();
        timeline.update(1000);
        assertEquals(50.0, timeline.currentTimeMs());
        timeline.play();
        timeline.update(60);
        assertEquals(100.0, values.getLast());
        assertEquals(List.of("start", "complete"), events);
        int updates = values.size();
        timeline.update(30); // 140: past the call
        assertEquals(updates, values.size(), "a completed tween stays put");
        assertEquals(List.of("start", "complete", "call"), events);
        assertFalse(timeline.isFinished());
        timeline.update(100);
        assertTrue(timeline.isFinished());
        assertFalse(timeline.isPlaying());
        assertEquals(List.of("start", "complete", "call", "second", "timeline"), events);
        assertEquals(200.0, timeline.currentTimeMs());

        events.clear();
        timeline.play(); // a finished timeline restarts
        timeline.update(0);
        assertEquals(List.of("start"), events);
    }

    @Test
    void timelineSeeksLoopsAndRestarts() {
        double[] value = {Double.NaN};
        Tween tween = new Tween(10, 20).durationMs(100).easing(Easing.LINEAR).onUpdate(v -> value[0] = v);
        Timeline timeline = new Timeline().add(tween).loop(true);
        timeline.seek(40);
        assertEquals(14.0, value[0], 1e-9);
        assertFalse(timeline.isPlaying());

        timeline.play();
        timeline.update(80); // 120 wraps to 20
        assertEquals(20.0, timeline.currentTimeMs(), 1e-9);
        assertEquals(12.0, value[0], 1e-9);
        assertFalse(timeline.isFinished());

        timeline.restart();
        timeline.update(0);
        assertEquals(10.0, value[0]);
        assertTrue(timeline.isPlaying());
    }

    @Test
    void tweensLoopAndAlternate() {
        Tween tween = new Tween(0, 10).durationMs(100).loops(3).alternate(true);
        assertEquals(300.0, tween.lengthMs());
        assertEquals(5.0, tween.valueAt(50), 1e-9);
        assertEquals(5.0, tween.valueAt(150), 1e-9); // backward run
        assertEquals(2.0, tween.valueAt(180), 1e-9);
        assertEquals(10.0, tween.endValue());
        assertEquals(0.0, new Tween(0, 10).loops(2).alternate(true).endValue());
        assertTrue(new Tween(0, 1).forever().isForever());
        assertEquals(Double.POSITIVE_INFINITY, new Timeline().add(new Tween(0, 1).forever()).durationMs());

        List<String> events = new ArrayList<>();
        Timeline timeline = new Timeline()
                .add(new Tween(0, 1).durationMs(10).loops(3).onLoop(() -> events.add("loop"))
                        .onComplete(() -> events.add("done")))
                .play();
        for (int i = 0; i < 4; i++) {
            timeline.update(10);
        }
        assertEquals(List.of("loop", "loop", "done"), events);
    }

    // ---- post-processing ------------------------------------------------------------------------------------------

    @Test
    void colorMatrixMath() {
        assertEquals(Color.rgb(76, 76, 76), ColorMatrix.GRAYSCALE.apply(Color.rgb(255, 0, 0)));
        assertEquals(Color.rgb(51, 151, 255), ColorMatrix.brightness(0.2f).apply(Color.rgb(0, 100, 250)));
        assertEquals(Color.rgb(50, 100, 25), ColorMatrix.gain(0.5f).apply(Color.rgb(100, 200, 50)));
        assertEquals(Color.rgb(128, 128, 128), ColorMatrix.INVERT.strength(0.5f).apply(Color.rgb(0, 0, 0)));
        assertEquals(Color.rgb(255, 155, 5), ColorMatrix.invert().apply(Color.rgb(0, 100, 250)));
        assertEquals(Color.rgb(1, 2, 3), ColorMatrix.identity().apply(Color.rgb(1, 2, 3)));
        assertEquals(ColorMatrix.GRAYSCALE, ColorMatrix.saturation(0f));
        assertEquals(Color.rgb(128, 128, 128), ColorMatrix.contrast(0f).apply(Color.rgb(10, 200, 90)));
        assertEquals(Color.rgb(10, 200, 90), ColorMatrix.contrast(1f).apply(Color.rgb(10, 200, 90)));
        assertEquals(Color.rgb(255, 0, 0), ColorMatrix.tint(Color.rgb(255, 0, 0), 1f).apply(Color.rgb(0, 200, 90)));
        assertEquals(Color.rgb(64, 100, 45), ColorMatrix.tint(Color.rgb(128, 0, 0), 0.5f)
                .apply(Color.rgb(0, 200, 90)));
        // Palette colors transform through their snapshots and come out RGB.
        assertEquals(Color.Intent.RGB, ColorMatrix.identity().apply(Color.RED).intent());

        float[] saturationOne = ColorMatrix.saturation(1f).values();
        float[] identity = ColorMatrix.IDENTITY.values();
        for (int i = 0; i < 16; i++) {
            assertEquals(identity[i], saturationOne[i], 1e-6f);
        }

        // Inverting twice is the identity; multiplying applies the right-hand matrix first.
        ColorMatrix twice = ColorMatrix.INVERT.multiply(ColorMatrix.INVERT);
        Color sample = Color.rgb(12, 34, 56);
        assertEquals(sample, twice.apply(sample));
        ColorMatrix grayThenBright = ColorMatrix.brightness(0.2f).multiply(ColorMatrix.GRAYSCALE);
        assertEquals(ColorMatrix.brightness(0.2f).apply(ColorMatrix.GRAYSCALE.apply(sample)),
                grayThenBright.apply(sample));
        assertEquals(grayThenBright, ColorMatrix.GRAYSCALE.then(ColorMatrix.brightness(0.2f)));
        assertEquals(sample, ColorMatrix.IDENTITY.multiply(ColorMatrix.IDENTITY).apply(sample));

        ColorMatrix fg = ColorMatrix.SEPIA.strength(0.6f).channels(Channels.FOREGROUND);
        assertEquals(0.6f, fg.strength());
        assertEquals(Channels.FOREGROUND, fg.channels());
        assertEquals(1, Channels.FOREGROUND.raw());
        assertEquals(3, Channels.BOTH.raw());
        assertEquals(1f, ColorMatrix.SEPIA.strength(), "presets are unchanged");

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment seg = arena.allocate(64);
            ColorMatrix.SEPIA.writeTo(seg, 0);
            assertEquals(0.393f, seg.get(ValueLayout.JAVA_FLOAT, 0));
            assertEquals(1f, seg.get(ValueLayout.JAVA_FLOAT, 60));
        }
        assertThrows(IllegalArgumentException.class, () -> ColorMatrix.of(1f, 2f));
    }

    // ---- theme ----------------------------------------------------------------------------------------------------

    @Test
    void themePresets() {
        Theme dark = Theme.dark();
        assertEquals(ThemeMode.DARK, dark.mode());
        assertEquals(Color.hex(0x12161c), dark.background());
        assertEquals(Color.hex(0x68d3a8), dark.accent());
        assertEquals(Color.hex(0x2f4a63), dark.selection());
        assertEquals(Color.hex(0xff6b6b), dark.error());

        Theme light = Theme.light();
        assertEquals(ThemeMode.LIGHT, light.mode());
        assertEquals(Color.hex(0xf7f8fa), light.background());
        assertEquals(Color.hex(0x1f6feb), light.focus());
        assertEquals(Color.hex(0xc53030), light.error());

        assertEquals(light, Theme.forMode(ThemeMode.LIGHT));
        assertEquals(dark, Theme.forMode(ThemeMode.DARK));
        assertEquals(Color.DEFAULT_FG, Theme.terminal().foreground());

        assertEquals(ThemeMode.DARK, ThemeMode.fromBackground(dark.background()));
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromBackground(light.background()));
        assertEquals(ThemeMode.DARK, ThemeMode.fromBackground(Color.rgb(128, 128, 128)));
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromBackground(Color.rgb(129, 129, 129)));
    }
}
