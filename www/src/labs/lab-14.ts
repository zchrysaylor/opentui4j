import type { LabInitializer } from "./types";

interface ExampleApp {
  readonly mainClass: string;
  readonly imageName: string;
}

interface Workflow {
  readonly tab: string;
  /** Whether the command depends on the selected example app. */
  readonly usesExample: boolean;
  readonly command: (example: ExampleApp) => string;
  readonly flags: string;
  readonly title: string;
  readonly startup: string;
  readonly init: string;
  readonly note: string;
}

const HELLO: ExampleApp = {
  mainClass: "io.github.zchrysaylor.opentui4j.examples.HelloExample",
  imageName: "opentui4j-hello",
};

const TUI_PARTS: ExampleApp = {
  mainClass: "io.github.zchrysaylor.opentui4j.examples.TuiPartsExample",
  imageName: "opentui4j-tuiparts",
};

const WORKFLOWS: readonly Workflow[] = [
  {
    tab: "JVM Dev Run",
    usesExample: true,
    command: ({ mainClass }) => `./mvnw -pl opentui4j-examples exec:exec \\\n  -Dexample.main=${mainClass}`,
    flags: "--enable-native-access=ALL-UNNAMED",
    title: "Interactive TTY",
    startup: "~350 ms (HotSpot JVM)",
    init: "Handles & Posix$Holder load lazily",
    note: "OS-activated profiles select the darwin, linux, or windows native library for x64 or arm64 (interactive POSIX TTY requires macOS or Linux).",
  },
  {
    tab: "Headless TestApp",
    usesExample: false,
    command: () => "./mvnw test",
    flags: "--enable-native-access=ALL-UNNAMED",
    title: "Headless RemoteMode.REMOTE",
    startup: "In-process JUnit 5",
    init: "Manual clock @ 1ns · zero TTY",
    note: "Exercises opentui4j-sys, Core renderables, Split/Concurrency, TuiPartsTest, and ExamplesSmokeTest.",
  },
  {
    tab: "GraalVM Native Image",
    usesExample: true,
    command: ({ mainClass, imageName }) =>
      `./mvnw -Pnative -pl opentui4j-examples -am \\\n  package -DskipTests \\\n  -Dexample.main=${mainClass} \\\n  -Dnative.imageName=${imageName}`,
    flags:
      "-H:+UnlockExperimentalVMOptions -H:+ForeignAPISupport\n--enable-native-access=ALL-UNNAMED\n--initialize-at-run-time=OpenTuiLibrary,Handles,Callbacks,Posix$Holder",
    title: "Single standalone binary",
    startup: "~20–30 ms (zero JDK)",
    init: "Extracts embedded libopentui once (O(1) warm)",
    note: "Bundles 73 OpenTUI + 12 POSIX FFM downcalls, 3 upcalls, and Signal reflection metadata automatically.",
  },
  {
    tab: "ABI Codegen",
    usesExample: false,
    command: () => "bun scripts/generate-abi.mjs \\\n  /path/to/native-abi.generated.ts",
    flags: "Reads META-INF/opentui/opentui.h for SHA-256",
    title: "Codegen",
    startup: "< 1 s (Bun)",
    init: "Emits 3 Java files + GraalVM metadata",
    note: "Keeps OpenTuiConstants, OpenTuiStructs, OpenTuiSymbols, and reachability-metadata.json 100% locked to opentui.h.",
  },
];

/** Lab 14: compare the run, test, native-image, and ABI codegen workflows. */
export const initLab: LabInitializer = (root, kit) => {
  kit.mount(root, {
    title: "14 / Build & packaging",
    subtitle: "Build, test & Native Image",
    tabs: WORKFLOWS.map((workflow) => workflow.tab),
    controls: kit.check("ex", "Use TuiPartsExample", false),
    hint: "Switch workflows to inspect the exact command, required JVM/FFM flags, and runtime initialization invariants.",
    update: (mode, ctx) => {
      const workflow = WORKFLOWS[mode];
      if (!workflow) return;

      ctx.setDisabled("ex", !workflow.usesExample);
      const command = workflow.command(ctx.checked("ex") ? TUI_PARTS : HELLO);

      ctx.setVisual(
        [
          '<div class="term-box" tabindex="0" role="region" aria-label="Workflow command and flags"><b>Command</b>',
          ctx.esc(command),
          "",
          "<b>Key flags / metadata</b>",
          `${ctx.esc(workflow.flags)}</div>`,
        ].join("\n"),
      );
      ctx.panel(
        workflow.title,
        [
          ["Startup", workflow.startup],
          ["Init invariant", workflow.init],
          ["Target ABI", "opentui.h v0.9.19 (ABI v2)"],
          ["License", "MIT (+ bundled notices)"],
        ],
        workflow.note,
      );
    },
  });
};
