import "./maven-divider.css";
import { maven } from "./maven";

/** How long the finished build stays up before the next one starts. */
const REST_MS = 10_000;

/** Loops the Maven build in `element`; pointer or click skips the rest. Reduced motion shows only the result. */
export function mountMavenDivider(element: HTMLElement): void {
  const { frames, tickMs } = maven();
  const reduced = matchMedia("(prefers-reduced-motion: reduce)");
  let next = 0;
  let timer = 0;

  const schedule = (): void => {
    window.clearTimeout(timer);
    if (!document.hidden && !reduced.matches) timer = window.setTimeout(show, next === 0 ? REST_MS : tickMs);
  };
  const show = (): void => {
    element.innerHTML = frames[next] ?? "";
    next = (next + 1) % frames.length;
    schedule();
  };
  const start = (): void => {
    next = reduced.matches ? frames.length - 1 : 0;
    show();
  };
  const replay = (): void => {
    if (next === 0 && !reduced.matches) show();
  };

  element.addEventListener("pointerenter", replay);
  element.addEventListener("click", replay);
  document.addEventListener("visibilitychange", schedule);
  reduced.addEventListener("change", start);
  start();
}
