/** HTML building blocks for the divider's miniature terminal. */
const span = (cls: string, content: string): string => `<span class="${cls}">${content}</span>`;
export const str = (s: string): string => span("dv-str", s);
export const dim = (s: string): string => span("dv-dim", s);
export const err = (s: string): string => span("dv-err", s);
export const warn = (s: string): string => span("dv-warn", s);
export const note = (s: string): string => span("dv-info", s);

/** What a line leaves behind while it is off the page: its shadow. */
export const gone = (s: string): string => span("dv-gone", s);
/** A line that has been slammed back in, and shows it. */
export const slammed = (s: string): string => span("dv-slammed", s);

/** Tags, entities and characters: everything but the tags takes up a column. */
const TOKENS = /<[^>]*>|&[^;]+;|./gu;

/** How many columns a line of HTML takes up. */
export const visible = (html: string): number =>
  (html.match(TOKENS) ?? []).filter((token) => !token.startsWith("<")).length;

/** The first `columns` columns of a line of HTML, with its tags intact. */
export const reveal = (html: string, columns: number): string =>
  html.replace(TOKENS, (token) => (token.startsWith("<") || columns-- > 0 ? token : ""));

export const TRACK = 12;

/** Lines above the track. */
export const ROWS = 6;

/** The hopper track, `▁` with a `▄` at `col`, or a `▀` mid-hop. Drawn in CSS: the site's font lacks these glyphs. */
export const track = (col: number, hopping = false): string =>
  `<span class="dv-track${hopping ? " dv-hopping" : ""}" style="--dv-col:${col}"></span>`;

/** Up to `ROWS` lines above the track. HTML drops a newline right after `<pre>`, so one is spent to keep blank first lines. */
export const screen = (lines: readonly string[], floor: string): string =>
  `<pre class="dv-term">\n${[...lines, ...Array<string>(ROWS - lines.length).fill(""), floor].join("\n")}</pre>`;
