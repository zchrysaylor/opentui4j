import type { InkColor, LabContext, LabInitializer } from "./types";

/** Chapter 07 lab: key stages, pointer routing, and virtual-thread offload. */
export const initLab: LabInitializer = (root, kit) => {
  kit.mount(root, {
    title: "07 / Event router",
    subtitle: "App dispatch & AppProxy",
    tabs: ["Key Routing", "Mouse & Selection", "Virtual spawn()"],
    controls:
      kit.check("modal", "Dialog prepend active") +
      kit.check("stop", "Renderable calls stopPropagation()") +
      kit.check("prev", "Renderable calls preventDefault()"),
    hint: "Toggle modal prepend, stopPropagation(), and preventDefault() to see which stages run for a keystroke or pointer event.",
    update(mode, ctx) {
      ctx.setDisabled("modal", mode !== 0);
      ctx.setDisabled("stop", mode === 2);
      ctx.setDisabled("prev", mode === 2);
      if (mode === 0) drawKeyRouting(ctx);
      else if (mode === 1) drawPointerRouting(ctx);
      else drawSpawn(ctx);
    },
  });
};

interface KeyStage {
  readonly name: string;
  readonly outcome: string;
  readonly color: InkColor;
  readonly outcomeCls: string;
}

function bubbleStage(modal: boolean, stop: boolean, prevent: boolean): KeyStage {
  const name = "2. bubble(focused → parent → root)";
  if (modal) return { name, outcome: "skipped", color: "line", outcomeCls: "dim" };
  if (stop) return { name, outcome: "STOPPED at target", color: "gold", outcomeCls: "warn" };
  return { name, outcome: prevent ? "default prevented" : "bubbled to root", color: "blue", outcomeCls: "dim" };
}

function drawKeyRouting(ctx: LabContext): void {
  const { sArrow, sBox, sTxt } = ctx;
  const modal = ctx.checked("modal");
  const stop = ctx.checked("stop");
  const prevent = ctx.checked("prev");
  const handlersRun = !modal && !stop;
  const defaultRuns = handlersRun && !prevent;

  const stages: readonly KeyStage[] = [
    {
      name: "1. keyCapture (onKeyPrepend / Capture)",
      outcome: modal ? "INTERCEPTED (Dialog)" : "passed through",
      color: modal ? "accent" : "green",
      outcomeCls: modal ? "accent" : "good",
    },
    bubbleStage(modal, stop, prevent),
    {
      name: "3. App.keyHandlers",
      outcome: handlersRun ? "invoked" : "skipped",
      color: handlersRun ? "blue" : "line",
      outcomeCls: "dim",
    },
    {
      name: "4. defaultKey (Tab / Ctrl+C / Ctrl+Z)",
      outcome: defaultRuns ? "executed" : "suppressed",
      color: defaultRuns ? "green" : "red",
      outcomeCls: defaultRuns ? "good" : "bad",
    },
  ];

  let svg = "";
  stages.forEach(({ name, outcome, color, outcomeCls }, index) => {
    const y = 14 + index * 50;
    const skipped = color === "line";
    svg += sBox(16, y, 328, 36, color, skipped ? 0.05 : 0.16);
    svg += sTxt(26, y + 15, name, skipped ? "dim" : "");
    svg += sTxt(26, y + 29, `→ ${outcome}`, outcomeCls);
    if (index < 3) svg += sArrow(180, y + 36, 180, y + 48, skipped ? "line" : "accent");
  });
  ctx.diagram(svg, 360, 214, "Four-stage key dispatch");
  ctx.panel(
    "Key pipeline",
    [
      ["Capture", modal ? "consumed by modal" : "passed"],
      ["Bubble", modal ? "skipped" : "focused → root"],
      ["App handlers", handlersRun ? "ran" : "skipped"],
      ["Default key", defaultRuns ? "ran" : "prevented"],
    ],
    "preventDefault() suppresses built-in widget behavior and defaultKey() while still letting parents observe the event; stopPropagation() halts further stages.",
  );
}

