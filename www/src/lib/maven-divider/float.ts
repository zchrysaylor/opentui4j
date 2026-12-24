/** The slow-motion stunt: a joke lifts off the page, hangs there, shakes, and slams back in. */
import type { Joke } from "./maven";

/** How much larger a line gets on its way to the reader, room permitting. */
const CLOSE_UP = 1.3;
/** Space kept between a close-up and the edge of the window. */
const MARGIN_PX = 20;

export interface Flight {
  /** Poses everything as it is `ms` after lift-off. */
  readonly seek: (ms: number) => void;
  readonly land: () => void;
}

/** Shaking, as offsets that follow `strength` (0..1 in, pixels out). */
const shake = (steps: number, strength: (t: number) => number): Keyframe[] =>
  Array.from({ length: steps + 1 }, (_, i) => {
    const amount = i === steps ? 0 : strength(i / steps);
    // Irrational strides never settle into a visible rhythm.
    const x = Math.sin(i * 2.4) * amount;
    const y = Math.cos(i * 3.9) * amount * 0.7;
    return { translate: `${x.toFixed(2)}px ${y.toFixed(2)}px`, rotate: `${(x * 0.12).toFixed(3)}deg` };
  });

/** Lifts `joke` off `page`, inside `stage`. The caller owns the clock, so nothing here plays by itself. */
export function takeOff(stage: HTMLElement, page: HTMLElement, joke: Joke, index: number): Flight {
  const line = document.createElement("div");
  line.className = "dv-joke";
  line.innerHTML = joke.html;
  line.style.top = `${joke.from}lh`;
  stage.append(line);

  const { left, width } = line.getBoundingClientRect();
  const room = (document.documentElement.clientWidth - MARGIN_PX - left) / width;
  const scale = Math.max(1, Math.min(CLOSE_UP, room));

  const { airMs, stopMs } = joke;
  const total = airMs + stopMs;
  const impact = airMs / total;
  const at = (share: number): number => impact * share;
  const home = joke.to - joke.from;
  const lean = index % 2 ? 1 : -1;
  const pose = (lift: number, pitch: number, roll: number, sx: number, sy = sx): string =>
    `perspective(40rem) translateY(${lift}lh) rotateX(${pitch}deg) rotateZ(${roll}deg) scale(${sx}, ${sy})`;
  const near = (share: number): number => 1 + (scale - 1) * share;

  const animations = [
    line.animate(
      [
        { offset: 0, transform: pose(0, 0, 0, 1), easing: "cubic-bezier(.16, .9, .3, 1)" },
        { offset: at(0.26), transform: pose(-1.1, 8, lean * 0.55, near(0.86)), easing: "ease-in-out" },
        { offset: at(0.72), transform: pose(-1.4, -3.5, lean * -0.25, near(0.95)), easing: "ease-in-out" },
        // Winds up, then drops.
        { offset: at(0.94), transform: pose(-1.75, -10, lean * -0.6, near(1)), easing: "cubic-bezier(.7, 0, 1, .6)" },
        { offset: impact, transform: pose(home, 0, 0, 1.03, 0.55), easing: "ease-out" },
        { offset: impact + (1 - impact) * 0.35, transform: pose(home, 0, 0, 1, 1.12), easing: "ease-in-out" },
        { offset: 1, transform: pose(home, 0, 0, 1) },
      ],
      { duration: total },
    ),
    line.animate(
      [
        { offset: 0, textShadow: "0 0 0 var(--dv-shade)" },
        { offset: at(0.26), textShadow: "0.2em 1em 0.2em var(--dv-shade)" },
        { offset: at(0.94), textShadow: "0.25em 1.35em 0.25em var(--dv-shade)" },
        { offset: impact, textShadow: "0 0 0 var(--dv-shade)" },
        { offset: 1, textShadow: "0 0 0 var(--dv-shade)" },
      ],
      { duration: total },
    ),
    // It strains against the slow motion before it lets go.
    line.animate(shake(8, (t) => 0.4 + 3.2 * t * t), { delay: airMs * 0.6, duration: airMs * 0.35 }),
    // The page falls out of focus, and takes the hit.
    page.animate(
      [
        { offset: 0, opacity: 1, filter: "blur(0)" },
        { offset: at(0.24), opacity: 0.26, filter: "blur(1.1px)" },
        { offset: at(0.95), opacity: 0.26, filter: "blur(1.1px)" },
        { offset: impact, opacity: 1, filter: "blur(0)" },
        { offset: 1, opacity: 1, filter: "blur(0)" },
      ],
      { duration: total },
    ),
    stage.animate(shake(10, (t) => 5 * (1 - t) ** 2), { delay: airMs, duration: stopMs }),
  ];
  for (const animation of animations) animation.pause();

  return {
    seek: (ms) => {
      for (const animation of animations) animation.currentTime = ms;
    },
    land: () => {
      for (const animation of animations) animation.cancel();
      line.remove();
    },
  };
}
