package io.github.zchrysaylor.opentui4j.renderable;

/**
 * A pluggable parser-backed highlighter, matching the role of {@code @opentui/core}'s {@code TreeSitterClient}.
 *
 * <p>Implement it to connect a real Tree-sitter binding or a language server. It is a functional interface, so a
 * lambda from {@code (content, filetype)} to a future of highlights is enough. The library itself ships
 * {@link BuiltinSyntaxHighlighter}, which needs no native parser.
 */
@FunctionalInterface
public interface TreeSitterClient extends SyntaxHighlighter {
    /** The shared built-in client, used where no other is set. */
    static TreeSitterClient builtin() {
        return BuiltinSyntaxHighlighter.shared();
    }
}
