package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A run of text inside a {@link TextRenderable}: strings and further text nodes that share a style. It has no native
 * node and no layout of its own.
 *
 * <p>Nodes inherit from their parent: a node's own colors and link replace the inherited ones, and its attributes add to
 * them. A change marks the node and its ancestors dirty.
 */
public class TextNodeRenderable {
    private String id;
    private Style style = Style.empty();
    /** Strings and {@code TextNodeRenderable}s. */
    private final List<Object> children = new ArrayList<>();
    private TextNodeRenderable parent;
    private boolean dirty;
    private long dirtyRevision;
    private Runnable onDirty;

    public TextNodeRenderable() {}

    public TextNodeRenderable(String text) {
        add(text);
    }

    /** A node with the style of {@code span} that contains its text. */
    public static TextNodeRenderable fromSpan(Span span) {
        TextNodeRenderable node = new TextNodeRenderable();
        node.style = span.style();
        return node.add(span.text());
    }

    public static TextNodeRenderable fromNodes(TextNodeRenderable... nodes) {
        TextNodeRenderable parent = new TextNodeRenderable();
        for (TextNodeRenderable node : nodes) {
            parent.add(node);
        }
        return parent;
    }

    public TextNodeRenderable id(String id) {
        this.id = id;
        return this;
    }

    public String id() {
        return id;
    }

    // ---- style ------------------------------------------------------------------------------------------------------

    /** Replaces the node's own style. */
    public TextNodeRenderable style(Style style) {
        this.style = Objects.requireNonNull(style, "style");
        markDirty();
        return this;
    }

    /** The node's own style, without what it inherits. */
    public Style style() {
        return style;
    }

    /** Sets the text color, or inherits it with {@code null}. */
    public TextNodeRenderable fg(Color color) {
        return style(style.fg(color));
    }

    /** Sets the text color to one {@link Color#parse(String)} reads, or inherits it with {@code null}. */
    public TextNodeRenderable fg(String color) {
        return fg(color == null ? null : Color.parse(color));
    }

    public Color fg() {
        return style.fg();
    }

    /** Sets the background, or inherits it with {@code null}. */
    public TextNodeRenderable bg(Color color) {
        return style(style.bg(color));
    }

    /** Sets the background to one {@link Color#parse(String)} reads, or inherits it with {@code null}. */
    public TextNodeRenderable bg(String color) {
        return bg(color == null ? null : Color.parse(color));
    }

    public Color bg() {
        return style.bg();
    }

    /** Replaces the node's own attributes. The inherited ones still apply. */
    public TextNodeRenderable attributes(Attributes attributes) {
        return style(style.attributes(attributes));
    }

    public Attributes attributes() {
        return style.attributes();
    }

    public TextNodeRenderable bold() {
        return style(style.bold());
    }

    public TextNodeRenderable italic() {
        return style(style.italic());
    }

    public TextNodeRenderable underline() {
        return style(style.underline());
    }

    public TextNodeRenderable strikethrough() {
        return style(style.strikethrough());
    }

    public TextNodeRenderable dim() {
        return style(style.dim());
    }

    public TextNodeRenderable inverse() {
        return style(style.inverse());
    }

    public TextNodeRenderable blink() {
        return style(style.blink());
    }

    public TextNodeRenderable hidden() {
        return style(style.hidden());
    }

    /** Makes the text an OSC 8 hyperlink, or inherits the link with {@code null}. */
    public TextNodeRenderable link(String url) {
        return style(style.link(url));
    }

    public String link() {
        return style.link();
    }

    // ---- children ---------------------------------------------------------------------------------------------------

    public TextNodeRenderable add(String text) {
        return insert(children.size(), text);
    }

    /** Appends a node, moving it from its previous parent. */
    public TextNodeRenderable add(TextNodeRenderable node) {
        return insert(children.size(), node);
    }

    public TextNodeRenderable add(Span span) {
        return insert(children.size(), span);
    }

