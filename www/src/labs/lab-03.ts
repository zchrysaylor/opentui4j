import type { LabContext, LabInitializer } from "./types";

/** Chapter 03 lab: LIFO teardown, thread confinement, and measure-callback exceptions. */
export const initLab: LabInitializer = (root, kit) => {
  kit.mount(root, {
    title: "03 / Ownership & safety",
    subtitle: "Context confinement simulator",
    tabs: ["LIFO Teardown", "Thread Guard", "Measure Upcall"],
    controls:
      kit.check("worker", "Call from worker thread") +
      kit.check("throwm", "Measure callback throws") +
      kit.range("busy", "Busy retries", 0, 10, 2, " ×5ms"),
    hint: "Test cross-thread access, simulate a throwing MeasureCallback, or inspect LIFO close order when Context.close() unwinds.",
    update(mode, ctx) {
      ctx.setDisabled("busy", mode !== 0);
      ctx.setDisabled("worker", mode !== 1);
      ctx.setDisabled("throwm", mode !== 2);
      if (mode === 0) drawTeardown(ctx);
      else if (mode === 1) drawThreadGuard(ctx);
      else drawMeasureUpcall(ctx);
    },
  });
};

const OWNED_RESOURCES = [
  "1. ClipboardService (lazy, newest)",
  "2. EditorView (child view)",
  "3. EditBuffer (rope text)",
  "4. Node (tree & measureArena)",
  "5. Session (renderer/scene)",
] as const;

function drawTeardown(ctx: LabContext): void {
  const { sBox, sTxt } = ctx;
  const busy = ctx.num("busy");

  let svg = sTxt(18, 16, "Context.close() · LIFO teardown order", "dim");
  OWNED_RESOURCES.forEach((label, index) => {
    const y = 26 + index * 29;
    svg += sBox(18, y, 324, 23, "blue", 0.12) + sTxt(28, y + 15, label) + sTxt(332, y + 15, "closed", "dim", "end");
  });
  const y = 26 + OWNED_RESOURCES.length * 29;
  svg += sBox(18, y, 324, 23, busy > 0 ? "gold" : "green", 0.2);
  svg += sTxt(28, y + 15, "6. ot_context_destroy()", busy > 0 ? "warn" : "good");
  svg += sTxt(332, y + 15, busy > 0 ? `${busy}× BUSY → OK` : "OT_OK", "warn", "end");
  ctx.diagram(svg, 360, 210, "LIFO Context teardown order");
  ctx.panel(
    "Safe LIFO teardown",
    [
      ["Owned set", "LinkedHashSet (reversed)"],
      ["Close order", "Clipboard → Views → Session"],
      ["Busy retries", `${busy} / 400 (${busy * 5} ms)`],
      ["Timeout policy", "Mark closed + warn (no UAF)"],
    ],
    "ClipboardService is created lazily after Session, so LIFO teardown drains clipboard workers first, then closes views before buffers.",
  );
}

function drawThreadGuard(ctx: LabContext): void {
  const { sArrow, sBox, sTxt } = ctx;
  const worker = ctx.checked("worker");
  const color = worker ? "red" : "green";
  const cls = worker ? "bad" : "good";
  const thread = worker ? "opentui4j-spawn-0" : "main";

  let svg = sBox(18, 22, 132, 68, color, 0.15);
  svg += sTxt(84, 48, worker ? "Worker Thread" : "UI Thread", cls, "middle") + sTxt(84, 66, thread, "dim", "middle");
  svg += sBox(210, 22, 132, 68, "blue", 0.14);
  svg += sTxt(276, 48, "Context.raw()", "blue", "middle") + sTxt(276, 66, "owner == main", "dim", "middle");
  svg += sArrow(150, 56, 210, 56, color);
  svg += sBox(18, 122, 324, 62, color, 0.14);
  svg += sTxt(
    180,
    147,
    worker ? "WrongThreadException BEFORE FFM" : "checkThread() passes → FFM downcall",
    cls,
    "middle",
  );
  svg += sTxt(
    180,
    166,
    worker ? "Marshal back via AppProxy.post()" : "NativeResource.ctx() routes here first",
    "dim",
    "middle",
  );
  ctx.diagram(svg, 360, 210, "Single-thread Context confinement");
  ctx.panel(
    worker ? "Blocked in Java" : "Allowed",
    [
      ["Owner thread", "main"],
      ["Current thread", thread],
      ["Guard", "Context.checkThread()"],
      ["Native call", worker ? "never reached" : "ot_* invoked"],
    ],
    worker
      ? "Every NativeResource delegates to Context.raw(), catching off-thread misuse deterministically in Java before touching native memory."
      : "Because one thread owns the Context, no mutexes are needed inside hot layout or paint loops.",
    worker ? "no" : "ok",
  );
}

function drawMeasureUpcall(ctx: LabContext): void {
  const { sArrow, sBox, sTxt } = ctx;
  const throws = ctx.checked("throwm");
  const color = throws ? "red" : "green";
  const cls = throws ? "bad" : "good";

  let svg = sBox(16, 18, 100, 48, "blue", 0.14);
  svg += sTxt(66, 38, "Java", "blue", "middle") + sTxt(66, 53, "Session.frame", "dim", "middle");
  svg += sBox(130, 18, 100, 48, "gold", 0.14);
  svg += sTxt(180, 38, "Zig / Yoga", "warn", "middle") + sTxt(180, 53, "layout pass", "dim", "middle");
  svg += sBox(244, 18, 100, 48, color, 0.16);
  svg += sTxt(294, 38, "Upcall Stub", cls, "middle") + sTxt(294, 53, "MeasureCallback", "dim", "middle");
  svg += sArrow(116, 42, 130, 42, "accent") + sArrow(230, 42, 244, 42, "accent");
  svg += sBox(16, 96, 328, 88, color, 0.12);
  svg += sTxt(26, 118, throws ? "1. Callback throws RuntimeException" : "1. Callback returns Size(w, h)", cls);
  svg += sTxt(
    26,
    138,
    throws ? "2. Trampoline records err, writes size (0,0)" : "2. Trampoline writes float[2] into out segment",
  );
  svg += sTxt(
    26,
    158,
    throws ? "3. Zig unwinds cleanly (zero UB across FFM)" : "3. Zig completes Yoga pass normally",
  );
  svg += sTxt(
    26,
    176,
    throws ? "4. Session.frame → MeasureSupport.rethrowPending()" : "4. Session.frame returns Draft",
    throws ? "accent" : "good",
  );
  ctx.diagram(svg, 360, 206, "MeasureCallback exception bridge");
  ctx.panel(
    throws ? "Deferred rethrow" : "Clean measure",
    [
      ["Arena", "Per-node Arena.ofShared()"],
      ["Out segment", "8 bytes (float w, float h)"],
      ["Unwind across C", "Never (caught in stub)"],
      ["Java sees error", throws ? "Yes, via ThreadLocal" : "—"],
    ],
    throws
      ? "Catching inside the upcall and rethrowing after ot_scene_frame_step returns gives normal Java stack traces with zero native UB."
      : "Replacing a MeasureCallback installs the new stub before closing the old Arena so native never holds a dangling pointer.",
  );
}
