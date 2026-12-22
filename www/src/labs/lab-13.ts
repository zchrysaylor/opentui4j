import type { LabInitializer } from "./types";

interface Palette {
  readonly background: string;
  readonly surface: string;
  readonly foreground: string;
  readonly muted: string;
  readonly border: string;
  readonly focus: string;
  readonly primary: string;
  readonly primaryForeground: string;
  readonly destructive: string;
  readonly success: string;
  readonly warning: string;
}

interface Glyphs {
  readonly check: string;
  readonly radio: string;
  readonly thumb: string;
  readonly track: string;
}

interface ThemePreview {
  readonly name: string;
  readonly glyphs: Glyphs;
  readonly border: string;
  /** ANSI themes inherit the terminal palette, so they have no light variant. */
  readonly ansi: boolean;
  readonly dark: Palette;
  readonly light: Palette;
}

const UNICODE_GLYPHS: Glyphs = { check: "✓", radio: "●", thumb: "●", track: "─" };
const ASCII_GLYPHS: Glyphs = { check: "x", radio: "*", thumb: "*", track: "-" };

/** Approximate truecolor stand-in for the user's ANSI palette. */
const ANSI_PALETTE: Palette = {
  background: "#16181a",
  surface: "#383b40",
  foreground: "#e6e6e6",
  muted: "#a8adb5",
  border: "#5c6370",
  focus: "#61afef",
  primary: "#3b82f6",
  primaryForeground: "#ffffff",
  destructive: "#e06c75",
  success: "#98c379",
  warning: "#e5c07b",
};

const THEMES: readonly ThemePreview[] = [
  {
    name: "catppuccin",
    glyphs: UNICODE_GLYPHS,
    border: "SINGLE",
    ansi: false,
    dark: {
      background: "#1E1E2E",
      surface: "#313244",
      foreground: "#CDD6F4",
      muted: "#9399B2",
      border: "#45475A",
      focus: "#F5C2E7",
      primary: "#89B4FA",
      primaryForeground: "#1E1E2E",
      destructive: "#F38BA8",
      success: "#A6E3A1",
      warning: "#F9E2AF",
    },
    light: {
      background: "#EFF1F5",
      surface: "#CCD0DA",
      foreground: "#4C4F69",
      muted: "#7C7F93",
      border: "#BCC0CC",
      focus: "#EA76CB",
      primary: "#1E66F5",
      primaryForeground: "#FFFFFF",
      destructive: "#D20F39",
      success: "#40A02B",
      warning: "#DF8E1D",
    },
  },
  {
    name: "cobaltDeep",
    glyphs: UNICODE_GLYPHS,
    border: "SINGLE",
    ansi: false,
    dark: {
      background: "#0D1117",
      surface: "#161B22",
      foreground: "#E8E4D9",
      muted: "#A8A296",
      border: "#30363D",
      focus: "#FFC94D",
      primary: "#FFB000",
      primaryForeground: "#0D1117",
      destructive: "#E5484D",
      success: "#3FB950",
      warning: "#D29922",
    },
    light: {
      background: "#F6F8FA",
      surface: "#EAEEF2",
      foreground: "#1F2328",
      muted: "#57606A",
      border: "#D0D7DE",
      focus: "#FFC94D",
      primary: "#B58500",
      primaryForeground: "#FFFFFF",
      destructive: "#E5484D",
      success: "#1A7F37",
      warning: "#9A6700",
    },
  },
  {
    name: "gruvbox",
    glyphs: UNICODE_GLYPHS,
    border: "SINGLE",
    ansi: false,
    dark: {
      background: "#282828",
      surface: "#3C3836",
      foreground: "#EBDBB2",
      muted: "#928374",
      border: "#665C54",
      focus: "#8EC07C",
      primary: "#83A598",
      primaryForeground: "#282828",
      destructive: "#FB4934",
      success: "#B8BB26",
      warning: "#FE8019",
    },
    light: {
      background: "#FBF1C7",
      surface: "#EBDBB2",
      foreground: "#3C3836",
      muted: "#7C6F64",
      border: "#BDAE93",
      focus: "#427B58",
      primary: "#076678",
      primaryForeground: "#FBF1C7",
      destructive: "#9D0006",
      success: "#79740E",
      warning: "#AF3A03",
    },
  },
  {
    name: "rosePine",
    glyphs: UNICODE_GLYPHS,
    border: "SINGLE",
    ansi: false,
    dark: {
      background: "#191724",
      surface: "#26233A",
      foreground: "#E0DEF4",
      muted: "#6E6A86",
      border: "#403D52",
      focus: "#EBBCBA",
      primary: "#9CCFD8",
      primaryForeground: "#191724",
      destructive: "#EB6F92",
      success: "#31748F",
      warning: "#F6C177",
    },
    light: {
      background: "#FAF4ED",
      surface: "#F2E9E1",
      foreground: "#575279",
      muted: "#9893A5",
      border: "#DFDAD9",
      focus: "#D7827E",
      primary: "#31748F",
      primaryForeground: "#FAF4ED",
      destructive: "#B4637A",
      success: "#286983",
      warning: "#EA9D34",
    },
  },
  {
    name: "terminal",
    glyphs: UNICODE_GLYPHS,
    border: "SINGLE",
    ansi: true,
    dark: ANSI_PALETTE,
    light: ANSI_PALETTE,
  },
  {
    name: "ascii",
    glyphs: ASCII_GLYPHS,
    border: "SINGLE (ASCII)",
    ansi: true,
    dark: ANSI_PALETTE,
    light: ANSI_PALETTE,
  },
];

