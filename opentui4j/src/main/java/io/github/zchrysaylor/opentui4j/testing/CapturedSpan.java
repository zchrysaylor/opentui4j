package io.github.zchrysaylor.opentui4j.testing;

import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;

/**
 * Adjacent cells of a captured row with the same colors and attributes.
 *
 * @param width the cells the span covers, which is more than its characters when it has wide ones
 */
public record CapturedSpan(String text, Color fg, Color bg, Attributes attributes, int width) {}
