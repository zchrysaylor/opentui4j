<h1>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/logo-dark.svg">
    <img src="assets/logo-light.svg" width="320" height="60" alt="opentui4j">
  </picture>
</h1>

Java 25+ bindings for [OpenTUI](https://github.com/anomalyco/opentui) Core and [tuiparts.sh](https://github.com/tuiparts/tuiparts), built directly on OpenTUI's checked C ABI (`opentui.h`, v0.9.19) via the finalized Java Foreign Function & Memory API (`java.lang.foreign`) — zero JNI glue code, zero JavaScript runtime.

## Naming & Mental Model

`opentui4j` keeps the vocabulary of `@opentui/core` (TypeScript) and `@tuiparts/core` so you do not have to relearn primitives when moving from TypeScript to Java:

- **`io.github.zchrysaylor.opentui4j.renderable.*` (`opentui4j`)** mirrors `@opentui/core`: `Renderable`, `AbstractBoxRenderable`, `BoxRenderable`, `TextRenderable`, `AsciiFontRenderable` (with `AsciiFont`), `EditBufferRenderable`, `InputRenderable`, `TextareaRenderable`, `ScrollBoxRenderable`, `ScrollBarRenderable`, `ArrowRenderable`, `SelectRenderable`, `TabSelectRenderable`, `SliderRenderable`, `TextBufferRenderable`, `TextNodeRenderable`, `TextTableRenderable`, `LineNumberRenderable`, `CodeRenderable`, `DiffRenderable`, `MarkdownRenderable`, `ImageRenderable`, `VideoRenderable`, `EmbeddedTerminalRenderable`, `TimeToFirstDrawRenderable`, `FrameBufferRenderable`, and `CustomRenderable` (plus the plugin-driven `SlotRenderable` in `io.github.zchrysaylor.opentui4j.plugin`).
- **`io.github.zchrysaylor.opentui4j.parts.*` (`opentui4j-parts`)** mirrors `@tuiparts/core`: `PartBox`, `RovingGroupBox`, `Pressable`, `Button`, `Checkbox`, `CheckboxGroup`, `Switch`, `Toggle`, `ToggleGroup`, `Radio`, `RadioGroup`, `Collapsible`, `Accordion`, `Tabs` (`Tabs.Root`, `Tabs.List`, `Tabs.Tab`, `Tabs.Panel`), `Slider`, `NumberField` (`NumberField.Input`), `Dialog` (`Dialog.Portal`, `Dialog.Backdrop`, `Dialog.Popup`), `Input`, `Textarea`, `Badge`, and `Recipes`.
- **`AsciiFont`** draws large banner text from block and box-drawing characters. It has seven built-in fonts (`TINY`, `BLOCK`, `SHADE`, `SLICK`, `HUGE`, `GRID`, `PALLET`), and `AsciiFont.of(...)` defines your own. Use `AsciiFontRenderable` to place it in a layout, or `AsciiFont.renderTo(...)` to draw into a `Painter` or offscreen `Buffer`.
- **`TextTableRenderable`** replaces the old `TableRenderable`: a grid of `StyledText` cells with box-drawing borders, word wrapping, content/full column width modes, and cell selection. **`EmbeddedTerminalRenderable`** replaces `TerminalRenderable`, with `onData` for input and emulator replies. **`LineNumberRenderable`** wraps its target, as in Core: `new LineNumberRenderable(app, code)` puts the gutter beside any `LineInfoProvider` (`CodeRenderable`, `TextRenderable`, `TextareaRenderable`), and `CodeRenderable` no longer draws a gutter of its own.
- **`StyledText`** is the Java form of Core's `t`/`fg`/`bold` template helpers: `StyledText.t("Hello, ", bold(fg(Color.CYAN, "world")), "!")` joins plain strings and styled spans, and `TextRenderable`, `TextTableRenderable`, and `CodeRenderable.initialStyledText(...)` accept it directly.
- **`AppOptions.defaults()`** are Core's defaults: `Theme.core()` (transparent background, white text) and `tabFocus = false`, so Tab reaches the focused widget unless you opt in. **`AppOptions.themed()`** adds the dark `Theme.dark()` palette and Tab / Shift+Tab focus traversal, which the examples use.
- **`onInput`** fires on every live edit of an `InputRenderable` or `TextareaRenderable` (typing, paste, undo, redo), while **`onChange`** (alias `onCommit`) fires on blur or submit when the text differs from the last committed value, as in Core. `SelectRenderable` / `TabSelectRenderable` handlers take `(cx, index, option)`, and Enter (`return`) chooses the current option.
- App-wide subsystems hang off `App`: `app.console()` (the `TerminalConsole` log overlay), `app.timelineEngine()` / `app.createTimeline()`, `AudioEngine.create(app.context())`, and `CorePluginRegistry.of(app, context)` for `SlotRenderable` plugin slots. `PostFilters` and `PostEffects` supply Core's post-processing passes (scanlines, vignette, bloom, CRT rolling bar, and more) as `Filter`s for `app.addFilter(...)`.
- Because core classes use the `*Renderable` suffix while parts use short names (`Input`, `Textarea`, `Slider`), both packages can be imported together without name collisions.
- Fluent event registration methods (`onKey`, `onMouse`, `onMouseDown`, `onFocus`, `onHover`, `onResize`, `onChange`, `onInput`, `onCommit`, `onSubmit`, `onCursorChange`, `onSelect`, `onScroll`) all return `this` (`SELF`) for chaining, while paired `add*Handler(...)` methods return a `HandlerId` for `removeHandler(HandlerId)`.

## Modules

| Maven Artifact | Purpose |
| --- | --- |
| `io.github.zchrysaylor:opentui4j-natives` | Prebuilt OpenTUI v0.9.19 native libraries, one classifier JAR per platform: `darwin-arm64`, `darwin-x64`, `linux-x64`, `linux-arm64`, `linux-x64-musl`, `linux-arm64-musl`, `windows-x64`, `windows-arm64`. In Maven, `opentui4j-sys` selects the JAR for your OS and architecture automatically; [Gradle, musl Linux, and cross-builds](#gradle-musl-linux-and-cross-building) name the classifier explicitly. |
| `io.github.zchrysaylor:opentui4j-sys` | Raw Java 25+ FFM bindings generated from `opentui.h` (858 constants, 103 verified C struct layouts, 295 downcall symbols, upcall callback stubs, native library loader with `opentui.h` SHA-256 verification + classpath platform-JAR extraction, and third-party license notices). |
| `io.github.zchrysaylor:opentui4j` | Safe Java Core framework: single-thread-confined `Context`, `Session` (including `drainStdout`), `Node`, `Draft`/`Capture`, `Recorder`, `Buffer`, `EditBuffer`/`EditorView`, `TextBuffer`/`TextView`, `MarkdownDoc`, `ImageResource`, `EmbeddedTerminal`, `ClipboardService`, FFM POSIX terminal backend, `Host`, `SplitFooter`/`Scrollback`, `App` event loop (`onKeyCapture`/`onKeyPrepend`/`onKey`/`onKeyPress`/`onKeyRelease`, `onPastePrepend`/`onPasteCapture`/`onPaste`, `onFocusChange`, `onLayoutChange`, `onThemeModeChange`, `setCursorHidden` & cursor helpers, `requestLive`/`dropLive`, `idle()`, `Cx.target()`), bounded `AppProxy` + virtual-thread `App.spawn(...)`, `Animation`/`Timeline` + `TimelineEngine`, `ColorMatrix` post-processing with `PostFilters`/`PostEffects`, the `TerminalConsole` overlay, `AudioEngine`, the `StyledText` DSL, `CorePluginRegistry`/`SlotRenderable` plugins, all Core renderables (`io.github.zchrysaylor.opentui4j.renderable.*`), built-in and custom `AsciiFont`s, and headless `TestApp`. |
| `io.github.zchrysaylor:opentui4j-parts` | Complete Java port of [tuiparts.sh](https://github.com/tuiparts/tuiparts): `PartBox`, `RovingGroupBox`, `Pressable`, `RovingCollection`, `ThemeStore` + 6 built-in themes (`terminal`, `catppuccin`, `cobaltDeep`, `gruvbox`, `rosePine`, `ascii`), all 16 Primitives (`Button`, `Checkbox`, `CheckboxGroup`, `Switch`, `Toggle`, `ToggleGroup`, `Radio`, `RadioGroup`, `Collapsible`, `Accordion`, `Tabs`, `Slider`, `NumberField`, `Dialog`, `Input`, `Textarea`), `Badge`, and all 16 theme-reactive `Recipes`. |
| `io.github.zchrysaylor:opentui4j-examples` | Runnable interactive CLI examples (`HelloExample`, `ShowcaseExample`, `TuiPartsExample`). |

## Prerequisites

- **JDK 25+** (e.g. `brew install openjdk` or `brew install graalvm` for Native Image builds)
- **Apache Maven 3.10+** to build this repository (or use the included `./mvnw` wrapper)

The OpenTUI native library comes with the Maven artifacts, so there is nothing else to install.

## Quick Start

These steps build this repository from source. To use the published artifacts in your own project, skip to [Using in Your Java CLI](#using-in-your-java-cli).

### 1. Fetch the native library

Native binaries are not checked into git, so a fresh checkout needs them before it can build `opentui4j-natives`:

```bash
./scripts/fetch-native.sh         # your platform
./scripts/fetch-native.sh --all   # all 8 platforms
```

This downloads `opentui-native-v0.9.19-<platform>.zip` from the official [OpenTUI GitHub Releases](https://github.com/anomalyco/opentui/releases) into `native/lib/<platform>/`. The build packages your platform's library into its `opentui4j-natives` JAR. After fetching with `--all`, add `-Pall-natives` to a Maven build to package all 8.

### 2. Build and test

```bash
./mvnw test
```

To install the artifacts into your local `~/.m2` repository for use in your own Java CLI project:

```bash
./mvnw install
```

### 3. Run the interactive examples (JVM)

```bash
# Minimal centered card + counter button + live event status
./mvnw -pl opentui4j-examples exec:exec -Dexample.main=io.github.zchrysaylor.opentui4j.examples.HelloExample

# Full Core renderables showcase (Form, TextTable/ScrollBox, Code/LineNumbers/Diff, Markdown)
./mvnw -pl opentui4j-examples exec:exec -Dexample.main=io.github.zchrysaylor.opentui4j.examples.ShowcaseExample

# Full tuiparts.sh showcase (6 live themes, dark/light switch, all controls & modal Dialog)
./mvnw -pl opentui4j-examples exec:exec -Dexample.main=io.github.zchrysaylor.opentui4j.examples.TuiPartsExample
```

### 4. Build standalone GraalVM Native Image binaries (~20–30 ms startup, zero JDK required)

Both `opentui4j-sys` and `opentui4j` ship pre-configured GraalVM Native Image metadata (`META-INF/native-image/io.github.zchrysaylor/.../reachability-metadata.json` and `native-image.properties`) covering all 295 OpenTUI FFM downcalls, 3 upcalls, POSIX libc FFM calls, and signal handlers.

With GraalVM 25+ on your `PATH` (e.g. `export JAVA_HOME=/opt/homebrew/opt/graalvm/libexec/graalvm.jdk/Contents/Home && export PATH="$JAVA_HOME/bin:$PATH"`):

```bash
# Build standalone HelloExample binary -> opentui4j-examples/target/opentui4j-hello
./mvnw -Pnative -pl opentui4j-examples -am package -DskipTests

# Build standalone TuiPartsExample binary -> opentui4j-examples/target/opentui4j-tuiparts
./mvnw -Pnative -pl opentui4j-examples -am package -DskipTests \
  -Dexample.main=io.github.zchrysaylor.opentui4j.examples.TuiPartsExample \
  -Dnative.imageName=opentui4j-tuiparts

# Build standalone ShowcaseExample binary -> opentui4j-examples/target/opentui4j-showcase
./mvnw -Pnative -pl opentui4j-examples -am package -DskipTests \
  -Dexample.main=io.github.zchrysaylor.opentui4j.examples.ShowcaseExample \
  -Dnative.imageName=opentui4j-showcase
```

`-Pnative` embeds the host platform's `libopentui` in the executable automatically: the library is already on the classpath in the `opentui4j-natives` JAR (`META-INF/opentui/native/<platform>/`), and the bundled metadata includes it in the image, so no resource-copy configuration is needed. The resulting binary runs on that platform with zero environment variables and no Java installation. On first run it extracts `libopentui` atomically into a versioned cache directory; subsequent runs reuse it in O(1). You can also ship `libopentui` side-by-side next to the binary (or in `./lib/`) without embedding it.

## Using in Your Java CLI

Add `opentui4j` (and optionally `opentui4j-parts`) to your `pom.xml`:

```xml
<dependency>
    <groupId>io.github.zchrysaylor</groupId>
    <artifactId>opentui4j</artifactId>
    <version>0.3.0</version>
</dependency>
<dependency>
    <groupId>io.github.zchrysaylor</groupId>
    <artifactId>opentui4j-parts</artifactId>
    <version>0.3.0</version>
</dependency>
```

Maven also brings in the native library for your OS and architecture, so there is nothing to download or configure. Just run your JVM with native access enabled:

```bash
java --enable-native-access=ALL-UNNAMED -cp ... com.example.MyCli
```

### Gradle, musl Linux, and Cross-Building

`opentui4j-sys` selects the native library with OS-activated Maven profiles. Declare the `opentui4j-natives` classifier yourself when those profiles do not cover your target:

**Gradle** ignores OS-activated profiles, so add the classifier for each platform you run on:

```kotlin
dependencies {
    implementation("io.github.zchrysaylor:opentui4j:0.3.0")
    runtimeOnly("io.github.zchrysaylor:opentui4j-natives:0.3.0:darwin-arm64")
}
```

**musl Linux (Alpine)** looks the same as glibc Linux to Maven, so add `linux-x64-musl` or `linux-arm64-musl`:

```xml
<dependency>
    <groupId>io.github.zchrysaylor</groupId>
    <artifactId>opentui4j-natives</artifactId>
    <version>0.3.0</version>
    <classifier>linux-x64-musl</classifier>
    <scope>runtime</scope>
</dependency>
```

**Cross-building**, such as packaging on macOS for Linux, needs the target platform's classifier. Several can be on the classpath at once, and the loader picks the right one at runtime, including glibc or musl.

### Using a Different Native Library (Optional)

To load `libopentui` from disk instead of the bundled JAR, set `-Dopentui.lib.dir=/path/to/dir` or `OPENTUI_LIB_DIR=/path/to/dir`. Both take precedence over the classpath. If the directory contains an `opentui.h`, it must match the version these bindings were generated from.

### Minimal Example (Core)

```java
import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;

public class MyCli {
    public static void main(String[] args) {
        try (App app = App.create(AppOptions.themed().withTitle("My CLI"))) {
            BoxRenderable card = new BoxRenderable(app)
                .border(BorderStyle.ROUNDED)
                .title(" Hello ")
                .padding(1, 2)
                .child(new TextRenderable(app, "Hello from Java + OpenTUI! Press q to quit.").fg(Color.CYAN));
            app.root().add(card);
            app.onKey((cx, key) -> {
                if (key.isPress() && key.matches("q")) {
                    cx.quit();
                }
            });
            app.run();
        }
    }
}
```

### Headless Testing (No TTY Required)

Inside a JUnit 5 test:

```java
import io.github.zchrysaylor.opentui4j.parts.recipe.Recipes;
import io.github.zchrysaylor.opentui4j.testing.TestApp;
import static org.junit.jupiter.api.Assertions.assertTrue;

try (TestApp t = TestApp.create(60, 12)) {
    Recipes ui = new Recipes();
    var checkbox = ui.checkbox(t.app(), "Enable turbo mode", false, null);
    t.root().add(checkbox);
    checkbox.focus();
    t.pressKey("space");
    assertTrue(checkbox.isChecked());
    assertTrue(t.screenText().contains("✓"));
}
```

## Regenerating C ABI Bindings

To regenerate `opentui4j-sys` after updating OpenTUI's `opentui.h` / ABI metadata:

```bash
bun scripts/generate-abi.mjs /path/to/opentui/packages/core/src/native-abi.generated.ts
```

## Attribution & Licensing

`opentui4j` is an independent Java project licensed under the [MIT License](LICENSE). It is not affiliated with or endorsed by OpenTUI (Anomaly) or tuiparts.sh.

This project builds on and ports work from:

- **[OpenTUI](https://github.com/anomalyco/opentui)** (`Copyright (c) 2025 opentui`, MIT License) — `opentui4j-sys` binds OpenTUI's C ABI (`opentui.h`) and `opentui4j` provides idiomatic Java Core renderables and runtime APIs matching `@opentui/core`. The OpenTUI native library (`libopentui`) also bundles third-party components (including decode-only FFmpeg under LGPL-2.1-or-later, Yoga, Zig, LLVM, zlib, libwebp, wuffs, lcms2, stb, Ghostty, gdtoa, and mingw-w64); all required upstream notices are bundled under `META-INF/opentui/` in `opentui4j-sys` and in each `opentui4j-natives` platform JAR, which redistributes the unmodified `libopentui`.
- **[tuiparts.sh](https://tuiparts.sh)** ([github.com/tuiparts/tuiparts](https://github.com/tuiparts/tuiparts), by Matt Simpson, MIT License) — `opentui4j-parts` is a Java port of `@tuiparts/core` primitives, themes, and component recipes.
- **[OpenMono](https://github.com/anomalyco/openmono)** (SIL Open Font License 1.1) — embedded as the display/code typeface in [`docs/opentui4j.html`](docs/opentui4j.html).

See [LICENSE](LICENSE) and [NOTICE](NOTICE) for full license texts and copyright notices.
