import "./maven-divider.css";
import { takeOff, type Flight } from "./float";
import { maven, type MavenRun } from "./maven";
import { screen, TRACK, track } from "./terminal";

/** How long the finished build stays up before it is cleared. */
const LINGER_MS = 3_000;
/** The most a single animation frame may advance the clock, so a stall or a hidden tab skips nothing. */
const MAX_STEP_MS = 100;
const STATE_KEY = "opentui4j.maven-divider";

/** Where the block is, and which way it hops next. */
interface Position {
  readonly column: number;
  readonly direction: number;
}

/** Where this tab left the block, if it has been here before. Session storage is per tab. */
const recall = (): Position | undefined => {
  try {
    const { column, direction } = JSON.parse(sessionStorage.getItem(STATE_KEY) ?? "{}") as Partial<Position>;
    if (column === undefined || !Number.isInteger(column) || column < 0 || column >= TRACK) return;
    return { column, direction: direction === -1 ? -1 : 1 };
  } catch {
    return;
  }
};
const remember = (position: Position): void => {
  try {
    sessionStorage.setItem(STATE_KEY, JSON.stringify(position));
  } catch {
    // Storage is blocked or full: every visit is the first.
  }
};

/**
 * Runs one Maven build on a tab's first visit and one per click on the track, clearing the screen after each.
 * Each build moves the block a column, turning back at the ends.
 */
export function mountMavenDivider(element: HTMLElement): void {
  const reduced = matchMedia("(prefers-reduced-motion: reduce)");
  // The target is separate from the output, which is replaced on every tick.
  const stage = document.createElement("div");
  const output = document.createElement("div");
  const hit = document.createElement("div");
  stage.className = "dv-stage";
  hit.className = "dv-hit";
  stage.append(output);
  element.replaceChildren(stage, hit);

  const left = recall();
  let { column, direction } = left ?? { column: 0, direction: 1 };
  let current: MavenRun = { tickMs: 1, build: [], jokes: [], clear: [] };
  /** Milliseconds into the current run. */
  let clock = 0;
  let last: number | undefined;
  let shown: string | undefined;
  let flight: { readonly index: number; readonly pose: Flight } | undefined;

  const built = (): number => current.build.length * current.tickMs;

  /** The joke in the air right now, if any, posed for this moment. */
  const fly = (): void => {
    const index = current.jokes.findIndex(
      ({ at, airMs, stopMs }) =>
        clock >= at * current.tickMs &&
        clock < at * current.tickMs + airMs + stopMs,
    );
    if (flight && flight.index !== index) {
      flight.pose.land();
      flight = undefined;
    }
    const joke = current.jokes[index];
    if (!joke) return;
    flight ??= { index, pose: takeOff(stage, output, joke, index) };
    flight.pose.seek(clock - joke.at * current.tickMs);
  };
  const show = (now: number): void => {
    clock += Math.min(now - (last ?? now), MAX_STEP_MS);
    last = now;
    const { build, clear, tickMs } = current;
    const cleared = built() + LINGER_MS;
    const end = cleared + clear.length * tickMs;
    // Reduced motion goes straight to the finished build, then straight to the empty screen.
    if (reduced.matches)
      clock = clock < cleared ? Math.max(clock, built()) : end;

    const frame =
      clock < cleared
        ? build[Math.min(Math.floor(clock / tickMs), build.length - 1)]
        : clear[
            Math.min(Math.floor((clock - cleared) / tickMs), clear.length - 1)
          ];
    if (frame !== shown) output.innerHTML = shown = frame ?? "";
    fly();
    if (clock < end) requestAnimationFrame(show);
    else last = undefined;
  };
  const run = (): void => {
    const from = column;
    if (from + direction < 0 || from + direction >= TRACK)
      direction = -direction;
    column = from + direction;
    // Saved up front: leaving mid-build counts as having seen it.
    remember({ column, direction });
    const idle = last === undefined;
    current = maven(from, column);
    clock = 0;
    if (idle) requestAnimationFrame(show);
  };

  hit.addEventListener("click", () => {
    if (clock >= built()) run();
  });
  if (left) output.innerHTML = screen([], track(column));
  else run();
}
