/** HTML building blocks for the divider's miniature terminal. */
const span = (cls: string, content: string): string => `<span class="${cls}">${content}</span>`;
export const str = (s: string): string => span("dv-str", s);
export const dim = (s: string): string => span("dv-dim", s);
export const err = (s: string): string => span("dv-err", s);
export const warn = (s: string): string => span("dv-warn", s);
export const note = (s: string): string => span("dv-info", s);

export const TRACK = 12;

/** The 12-column hopper track, with the block at `col`. */
export const track = (col: number, ch = "▄"): string =>
  Array.from({ length: TRACK }, (_, i) => (i === col ? ch : "▁")).join("");

/** Up to six lines above the track. HTML drops a newline right after `<pre>`, so one is spent to keep blank first lines. */
export const screen = (lines: readonly string[], floor: string): string =>
  `<pre class="dv-term">\n${[...lines, ...Array<string>(6 - lines.length).fill(""), floor].join("\n")}</pre>`;
