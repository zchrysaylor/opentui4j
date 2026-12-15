package io.github.zchrysaylor.opentui4j.nativeapi;

public enum ArrowDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT;

    public int raw() {
        return ordinal();
    }
}
