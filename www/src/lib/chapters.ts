/** Ordered part headings matching the four sections of the monograph. */
export const PART_HEADINGS = [
  "I · Native Layer",
  "II · Terminal & Runtime",
  "III · Layout & Rendering",
  "IV · Parts, Testing & Packaging",
] as const;

/** Valid 1-based chapter orders in the monograph. */
export type ChapterOrder = 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 | 13 | 14;

/** Static metadata for a monograph chapter used by routing, TOC, and cross-links. */
export interface ChapterMeta {
  /** 1-based chapter number (1..14). */
  readonly order: ChapterOrder;
  /** Zero-padded 2-digit chapter identifier (`"01"`..`"14"`). */
  readonly id: string;
  /** URL slug under `/chapters/<slug>`. */
  readonly slug: string;
  /** Short chapter title shown in navigation and page titles. */
  readonly title: string;
  /** Zero-based index into `PART_HEADINGS`. */
  readonly partIndex: 0 | 1 | 2 | 3;
}

/** Canonical ordered list of all 14 monograph chapters. */
export const CHAPTERS: readonly ChapterMeta[] = [
  { order: 1, id: "01", slug: "01-architecture", title: "The architecture", partIndex: 0 },
  { order: 2, id: "02", slug: "02-generated-ffm-abi", title: "Generated FFM ABI", partIndex: 0 },
  { order: 3, id: "03", slug: "03-confinement-resources", title: "Confinement & resources", partIndex: 0 },
  { order: 4, id: "04", slug: "04-posix-terminal-signals", title: "POSIX terminal & signals", partIndex: 1 },
  { order: 5, id: "05", slug: "05-input-parser-keymaps", title: "Input parser & keymaps", partIndex: 1 },
  { order: 6, id: "06", slug: "06-host-session-transport", title: "Host & session transport", partIndex: 1 },
  { order: 7, id: "07", slug: "07-app-event-loop", title: "The App event loop", partIndex: 1 },
  { order: 8, id: "08", slug: "08-frame-pipeline", title: "Cooperative frame pipeline", partIndex: 2 },
  { order: 9, id: "09", slug: "09-color-style-animation", title: "Color, style, animation & post", partIndex: 2 },
  { order: 10, id: "10", slug: "10-core-renderables", title: "Core renderables catalog", partIndex: 2 },
  { order: 11, id: "11", slug: "11-split-footer-scrollback", title: "Split footer & scrollback", partIndex: 2 },
  { order: 12, id: "12", slug: "12-primitives-roving-focus", title: "Primitives & roving focus", partIndex: 3 },
  { order: 13, id: "13", slug: "13-themestore-recipes", title: "ThemeStore & Recipes", partIndex: 3 },
  { order: 14, id: "14", slug: "14-testing-native-image", title: "Testing, native image & ref", partIndex: 3 },
] as const;

/**
 * Format a 1-based chapter number as a zero-padded 2-digit string.
 *
 * @param n - Positive integer chapter number.
 * @returns Zero-padded two-digit representation (e.g. `"01"`).
 */
export function pad2(n: number): string {
  return String(n).padStart(2, "0");
}

/**
 * Look up a chapter's metadata by 1-based order.
 *
 * @param order - 1-based chapter number (1..14).
 * @returns Matching chapter metadata, or `undefined` when out of range.
 */
export function chapterByOrder(order: number): ChapterMeta | undefined {
  return CHAPTERS[order - 1];
}

/**
 * Resolve the canonical path for a chapter by its 1-based order.
 * Chapter 1 lives at `/`, and chapters 2..14 live at `/chapters/<slug>`.
 *
 * @param order - 1-based chapter number (1..14).
 * @returns Absolute site path for the chapter.
 */
export function chapterHref(order: number): string {
  const chapter = chapterByOrder(order);
  if (!chapter) throw new RangeError(`Unknown chapter order: ${order}`);
  return chapter.order === 1 ? "/" : `/chapters/${chapter.slug}`;
}

/**
 * Resolve the canonical `/chapters/<slug>` path for any chapter (including chapter 1),
 * used for `.md` twins and direct slug routes.
 *
 * @param order - 1-based chapter number (1..14).
 * @returns `/chapters/<slug>` path.
 */
export function chapterCanonicalPath(order: number): string {
  const chapter = chapterByOrder(order);
  if (!chapter) throw new RangeError(`Unknown chapter order: ${order}`);
  return `/chapters/${chapter.slug}`;
}
