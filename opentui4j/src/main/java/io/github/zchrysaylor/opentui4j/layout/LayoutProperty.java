package io.github.zchrysaylor.opentui4j.layout;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import java.util.Objects;

/**
 * One flexbox property for a native Yoga node, with the arguments of the {@code ot_scene_set_style} call that sets
 * it. Lengths count terminal cells; factories taking a {@code float} mean cells.
 */
public final class LayoutProperty {

    /** The arguments of one {@code ot_scene_set_style} call. */
    public record Encoded(int group, int kind, int edge, int unit, float value, int flags) {}

    private final String name;
    private final Encoded encoded;

    private LayoutProperty(String name, Encoded encoded) {
        this.name = name;
        this.encoded = encoded;
    }

    /** The property's name, such as {@code "width"}. */
    public String name() {
        return name;
    }

    /** The native call arguments. */
    public Encoded encode() {
        return encoded;
    }

    // ---- encoders -------------------------------------------------------------------------------------------------

    private static LayoutProperty enumeration(String name, int kind, int value) {
        return new LayoutProperty(name, new Encoded(OpenTuiConstants.OT_STYLE_ENUM, kind, OpenTuiConstants.OT_EDGE_NONE,
                OpenTuiConstants.OT_UNIT_UNDEFINED, value, OpenTuiConstants.OT_STYLE_FLAGS_NONE));
    }

    private static LayoutProperty floating(String name, int kind, float value) {
        return new LayoutProperty(name, new Encoded(OpenTuiConstants.OT_STYLE_FLOAT, kind,
                OpenTuiConstants.OT_EDGE_NONE, OpenTuiConstants.OT_UNIT_UNDEFINED, value,
                OpenTuiConstants.OT_STYLE_FLAGS_NONE));
    }

    private static LayoutProperty value(String name, int kind, int edge, Length length) {
        Objects.requireNonNull(length, "length");
        return new LayoutProperty(name, new Encoded(OpenTuiConstants.OT_STYLE_VALUE, kind, edge, length.unit(),
                length.value(), OpenTuiConstants.OT_STYLE_FLAGS_NONE));
    }

    private static LayoutProperty dimension(String name, int kind, Length length) {
        Objects.requireNonNull(length, "length");
        return new LayoutProperty(name, new Encoded(OpenTuiConstants.OT_STYLE_DIMENSION, kind,
                OpenTuiConstants.OT_EDGE_NONE, length.unit(), length.value(),
                OpenTuiConstants.OT_STYLE_DISABLE_FLEX_SHRINK));
    }

    // ---- enumerations ---------------------------------------------------------------------------------------------

    public static LayoutProperty direction(Direction v) {
        return enumeration("direction", OpenTuiConstants.OT_STYLE_ENUM_DIRECTION, v.raw());
    }

    public static LayoutProperty flexDirection(FlexDirection v) {
        return enumeration("flexDirection", OpenTuiConstants.OT_STYLE_ENUM_FLEX_DIRECTION, v.raw());
    }

    public static LayoutProperty justifyContent(Justify v) {
        return enumeration("justifyContent", OpenTuiConstants.OT_STYLE_ENUM_JUSTIFY_CONTENT, v.raw());
    }

    public static LayoutProperty alignContent(Align v) {
        return enumeration("alignContent", OpenTuiConstants.OT_STYLE_ENUM_ALIGN_CONTENT, v.raw());
    }

    public static LayoutProperty alignItems(Align v) {
        return enumeration("alignItems", OpenTuiConstants.OT_STYLE_ENUM_ALIGN_ITEMS, v.raw());
    }

    public static LayoutProperty alignSelf(Align v) {
        return enumeration("alignSelf", OpenTuiConstants.OT_STYLE_ENUM_ALIGN_SELF, v.raw());
    }

    public static LayoutProperty positionType(PositionType v) {
        return enumeration("positionType", OpenTuiConstants.OT_STYLE_ENUM_POSITION_TYPE, v.raw());
    }

    public static LayoutProperty flexWrap(Wrap v) {
        return enumeration("flexWrap", OpenTuiConstants.OT_STYLE_ENUM_FLEX_WRAP, v.raw());
    }

    public static LayoutProperty overflow(Overflow v) {
        return enumeration("overflow", OpenTuiConstants.OT_STYLE_ENUM_OVERFLOW, v.raw());
    }

    public static LayoutProperty display(Display v) {
        return enumeration("display", OpenTuiConstants.OT_STYLE_ENUM_DISPLAY, v.raw());
    }

    public static LayoutProperty boxSizing(BoxSizing v) {
        return enumeration("boxSizing", OpenTuiConstants.OT_STYLE_ENUM_BOX_SIZING, v.raw());
    }

    public static LayoutProperty layoutMode(LayoutMode v) {
        return enumeration("layoutMode", OpenTuiConstants.OT_STYLE_ENUM_LAYOUT_MODE, v.raw());
    }

    // ---- floats ---------------------------------------------------------------------------------------------------

    public static LayoutProperty flex(float v) {
        return floating("flex", OpenTuiConstants.OT_STYLE_FLOAT_FLEX, v);
    }

