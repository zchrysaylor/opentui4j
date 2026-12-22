import type { InkColor, LabContext, LabInitializer } from "./types";

/** Index of the classpath JAR step, which extracts the library without its header. */
const JAR_STEP = 5;

/** Chapter 02 lab: native library resolution, struct layout, and upcall stubs. */
export const initLab: LabInitializer = (root, kit) => {
  kit.mount(root, {
    title: "02 / ABI & loader",
    subtitle: "OpenTuiLibrary & OpenTuiStructs",
    tabs: ["9-step resolver", "Struct header layout", "3 Upcall stubs"],
    controls:
      kit.check("prop", "lib.dir set") +
      kit.check("jar", "Classpath JAR bundled", true) +
      kit.check("badhdr", "Sibling opentui.h mismatch"),
    hint: "Toggle resolution inputs to see which lookup step wins and how the sibling opentui.h SHA-256 guard prevents ABI mismatches.",
    update(mode, ctx) {
      for (const id of ["prop", "jar", "badhdr"]) ctx.setDisabled(id, mode !== 0);
      if (mode === 0) drawResolver(ctx);
      else if (mode === 1) drawStructLayout(ctx);
      else drawUpcallStubs(ctx);
    },
  });
};

function drawResolver(ctx: LabContext): void {
  const { sBox, sTxt } = ctx;
  const badHeader = ctx.checked("badhdr");
  const steps = [
    { order: "1", label: "load(Path)", hit: false },
    { order: "2-3", label: "-Dopentui.lib.dir", hit: ctx.checked("prop") },
    { order: "4", label: "OPENTUI_LIB_DIR", hit: false },
    { order: "5", label: "<exe>/ & <exe>/lib/", hit: false },
    { order: "6-7", label: "./native/lib/<plat>", hit: false },
    { order: "8", label: "Classpath JAR extract", hit: ctx.checked("jar") },
    { order: "9", label: "System linker", hit: true },
  ];
  const winner = steps.findIndex((step) => step.hit);
  const winning = steps[winner];
  if (!winning) return;

  const hasSiblingHeader = winner < JAR_STEP;
  const fromJar = winner === JAR_STEP;
  const failed = badHeader && hasSiblingHeader;
  const winnerCls = failed ? "bad" : "good";

  let svg = "";
  steps.forEach(({ order, label }, index) => {
    const y = 10 + index * 28;
    const selected = index === winner;
    const outcome = selected ? (failed ? "SHA MISMATCH" : "SELECTED") : index < winner ? "miss" : "skipped";
    svg += sBox(18, y, 324, 22, selected ? (failed ? "red" : "green") : "line", selected ? 0.22 : 0.04);
    svg += sTxt(28, y + 15, `${order}  ${label}`, selected ? winnerCls : "dim");
    svg += sTxt(332, y + 15, outcome, selected ? winnerCls : "dim", "end");
  });
  ctx.diagram(svg, 360, 210, "OpenTuiLibrary 9-step resolution");

  const siblingCheck = badHeader ? "FAILED" : "SHA-256 verified";
  const noSiblingCheck = fromJar ? "none (JAR extracts lib only)" : "skipped (sys linker)";
  ctx.panel(
    failed ? "UnsatisfiedLinkError" : "SymbolLookup bound",
    [
      ["Winning step", `${winning.order} · ${winning.label}`],
      ["Header check", hasSiblingHeader ? siblingCheck : noSiblingCheck],
      ["Arena", "Arena.global()"],
      ["Cache dir", fromJar ? "tmpdir/opentui4j-{library SHA-256}" : "direct path"],
    ],
    failed
      ? "bind() hashes sibling opentui.h before dlopen. A mismatched header aborts immediately rather than risking struct layout corruption."
      : "Once bound, Handles.<clinit> resolves all 293 MethodHandles once for the lifetime of the JVM.",
    failed ? "no" : "ok",
  );
}

interface StructField {
  readonly offset: number;
  readonly name: string;
  readonly value: string;
  readonly color: InkColor;
  readonly offsetCls: string;
}