    /** Appends one node for each chunk of {@code text}. */
    public TextNodeRenderable add(StyledText text) {
        return insert(children.size(), text);
    }

    /** Inserts text before the child at {@code index}. An index past either end means that end. */
    public TextNodeRenderable insert(int index, String text) {
        Objects.requireNonNull(text, "text");
        children.add(clampIndex(index), text);
        markDirty();
        return this;
    }

    /** Inserts a node before the child at {@code index}, moving it from its previous parent. */
    public TextNodeRenderable insert(int index, TextNodeRenderable node) {
        checkAcyclic(node);
        if (node.parent == this) {
            int current = indexOf(node);
            children.remove(current);
            if (current < index) {
                index--;
            }
        } else if (node.parent != null) {
            node.parent.remove(node);
        }
        children.add(clampIndex(index), node);
        node.parent = this;
        markDirty();
        return this;
    }

    public TextNodeRenderable insert(int index, Span span) {
        return insert(index, fromSpan(span));
    }

    /** Inserts one node for each chunk of {@code text}. */
    public TextNodeRenderable insert(int index, StyledText text) {
        List<TextNodeRenderable> nodes = text.chunks().stream().map(TextNodeRenderable::fromSpan).toList();
        children.addAll(clampIndex(index), nodes);
        for (TextNodeRenderable node : nodes) {
            node.parent = this;
        }
        markDirty();
        return this;
    }

    /** @throws IllegalArgumentException if {@code anchor} is not a child of this node; so for the other overloads */
    public TextNodeRenderable insertBefore(String text, TextNodeRenderable anchor) {
        return insert(anchorIndex(anchor), text);
    }

    public TextNodeRenderable insertBefore(TextNodeRenderable node, TextNodeRenderable anchor) {
        int index = anchorIndex(anchor);
        return node == anchor ? this : insert(index, node);
    }

    public TextNodeRenderable insertBefore(Span span, TextNodeRenderable anchor) {
        return insert(anchorIndex(anchor), span);
    }

    public TextNodeRenderable insertBefore(StyledText text, TextNodeRenderable anchor) {
        return insert(anchorIndex(anchor), text);
    }

    /** Detaches a child node. Does nothing if {@code node} is not a child. */
    public TextNodeRenderable remove(TextNodeRenderable node) {
        int index = indexOf(node);
        if (index >= 0) {
            children.remove(index);
            node.parent = null;
            markDirty();
        }
        return this;
    }

    /** Replaces the child at {@code index}. */
    public TextNodeRenderable replace(int index, String text) {
        Objects.requireNonNull(text, "text");
        Objects.checkIndex(index, children.size());
        orphan(children.set(index, text));
        markDirty();
        return this;
    }

    /** Replaces the child at {@code index} with a node, moving it from its previous parent. */
    public TextNodeRenderable replace(int index, TextNodeRenderable node) {
        Objects.checkIndex(index, children.size());
        checkAcyclic(node);
        if (children.get(index) == node) {
            return this;
        }
        if (node.parent == this) {
            int current = indexOf(node);
            children.remove(current);
            if (current < index) {
                index--;
            }
        } else if (node.parent != null) {
            node.parent.remove(node);
        }
        orphan(children.set(index, node));
        node.parent = this;
        markDirty();
        return this;
    }

    public TextNodeRenderable replace(int index, Span span) {
        return replace(index, fromSpan(span));
    }

    /** Replaces the child at {@code index} with one node for each chunk of {@code text}. */
    public TextNodeRenderable replace(int index, StyledText text) {
        Objects.requireNonNull(text, "text");
        orphan(children.remove(index));
        return insert(index, text);
    }

    public TextNodeRenderable clear() {
        children.forEach(TextNodeRenderable::orphan);
        children.clear();
        markDirty();
        return this;
    }

    /** The children in order, each a {@link String} or a {@code TextNodeRenderable}: an unmodifiable live view. */
    public List<Object> children() {
        return Collections.unmodifiableList(children);
    }

