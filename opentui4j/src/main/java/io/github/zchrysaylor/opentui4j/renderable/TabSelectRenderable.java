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
import io.github.zchrysaylor.opentui4j.layout.Length;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.renderable.SelectRenderable.SelectionHandler;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A horizontal bar of tabs with one selected, as {@code @opentui/core}'s {@code TabSelectRenderable}: each tab is
 * {@link #tabWidth(int)} cells wide, with an underline under the selected tab and the selected option's description
 * below. The bar scrolls to keep the selection in view, with {@code ‹ ›} arrows when tabs are hidden.
 *
 * <p>Keys while focused are {@link #defaultTabSelectKeyBindings()}, which {@link #keyBindings(List)} changes: Left / [
 * and Right / ] move, and Enter chooses; Home / End go to the ends. A click selects and chooses the tab under the
 * pointer.
 */
public class TabSelectRenderable extends Renderable<TabSelectRenderable> {

    /** The actions tab keys are bound to, as {@code @opentui/core}'s {@code TabSelectAction}. */
    public enum TabSelectAction {
        MOVE_LEFT, MOVE_RIGHT, SELECT_CURRENT
    }

    private static final List<KeyBinding<TabSelectAction>> DEFAULT_BINDINGS = List.of(
            KeyBinding.of("left", TabSelectAction.MOVE_LEFT),
            KeyBinding.of("[", TabSelectAction.MOVE_LEFT),
            KeyBinding.of("right", TabSelectAction.MOVE_RIGHT),
            KeyBinding.of("]", TabSelectAction.MOVE_RIGHT),
            KeyBinding.of("return", TabSelectAction.SELECT_CURRENT),
            KeyBinding.of("kpenter", TabSelectAction.SELECT_CURRENT),
            KeyBinding.of("linefeed", TabSelectAction.SELECT_CURRENT));

    /** The default bindings, those of {@code @opentui/core}'s {@code defaultTabSelectKeybindings}. */
    public static List<KeyBinding<TabSelectAction>> defaultTabSelectKeyBindings() {
        return DEFAULT_BINDINGS;
    }

    private final OptionList list = new OptionList();
    private List<KeyBinding<TabSelectAction>> keyBindings = List.of();
    private KeyAliasMap keyAliases = KeyAliasMap.DEFAULT;
    private KeyBinding.Table<TabSelectAction> keyTable = KeyBinding.Table.merge(DEFAULT_BINDINGS, List.of(), keyAliases);
    /** The colors while focused; null uses the unfocused ones. */
    private Color focusedFg;
    private Color focusedBg;
    private int first;
    private int tabWidth = 20;
    private boolean showDescription = true;
    private boolean showUnderline = true;
    private boolean showArrows = true;
    private boolean wrapSelection;
    private Color fg;
    private Color bg = Color.TRANSPARENT;
    private Color selectedBg;
    private Color selectedFg;
    private Color descriptionColor;
    private Color arrowColor;
    private boolean explicitHeight;

    public TabSelectRenderable(App app) {
        super(app, NodeKind.CUSTOM);
        Theme theme = app.theme();
        fg = theme.foreground();
        selectedBg = theme.highlight();
        selectedFg = theme.highlightForeground();
        descriptionColor = theme.muted();
        arrowColor = theme.muted();
        focusable(true);
        addHooks(Hooks.RENDER_SELF);
        applyHeight();
    }

    private void applyHeight() {
        if (!explicitHeight) {
            super.height((showUnderline ? 2 : 1) + (showDescription ? 1 : 0));
        }
    }

    @Override
    public TabSelectRenderable height(float cells) {
        explicitHeight = true;
        return super.height(cells);
    }

    @Override
    public TabSelectRenderable height(Length length) {
        explicitHeight = length != Length.AUTO;
        super.height(length);
        if (!explicitHeight) {
            applyHeight();
        }
        return this;
    }

    public TabSelectRenderable options(List<SelectOption> options) {
        list.set(options);
        first = 0;
        return rendered();
    }

    public TabSelectRenderable options(String... names) {
        return options(Arrays.stream(names).map(SelectOption::of).toList());
    }

    public List<SelectOption> options() {
        return list.options();
    }

    /** Cells per tab; 20 by default. */
    public TabSelectRenderable tabWidth(int width) {
        tabWidth = Math.max(1, width);
        return rendered();
    }

    public int tabWidth() {
        return tabWidth;
    }

    /** Whether the selected option's description shows on a row below the tabs. On by default. */
    public TabSelectRenderable showDescription(boolean show) {
        showDescription = show;
        applyHeight();
        return rendered();
    }

    /** Whether a bar shows under the selected tab. On by default. */
    public TabSelectRenderable showUnderline(boolean show) {
        showUnderline = show;
        applyHeight();
        return rendered();
    }

    public TabSelectRenderable showScrollArrows(boolean show) {
        showArrows = show;
        return rendered();
    }

    public boolean isShowScrollArrows() {
        return showArrows;
    }

    public boolean isShowDescription() {
        return showDescription;
    }

    public boolean isShowUnderline() {
        return showUnderline;
    }

    /** Bindings over {@link #defaultTabSelectKeyBindings()}; {@link KeyBinding#unbind} removes a default. */
    public TabSelectRenderable keyBindings(List<KeyBinding<TabSelectAction>> bindings) {
        keyBindings = bindings == null ? List.of() : List.copyOf(bindings);
        keyTable = KeyBinding.Table.merge(DEFAULT_BINDINGS, keyBindings, keyAliases);
        return this;
    }

    public List<KeyBinding<TabSelectAction>> keyBindings() {
        return keyTable.bindings();
    }

    /** Key name aliases, added to {@link KeyAliasMap#DEFAULT}. */
    public TabSelectRenderable keyAliasMap(KeyAliasMap aliases) {
        keyAliases = aliases == null ? KeyAliasMap.DEFAULT : KeyAliasMap.withDefaults(aliases.aliases());
        keyTable = KeyBinding.Table.merge(DEFAULT_BINDINGS, keyBindings, keyAliases);
        return this;
    }

    /** Whether moving past either end wraps to the other. */
    public TabSelectRenderable wrapSelection(boolean wrap) {
        wrapSelection = wrap;
        return this;
    }

    public TabSelectRenderable selectedIndex(int index) {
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

    public TabSelectRenderable fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TabSelectRenderable fg(String color) {
        return fg(color == null ? null : Color.parse(color));
    }

    /** Alias for {@link #fg(Color)}, matching {@code @opentui/core}'s {@code textColor}. */
    public TabSelectRenderable textColor(Color color) {
        return fg(color);
    }

    public TabSelectRenderable textColor(String color) {
        return textColor(color == null ? null : Color.parse(color));
    }

    /** The tab bar background (overrides {@link Renderable#bg(Color)}). */
    @Override
    public TabSelectRenderable bg(Color color) {
        return barBg(color);
    }

    public TabSelectRenderable barBg(Color color) {
        bg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TabSelectRenderable barBg(String color) {
        return barBg(color == null ? null : Color.parse(color));
    }

    /** The unselected tabs' text color while focused; null, the default, uses {@link #fg(Color)}. */
    public TabSelectRenderable focusedFg(Color color) {
        focusedFg = color;
        return rendered();
    }

    public TabSelectRenderable focusedFg(String color) {
        return focusedFg(color == null ? null : Color.parse(color));
    }

    /** Alias for {@link #focusedFg(Color)}, matching {@code @opentui/core}'s {@code focusedTextColor}. */
    public TabSelectRenderable focusedTextColor(Color color) {
        return focusedFg(color);
    }

    public TabSelectRenderable focusedTextColor(String color) {
        return focusedTextColor(color == null ? null : Color.parse(color));
    }

    /** The bar's background while focused; null, the default, uses {@link #bg(Color)}. */
    public TabSelectRenderable focusedBg(Color color) {
        focusedBg = color;
        return rendered();
    }

    public TabSelectRenderable focusedBg(String color) {
        return focusedBg(color == null ? null : Color.parse(color));
    }

    /** Alias for {@link #focusedBg(Color)}, matching {@code @opentui/core}'s {@code focusedBackgroundColor}. */
    public TabSelectRenderable focusedBackgroundColor(Color color) {
        return focusedBg(color);
    }

    public TabSelectRenderable focusedBackgroundColor(String color) {
        return focusedBackgroundColor(color == null ? null : Color.parse(color));
    }

    /** Alias for {@link #selectedBg(Color)}, matching {@code @opentui/core}'s {@code selectedBackgroundColor}. */
    public TabSelectRenderable selectedBackgroundColor(Color color) {
        return selectedBg(color);
    }

    public TabSelectRenderable selectedBackgroundColor(String color) {
        return selectedBackgroundColor(color == null ? null : Color.parse(color));
    }

    /** Alias for {@link #selectedFg(Color)}, matching {@code @opentui/core}'s {@code selectedTextColor}. */
    public TabSelectRenderable selectedTextColor(Color color) {
        return selectedFg(color);
    }

    public TabSelectRenderable selectedTextColor(String color) {
        return selectedTextColor(color == null ? null : Color.parse(color));
    }

    /** Alias for {@link #descriptionColor(Color)}, matching {@code @opentui/core}'s {@code selectedDescriptionColor}. */
    public TabSelectRenderable selectedDescriptionColor(Color color) {
        return descriptionColor(color);
    }

    public TabSelectRenderable selectedDescriptionColor(String color) {
        return selectedDescriptionColor(color == null ? null : Color.parse(color));
    }

    public TabSelectRenderable selectedBg(Color color) {
        selectedBg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TabSelectRenderable selectedBg(String color) {
        return selectedBg(color == null ? null : Color.parse(color));
    }

    public TabSelectRenderable selectedFg(Color color) {
        selectedFg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TabSelectRenderable selectedFg(String color) {
        return selectedFg(color == null ? null : Color.parse(color));
    }

    public TabSelectRenderable descriptionColor(Color color) {
        descriptionColor = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TabSelectRenderable descriptionColor(String color) {
        return descriptionColor(color == null ? null : Color.parse(color));
    }

    public TabSelectRenderable arrowColor(Color color) {
        arrowColor = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TabSelectRenderable arrowColor(String color) {
        return arrowColor(color == null ? null : Color.parse(color));
    }

    /** Called with the index and option when the selection moves. */
    public TabSelectRenderable onChange(SelectionHandler handler) {
        addChangeHandler(handler);
        return this;
    }

    /** Adds a change handler and returns its {@link HandlerId} for {@link #removeHandler(HandlerId)}. */
    public HandlerId addChangeHandler(SelectionHandler handler) {
        return list.onChange(handler);
    }

    /** Called with the index and option chosen with Enter or a click. */
    public TabSelectRenderable onSelect(SelectionHandler handler) {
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

    private int visibleTabs(int width) {
        return Math.max(1, width / tabWidth);
    }

    private void follow(int visible) {
        first = OptionList.follow(list.selected(), first, visible, list.size());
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
        follow(visibleTabs(Math.max(1, layout().intWidth())));
        requestRender();
        list.changed(cx);
    }

    private void move(Cx cx, int delta) {
        int count = list.size();
        if (count == 0) {
            return;
        }
        moveTo(cx, list.step(delta, wrapSelection));
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (key.isRelease() || list.isEmpty()) {
            return false;
        }
        Optional<TabSelectAction> action = keyTable.match(key);
        if (action.isPresent()) {
            switch (action.get()) {
                case MOVE_LEFT -> move(cx, -1);
                case MOVE_RIGHT -> move(cx, 1);
                case SELECT_CURRENT -> list.choose(cx);
            }
            return true;
        }
        if (RenderableKeys.plainKey(key) && !key.modifiers().hasShift() && key.code() instanceof KeyCode.Special special) {
            switch (special) {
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
                int column = event.x() - rect.x();
                int row = event.y() - rect.y();
                int index = first + column / tabWidth;
                if (column < 0 || row < 0 || index >= list.size() || row > (showUnderline ? 1 : 0)) {
                    return false;
                }
                moveTo(cx, index);
                list.choose(cx);
                return true;
            }
            case SCROLL_UP, SCROLL_LEFT -> {
                move(cx, -1);
                return true;
            }
            case SCROLL_DOWN, SCROLL_RIGHT -> {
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
        boolean focused = isFocused();
        Color background = focused && focusedBg != null ? focusedBg : bg;
        Color text = focused && focusedFg != null ? focusedFg : fg;
        if (background.a() > 0) {
            painter.clear(background);
        }
        int visible = visibleTabs(width);
        follow(visible);
        int count = list.size();
        int selected = list.selected();
        for (int column = 0; first + column < count; column++) {
            int index = first + column;
            int x = column * tabWidth;
            if (x >= width) {
                break;
            }
            int cells = Math.min(tabWidth, width - x);
            boolean isSelected = index == selected;
            Color color = isSelected ? selectedFg : text;
            if (isSelected) {
                painter.fillRect(x, 0, cells, 1, selectedBg);
            }
            String name = Cells.truncate(painter, list.get(index).name(), Math.max(0, cells - 2));
            painter.drawText(name, x + 1, 0, color, null, isSelected ? Attributes.BOLD : Attributes.NONE);
            if (isSelected && showUnderline && height >= 2) {
                painter.drawText("▬".repeat(cells), x, 1, color, selectedBg, Attributes.NONE);
            }
        }
        int descriptionRow = showUnderline ? 2 : 1;
        if (showDescription && height > descriptionRow && count > 0) {
            painter.drawText(Cells.truncate(painter, list.get(selected).description(), Math.max(0, width - 2)), 1,
                    descriptionRow, descriptionColor);
        }
        if (showArrows && count > visible) {
            if (first > 0) {
                painter.drawText("‹", 0, 0, arrowColor);
            }
            if (first + visible < count) {
                painter.drawText("›", width - 1, 0, arrowColor);
            }
        }
    }
}