    public static LayoutProperty flexGrow(float v) {
        return floating("flexGrow", OpenTuiConstants.OT_STYLE_FLOAT_FLEX_GROW, v);
    }

    public static LayoutProperty flexShrink(float v) {
        return floating("flexShrink", OpenTuiConstants.OT_STYLE_FLOAT_FLEX_SHRINK, v);
    }

    public static LayoutProperty aspectRatio(float v) {
        return floating("aspectRatio", OpenTuiConstants.OT_STYLE_FLOAT_ASPECT_RATIO, v);
    }

    // ---- lengths --------------------------------------------------------------------------------------------------

    public static LayoutProperty width(Length v) {
        return value("width", OpenTuiConstants.OT_STYLE_VALUE_WIDTH, OpenTuiConstants.OT_EDGE_NONE, v);
    }

    public static LayoutProperty width(float cells) {
        return width(Length.cells(cells));
    }

    public static LayoutProperty height(Length v) {
        return value("height", OpenTuiConstants.OT_STYLE_VALUE_HEIGHT, OpenTuiConstants.OT_EDGE_NONE, v);
    }

    public static LayoutProperty height(float cells) {
        return height(Length.cells(cells));
    }

    /** Width that also disables flex shrinking, applied atomically ({@code OT_STYLE_DIMENSION}). */
    public static LayoutProperty fixedWidth(Length v) {
        return dimension("fixedWidth", OpenTuiConstants.OT_DIMENSION_WIDTH, v);
    }

    public static LayoutProperty fixedWidth(float cells) {
        return fixedWidth(Length.cells(cells));
    }

    /** Height that also disables flex shrinking, applied atomically ({@code OT_STYLE_DIMENSION}). */
    public static LayoutProperty fixedHeight(Length v) {
        return dimension("fixedHeight", OpenTuiConstants.OT_DIMENSION_HEIGHT, v);
    }

    public static LayoutProperty fixedHeight(float cells) {
        return fixedHeight(Length.cells(cells));
    }

    public static LayoutProperty minWidth(Length v) {
        return value("minWidth", OpenTuiConstants.OT_STYLE_VALUE_MIN_WIDTH, OpenTuiConstants.OT_EDGE_NONE, v);
    }

    public static LayoutProperty minWidth(float cells) {
        return minWidth(Length.cells(cells));
    }

    public static LayoutProperty minHeight(Length v) {
        return value("minHeight", OpenTuiConstants.OT_STYLE_VALUE_MIN_HEIGHT, OpenTuiConstants.OT_EDGE_NONE, v);
    }

    public static LayoutProperty minHeight(float cells) {
        return minHeight(Length.cells(cells));
    }

    public static LayoutProperty maxWidth(Length v) {
        return value("maxWidth", OpenTuiConstants.OT_STYLE_VALUE_MAX_WIDTH, OpenTuiConstants.OT_EDGE_NONE, v);
    }

    public static LayoutProperty maxWidth(float cells) {
        return maxWidth(Length.cells(cells));
    }

    public static LayoutProperty maxHeight(Length v) {
        return value("maxHeight", OpenTuiConstants.OT_STYLE_VALUE_MAX_HEIGHT, OpenTuiConstants.OT_EDGE_NONE, v);
    }

    public static LayoutProperty maxHeight(float cells) {
        return maxHeight(Length.cells(cells));
    }

    public static LayoutProperty flexBasis(Length v) {
        return value("flexBasis", OpenTuiConstants.OT_STYLE_VALUE_FLEX_BASIS, OpenTuiConstants.OT_EDGE_NONE, v);
    }

    public static LayoutProperty flexBasis(float cells) {
        return flexBasis(Length.cells(cells));
    }

    public static LayoutProperty margin(Edge edge, Length v) {
        return value("margin", OpenTuiConstants.OT_STYLE_VALUE_MARGIN, edge.raw(), v);
    }

    public static LayoutProperty margin(Edge edge, float cells) {
        return margin(edge, Length.cells(cells));
    }

    public static LayoutProperty padding(Edge edge, Length v) {
        return value("padding", OpenTuiConstants.OT_STYLE_VALUE_PADDING, edge.raw(), v);
    }

    public static LayoutProperty padding(Edge edge, float cells) {
        return padding(edge, Length.cells(cells));
    }

    public static LayoutProperty position(Edge edge, Length v) {
        return value("position", OpenTuiConstants.OT_STYLE_VALUE_POSITION, edge.raw(), v);
    }

    public static LayoutProperty position(Edge edge, float cells) {
        return position(edge, Length.cells(cells));
    }

    public static LayoutProperty gap(Gutter gutter, Length v) {
        return value("gap", OpenTuiConstants.OT_STYLE_VALUE_GAP, gutter.raw(), v);
    }

    public static LayoutProperty gap(Gutter gutter, float cells) {
        return gap(gutter, Length.cells(cells));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LayoutProperty that && name.equals(that.name) && encoded.equals(that.encoded);
    }

    @Override
    public int hashCode() {
        return 31 * name.hashCode() + encoded.hashCode();
    }

    @Override
    public String toString() {
        return "LayoutProperty[" + name + ", " + encoded + "]";
    }
}
