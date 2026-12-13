package io.opentui.nativeapi;

import io.opentui.style.Attributes;
import io.opentui.style.Color;

/**
 * One captured cell.
 *
 * @param symbol the cell's grapheme; empty for the trailing cells of a wide grapheme
 * @param linkId the hyperlink id packed in the cell's attributes, or 0
 */
public record Cell(String symbol, Color fg, Color bg, Attributes attributes, int linkId) {}
