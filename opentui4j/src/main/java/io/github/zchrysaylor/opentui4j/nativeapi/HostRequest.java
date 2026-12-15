package io.github.zchrysaylor.opentui4j.nativeapi;

import java.util.List;

/** Work a frame attempt asks the host to do before it continues. */
public sealed interface HostRequest {
    /** Run the node's update work. */
    record Update(NativeHandle node, int num) implements HostRequest {}

    /** The node's size changed. */
    record Resize(NativeHandle node, int num, int width, int height) implements HostRequest {}

    /** The root's layout was solved again. */
    record LayoutChanged(int width, int height) implements HostRequest {}

    /** Record every slot's hooks, in slot order, into {@code recorder}. */
    record Record(List<PaintSlot> slots, Recorder recorder) implements HostRequest {}

    /** A scroll node's offset, content size, or viewport size changed since the last request. */
    record Scroll(NativeHandle node, int num) implements HostRequest {}
}
