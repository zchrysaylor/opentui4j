package io.github.zchrysaylor.opentui4j.renderable;

import java.util.HashMap;
import java.util.Map;

/**
 * A two-row, single-color font built from half blocks. Each column is one pixel wide and each row two pixels tall, so
 * a letter is a four-pixel-high bitmap.
 *
 * <p>Original glyphs drawn for this project, not derived from another font.
 */
final class AsciiFontTiny {
    static final String NAME = "tiny";
    static final int LINES = 2;
    static final int COLORS = 1;
    static final int LETTERSPACE_SIZE = 1;
    static final String[] LETTERSPACE = {" ", " "};
    static final Map<Character, String[]> CHARS = build();

    private AsciiFontTiny() {}

    private static Map<Character, String[]> build() {
        Map<Character, String[]> chars = new HashMap<>();
        chars.put('A', new String[] {"▄▀▄", "█▀█"});
        chars.put('B', new String[] {"█▄▄", "█▄█"});
        chars.put('C', new String[] {"▄▀▀", "▀▄▄"});
        chars.put('D', new String[] {"█▀▄", "█▄▀"});
        chars.put('E', new String[] {"█▀▀", "██▄"});
        chars.put('F', new String[] {"█▀▀", "█▀ "});
        chars.put('G', new String[] {"▄▀▀", "▀▄█"});
        chars.put('H', new String[] {"█ █", "█▀█"});
        chars.put('I', new String[] {"█", "█"});
        chars.put('J', new String[] {"  █", "▀▄▀"});
        chars.put('K', new String[] {"█▄▀", "█ █"});
        chars.put('L', new String[] {"█  ", "█▄▄"});
        chars.put('M', new String[] {"█▄ ▄█", "█ ▀ █"});
        chars.put('N', new String[] {"█▄ █", "█ ▀█"});
        chars.put('O', new String[] {"▄▀▀▄", "▀▄▄▀"});
        chars.put('P', new String[] {"█▀▄", "█▀ "});
        chars.put('Q', new String[] {"▄▀▀▄", "▀▄▄█"});
        chars.put('R', new String[] {"█▀▄", "█▀▄"});
        chars.put('S', new String[] {"▄▀▀", "▄▄▀"});
        chars.put('T', new String[] {"▀█▀", " █ "});
        chars.put('U', new String[] {"█  █", "▀▄▄▀"});
        chars.put('V', new String[] {"█ █", "▀▄▀"});
        chars.put('W', new String[] {"█ ▄ █", "▀▄▀▄▀"});
        chars.put('X', new String[] {"▀▄▀", "▄▀▄"});
        chars.put('Y', new String[] {"▀▄▀", " █ "});
        chars.put('Z', new String[] {"▀▀█▀", "▄█▄▄"});
        chars.put('0', new String[] {"█▀█", "█▄█"});
        chars.put('1', new String[] {"▄█ ", "▄█▄"});
        chars.put('2', new String[] {"▀▀▄", "▄█▄"});
        chars.put('3', new String[] {"▀▀█", "▄██"});
        chars.put('4', new String[] {"█ █", "▀▀█"});
        chars.put('5', new String[] {"█▀▀", "▄▄▀"});
        chars.put('6', new String[] {"▄█▀", "▀▄▀"});
        chars.put('7', new String[] {"▀▀█", " █ "});
        chars.put('8', new String[] {"█▄█", "█▄█"});
        chars.put('9', new String[] {"▄▀▄", "▄█▀"});
        chars.put(' ', new String[] {"  ", "  "});
        chars.put('!', new String[] {"█", "▄"});
        chars.put('?', new String[] {"▀▀▄", " ▄ "});
        chars.put('.', new String[] {" ", "▄"});
        chars.put('+', new String[] {"▄█▄", " ▀ "});
        chars.put('-', new String[] {"▄▄", "  "});
        chars.put('_', new String[] {"   ", "▄▄▄"});
        chars.put('=', new String[] {"▄▄▄", "▄▄▄"});
        chars.put('@', new String[] {"▄▀█▀▄", "▀▄█▀▀"});
        chars.put('#', new String[] {"▄█▄█▄", "▄█▄█▄"});
        chars.put('$', new String[] {"▄█▀", "▄█▀"});
        chars.put('%', new String[] {"▀ ▄▀", "▄▀ ▄"});
        chars.put('&', new String[] {"▄█▀ ", "▀▄█▀"});
        chars.put('(', new String[] {"▄▀", "▀▄"});
        chars.put(')', new String[] {"▀▄", "▄▀"});
        chars.put('/', new String[] {" ▄▀", "▄▀ "});
        chars.put(':', new String[] {"▄", "▄"});
        chars.put(';', new String[] {" ▀", "▄▀"});
        chars.put(',', new String[] {"  ", "▄▀"});
        chars.put('\'', new String[] {"▀", " "});
        chars.put('"', new String[] {"▀ ▀", "   "});
        return Map.copyOf(chars);
    }
}