const SLIDER_FIELDS: readonly StructField[] = [
  { offset: 0, name: "struct_size (u32)", value: "= 64", color: "accent", offsetCls: "accent" },
  { offset: 4, name: "abi_version (u32)", value: "= 2", color: "accent", offsetCls: "accent" },
  { offset: 8, name: "orientation + pad", value: "u32 + u32", color: "gold", offsetCls: "warn" },
  { offset: 16, name: "min, max (2×f64)", value: "16 bytes", color: "blue", offsetCls: "blue" },
  { offset: 32, name: "value, viewport", value: "2×f64 (16B)", color: "blue", offsetCls: "blue" },
  { offset: 48, name: "foreground (u16[4])", value: "8B color", color: "green", offsetCls: "good" },
  { offset: 56, name: "background (u16[4])", value: "8B color", color: "green", offsetCls: "good" },
];

function drawStructLayout(ctx: LabContext): void {
  const { sBox, sTxt } = ctx;
  let svg = sTxt(18, 16, "OtSceneSliderOptions (64B, align 8)", "dim");
  SLIDER_FIELDS.forEach(({ offset, name, value, color, offsetCls }, index) => {
    const y = 26 + index * 25;
    svg += sBox(18, y, 48, 20, color, 0.12) + sTxt(42, y + 14, `+${offset}`, offsetCls, "middle");
    svg += sBox(70, y, 176, 20, color, 0.16) + sTxt(78, y + 14, name);
    svg += sBox(250, y, 94, 20, color, 0.08) + sTxt(258, y + 14, value, "dim");
  });
  ctx.diagram(svg, 360, 210, "Versioned OpenTuiStructs memory layout");
  ctx.panel(
    "57 versioned structs",
    [
      ["Shown struct", "OtSceneSliderOptions (64B)"],
      ["Total structs", "102 (45 plain, 57 versioned)"],
      ["ABI version", "OT_CONTEXT_ABI_VERSION = 2"],
      ["Accessors", "U8, U16..F64 _UNALIGNED"],
    ],
    "init() zero-fills the segment and stamps struct_size and abi_version automatically, letting libopentui reject stale callers cleanly.",
  );
}

const UPCALL_STUBS = [
  {
    name: "outputWriteStub",
    signature: "(ptr, bytes, len) -> i64",
    owner: "Session.drainOutput",
    guard: "returns -1L on throw",
  },
  {
    name: "sceneMeasureStub",
    signature: "(ctx,slot,gen,w,wm,h,hm,out)",
    owner: "Node.setMeasure",
    guard: "MeasureSupport.record()",
  },
  {
    name: "editEventStub",
    signature: "(ctx,slot,gen,kind) -> void",
    owner: "EditBuffer events",
    guard: "swallows Throwable",
  },
] as const;

function drawUpcallStubs(ctx: LabContext): void {
  const { sBox, sTxt } = ctx;
  let svg = "";
  UPCALL_STUBS.forEach(({ name, signature, owner, guard }, index) => {
    const y = 18 + index * 62;
    svg += sBox(16, y, 328, 50, "blue", 0.12);
    svg += sTxt(26, y + 16, name, "accent") + sTxt(334, y + 16, owner, "blue", "end");
    svg += sTxt(26, y + 31, signature, "dim");
    svg += sTxt(26, y + 44, `Trampoline guard: ${guard}`, "good");
  });
  ctx.diagram(svg, 360, 210, "OpenTuiCallbacks upcall trampolines");
  ctx.panel(
    "3 FFM upcall stubs",
    [
      ["CallbackDescriptors", "Static, build-time safe"],
      ["Unwind safety", "try/catch(Throwable)"],
      ["GraalVM metadata", "All 3 registered in upcalls"],
      ["Normal output", "drainStdout needs 0 upcalls"],
    ],
    "Trampolines isolate Zig/C stack frames from Java exceptions. Normal stdout rendering uses drainStdout directly with zero upcalls.",
  );
}
