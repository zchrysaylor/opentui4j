package io.github.zchrysaylor.opentui4j.parts;

/** A widget that may belong to a {@link RovingCollection}. */
public interface RovingMember {
    /** The item's registration in its collection, or {@code null} when used standalone outside a group. */
    RovingCollection.ItemRegistration registration();
}
