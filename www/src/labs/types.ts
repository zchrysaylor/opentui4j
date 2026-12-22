/** Canonical list of all 14 interactive lab identifiers. */
export const LAB_IDS = [
  "01",
  "02",
  "03",
  "04",
  "05",
  "06",
  "07",
  "08",
  "09",
  "10",
  "11",
  "12",
  "13",
  "14",
] as const;

/** Valid interactive lab identifiers matching the 14 monograph chapters. */
export type LabId = (typeof LAB_IDS)[number];

/** Semantic CSS color token names used by the hand-sketched SVG engine. */
export type InkColor = "line" | "accent" | "blue" | "gold" | "green" | "red" | "ground";

/** SVG text alignment anchor. */
export type TextAnchor = "start" | "middle" | "end";

/** Semantic status style class for a lab readout heading. */
export type PanelStatus = "" | "ok" | "no";

/** Key-value metric row rendered inside `.read > dl.metrics`. */
export type MetricRow = readonly [label: string, value: string];

/** Per-render deterministic hand-sketched SVG helper API. */
export interface SketchHelpers {
  /** Escape HTML/SVG entities in untrusted text. */
  esc(value: string | number): string;
  /** Deterministic pseudo-random offset in [-1, 1] used for hand-drawn wobble. */
  sketchHash(n: number): number;
  /** Draw a sketched line with optional dash pattern and stroke width. */
  sLine(x: number, y: number, u: number, v: number, col?: InkColor, dash?: string, sw?: number): string;
  /** Draw a sketched arrow with animated draw/nib wake when active. */
  sArrow(x: number, y: number, u: number, v: number, col?: InkColor): string;
  /** Draw a sketched rounded rectangle box. */
  sBox(x: number, y: number, w: number, h: number, col?: InkColor, op?: number, rx?: number): string;
  /** Render an SVG `<text>` element. */
  sTxt(x: number, y: number, text: string, cls?: string, anchor?: TextAnchor): string;
  /** Render a pulsing ring + solid dot marker. */
  sDot(x: number, y: number, col?: InkColor, r?: number): string;
}

/** Scoped DOM and rendering context handed to each lab's `update` callback. */
export interface LabContext extends SketchHelpers {
  /** Root container element hosting this lab plate. */
  readonly root: HTMLElement;
  /** Query a single descendant element inside this lab plate. */
  query<T extends Element = HTMLElement>(selector: string): T | null;
  /** Read a numeric `<input>` value by element ID scoped to this lab plate. */
  num(id: string): number;
  /** Read a checkbox `<input>` checked state by element ID scoped to this lab plate. */
  checked(id: string): boolean;
  /** Enable or disable an `<input>` control by ID inside this lab plate. */
  setDisabled(id: string, disabled: boolean): void;
  /** Trigger a full redraw of the current tab mode. */
  redraw(): void;
  /** Set innerHTML on `.visual` directly (for terminal mocks, TUI previews, matrices, etc.). */
  setVisual(html: string): void;
  /** Render an SVG diagram inside `.visual`, automatically suppressing animations while range-scrubbing. */
  diagram(content: string, w?: number, h?: number, alt?: string): void;
  /** Render the `.read` metrics/explanation panel. */
  panel(title: string, rows: readonly MetricRow[], copy: string, statusCls?: PanelStatus): void;
}

/** Configuration passed to `LabKit.mount` to create a matted cotton lab plate. */
export interface LabMountConfig {
  /** Plate title shown on the left of `.frameHead`. */
  readonly title: string;
  /** Subtitle shown on the right of `.frameHead`. */
  readonly subtitle: string;
  /** Mode tabs rendered in `.deck` (empty array omits `.deck`). */
  readonly tabs: readonly string[];
  /** Controls HTML rendered inside `.ctrl`. */
  readonly controls: string;
  /** Explanatory footer caption shown after `Explore`. */
  readonly hint: string;
  /** Render callback invoked initially and on tab click / control input. */
  readonly update: (mode: number, ctx: LabContext) => void;
}

/** Handle returned by `LabKit.mount` allowing action buttons to trigger redraws and query scoped controls. */
export interface MountedLab {
  /** Force a re-render of the current tab mode. */
  redraw(): void;
  /** Query an element scoped to the mounted lab plate (e.g. to bind click handlers on action buttons). */
  query<T extends Element = HTMLElement>(selector: string): T | null;
}

/** Control-markup builders and mounting API injected into each interactive lab module. */
export interface LabKit {
  /** Render a labeled `<input type="range">` with live `<output>`. */
  range(id: string, label: string, min: number, max: number, value: number, unit?: string): string;
  /** Render a labeled `<input type="checkbox">`. */
  check(id: string, label: string, on?: boolean): string;
  /** Render a styled `.action` button. */
  action(id: string, label: string): string;
  /** Mount a lab plate into `root` and wire tab/input reactivity. */
  mount(root: HTMLElement, config: LabMountConfig): MountedLab;
}

/** Function signature exported by each `www/src/labs/lab-XX.ts` module. */
export type LabInitializer = (root: HTMLElement, kit: LabKit) => void;
