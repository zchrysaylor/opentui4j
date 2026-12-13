package io.opentui.nativeapi;

public enum ArrowDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT;

    public int raw() {
        return ordinal();
    }
}
