import type { InkColor, LabInitializer, MetricRow } from "./types";

interface PlatformAbi {
  readonly title: string;
  /** Multiplexer call name followed by its three caption lines. */
  readonly multiplexer: readonly [call: string, struct: string, limit: string, limitDetail: string];
  readonly rows: readonly MetricRow[];
}

interface FileDescriptor {
  readonly name: string;
  readonly detail: string;
  readonly color: InkColor;
  readonly cls: string;
}

const PLATFORMS: readonly PlatformAbi[] = [
  {
    title: "Platform.DARWIN",
    multiplexer: ["select()", "128B fd_set", "FD_SETSIZE", "= 1024"],
    rows: [
      ["termios size", "72 bytes"],
      ["c_lflag offset", "+24 (u64)"],
      ["PENDIN mask", "0x20000000"],
      ["TIOCGWINSZ", "0x40087468"],
      ["EAGAIN / NONBLK", "35 / 0x0004"],
      ["SIGSTOP", "17"],
    ],
  },
  {
    title: "Platform.LINUX",
    multiplexer: ["poll()", "8B pollfd[]", "no 1024", "fd limit"],
    rows: [
      ["termios size", "60 bytes"],
      ["c_lflag offset", "+12 (u32)"],
      ["PENDIN mask", "0x4000"],
      ["TIOCGWINSZ", "0x5413"],
      ["EAGAIN / NONBLK", "11 / 0x0800"],
      ["SIGSTOP", "19"],
    ],
  },
];

/** Chapter 04 lab: watched file descriptors and libc ABI constants per platform. */
export const initLab: LabInitializer = (root, kit) => {
  kit.mount(root, {
    title: "04 / POSIX backend",
    subtitle: "libc FFM & file descriptors",
    tabs: ["macOS (Darwin)", "Linux"],
    controls:
      kit.check("outblk", "Stdout backpressure (POLLOUT)") + kit.check("caperr", "StderrCapture active", true),
    hint: "Compare macOS Darwin and Linux ABI constants and toggle stdout backpressure or StderrCapture to inspect watched fds.",
    update(mode, ctx) {
      const platform = PLATFORMS[mode];
      if (!platform) return;
      const { sArrow, sBox, sTxt } = ctx;
      const outputBlocked = ctx.checked("outblk");
      const captureStderr = ctx.checked("caperr");

      const descriptors: readonly FileDescriptor[] = [
        { name: "fd 0 (STDIN)", detail: "POLLIN · raw + O_NONBLOCK", color: "blue", cls: "blue" },
        outputBlocked
          ? { name: "fd 1 (STDOUT)", detail: "POLLOUT watched (draining)", color: "gold", cls: "warn" }
          : { name: "fd 1 (STDOUT)", detail: "write-only (idle)", color: "line", cls: "dim" },
        captureStderr
          ? { name: "fd 2 (STDERR)", detail: "dup2 → pipe (stderr)", color: "green", cls: "good" }
          : { name: "fd 2 (STDERR)", detail: "unredirected TTY", color: "line", cls: "dim" },
        { name: "wakeRead / Write", detail: "self-pipe (signals + proxy)", color: "accent", cls: "accent" },
      ];

      let svg = "";
      descriptors.forEach(({ name, detail, color, cls }, index) => {
        const y = 14 + index * 44;
        svg += sBox(12, y, 212, 35, color, 0.14);
        svg += sTxt(20, y + 15, name, cls);
        svg += sTxt(20, y + 28, detail, "dim");
        // stderr is drained by its own daemon thread, never by the multiplexer.
        if (index !== 2) svg += sArrow(224, y + 18, 252, 102, index === 1 && !outputBlocked ? "line" : "accent");
      });

      const [call, struct, limit, limitDetail] = platform.multiplexer;
      svg += sBox(252, 44, 96, 116, "accent", 0.16);
      svg += sTxt(300, 82, call, "accent", "middle");
      svg += sTxt(300, 99, struct, "dim", "middle");
      svg += sTxt(300, 118, limit, "dim", "middle");
      svg += sTxt(300, 131, limitDetail, "dim", "middle");
      ctx.diagram(svg, 360, 200, "POSIX file descriptor multiplexing");
      ctx.panel(
        platform.title,
        platform.rows,
        captureStderr
          ? "fd 2 is saved via F_DUPFD_CLOEXEC and redirected to a blocking pipe; captured lines post to AppProxy and replay after exit."
          : "Signals and AppProxy.post() both write 1 byte to wakeWrite, guaranteeing Terminal.poll() wakes with sub-millisecond latency.",
      );
    },
  });
};
