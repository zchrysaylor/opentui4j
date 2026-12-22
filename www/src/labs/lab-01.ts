import type { LabInitializer, MetricRow } from "./types";

interface Scenario {
  readonly title: string;
  readonly rows: readonly MetricRow[];
  readonly copy: string;
}

const SCENARIOS: readonly Scenario[] = [
  {
    title: "Inbound terminal input",
    rows: [
      ["Entry", "Posix.read → InputParser"],
      ["Thread", "UI thread (confined)"],
      ["Boundary", "stdin → ot_session_input_feed"],
      ["Result", "Event → Capture/Bubble → Store"],
    ],
    copy: "Raw terminal bytes are decoded inside native Session and routed through App capture, renderable bubble, and Store updates.",
  },
  {
    title: "Outbound frame commit",
    rows: [
      ["Entry", "Renderable dirty → Session.frame"],
      ["Thread", "UI thread (confined)"],
      ["Boundary", "ot_scene_frame_step → drainStdout"],
      ["Result", "Minimal ANSI diff to stdout"],
    ],
    copy: "Yoga computes geometry natively, Java records custom paint commands, optional ColorMatrix runs, and diffed ANSI drains out.",
  },
  {
    title: "Virtual-thread offload",
    rows: [
      ["Entry", "App.spawn → AppProxy.post"],
      ["Thread", "Virtual thread → UI thread"],
      ["Boundary", "Bounded queue + wake self-pipe"],
      ["Result", "Capacity 1024, backoff on full"],
    ],
    copy: "Blocking I/O runs on a virtual thread and posts its completion closure back through AppProxy, waking Terminal.poll().",
  },
  {
    title: "Zero-TTY test run",
    rows: [
      ["Entry", "TestApp → App.headless"],
      ["Thread", "Test thread (manual clock)"],
      ["Boundary", "RemoteMode.REMOTE in-memory"],
      ["Result", "Capture(w, h, List<Cell>)"],
    ],
    copy: "TestApp bypasses POSIX TTYs completely, stepping a deterministic nanosecond clock and reading back resolved graphemes.",
  },
];

/** Chapter 01 lab: which module layers take part in each dataflow scenario. */
export const initLab: LabInitializer = (root, kit) => {
  kit.mount(root, {
    title: "01 / Module stack",
    subtitle: "End-to-end dataflow",
    tabs: ["Keystroke → State", "State → Frame", "Background spawn()", "Headless TestApp"],
    controls: kit.check("ffm", "Highlight FFM boundaries", true),
    hint: "Switch scenarios to trace which layers participate on the UI thread, across FFM into libopentui/libc, or on virtual threads.",
    update(mode, ctx) {
      const scenario = SCENARIOS[mode];
      if (!scenario) return;
      const { sArrow, sBox, sLine, sTxt } = ctx;
      const ffm = ctx.checked("ffm");

      const layers = [
        { name: "opentui4j-parts", detail: "Store · Primitives · ThemeStore · Recipes", on: mode === 0 || mode === 3 },
        { name: "opentui4j (app/renderable)", detail: "App loop · Focus/Bubble · 20+ Renderables · Split", on: true },
        { name: "opentui4j (host/term/input)", detail: "Host · Terminal (libc FFM) · InputParser", on: mode !== 3 },
        { name: "opentui4j (nativeapi)", detail: "Context · Session · Node · Draft · Recorder", on: true },
        {
          name: "opentui4j-sys + opentui4j-natives",
          detail: "293 downcalls · 3 upcalls · libopentui (Yoga · ANSI diff)",
          on: true,
        },
      ];

      let svg = "";
      layers.forEach(({ name, detail, on }, index) => {
        const y = 6 + index * 46;
        const activeColor = index >= 3 && ffm ? "accent" : "blue";
        svg += sBox(16, y, 328, 31, on ? activeColor : "line", on ? 0.16 : 0.05);
        svg += sTxt(26, y + 13, name, on ? activeColor : "dim");
        svg += sTxt(26, y + 25, detail, "dim");
        if (index < 4) svg += sArrow(180, y + 31, 180, y + 44, on ? "accent" : "line");
      });
      if (ffm) {
        svg += sLine(10, 137, 284, 137, "gold", "4 3", 1.2) + sBox(284, 129, 64, 15, "ground", 0.92);
        svg += sTxt(344, 140, "libc FFM", "warn", "end");
        svg += sLine(10, 183, 224, 183, "accent", "4 3", 1.2) + sBox(224, 175, 124, 15, "ground", 0.92);
        svg += sTxt(344, 186, "libopentui ABI v2", "accent", "end");
      }
      ctx.diagram(svg, 360, 228, "Five-layer opentui4j architecture");
      ctx.panel(scenario.title, scenario.rows, scenario.copy);
    },
  });
};