function drawPointerRouting(ctx: LabContext): void {
  const { sArrow, sBox, sTxt } = ctx;
  const stop = ctx.checked("stop");
  const prevent = ctx.checked("prev");

  let svg = sBox(14, 14, 156, 54, "blue", 0.14);
  svg += sTxt(92, 34, "session.hitTest(x,y)", "blue", "middle") + sTxt(92, 52, "returns node num", "dim", "middle");
  svg += sBox(190, 14, 156, 54, "accent", 0.14);
  svg += sTxt(268, 34, "mouseCapture", "accent", "middle") + sTxt(268, 52, "locked DOWN → UP", "dim", "middle");
  svg += sArrow(170, 41, 188, 41, "accent");
  svg += sBox(14, 82, 332, 50, stop ? "gold" : "green", 0.14);
  svg += sTxt(22, 101, "Hover: leave inner→outer, enter outer→inner");
  svg += sTxt(22, 120, "Selection: 1× CELL · 2× WORD · 3× LINE", "dim");
  svg += sBox(14, 146, 332, 48, prevent ? "red" : "blue", 0.14);
  svg += sTxt(22, 165, "bubble(target) → app.mouse → focusOnClick", prevent ? "bad" : "blue");
  svg += sTxt(
    22,
    182,
    prevent ? "focusOnClick suppressed by preventDefault()" : "left DOWN focuses nearest focusable ancestor",
    "dim",
  );
  ctx.diagram(svg, 360, 204, "Mouse hit-test, capture & selection");
  ctx.panel(
    "Pointer routing",
    [
      ["Hit grid", "Native session.hitTest"],
      ["Click repeat", "500 ms (±1 cell)"],
      ["Scroll target", "hit != null ? hit : focused"],
      ["Auto-copy", "copyOnSelect on UP"],
    ],
    "Drag selection spans multiple selectable widgets sorted in (y, x) reading order and copies via ClipboardService or OSC 52 on release.",
  );
}

function drawSpawn(ctx: LabContext): void {
  const { sArrow, sBox, sTxt } = ctx;
  let svg = sBox(14, 18, 104, 52, "blue", 0.14);
  svg += sTxt(66, 40, "Virtual Thread", "blue", "middle") + sTxt(66, 56, "App.spawn()", "dim", "middle");
  svg += sBox(132, 18, 104, 52, "gold", 0.16);
  svg += sTxt(184, 40, "AppProxy", "warn", "middle") + sTxt(184, 56, "queue[1024]", "dim", "middle");
  svg += sBox(250, 18, 96, 52, "green", 0.14);
  svg += sTxt(298, 40, "UI Thread", "good", "middle") + sTxt(298, 56, "drainProxy()", "dim", "middle");
  svg += sArrow(118, 44, 130, 44, "accent") + sArrow(236, 44, 248, 44, "green");
  svg += sBox(14, 92, 332, 96, "accent", 0.1);
  svg += sTxt(22, 113, "1. Worker runs blocking I/O off UI thread");
  svg += sTxt(22, 133, "2. proxy.post() queues & writes wake pipe");
  svg += sTxt(22, 153, "3. Full? spawn() parks 50µs→10ms backoff", "warn");
  svg += sTxt(22, 173, "4. App.close() stops proxy + workers", "dim");
  ctx.diagram(svg, 360, 200, "Virtual thread offload through AppProxy");
  ctx.panel(
    "Bounded concurrency",
    [
      ["Executor", "newThreadPerTask (virtual)"],
      ["Queue bound", "PROXY_CAPACITY = 1024"],
      ["Backoff", "50 µs → 10 ms parkNanos"],
      ["Wakeup", "1-byte POSIX wakeWrite"],
    ],
    "Widgets stay 100% single-threaded while background tasks safely stream updates back onto the UI thread without locks or unbounded memory growth.",
  );
}
