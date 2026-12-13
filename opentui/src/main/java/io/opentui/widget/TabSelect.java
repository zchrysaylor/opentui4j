package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.app.HandlerId;
import io.opentui.app.Handlers;
import io.opentui.input.KeyCode;
import io.opentui.input.KeyEvent;
import io.opentui.input.Modifiers;
import io.opentui.input.MouseButton;
import io.opentui.input.MouseEvent;
import io.opentui.layout.Rect;
import io.opentui.nativeapi.Hooks;
import io.opentui.nativeapi.NodeKind;
import io.opentui.style.Attributes;
import io.opentui.style.Color;
import io.opentui.theme.Theme;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * A horizontal bar of tabs with one selected, as OpenTUI Core's {@code TabSelectRenderable}: each tab is
 * {@link #tabWidth(int)} cells wide, with an underline under the selected tab and the selected option's description
 * below. The bar scrolls to keep the selection in view, with {@code ‹ ›} arrows when tabs are hidden.
 *
 * <p>Keys while focused: Left / [ and Right / ] move, Home / End go to the ends, Enter or Space choose. A click selects
 * and chooses the tab under the pointer.
 */
public class TabSelect extends Widget<TabSelect> {
    private final Handlers<Integer> changeHandlers = new Handlers<>();
    private final Handlers<SelectOption> selectHandlers = new Handlers<>();
    private List<SelectOption> options = List.of();
    private int selected;
    private int first;
    private int tabWidth = 20;
    private boolean showDescription;
    private boolean showUnderline = true;
    private boolean showArrows = true;
    private boolean wrapSelection;
    private Color fg;
    private Color bg = Color.TRANSPARENT;
    private Color selectedBg;
    private Color selectedFg;
    private Color descriptionColor;
    private Color arrowColor;

    public TabSelect(App app) {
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
        height((showUnderline ? 2 : 1) + (showDescription ? 1 : 0));
    }

    public TabSelect options(List<SelectOption> options) {
        this.options = List.copyOf(options);
        selected = this.options.isEmpty() ? 0 : Math.clamp(selected, 0, this.options.size() - 1);
        first = 0;
        requestRender();
        return this;
    }

    public TabSelect options(String... names) {
        return options(Arrays.stream(names).map(SelectOption::of).toList());
    }

    public List<SelectOption> options() {
        return options;
    }

    /** Cells per tab; 20 by default. */
    public TabSelect tabWidth(int width) {
        tabWidth = Math.max(1, width);
        requestRender();
        return this;
    }

    public int tabWidth() {
        return tabWidth;
    }

    /** Whether the selected option's description shows on a row below the tabs. Off by default. */
    public TabSelect showDescription(boolean show) {
        showDescription = show;
        applyHeight();
        return this;
    }

    /** Whether a bar shows under the selected tab. On by default. */
    public TabSelect showUnderline(boolean show) {
        showUnderline = show;
        applyHeight();
        return this;
    }

    public TabSelect showScrollArrows(boolean show) {
        showArrows = show;
        requestRender();
        return this;
    }

    public TabSelect wrapSelection(boolean wrap) {
        wrapSelection = wrap;
        return this;
    }

    public TabSelect selectedIndex(int index) {
        if (!options.isEmpty()) {
            selected = Math.clamp(index, 0, options.size() - 1);
            requestRender();
        }
        return this;
    }

    public int selectedIndex() {
        return options.isEmpty() ? -1 : selected;
    }

    public Optional<SelectOption> selectedOption() {
        return options.isEmpty() ? Optional.empty() : Optional.of(options.get(selected));
    }

    public TabSelect fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public TabSelect barBg(Color color) {
        bg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public TabSelect selectedBg(Color color) {
        selectedBg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public TabSelect selectedFg(Color color) {
        selectedFg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public TabSelect descriptionColor(Color color) {
        descriptionColor = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public HandlerId onChange(BiConsumer<Cx, Integer> handler) {
        return changeHandlers.add(handler);
    }

    public HandlerId onSelect(BiConsumer<Cx, SelectOption> handler) {
        return selectHandlers.add(handler);
    }

    @Override
    public boolean removeHandler(HandlerId id) {
        return changeHandlers.remove(id) | selectHandlers.remove(id) | super.removeHandler(id);
    }

    private int visibleTabs(int width) {
        return Math.max(1, width / tabWidth);
    }

    private void follow(int visible) {
        if (selected < first) {
            first = selected;
        } else if (selected >= first + visible) {
            first = selected - visible + 1;
        }
        first = Math.clamp(first, 0, Math.max(0, options.size() - visible));
    }

    private void moveTo(Cx cx, int index) {
        if (options.isEmpty()) {
            return;
        }
        int next = Math.clamp(index, 0, options.size() - 1);
        if (next == selected) {
            return;
        }
        selected = next;
        follow(visibleTabs(Math.max(1, layout().intWidth())));
        requestRender();
        changeHandlers.emit(cx, selected);
    }

    private void move(Cx cx, int delta) {
        int count = options.size();
        if (count == 0) {
            return;
        }
        int next = selected + delta;
        moveTo(cx, wrapSelection ? Math.floorMod(next, count) : next);
    }

    private void choose(Cx cx) {
        if (!options.isEmpty()) {
            selectHandlers.emit(cx, options.get(selected));
        }
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (key.isRelease() || options.isEmpty()
                || !key.modifiers().withoutLocks().without(Modifiers.SHIFT).isEmpty()) {
            return false;
        }
        if (key.code() instanceof KeyCode.Char character) {
            switch (character.codePoint()) {
                case '[' -> move(cx, -1);
                case ']' -> move(cx, 1);
                case ' ' -> choose(cx);
                default -> {
                    return false;
                }
            }
            return true;
        }
        if (key.code() instanceof KeyCode.Special special) {
            switch (special) {
                case LEFT -> move(cx, -1);
                case RIGHT -> move(cx, 1);
                case HOME -> moveTo(cx, 0);
                case END -> moveTo(cx, options.size() - 1);
                case ENTER, LINE_FEED -> choose(cx);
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
        if (options.isEmpty()) {
            return false;
        }
        switch (event.kind()) {
            case DOWN -> {
                if (event.button() != MouseButton.LEFT) {
                    return false;
                }
                Rect rect = layout();
                int column = event.x() - rect.x();
                int index = first + column / tabWidth;
                if (column < 0 || index >= options.size() || event.y() - rect.y() > (showUnderline ? 1 : 0)) {
                    return false;
                }
                moveTo(cx, index);
                choose(cx);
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
        if (bg.a() > 0) {
            painter.clear(bg);
        }
        int visible = visibleTabs(width);
        follow(visible);
        for (int column = 0; first + column < options.size(); column++) {
            int index = first + column;
            int x = column * tabWidth;
            if (x >= width) {
                break;
            }
            int cells = Math.min(tabWidth, width - x);
            boolean isSelected = index == selected;
            Color color = isSelected ? selectedFg : fg;
            if (isSelected) {
                painter.fillRect(x, 0, cells, 1, selectedBg);
            }
            String name = Cells.truncate(options.get(index).name(), Math.max(0, cells - 2));
            painter.drawText(name, x + 1, 0, color, null, isSelected ? Attributes.BOLD : Attributes.NONE);
            if (isSelected && showUnderline && height >= 2) {
                painter.drawText("▬".repeat(cells), x, 1, color, selectedBg, Attributes.NONE);
            }
        }
        int descriptionRow = showUnderline ? 2 : 1;
        if (showDescription && height > descriptionRow && !options.isEmpty()) {
            painter.drawText(Cells.truncate(options.get(selected).description(), Math.max(0, width - 2)), 1,
                    descriptionRow, descriptionColor);
        }
        if (showArrows && options.size() > visible) {
            if (first > 0) {
                painter.drawText("‹", 0, 0, arrowColor);
            }
            if (first + visible < options.size()) {
                painter.drawText("›", width - 1, 0, arrowColor);
            }
        }
    }
}
