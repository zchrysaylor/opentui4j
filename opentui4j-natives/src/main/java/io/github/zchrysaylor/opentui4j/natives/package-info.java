/**
 * Carrier for OpenTUI's prebuilt native libraries. The main JAR holds no code; each platform's shared library is in a
 * classifier JAR (for example {@code darwin-arm64} or {@code linux-x64-musl}), as
 * {@code META-INF/opentui/native/<platform>/<library>} with its SHA-256 beside it in {@code <library>.sha256}.
 */
package io.github.zchrysaylor.opentui4j.natives;
