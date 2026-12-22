import type { LabContext, LabInitializer } from "./types";

type Rgb = readonly [r: number, g: number, b: number];
type MatrixRow = readonly [r: number, g: number, b: number, a: number];
type Matrix = readonly [red: MatrixRow, green: MatrixRow, blue: MatrixRow, alpha: MatrixRow];

interface SelectChoice {
  readonly id: string;
  readonly label: string;
}

interface MatrixPreset extends SelectChoice {
  readonly matrix: Matrix;
}

interface EasingCurve extends SelectChoice {
  readonly ease: (t: number) => number;
}

const ALPHA_ROW: MatrixRow = [0, 0, 0, 1];
const LUMA_ROW: MatrixRow = [0.299, 0.587, 0.114, 0];

const SEPIA: MatrixPreset = {
  id: "sepia",
  label: "SEPIA",
  matrix: [[0.393, 0.769, 0.189, 0], [0.349, 0.686, 0.168, 0], [0.272, 0.534, 0.131, 0], ALPHA_ROW],
};

const MATRIX_PRESETS: readonly MatrixPreset[] = [
  SEPIA,
  { id: "grayscale", label: "GRAYSCALE", matrix: [LUMA_ROW, LUMA_ROW, LUMA_ROW, ALPHA_ROW] },
  { id: "invert", label: "INVERT", matrix: [[-1, 0, 0, 1], [0, -1, 0, 1], [0, 0, -1, 1], ALPHA_ROW] },
  { id: "synthwave", label: "SYNTHWAVE", matrix: [[1, 0, 0.25, 0], [0.1, 0.1, 0.1, 0], [0.25, 0, 1, 0], ALPHA_ROW] },
  {
    id: "protanopia",
    label: "PROTANOPIA_SIM",
    matrix: [[0.567, 0.433, 0, 0], [0.558, 0.442, 0, 0], [0, 0.242, 0.758, 0], ALPHA_ROW],
  },
  {
    id: "tint",
    label: "tint(#ed2224, 0.5)",
    matrix: [[0.5, 0, 0, 0.465], [0, 0.5, 0, 0.067], [0, 0, 0.5, 0.071], ALPHA_ROW],
  },
  { id: "identity", label: "IDENTITY", matrix: [[1, 0, 0, 0], [0, 1, 0, 0], [0, 0, 1, 0], ALPHA_ROW] },
];

const IN_OUT_CUBIC: EasingCurve = {
  id: "inOutCubic",
  label: "IN_OUT_CUBIC",
  ease: (t) => (t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2),
};

const EASING_CURVES: readonly EasingCurve[] = [
  IN_OUT_CUBIC,
  {
    id: "outBack",
    label: "OUT_BACK",
    ease: (t) => {
      const c1 = 1.70158;
      const c3 = c1 + 1;
      return 1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2);
    },
  },
  {
    id: "outBounce",
    label: "OUT_BOUNCE",
    ease: (t) => {
      const n1 = 7.5625;
      const d1 = 2.75;
      const bounce = (shift: number, offset: number): number => {
        const u = t - shift / d1;
        return n1 * u * u + offset;
      };
      if (t < 1 / d1) return bounce(0, 0);
      if (t < 2 / d1) return bounce(1.5, 0.75);
      if (t < 2.5 / d1) return bounce(2.25, 0.9375);
      return bounce(2.625, 0.984375);
    },
  },
  {
    id: "outElastic",
    label: "OUT_ELASTIC",
    ease: (t) =>
      t <= 0 ? 0 : t >= 1 ? 1 : Math.pow(2, -10 * t) * Math.sin((t * 10 - 0.75) * ((2 * Math.PI) / 3)) + 1,
  },
  { id: "linear", label: "LINEAR", ease: (t) => t },
];

const JAVA_RED: Rgb = [237, 34, 36];
const SWATCHES: readonly (readonly [label: string, color: Rgb])[] = [
  ["Java Red", JAVA_RED],
  ["Slate", [40, 88, 107]],
  ["Amber", [212, 180, 111]],
  ["Sage", [125, 168, 123]],
];

const toHex = (color: Rgb): string => "#" + color.map((v) => v.toString(16).padStart(2, "0")).join("");

const toWord = (channel: number): string => "0x" + channel.toString(16).padStart(4, "0");

/** Mirrors `ColorMatrix.java` for opaque input, where alpha is 1 and column 3 is an additive offset. */
function applyMatrix([red, green, blue]: Matrix, [r, g, b]: Rgb, strength: number): Rgb {
  const channel = (row: MatrixRow, value: number): number => {
    const input = value / 255;
    const transformed = row[0] * (r / 255) + row[1] * (g / 255) + row[2] * (b / 255) + row[3];
    return Math.max(0, Math.min(255, Math.round((input + (transformed - input) * strength) * 255)));
  };
  return [channel(red, r), channel(green, g), channel(blue, b)];
}

function fillSelect(select: HTMLSelectElement, choices: readonly SelectChoice[], label: string, value: string): void {
  select.setAttribute("aria-label", label);
  select.innerHTML = choices.map((choice) => `<option value="${choice.id}">${choice.label}</option>`).join("");
  select.value = value;
}

