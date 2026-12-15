<img src="assets/icon.svg" width="64" height="64" alt="">

# opentui4j

Java 25+ bindings for [OpenTUI](https://github.com/anomalyco/opentui) Core and [tuiparts.sh](https://github.com/tuiparts/tuiparts), built directly on OpenTUI's checked C ABI (`opentui.h`, v0.9.17) via the finalized Java Foreign Function & Memory API (`java.lang.foreign`) — zero JNI glue code, zero JavaScript runtime.

## Naming & Mental Model

`opentui4j` keeps the vocabulary of `@opentui/core` (TypeScript) and `@tuiparts/core` so you do not have to relearn primitives when moving from TypeScript to Java:

- **`io.github.zchrysaylor.opentui4j.renderable.*` (`opentui4j`)** mirrors `@opentui/core`: `Renderable`, `AbstractBoxRenderable`, `BoxRenderable`, `TextRenderable`, `EditBufferRenderable`, `InputRenderable`, `TextareaRenderable`, `ScrollBoxRenderable`, `SelectRenderable`, `TabSelectRenderable`, `SliderRenderable`, `TableRenderable`, `LineNumberRenderable`, `CodeRenderable`, `DiffRenderable`, `MarkdownRenderable`, `ImageRenderable`, `TerminalRenderable`, `FrameBufferRenderable`, and `CustomRenderable`.
- **`io.github.zchrysaylor.opentui4j.parts.*` (`opentui4j-parts`)** mirrors `@tuiparts/core`: `PartBox`, `RovingGroupBox`, `Pressable`, `Button`, `Checkbox`, `CheckboxGroup`, `Switch`, `Toggle`, `ToggleGroup`, `Radio`, `RadioGroup`, `Collapsible`, `Accordion`, `Tabs` (`Tabs.Root`, `Tabs.List`, `Tabs.Tab`, `Tabs.Panel`), `Slider`, `NumberField` (`NumberField.Input`), `Dialog` (`Dialog.Portal`, `Dialog.Backdrop`, `Dialog.Popup`), `Input`, `Textarea`, `Badge`, and `Recipes`.
- Because core classes use the `*Renderable` suffix while parts use short names (`Input`, `Textarea`, `Slider`), both packages can be imported together without name collisions.
- Fluent event registration methods (`onKey`, `onMouse`, `onMouseDown`, `onFocus`, `onHover`, `onResize`, `onChange`, `onInput`, `onCommit`, `onSubmit`, `onCursorChange`, `onSelect`, `onScroll`) all return `this` (`SELF`) for chaining, while paired `add*Handler(...)` methods return a `HandlerId` for `removeHandler(HandlerId)`.

## Modules

| Maven Artifact | Purpose |
| --- | --- |
| `io.github.zchrysaylor:opentui4j-sys` | Raw Java 25+ FFM bindings generated from `opentui.h` (857 constants, 102 verified C struct layouts, 293 downcall symbols, upcall callback stubs, native library loader with `opentui.h` SHA-256 verification + classpath platform-JAR extraction, and third-party license notices). |
| `io.github.zchrysaylor:opentui4j` | Safe Java Core framework: single-thread-confined `Context`, `Session` (including `drainStdout`), `Node`, `Draft`/`Capture`, `Recorder`, `Buffer`, `EditBuffer`/`EditorView`, `TextBuffer`/`TextView`, `MarkdownDoc`, `ImageResource`, `EmbeddedTerminal`, `ClipboardService`, FFM POSIX terminal backend, `Host`, `SplitFooter`/`Scrollback`, `App` event loop (`onKeyCapture`/`onKeyPrepend`/`onKey`/`onKeyPress`/`onKeyRelease`, `onPastePrepend`/`onPasteCapture`/`onPaste`, `onFocusChange`, `onLayoutChange`, `onThemeModeChange`, `setCursorHidden` & cursor helpers, `requestLive`/`dropLive`, `idle()`, `Cx.target()`), bounded `AppProxy` + virtual-thread `App.spawn(...)`, `Animation`/`Timeline`, `ColorMatrix` post-processing, all Core renderables (`io.github.zchrysaylor.opentui4j.renderable.*`), and headless `TestApp`. |
| `io.github.zchrysaylor:opentui4j-parts` | Complete Java port of [tuiparts.sh](https://github.com/tuiparts/tuiparts): `PartBox`, `RovingGroupBox`, `Pressable`, `RovingCollection`, `ThemeStore` + 6 built-in themes (`terminal`, `catppuccin`, `cobaltDeep`, `gruvbox`, `rosePine`, `ascii`), all 16 Primitives (`Button`, `Checkbox`, `CheckboxGroup`, `Switch`, `Toggle`, `ToggleGroup`, `Radio`, `RadioGroup`, `Collapsible`, `Accordion`, `Tabs`, `Slider`, `NumberField`, `Dialog`, `Input`, `Textarea`), `Badge`, and all 16 theme-reactive `Recipes`. |
| `io.github.zchrysaylor:opentui4j-examples` | Runnable interactive CLI examples (`HelloExample`, `ShowcaseExample`, `TuiPartsExample`). |

## Prerequisites

- **JDK 25+** (e.g. `brew install openjdk` or `brew install graalvm` for Native Image builds)
- **Apache Maven 3.10+** (or use the included `./mvnw` wrapper)
- **OpenTUI native library (`v0.9.17`)** for your platform (`libopentui.dylib`, `libopentui.so`, or `opentui.dll`)

## Quick Start

### 1. Fetch the native library

```bash
./scripts/fetch-native.sh
```

This downloads `opentui-native-v0.9.17-<platform>.zip` from the official [OpenTUI GitHub Releases](https://github.com/anomalyco/opentui/releases) into `native/lib/<platform>/`. You can also point to any extracted native archive via `OPENTUI_LIB_DIR=/path/to/extracted` or `-Dopentui.lib.dir=/path/to/extracted`.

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

# Full Core renderables showcase (Form, Table/ScrollBox, Code/LineNumbers/Diff, Markdown)
./mvnw -pl opentui4j-examples exec:exec -Dexample.main=io.github.zchrysaylor.opentui4j.examples.ShowcaseExample

# Full tuiparts.sh showcase (6 live themes, dark/light switch, all controls & modal Dialog)
./mvnw -pl opentui4j-examples exec:exec -Dexample.main=io.github.zchrysaylor.opentui4j.examples.TuiPartsExample
```

### 4. Build standalone GraalVM Native Image binaries (~20–30 ms startup, zero JDK required)

Both `opentui4j-sys` and `opentui4j` ship pre-configured GraalVM Native Image metadata (`META-INF/native-image/io.github.zchrysaylor/.../reachability-metadata.json` and `native-image.properties`) covering all 293 OpenTUI FFM downcalls, 3 upcalls, POSIX libc FFM calls, and signal handlers.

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

The `-Pnative` profile embeds the host platform's `libopentui` inside the executable (`META-INF/opentui/native/<platform>/`) so the resulting binary runs anywhere with zero environment variables and no Java installation. On first run it extracts `libopentui` atomically into a versioned cache directory; subsequent runs reuse it in O(1). You can also ship `libopentui` side-by-side next to the binary (or in `./lib/`) without embedding it.

## Using in Your Java CLI

Add `opentui4j` (and optionally `opentui4j-parts`) to your `pom.xml`:

```xml
<dependency>
    <groupId>io.github.zchrysaylor</groupId>
    <artifactId>opentui4j</artifactId>
    <version>0.9.17</version>
</dependency>
<dependency>
    <groupId>io.github.zchrysaylor</groupId>
    <artifactId>opentui4j-parts</artifactId>
    <version>0.9.17</version>
</dependency>
```

Run your JVM with native access enabled and the native library directory configured:

```bash
java --enable-native-access=ALL-UNNAMED -Dopentui.lib.dir=/path/to/opentui-native -cp ... com.example.MyCli
```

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
        try (App app = App.create(AppOptions.defaults().withTitle("My CLI"))) {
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

- **[OpenTUI](https://github.com/anomalyco/opentui)** (`Copyright (c) 2025 opentui`, MIT License) — `opentui4j-sys` binds OpenTUI's C ABI (`opentui.h`) and `opentui4j` provides idiomatic Java Core renderables and runtime APIs matching `@opentui/core`. The OpenTUI native library (`libopentui`) also bundles third-party components (including decode-only FFmpeg under LGPL-2.1-or-later, Yoga, Zig, LLVM, zlib, libwebp, wuffs, lcms2, stb, Ghostty, gdtoa, and mingw-w64); all required upstream notices are bundled in `opentui4j-sys/src/main/resources/META-INF/opentui/` and in the downloaded native archive.
- **[tuiparts.sh](https://tuiparts.sh)** ([github.com/tuiparts/tuiparts](https://github.com/tuiparts/tuiparts), by Matt Simpson, MIT License) — `opentui4j-parts` is a Java port of `@tuiparts/core` primitives, themes, and component recipes.
- **[OpenMono](https://github.com/anomalyco/openmono)** (SIL Open Font License 1.1) — embedded as the display/code typeface in [`docs/opentui4j.html`](docs/opentui4j.html).

See [LICENSE](LICENSE) and [NOTICE](NOTICE) for full license texts and copyright notices.
