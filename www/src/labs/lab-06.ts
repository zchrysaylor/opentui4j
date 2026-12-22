import type { LabInitializer } from "./types";

interface LifecyclePhase {
  readonly title: string;
  readonly transition: string;
  readonly activeStates: readonly string[];
  readonly footer: (mux: boolean) => string;
  readonly footerDetail: string;
  readonly copy: string;
}

const STATES = [
  { name: "UNINITIALIZED", x: 14, y: 18 },
  { name: "SETTING_UP", x: 130, y: 18 },
  { name: "ACTIVE", x: 246, y: 18 },
  { name: "SUSPENDED", x: 246, y: 108 },
  { name: "CLOSING", x: 130, y: 108 },
  { name: "RESTORED", x: 14, y: 108 },
] as const;

const PHASES: readonly LifecyclePhase[] = [
  {
    title: "Attach & probe",
    transition: "SETTING_UP → ACTIVE",
    activeStates: ["UNINITIALIZED", "SETTING_UP", "ACTIVE"],
    footer: (mux) => `250ms capability window · hostMultiplexer=${mux}`,
    footerDetail: "Also: SUSPENDING · RESUMING · FAILED · CANCELLED",
    copy: "Host forwards 35 env vars, enters raw mode, activates Kitty/mouse/alt-screen modes, and listens 250 ms for capability replies.",
  },
  {
    title: "Non-blocking drain",
    transition: "ACTIVE (outputBlocked)",
    activeStates: ["ACTIVE"],
    footer: () => "drainStdout(256KiB) == 0 → outputBlocked",
    footerDetail: "Terminal.poll(watchWritable=true) waits for POLLOUT",
    copy: "When the TTY write buffer fills, Host never blocks the UI thread; it pauses draining and watches STDOUT for POLLOUT.",
  },
  {
    title: "Safe terminal handover",
    transition: "ACTIVE ↔ SUSPENDED",
    activeStates: ["ACTIVE", "SUSPENDED"],
    footer: () => "drainSplit → SUSPENDING → leaveRaw → task",
    footerDetail: "enterRaw → RESUMING → Kitty probe → full repaint",
    copy: "Leaving raw mode and flushing kernel input before running $EDITOR or SIGSTOP ensures clean shell behavior and full repaint on return.",
  },
  {
    title: "Watchdog shutdown",
    transition: "CLOSING → RESTORED",
    activeStates: ["ACTIVE", "CLOSING", "RESTORED"],
    footer: () => "1st stall: dropOutput() · 2nd stall: cancel()",
    footerDetail: "finally: Terminal.close() restores saved termios",
    copy: "If a slow remote connection stalls closeSession(), dropOutput() clears stale frames so terminal-restore escapes reach the user.",
  },
];

/** Chapter 06 lab: `TerminalState` transitions across startup, stalls, suspend, and close. */
export const initLab: LabInitializer = (root, kit) => {
  kit.mount(root, {
    title: "06 / Transport lifecycle",
    subtitle: "Host & Session state machine",
    tabs: ["Startup", "Backpressure", "Ctrl+Z / Release", "Stalled Close"],
    controls: kit.check("mux", "Inside tmux / zellij"),
    hint: "Trace how Host drives TerminalState transitions, handles kernel stdout stalls, and guarantees clean TTY restoration.",
    update(mode, ctx) {
      const phase = PHASES[mode];
      if (!phase) return;
      const { sArrow, sBox, sTxt } = ctx;
      const mux = ctx.checked("mux");
      const starting = mode === 0;
      const suspending = mode === 2;
      const closing = mode === 3;

      let svg = "";
      for (const { name, x, y } of STATES) {
        const on = phase.activeStates.includes(name);
        const activeColor = closing && name === "CLOSING" ? "gold" : "accent";
        svg += sBox(x, y, 100, 36, on ? activeColor : "line", on ? 0.2 : 0.06);
        svg += sTxt(x + 50, y + 22, name, on ? "accent" : "dim", "middle");
      }
      svg += sArrow(114, 36, 128, 36, starting ? "accent" : "line");
      svg += sArrow(230, 36, 244, 36, starting ? "accent" : "line");
      svg += sArrow(286, 54, 286, 106, suspending ? "accent" : "line");
      svg += sArrow(306, 108, 306, 56, suspending ? "green" : "line");
      svg += sArrow(246, 44, 215, 106, closing ? "gold" : "line");
      svg += sArrow(130, 126, 116, 126, closing ? "green" : "line");
      svg += sBox(14, 160, 332, 38, "blue", 0.1);
      svg += sTxt(180, 175, phase.footer(mux), "blue", "middle");
      svg += sTxt(180, 190, phase.footerDetail, "dim", "middle");
      ctx.diagram(svg, 360, 206, "Host TerminalState lifecycle");
      ctx.panel(
        phase.title,
        [
          ["TerminalState", phase.transition],
          ["Multiplexer", mux ? "hostMultiplexer = true" : "none detected"],
          ["Drain chunk", "256 KiB (drainStdout)"],
          ["Pump budget", "64 units × 1024 steps"],
        ],
        phase.copy,
      );
    },
  });
};