function previewHtml(c: Palette, { check, radio, thumb, track }: Glyphs, on: boolean): string {
  const switchTrack = on ? track + track + thumb : thumb + track + track;
  const toggleColor = on ? c.primary : c.muted;
  return `<div class="tui-preview" style="background:${c.background};color:${c.foreground};border-color:${c.border}">
  <div class="tui-row">
   <span class="tui-chip" style="background:${c.primary};color:${c.primaryForeground};font-weight:700"> Save </span>
   <span class="tui-chip" style="border:1px solid ${c.focus};color:${c.foreground}"> Outline </span>
   <span class="tui-chip" style="background:${c.destructive};color:${c.primaryForeground}"> Delete </span>
   <span class="tui-chip" style="background:${c.success};color:${c.primaryForeground}"> OK </span>
  </div>
  <div class="tui-row">
   <span style="color:${toggleColor}">[${on ? check : " "}]</span><span>Auto-save</span>
   <span style="margin-left:10px;color:${toggleColor}">${switchTrack}</span><span>${on ? "On" : "Off"}</span>
   <span style="margin-left:10px;color:${c.focus}">(${radio})</span><span>Dark</span>
  </div>
  <div class="tui-row" style="background:${c.surface};padding:5px 8px;border:1px solid ${c.border}">
   <span style="color:${c.muted}">Volume</span>
   <span style="color:${c.primary}">${track.repeat(8)}${thumb}</span><span style="color:${c.border}">${track.repeat(6)}</span>
   <span style="color:${c.warning};margin-left:auto">58%</span>
  </div>
 </div>`;
}

/** Lab 13: preview the six built-in `ThemeStore` themes on live recipe mocks. */
export const initLab: LabInitializer = (root, kit) => {
  kit.mount(root, {
    title: "13 / Theme & Recipe studio",
    subtitle: "Live Themes.java palettes",
    tabs: THEMES.map((theme) => theme.name),
    controls: kit.check("lightm", "Light mode", false) + kit.check("chk", "Checkbox / Switch ON", true),
    hint: "Switch across all 6 built-in themes and toggle Light mode to inspect real Tokens.Colors and Glyphs from Themes.java.",
    update: (mode, ctx) => {
      const theme = THEMES[mode];
      if (!theme) return;

      const { ansi, glyphs } = theme;
      ctx.setDisabled("lightm", ansi);
      const light = !ansi && ctx.checked("lightm");
      const colors = light ? theme.light : theme.dark;

      ctx.setVisual(previewHtml(colors, glyphs, ctx.checked("chk")));
      ctx.panel(
        `${theme.name} · ${ansi ? "ANSI" : light ? "LIGHT" : "DARK"}`,
        [
          [
            "background / surface",
            ansi ? "DEFAULT_BG / indexed(8) (approx)" : `${colors.background} / ${colors.surface}`,
          ],
          ["primary / focus", ansi ? "indexed(4) / indexed(12) (approx)" : `${colors.primary} / ${colors.focus}`],
          ["glyphs & border", `check=${glyphs.check} radio=${glyphs.radio} · ${theme.border}`],
          ["Color intent", ansi ? "ANSI indexed 0..15" : "Truecolor RGB"],
        ],
        ansi
          ? "terminal and ascii use ANSI indexed slots (preview swatches are approximate) and BorderStyle.SINGLE so they inherit the user’s terminal palette."
          : "Switching ThemeStore.setActive() or setMode() broadcasts the resolved Tokens snapshot to every mounted Recipe in place.",
      );
    },
  });
};
