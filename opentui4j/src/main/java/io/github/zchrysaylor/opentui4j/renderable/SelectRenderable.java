package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.input.KeyAliasMap;
import io.github.zchrysaylor.opentui4j.input.KeyBinding;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A vertical list of options with one selected, as {@code @opentui/core}'s {@code SelectRenderable}, painted each
 * frame with a {@link Painter}. Each option takes one row, or as many as its {@link #font(AsciiFont) font} is tall,
 * and one more with {@link #showDescription(boolean) descriptions}; the list scrolls to keep the selection in view and,
 * with {@link #showScrollIndicator(boolean)}, marks its position when it overflows.
 *
 * <p>Keys while focused are {@link #defaultSelectKeyBindings()}, which {@link #keyBindings(List)} changes: Up / k and
 * Down / j move, Shift with Up / Down moves {@link #fastScrollStep(int)} options, and Enter chooses. PageUp / PageDown
 * move a view and Home / End go to the ends. A click selects and chooses the option under the pointer; the wheel moves
 * the selection.
 */
public class SelectRenderable extends Renderable<SelectRenderable> {

    /** Hears of a selection: the index and its option, null if there is none. */
    @FunctionalInterface
    public interface SelectionHandler {
        void onEvent(Cx cx, int index, SelectOption option);
    }

    /** The actions select keys are bound to, as {@code @opentui/core}'s {@code SelectAction}. */
    public enum SelectAction {
        MOVE_UP, MOVE_DOWN, MOVE_UP_FAST, MOVE_DOWN_FAST, SELECT_CURRENT
    }

    private static final List<KeyBinding<SelectAction>> DEFAULT_BINDINGS = List.of(
            KeyBinding.of("up", SelectAction.MOVE_UP),
            KeyBinding.of("k", SelectAction.MOVE_UP),
            KeyBinding.of("down", SelectAction.MOVE_DOWN),
            KeyBinding.of("j", SelectAction.MOVE_DOWN),
            KeyBinding.of("shift+up", SelectAction.MOVE_UP_FAST),
            KeyBinding.of("shift+down", SelectAction.MOVE_DOWN_FAST),
            KeyBinding.of("return", SelectAction.SELECT_CURRENT),
            KeyBinding.of("kpenter", SelectAction.SELECT_CURRENT),
            KeyBinding.of("linefeed", SelectAction.SELECT_CURRENT));

    /** The default bindings, those of {@code @opentui/core}'s {@code defaultSelectKeybindings}. */
    public static List<KeyBinding<SelectAction>> defaultSelectKeyBindings() {
        return DEFAULT_BINDINGS;
    }

    private final OptionList list = new OptionList();
    private List<KeyBinding<SelectAction>> keyBindings = List.of();
    private KeyAliasMap keyAliases = KeyAliasMap.DEFAULT;
    private KeyBinding.Table<SelectAction> keyTable = KeyBinding.Table.merge(DEFAULT_BINDINGS, List.of(), keyAliases);
    private AsciiFont font;
    private int offset;
    private boolean showDescription = true;
    private boolean showScrollIndicator;
    private boolean showIndicator = true;
    private boolean wrapSelection;
    private int itemSpacing;
    private int fastScrollStep = 5;
    private Color fg;
    private Color focusedFg;
    private Color bg = Color.TRANSPARENT;
    private Color focusedBg;
    private Color selectedBg;
    private Color selectedFg;
    private Color descriptionColor;
    private Color selectedDescriptionColor;
    private Color indicatorColor;
    /** Rows the last paint showed, for paging before the first frame. */
    private int paintedHeight;

    public SelectRenderable(App app) {
        super(app, NodeKind.CUSTOM);
        Theme theme = app.theme();
        fg = theme.foreground();
        selectedBg = theme.highlight();
        selectedFg = theme.highlightForeground();
        descriptionColor = theme.muted();
        selectedDescriptionColor = theme.foreground();
        indicatorColor = theme.thumb();
        focusable(true);
        addHooks(Hooks.RENDER_SELF);
    }

    // ---- options ------------------------------------------------------------------------------------------------

    public SelectRenderable options(List<SelectOption> options) {
        list.set(options);
        offset = 0;
        return rendered();
    }

    /** Options with these names and no descriptions. */
    public SelectRenderable options(String... names) {
        return options(Arrays.stream(names).map(SelectOption::of).toList());
    }

    public List<SelectOption> options() {
        return list.options();
    }

    public SelectRenderable showDescription(boolean show) {
        showDescription = show;
        return rendered();
    }

    public boolean isShowDescription() {
        return showDescription;
    }

    /** Whether a mark at the right edge shows the scroll position while the options overflow. Off by default. */
    public SelectRenderable showScrollIndicator(boolean show) {
        showScrollIndicator = show;
        return rendered();
    }

    public boolean isShowScrollIndicator() {
        return showScrollIndicator;
    }

    /** Draws option names in an ASCII art font; null, the default, draws them as text. */
    public SelectRenderable font(AsciiFont font) {
        this.font = font;
        follow(visibleItems());
        return rendered();
    }

    /** Draws option names in the font {@link AsciiFont#byName(String)} finds. */
    public SelectRenderable font(String name) {
        return font(name == null ? null : AsciiFont.byName(name));
    }

    public AsciiFont font() {
        return font;
    }

    /** Bindings over {@link #defaultSelectKeyBindings()}; {@link KeyBinding#unbind} removes a default. */
    public SelectRenderable keyBindings(List<KeyBinding<SelectAction>> bindings) {
        keyBindings = bindings == null ? List.of() : List.copyOf(bindings);
        keyTable = KeyBinding.Table.merge(DEFAULT_BINDINGS, keyBindings, keyAliases);
        return this;
    }

    public List<KeyBinding<SelectAction>> keyBindings() {
        return keyTable.bindings();
    }

    /** Key name aliases, added to {@link KeyAliasMap#DEFAULT}. */
    public SelectRenderable keyAliasMap(KeyAliasMap aliases) {
        keyAliases = aliases == null ? KeyAliasMap.DEFAULT : KeyAliasMap.withDefaults(aliases.aliases());
        keyTable = KeyBinding.Table.merge(DEFAULT_BINDINGS, keyBindings, keyAliases);
        return this;
    }

    /** Whether a {@code ▶} marks the selected option. On by default. */
    public SelectRenderable showSelectionIndicator(boolean show) {
        showIndicator = show;
        return rendered();
    }

    /** Whether moving past either end wraps to the other. */
    public SelectRenderable wrapSelection(boolean wrap) {
        wrapSelection = wrap;
        return this;
    }

    /** Blank rows between options. */
    public SelectRenderable itemSpacing(int rows) {
        itemSpacing = Math.max(0, rows);
        return rendered();
    }

    /** Number of items moved by Shift+Up / Shift+Down; 5 by default. */
    public SelectRenderable fastScrollStep(int step) {
        fastScrollStep = Math.max(1, step);
        return this;
    }

    public int fastScrollStep() {
        return fastScrollStep;
    }

    /** Selects an option without calling the change handlers. */
    public SelectRenderable selectedIndex(int index) {
        if (list.select(index)) {
            requestRender();
        }
        return this;
    }

    public int selectedIndex() {
        return list.selectedIndex();
    }

    public Optional<SelectOption> selectedOption() {
        return list.selectedOption();
    }

    // ---- colors -------------------------------------------------------------------------------------------------

    public SelectRenderable fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable fg(String color) {
        return fg(color == null ? null : Color.parse(color));
    }

    /** Alias for {@link #fg(Color)}, matching {@code @opentui/core}'s {@code textColor}. */
    public SelectRenderable textColor(Color color) {
        return fg(color);
    }

    public SelectRenderable textColor(String color) {
        return textColor(color == null ? null : Color.parse(color));
    }

    /** Foreground color for unselected options while focused (defaults to {@link #fg(Color)} when unset). */
    public SelectRenderable focusedFg(Color color) {
        focusedFg = color;
        return rendered();
    }

    public SelectRenderable focusedFg(String color) {
        return focusedFg(color == null ? null : Color.parse(color));
    }

    /** The list background (overrides {@link Renderable#bg(Color)}). */
    @Override
    public SelectRenderable bg(Color color) {
        return listBg(color);
    }

    /** The list background; transparent by default. */
    public SelectRenderable listBg(Color color) {
        bg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable listBg(String color) {
        return listBg(color == null ? null : Color.parse(color));
    }

    /** Alias for {@link #focusedFg(Color)}, matching {@code @opentui/core}'s {@code focusedTextColor}. */
    public SelectRenderable focusedTextColor(Color color) {
        return focusedFg(color);
    }

    /** Alias for {@link #focusedBg(Color)}, matching {@code @opentui/core}'s {@code focusedBackgroundColor}. */
    public SelectRenderable focusedBackgroundColor(Color color) {
        return focusedBg(color);
    }

    /** Alias for {@link #selectedBg(Color)}, matching {@code @opentui/core}'s {@code selectedBackgroundColor}. */
    public SelectRenderable selectedBackgroundColor(Color color) {
        return selectedBg(color);
    }

    /** Alias for {@link #selectedFg(Color)}, matching {@code @opentui/core}'s {@code selectedTextColor}. */
    public SelectRenderable selectedTextColor(Color color) {
        return selectedFg(color);
    }

    public SelectRenderable focusedBg(Color color) {
        focusedBg = color;
        return rendered();
    }

    public SelectRenderable focusedBg(String color) {
        return focusedBg(color == null ? null : Color.parse(color));
    }

    public SelectRenderable selectedBg(Color color) {
        selectedBg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable selectedBg(String color) {
        return selectedBg(color == null ? null : Color.parse(color));
    }

    public SelectRenderable selectedFg(Color color) {
        selectedFg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable selectedFg(String color) {
        return selectedFg(color == null ? null : Color.parse(color));
    }

    public SelectRenderable descriptionColor(Color color) {
        descriptionColor = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable descriptionColor(String color) {
        return descriptionColor(color == null ? null : Color.parse(color));
    }

    public SelectRenderable selectedDescriptionColor(Color color) {
        selectedDescriptionColor = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable selectedDescriptionColor(String color) {
        return selectedDescriptionColor(color == null ? null : Color.parse(color));
    }

    public SelectRenderable indicatorColor(Color color) {
        indicatorColor = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable indicatorColor(String color) {
        return indicatorColor(color == null ? null : Color.parse(color));
    }

    // ---- callbacks ----------------------------------------------------------------------------------------------

    /** Called with the index and option when the selection moves. */
    public SelectRenderable onChange(SelectionHandler handler) {
        addChangeHandler(handler);
        return this;
    }

    /** Adds a change handler and returns its {@link HandlerId} for {@link #removeHandler(HandlerId)}. */
    public HandlerId addChangeHandler(SelectionHandler handler) {
        return list.onChange(handler);
    }

    /** Called with the index and option chosen with Enter or a click. */
    public SelectRenderable onSelect(SelectionHandler handler) {
        addSelectHandler(handler);
        return this;
    }

    /** Adds a select handler and returns its {@link HandlerId} for {@link #removeHandler(HandlerId)}. */
    public HandlerId addSelectHandler(SelectionHandler handler) {
        return list.onSelect(handler);
    }

    @Override
    public boolean removeHandler(HandlerId id) {
        return list.removeHandler(id) | super.removeHandler(id);
    }

    // ---- behavior -----------------------------------------------------------------------------------------------

    /** Rows an option's name takes. */
    private int nameRows() {
        return font == null ? 1 : Math.max(1, font.lines());
    }

    private int linesPerItem() {
        return nameRows() + (showDescription ? 1 : 0) + itemSpacing;
    }

    private int viewHeight() {
        int height = paintedHeight > 0 ? paintedHeight : layout().intHeight();
        return Math.max(1, height);
    }

    private int visibleItems() {
        return Math.max(1, viewHeight() / linesPerItem());
    }

    /** Keeps the selection in view. */
    private void follow(int visible) {
        offset = OptionList.follow(list.selected(), offset, visible, list.size());
    }

    /** Moves {@code steps} options, wrapping past an end if {@link #wrapSelection(boolean)} is on. */
    private void move(Cx cx, int steps) {
        if (!list.isEmpty()) {
            moveTo(cx, list.step(steps, wrapSelection));
        }
    }

    private void moveTo(Cx cx, int index) {
        if (list.isEmpty()) {
            return;
        }
        int next = Math.clamp(index, 0, list.size() - 1);
        if (next == list.selected()) {
            return;
        }
        list.select(next);
        follow(visibleItems());
        requestRender();
        list.changed(cx);
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (key.isRelease() || list.isEmpty()) {
            return false;
        }
        Optional<SelectAction> action = keyTable.match(key);
        if (action.isPresent()) {
            switch (action.get()) {
                case MOVE_UP -> move(cx, -1);
                case MOVE_DOWN -> move(cx, 1);
                case MOVE_UP_FAST -> move(cx, -fastScrollStep);
                case MOVE_DOWN_FAST -> move(cx, fastScrollStep);
                case SELECT_CURRENT -> list.choose(cx);
            }
            return true;
        }
        if (RenderableKeys.plainKey(key) && !key.modifiers().hasShift() && key.code() instanceof KeyCode.Special special) {
            switch (special) {
                case PAGE_UP -> moveTo(cx, list.selected() - visibleItems());
                case PAGE_DOWN -> moveTo(cx, list.selected() + visibleItems());
                case HOME -> moveTo(cx, 0);
                case END -> moveTo(cx, list.size() - 1);
                default -> {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        if (list.isEmpty()) {
            return false;
        }
        switch (event.kind()) {
            case DOWN -> {
                if (event.button() != MouseButton.LEFT) {
                    return false;
                }
                Rect rect = layout(Observation.PAINT);
                int row = event.y() - rect.y();
                int lines = linesPerItem();
                int index = offset + row / lines;
                if (row < 0 || index >= list.size() || row % lines >= lines - itemSpacing) {
                    return false;
                }
                moveTo(cx, index);
                list.choose(cx);
                return true;
            }
            case SCROLL_UP -> {
                move(cx, -1);
                return true;
            }
            case SCROLL_DOWN -> {
                move(cx, 1);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    protected void handlePaint(Painter painter) {
        int width = painter.width();
        int height = painter.height();
        paintedHeight = height;
        boolean focused = isFocused();
        Color background = focused && focusedBg != null ? focusedBg : bg;
        if (background.a() > 0) {
            painter.clear(background);
        }
        int lines = linesPerItem();
        int visible = Math.max(1, height / lines);
        follow(visible);
        int count = list.size();
        int selected = list.selected();
        int indicatorWidth = showIndicator ? 2 : 0;
        boolean scrollbar = showScrollIndicator && count > visible;
        int textWidth = Math.max(0, width - 1 - (scrollbar ? 1 : 0));
        for (int row = 0; row < visible && offset + row < count; row++) {
            int index = offset + row;
            SelectOption option = list.get(index);
            int y = row * lines;
            boolean isSelected = index == selected;
            if (isSelected) {
                painter.fillRect(0, y, width - (scrollbar ? 1 : 0), Math.min(lines - itemSpacing, height - y),
                        selectedBg);
            }
            Color color = isSelected ? selectedFg : (focused && focusedFg != null ? focusedFg : fg);
            int rows = nameRows();
            if (showIndicator && isSelected) {
                painter.drawText("▶", 1, y, color, null, Attributes.BOLD);
            }
            int nameX = 1 + indicatorWidth;
            int nameWidth = Math.max(0, textWidth - indicatorWidth);
            if (font == null) {
                painter.drawText(Cells.truncate(painter, option.name(), nameWidth), nameX, y, color, null,
                        isSelected ? Attributes.BOLD : Attributes.NONE);
            } else {
                font.renderTo(painter, fitFont(option.name(), nameWidth), nameX, y, color, null);
            }
            if (showDescription && y + rows < height && !option.description().isEmpty()) {
                Color described = isSelected ? selectedDescriptionColor : descriptionColor;
                painter.drawText(Cells.truncate(painter, option.description(), nameWidth), nameX, y + rows,
                        described);
            }
        }
        if (scrollbar) {
            int span = Math.max(1, height - 2);
            int y = 1 + (int) Math.floor(offset / (double) (count - visible) * span);
            painter.drawText("█", width - 1, Math.min(y, height - 1), indicatorColor);
        }
    }

    /** The longest start of {@code text} the font draws within {@code width} cells. */
    private String fitFont(String text, int width) {
        String fitted = text;
        while (!fitted.isEmpty() && font.measure(fitted).width() > width) {
            fitted = fitted.substring(0, fitted.offsetByCodePoints(fitted.length(), -1));
        }
        return fitted;
    }
}
