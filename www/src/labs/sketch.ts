import { esc } from "../lib/escape-html";
import type { SketchHelpers } from "./types";

type Point = readonly [x: number, y: number];

function sketchHash(n: number): number {
  const x = Math.sin(n * 127.1 + 311.7) * 43758.5453;
  return (x - Math.floor(x)) * 2 - 1;
}

function sketchPath(x: number, y: number, u: number, v: number, seed = 1, wobble = 1): string {
  const dx = u - x;
  const dy = v - y;
  const len = Math.hypot(dx, dy);
  if (len < 2) return straightPath(x, y, u, v);

  const nx = -dy / len;
  const ny = dx / len;
  const steps = Math.max(2, Math.min(10, Math.round(len / 16)));
  const amp = Math.min(2.1, Math.max(0.85, len * 0.034)) * wobble;
  const base = x * 1.3 + y * 2.7 + u * 3.1 + v * 1.9 + seed * 19.3;

  const pointAt = (k: number): Point => {
    if (k === steps) return [u, v];
    const t = k / steps;
    const off = sketchHash(base + k * 7.3) * amp * Math.sin(t * Math.PI);
    return [x + dx * t + nx * off, y + dy * t + ny * off];
  };

  let d = `M${x.toFixed(1)} ${y.toFixed(1)}`;
  let [cx, cy] = pointAt(1);
  for (let k = 2; k <= steps; k++) {
    const [px, py] = pointAt(k);
    d += ` Q${cx.toFixed(1)} ${cy.toFixed(1)} ${((cx + px) / 2).toFixed(1)} ${((cy + py) / 2).toFixed(1)}`;
    [cx, cy] = [px, py];
  }
  return `${d} L${u.toFixed(1)} ${v.toFixed(1)}`;
}

function straightPath(x: number, y: number, u: number, v: number): string {
  return `M${x.toFixed(1)} ${y.toFixed(1)}L${u.toFixed(1)} ${v.toFixed(1)}`;
}

/**
 * Create sketch helpers for a single render. Animation delays and arrow wobble depend on
 * draw order, so each render needs a fresh instance to stay deterministic.
 *
 * @returns Per-render SVG drawing and escaping helpers.
 */
export function createSketchHelpers(): SketchHelpers {
  let arrowSeq = 0;
  let boxSeq = 0;

  return {
    esc,
    sketchHash,

    sLine(x, y, u, v, col = "line", dash = "", sw = 1.5) {
      const active = col !== "line" && !dash;
      const delay = arrowSeq++ * 45;
      const ghost = dash
        ? ""
        : `<path d="${sketchPath(x, y, u, v, 29, 0.9)}" class="ot-track-ghost" stroke="var(--${col})" stroke-width="${(sw * 0.78).toFixed(2)}"/>`;
      return (
        `<g filter="url(#ot-sketch)">${ghost}` +
        `<path d="${sketchPath(x, y, u, v, 3, dash ? 0.65 : 0.85)}" class="ot-track${active ? " ot-draw" : ""}" ${active ? `pathLength="100" style="--d:${delay}ms"` : ""} stroke="var(--${col})" stroke-width="${sw}" stroke-dasharray="${dash || "none"}"/>` +
        `</g>`
      );
    },

    sArrow(x, y, u, v, col = "accent") {
      const active = col !== "line";
      const seq = arrowSeq++;
      const short = Math.hypot(u - x, v - y) < 14;
      const stroke = active ? `var(--${col})` : "var(--faint)";
      const sw = active ? 1.65 : 1.35;
      const shaft = short ? straightPath(x, y, u, v) : sketchPath(x, y, u, v, seq + 5, 1);

      const angle = Math.atan2(v - y, u - x);
      const size = short ? 5.2 : 6.5;
      const j1 = sketchHash(x + u + seq * 11) * 0.11;
      const j2 = sketchHash(y + v + seq * 17) * 0.11;
      const p1x = u - size * Math.cos(angle - 0.46 + j1);
      const p1y = v - size * Math.sin(angle - 0.46 + j1);
      const p2x = u - size * Math.cos(angle + 0.46 + j2);
      const p2y = v - size * Math.sin(angle + 0.46 + j2);
      const mx = (p1x + u) / 2 + sketchHash(seq + 3) * 0.6;
      const my = (p1y + v) / 2 + sketchHash(seq + 7) * 0.6;
      const barb = short ? "L" : `Q${mx.toFixed(1)} ${my.toFixed(1)} `;
      const head = `M${p1x.toFixed(1)} ${p1y.toFixed(1)} ${barb}${u.toFixed(1)} ${v.toFixed(1)} L${p2x.toFixed(1)} ${p2y.toFixed(1)}`;

      const ghost = short
        ? ""
        : `<path d="${sketchPath(x, y, u, v, seq + 41, 1.15)}" class="ot-track-ghost" stroke="${stroke}" stroke-width="1.15"/>`;
      const wake =
        active && !short
          ? `<path d="${shaft}" class="ot-wake" pathLength="100" stroke="${stroke}" stroke-width="2.6"/><path d="${shaft}" class="ot-nib" pathLength="100" stroke-width="1.75"/>`
          : "";
      return (
        `<g filter="url(#ot-sketch)" style="--d:${seq * 55}ms"${active ? "" : ' stroke-opacity=".55"'}>${ghost}` +
        `<path d="${shaft}" class="ot-track${active ? " ot-draw" : ""}" pathLength="100" stroke="${stroke}" stroke-width="${sw}"/>${wake}` +
        `<path d="${head}" class="ot-head${active ? " ot-head-in" : ""}" pathLength="100" stroke="${stroke}" stroke-width="${sw}"/>` +
        `</g>`
      );
    },

    sBox(x, y, w, h, col = "line", op = 0.14, rx = 2) {
      const delay = boxSeq++ * 28;
      const pop = col !== "line" && op >= 0.18 ? ` class="ot-box-in" style="--d:${delay}ms"` : "";
      return `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${rx}" filter="url(#ot-sketch)"${pop} fill="var(--${col})" fill-opacity="${op}" stroke="var(--${col})" stroke-width="1.25"/>`;
    },

    sTxt(x, y, text, cls = "", anchor = "start") {
      return `<text x="${x}" y="${y}" text-anchor="${anchor}" class="${cls}">${esc(text)}</text>`;
    },

    sDot(x, y, col = "accent", r = 4) {
      return `<circle cx="${x}" cy="${y}" r="${r}" class="ot-dot-ring" stroke="var(--${col})"/><circle cx="${x}" cy="${y}" r="${r}" fill="var(--${col})"/>`;
    },
  };
}
