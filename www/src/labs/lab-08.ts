import type { InkColor, LabInitializer } from "./types";

interface FrameStage {
  readonly tab: string;
  readonly title: string;
  readonly sub: string;
  readonly activeObject: string;
  readonly direction: string;
  readonly copy: string;
}

const STAGES: readonly FrameStage[] = [
  {
    tab: "1. Layout",
    title: "Yoga Layout",
    sub: "MeasureCallback upcalls · maxLayoutRounds=8",
    activeObject: "Node + Yoga",
    direction: "Java → Zig (upcalls)",
    copy: "Native Yoga computes widths, heights, and screen coordinates, calling per-node MeasureCallback upcalls only for custom-measured nodes.",
  },
  {
    tab: "2. Hooks",
    title: "Update / Resize / Scroll",
    sub: "HostRequest callbacks mutate renderable state",
    activeObject: "HostRequest",
    direction: "Zig → Java",
    copy: "Renderables registered with Hooks.UPDATE, RESIZE, or SCROLL react synchronously before painting begins so geometry stays consistent.",
  },
  {
    tab: "3. Record",
    title: "Record PaintSlots",
    sub: "Painter → 8B-aligned Recorder byte[]",
    activeObject: "Recorder + Painter",
    direction: "Java → byte[] → Zig",
    copy: "Custom renderables serialize drawText, fillRect, drawBox, and scissor ops into Recorder; native replays the buffer into the next frame grid.",
  },
  {
    tab: "4. Post-Process",
    title: "Post-Process Draft",
    sub: "ot_buffer_color_matrix (full or sparse mask)",
    activeObject: "Draft + Filter",
    direction: "Java → next Buffer",
    copy: "Every registered Filter runs over the finished Draft before commit—supporting full-frame or per-cell weighted ColorMatrix passes.",
  },
  {
    tab: "5. Commit",
    title: "Commit & Diff",
    sub: "draft.commit(force) → ANSI queue",
    activeObject: "Draft.commit()",
    direction: "Zig → ANSI stdout",
    copy: "commit(force) hands the Draft to the ANSI diff engine, returning PRESENTED, PENDING, SKIPPED, or FAILED (and marking the Draft stale).",
  },
];

/** Lab 08: step through the five phases of a cooperative native ↔ Java frame. */
export const initLab: LabInitializer = (root, kit) => {
  kit.mount(root, {
    title: "08 / Frame stepper",
    subtitle: "Cooperative native ↔ Java pipeline",
    tabs: STAGES.map((stage) => stage.tab),
    controls:
      kit.check("cap", "Call draft.capture()", false) + kit.check("pres", "preserveUnwritten (scrollback)", false),
    hint: "Step through all five phases of a frame; toggle draft.capture() or preserveUnwritten to inspect diff tainting and cell clearing.",
    update: (mode, ctx) => {
      const current = STAGES[mode];
      if (!current) return;

      let svg = "";
      STAGES.forEach(({ title, sub }, idx) => {
        const y = 12 + idx * 44;
        const isCurrent = idx === mode;
        const isDone = idx < mode;
        const col: InkColor = isCurrent ? "accent" : isDone ? "green" : "line";
        svg += ctx.sBox(18, y, 324, 32, col, isCurrent ? 0.22 : isDone ? 0.1 : 0.04);
        svg += ctx.sTxt(28, y + 14, `${idx + 1}. ${title}`, isCurrent ? "accent" : isDone ? "good" : "dim");
        svg += ctx.sTxt(28, y + 26, sub, "dim");
        if (idx < STAGES.length - 1) svg += ctx.sArrow(180, y + 32, 180, y + 42, col);
      });
      ctx.diagram(svg, 360, 228, "Five-phase cooperative frame pipeline");

      ctx.panel(
        current.title,
        [
          ["Active object", current.activeObject],
          ["Direction", current.direction],
          ["Diff mode", ctx.checked("cap") ? "tainted (full repaint next)" : "incremental cell diff"],
          ["Unwritten cells", ctx.checked("pres") ? "preserved (Scrollback)" : "cleared to background"],
        ],
        current.copy,
      );
    },
  });
};