function drawMatrix(ctx: LabContext, { label, matrix }: MatrixPreset): void {
  const strength = ctx.num("str") / 100;
  const swatches = SWATCHES.map(([name, color]) => {
    const hex = toHex(applyMatrix(matrix, color, strength));
    return `<div class="swatch"><div class="swatch-bar" style="background:${hex}"></div><span>${name}</span><span>${hex}</span></div>`;
  }).join("");
  const grid = matrix
    .flat()
    .map((v, idx) => {
      const cls = idx % 5 === 0 ? "diag" : idx % 4 === 3 && idx < 12 ? "off" : "";
      return `<div class="mat-cell ${cls}">${v.toFixed(2)}</div>`;
    })
    .join("");
  ctx.setVisual(`<div class="swatch-grid">${swatches}</div><div class="mat-grid">${grid}</div>`);

  const redOut = applyMatrix(matrix, JAVA_RED, strength);
  ctx.panel(
    label,
    [
      ["Strength", strength.toFixed(2)],
      ["Col 3 role", "Additive offset (× alpha)"],
      ["Java Red out", toHex(redOut)],
      ["word0 / word1", `${toWord(redOut[0])} / ${toWord(redOut[1])}`],
    ],
    "Gold cells in column 3 multiply input alpha (1.0 for opaque cells), allowing INVERT and tint without a 5th column.",
  );
}

function drawEasing(ctx: LabContext, { label, ease }: EasingCurve, curveIndex: number): void {
  const t = ctx.num("str") / 100;
  const val = ease(t);
  const px = (u: number): number => 36 + u * 290;
  const py = (v: number): number => 156 - v * 100;

  let pts = "";
  let ghostPts = "";
  for (let k = 0; k <= 80; k++) {
    const u = k / 80;
    const x = px(u);
    const y = py(ease(u));
    const jitter = ctx.sketchHash(k * 5.1 + curveIndex * 13) * 0.55 * Math.sin(u * Math.PI);
    const cmd = k ? "L" : "M";
    pts += `${cmd}${x.toFixed(1)} ${(y + jitter).toFixed(1)}`;
    ghostPts += `${cmd}${(x + 0.7).toFixed(1)} ${(y - jitter + 0.8).toFixed(1)}`;
  }

  let svg =
    ctx.sLine(36, py(0), 326, py(0), "line") +
    ctx.sLine(36, py(1), 326, py(1), "line", "4 3") +
    ctx.sLine(36, 10, 36, 176, "line");
  svg +=
    ctx.sTxt(28, py(1) + 4, "1.0", "dim", "end") +
    ctx.sTxt(28, py(0) + 4, "0.0", "dim", "end") +
    ctx.sTxt(36, 192, "t = 0", "dim") +
    ctx.sTxt(326, 192, "t = 1", "dim", "end");
  svg += `<g filter="url(#ot-sketch)"><path d="${ghostPts}" class="ot-track-ghost" stroke="var(--blue)" stroke-width="1.3"/><path d="${pts}" class="ot-curve" pathLength="100" stroke="var(--blue)" stroke-width="2"/><path d="${pts}" class="ot-wake" pathLength="100" stroke="var(--blue)" stroke-width="2.8" style="--d:160ms"/><path d="${pts}" class="ot-nib" pathLength="100" stroke-width="1.8" style="--d:160ms"/></g>`;
  svg += ctx.sLine(px(t), py(0), px(t), py(val), "gold", "3 3") + ctx.sDot(px(t), py(val), "accent", 4.5);
  ctx.diagram(svg, 360, 202, "Easing curve plot");

  ctx.panel(
    label,
    [
      ["Input t", t.toFixed(2)],
      ["Output y", val.toFixed(3)],
      ["Input clamp", "t≤0→0, t≥1→1 (output can overshoot)"],
      ["Driver", "app.onTick(cx, tick)"],
    ],
    "All 25 Easing curves clamp input t via Easing.clamped(); each Tween evaluates its curve on every Timeline.update(tick.deltaMs()) call.",
  );
}

/** Lab 09: apply live 4×4 `ColorMatrix` presets and scrub `Easing` curves. */
export const initLab: LabInitializer = (root, kit) => {
  let shownMode = -1;
  let preset = SEPIA;
  let curve = IN_OUT_CUBIC;

  kit.mount(root, {
    title: "09 / Color, Matrix & Easing",
    subtitle: "Live post-processing & curves",
    tabs: ["ColorMatrix (4×4)", "Easing Curves"],
    controls:
      `<select id="preset" aria-label="ColorMatrix preset"></select>` +
      kit.range("str", "Strength / t", 0, 100, 100, "%"),
    hint: "Pick a ColorMatrix preset and drag Strength to transform live RGBA swatches, or switch to Easing Curves and scrub t.",
    update: (mode, ctx) => {
      const select = ctx.query<HTMLSelectElement>("#preset");
      if (!select) return;

      // The two tabs share one <select>; repopulate it on a tab switch, otherwise read the user's choice.
      const switched = mode !== shownMode;
      shownMode = mode;
      if (mode === 0) {
        if (switched) fillSelect(select, MATRIX_PRESETS, "ColorMatrix preset", preset.id);
        else preset = MATRIX_PRESETS.find(({ id }) => id === select.value) ?? SEPIA;
        drawMatrix(ctx, preset);
      } else {
        if (switched) fillSelect(select, EASING_CURVES, "Easing curve", curve.id);
        else curve = EASING_CURVES.find(({ id }) => id === select.value) ?? IN_OUT_CUBIC;
        drawEasing(ctx, curve, select.selectedIndex);
      }
    },
  });
};
