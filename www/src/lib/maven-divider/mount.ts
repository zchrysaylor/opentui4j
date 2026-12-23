import "./maven-divider.css";
import { maven, type MavenRun } from "./maven";
import { TRACK } from "./terminal";

/** How long the finished build stays up before it is cleared. */
const LINGER_MS = 5_000;

/**
 * Runs one Maven build on load and one per click on the track, clearing the screen after each.
 * Each build moves the block a column, turning back at the ends.
 */
export function mountMavenDivider(element: HTMLElement): void {
  const reduced = matchMedia("(prefers-reduced-motion: reduce)");
  // The target is separate from the output, which is replaced on every tick.
  const output = document.createElement("div");
  const hit = document.createElement("div");
  hit.className = "dv-hit";
  element.replaceChildren(output, hit);

  let column = 0;
  let direction = 1;
  let current: MavenRun = { tickMs: 0, build: [], clear: [] };
  let frames: readonly string[] = [];
  let next = 0;
  let timer = 0;

  const schedule = (): void => {
    window.clearTimeout(timer);
    if (next >= frames.length || document.hidden) return;
    timer = window.setTimeout(show, next === current.build.length ? LINGER_MS : current.tickMs);
  };
  const show = (): void => {
    // Reduced motion goes straight to the finished build, then straight to the empty screen.
    if (reduced.matches) next = (next < current.build.length ? current.build.length : frames.length) - 1;
    output.innerHTML = frames[next] ?? "";
    next++;
    schedule();
  };
  const run = (): void => {
    const from = column;
    if (from + direction < 0 || from + direction >= TRACK) direction = -direction;
    column = from + direction;
    current = maven(from, column);
    frames = [...current.build, ...current.clear];
    next = 0;
    show();
  };

  hit.addEventListener("click", () => {
    if (next >= current.build.length) run();
  });
  document.addEventListener("visibilitychange", schedule);
  run();
}
