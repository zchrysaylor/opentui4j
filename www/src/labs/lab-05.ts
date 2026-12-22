import type { LabInitializer } from "./types";

interface WireSequence {
  readonly bytes: string;
  readonly escape: string;
  readonly record: string;
  readonly output: string;
  readonly shortcut: string;
  readonly target: string;
  readonly note: string;
}

const SEQUENCES: readonly WireSequence[] = [
  {
    bytes: "1B 5B 39 37 3B 36 3A 31 75",
    escape: "ESC [ 97 ; 6 : 1 u",
    record: "OT_INPUT_KEY (kitty=true)",
    output: "Event.Key(Char('A'), PRESS, CTRL|SHIFT)",
    shortcut: "Shortcut(Char('A'), CTRL|SHIFT)",
    target: "App.dispatchKey()",
    note: "Kitty disambiguate + event types separate press/repeat/release and encode modifiers cleanly.",
  },
  {
    bytes: "1B 5B 3C 33 32 3B 31 35 3B 38 4D",
    escape: "ESC [ < 32 ; 15 ; 8 M",
    record: "OT_INPUT_MOUSE",
    output: "Event.Mouse(DRAG, LEFT, x=14, y=7)",
    shortcut: "— (mouse event)",
    target: "App.dispatchMouse()",
    note: "SGR 1006 1-based terminal coordinates convert to 0-based cell indices (14, 7).",
  },
  {
    bytes: "1B 5B 32 30 30 7E EF BB BF 68 69 1B 5B 32 30 31 7E",
    escape: "ESC[200~ <BOM>hi ESC[201~",
    record: "OT_INPUT_PASTE (START..END)",
    output: 'Event.Paste("hi")',
    shortcut: "— (paste event)",
    target: "App.dispatchPaste()",
    note: "Chunks accumulate up to 4 MiB; decodePaste() strips the leading UTF-8 BOM (EF BB BF).",
  },
  {
    bytes: "1B 5D 31 31 3B 72 67 62 3A 31 64 31 64 2F 31 65 31 65 2F 31 66 31 66 07",
    escape: "ESC ] 11 ; rgb:1d1d/1e1e/1f1f BEL",
    record: "ReplyItem (OSC 11)",
    output: "Color.rgb(29, 30, 31) → ThemeMode.DARK",
    shortcut: "— (host reply)",
    target: "Host.routeReply()",
    note: "1-to-4 hex digit X11 channels scale into 0..255; BT.601 luma classifies DARK vs LIGHT.",
  },
  {
    bytes: "1B 5B 3F 39 39 37 3B 32 6E",
    escape: "ESC [ ? 997 ; 2 n",
    record: "ReplyItem (DEC 2031)",
    output: "ColorSchemeNotice → ThemeMode.LIGHT",
    shortcut: "— (host reply)",
    target: "Host → session.queryThemeColors()",
    note: "Live terminal light/dark switch triggers a fresh theme color query and updates App.theme().",
  },
];

/** Chapter 05 lab: raw wire bytes decoded into native records and Java events. */
export const initLab: LabInitializer = (root, kit) => {
  kit.mount(root, {
    title: "05 / Byte decoder",
    subtitle: "InputParser & TerminalReply",
    tabs: ["Kitty Key", "SGR Mouse", "Bracketed Paste", "OSC 11 Reply", "Mode 2031"],
    controls: kit.check("shift", "Normalize via Shortcut.of()", true),
    hint: "Inspect how raw ANSI/Kitty/OSC sequences decode into native OtInputEvent records or TerminalReply signals.",
    update(mode, ctx) {
      const sequence = SEQUENCES[mode];
      if (!sequence) return;
      const { bytes, escape, record, output, shortcut, target, note } = sequence;
      const sections = [
        ["Wire bytes (hex)", bytes],
        ["Readable escape", escape],
        ["Native record", record],
        ["Java output", output],
      ] as const;
      // .term-box preserves whitespace, so these newlines are the visible layout.
      const body = sections.map(([heading, text]) => `<b>${heading}</b>\n${ctx.esc(text)}`).join("\n\n");
      ctx.setVisual(
        `<div class="term-box" tabindex="0" role="region" aria-label="Decoded wire sequence">${body}</div>`,
      );
      ctx.panel(
        target,
        [
          ["Native type", record],
          ["Routing target", target],
          ["Shortcut form", ctx.checked("shift") ? shortcut : "raw KeyEvent"],
          ["Lock bits", "stripped by Shortcut"],
        ],
        note,
      );
    },
  });
};