    /** The child node with an id, or {@code null}. */
    public TextNodeRenderable getRenderable(String id) {
        for (Object child : children) {
            if (child instanceof TextNodeRenderable node && node.id != null && node.id.equals(id)) {
                return node;
            }
        }
        return null;
    }

    public TextNodeRenderable parent() {
        return parent;
    }

    private static void orphan(Object child) {
        if (child instanceof TextNodeRenderable node) {
            node.parent = null;
        }
    }

    private int clampIndex(int index) {
        return Math.clamp(index, 0, children.size());
    }

    private int indexOf(TextNodeRenderable node) {
        for (int i = 0; i < children.size(); i++) {
            if (children.get(i) == node) {
                return i;
            }
        }
        return -1;
    }

    private int anchorIndex(TextNodeRenderable anchor) {
        int index = indexOf(Objects.requireNonNull(anchor, "anchor"));
        if (index < 0) {
            throw new IllegalArgumentException("the anchor is not a child of this node");
        }
        return index;
    }

    private void checkAcyclic(TextNodeRenderable node) {
        Objects.requireNonNull(node, "node");
        for (TextNodeRenderable ancestor = this; ancestor != null; ancestor = ancestor.parent) {
            if (ancestor == node) {
                throw new IllegalArgumentException("a text node cannot contain itself");
            }
        }
    }

    // ---- dirty tracking ---------------------------------------------------------------------------------------------

    /** Whether this node or a node inside it changed since {@link #clearDirty()}. */
    public boolean isDirty() {
        return dirty;
    }

    /**
     * Counts changes. A reader that takes the revision with {@link #toSpans(Style)} can tell later whether the node
     * changed in between.
     */
    public long dirtyRevision() {
        return dirtyRevision;
    }

    /** Marks this node and its ancestors dirty and runs their {@link #onDirty(Runnable)} callbacks. */
    public void markDirty() {
        List<Runnable> callbacks = null;
        for (TextNodeRenderable node = this; node != null; node = node.parent) {
            node.dirty = true;
            node.dirtyRevision++;
            if (node.onDirty != null) {
                if (callbacks == null) {
                    callbacks = new ArrayList<>(2);
                }
                callbacks.add(node.onDirty);
            }
        }
        if (callbacks != null) {
            for (Runnable callback : callbacks) {
                callback.run();
            }
        }
    }

    /** Marks this node and every node inside it clean. */
    public void clearDirty() {
        dirty = false;
        for (Object child : children) {
            if (child instanceof TextNodeRenderable node) {
                node.clearDirty();
            }
        }
    }

    /** Runs {@code callback} on every change to this node or a node inside it; {@code null} removes the callback. */
    public TextNodeRenderable onDirty(Runnable callback) {
        this.onDirty = callback;
        return this;
    }

    // ---- flattening -------------------------------------------------------------------------------------------------

    /**
     * The text of this node and the nodes inside it as spans with their effective styles. Does not change what is dirty.
     *
     * @param inherited the style around this node, or {@code null} for none
     */
    public List<Span> toSpans(Style inherited) {
        List<Span> spans = new ArrayList<>();
        gather(Objects.requireNonNullElse(inherited, Style.empty()), spans);
        return Collections.unmodifiableList(spans);
    }

    public List<Span> toSpans() {
        return toSpans(Style.empty());
    }

    /** {@link #toSpans(Style)} as {@link StyledText}. */
    public StyledText toStyledText(Style inherited) {
        return new StyledText(toSpans(inherited));
    }

    public StyledText toStyledText() {
        return toStyledText(Style.empty());
    }

    private void gather(Style inherited, List<Span> spans) {
        Style effective = inherited.merge(style);
        for (Object child : children) {
            if (child instanceof TextNodeRenderable node) {
                node.gather(effective, spans);
            } else if (child instanceof String text && !text.isEmpty()) {
                spans.add(new Span(text, effective));
            }
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + (id == null ? "" : "id=" + id + ", ") + "children=" + children.size() + "]";
    }
}
