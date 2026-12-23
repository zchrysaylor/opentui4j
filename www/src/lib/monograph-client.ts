const THEME_KEY = "opentui4j.guide.theme";
const WIDE_VIEWPORT = 1264;
const GRAIN_SEED = 764848;
const GRAIN_SIZE = 256;

type Theme = "light" | "night";

/** Mulberry32 generator returning floats in `[0, 1)`. */
function createRng(seed: number): () => number {
  let state = seed;
  return () => {
    state = ((state | 0) + 1831565813) | 0;
    let n = Math.imul(state ^ (state >>> 15), 1 | state);
    n ^= n + Math.imul(n ^ (n >>> 7), 61 | n);
    return ((n ^ (n >>> 14)) >>> 0) / 4294967296;
  };
}

function paintTile(fill: (data: Uint8ClampedArray, random: () => number) => void): string | null {
  const canvas = document.createElement("canvas");
  canvas.width = canvas.height = GRAIN_SIZE;
  const context = canvas.getContext("2d");
  if (!context) return null;
  const image = context.createImageData(GRAIN_SIZE, GRAIN_SIZE);
  fill(image.data, createRng(GRAIN_SEED));
  context.putImageData(image, 0, 0);
  return `url(${canvas.toDataURL("image/png")})`;
}

export function applyPaperTextures(): void {
  const grain = paintTile((data, random) => {
    for (let i = 0; i < data.length; i += 4) {
      data[i] = data[i + 1] = data[i + 2] = Math.floor(random() * 255);
      data[i + 3] = Math.floor(random() * 140 + 60);
    }
  });
  const cotton = paintTile((data, random) => {
    for (let i = 0; i < data.length; i += 4) {
      if (random() >= 0.4) continue;
      data[i] = data[i + 1] = data[i + 2] = Math.floor(random() * 180);
      data[i + 3] = Math.floor(random() * 120 + 60);
    }
  });
  const { style } = document.documentElement;
  if (grain) style.setProperty("--grain", grain);
  if (cotton) style.setProperty("--cotton", cotton);
}

/** Tag the drop cap, margin notes, and refs, and anchor each note to its place in the text flow. */
function prepareArticle(article: HTMLElement): void {
  const heading = article.querySelector("h2");
  const opening = heading ? heading.nextElementSibling : article.firstElementChild;
  if (opening?.tagName === "P" && /^[A-Za-z]/.test(opening.innerHTML.trimStart())) {
    opening.classList.add("drop");
  }
  for (const callout of article.querySelectorAll("aside.callout")) {
    callout.classList.add("m-note");
    const anchor = document.createElement("span");
    anchor.className = "m-anchor";
    anchor.setAttribute("aria-hidden", "true");
    callout.before(anchor);
  }
  article.querySelector(".refs")?.classList.add("m-refs");
}

/** Position margin notes beside their anchors on wide viewports, or return them to the text flow. */
function layoutMarginalia(article: HTMLElement): void {
  const rule = article.querySelector<HTMLElement>(".folio-rule");
  if (!rule) return;
  const notes = [...article.querySelectorAll<HTMLElement>(".m-note")];
  const refs = article.querySelector<HTMLElement>(".m-refs");
  rule.style.marginTop = "";

  if (window.innerWidth < WIDE_VIEWPORT) {
    article.classList.remove("has-margin");
    for (const note of notes) note.style.top = "";
    if (refs) refs.style.top = "";
    return;
  }

  article.classList.add("has-margin");
  let cursor = 6;
  if (refs) {
    refs.style.top = `${cursor}px`;
    cursor += (refs.offsetHeight || 60) + 22;
  }

  const placed = notes.map((note) => {
    const anchor = note.previousElementSibling;
    const anchorTop = anchor instanceof HTMLElement ? anchor.offsetTop : 0;
    const top = Math.max(anchorTop, cursor);
    const height = Math.ceil(note.getBoundingClientRect().height) || 80;
    cursor = top + height + 18;
    return { note, top, height };
  });

  const flowBottom = rule.offsetTop;
  const last = placed.at(-1);
  if (last) {
    // Gently tuck up by at most 28px if the final note barely clips the folio rule;
    // never hoist notes far above their anchored passage onto unrelated sections.
    const overflow = last.top + last.height - Math.max(flowBottom - 12, 260);
    if (overflow > 0 && overflow <= 28) {
      const previous = placed.at(-2);
      const minTop = previous
        ? previous.top + previous.height + 18
        : (refs ? refs.offsetHeight || 60 : 0) + 28;
      last.top = Math.max(minTop, last.top - overflow);
    }
  }

  let maxBottom = 6 + (refs?.offsetHeight ?? 0);
  for (const { note, top, height } of placed) {
    note.style.top = `${Math.floor(top)}px`;
    maxBottom = Math.max(maxBottom, top + height);
  }
  if (maxBottom + 18 > flowBottom) {
    const baseMargin = Number.parseFloat(getComputedStyle(rule).marginTop) || 0;
    rule.style.marginTop = `${Math.ceil(baseMargin + maxBottom + 18 - flowBottom)}px`;
  }
}

function initArticle(): void {
  const article = document.querySelector<HTMLElement>("#reader article");
  if (!article) return;
  const layout = (): void => layoutMarginalia(article);
  prepareArticle(article);
  layout();
  void document.fonts.ready.then(layout);

  let resizeTimer: number | undefined;
  const scheduleLayout = (): void => {
    window.clearTimeout(resizeTimer);
    resizeTimer = window.setTimeout(layout, 60);
  };
  window.addEventListener("resize", scheduleLayout);

  // Classic (non-overlay) scrollbars can narrow <article> without firing window resize.
  let lastWidth = article.clientWidth;
  if (typeof ResizeObserver === "function") {
    new ResizeObserver(() => {
      if (article.clientWidth === lastWidth) return;
      lastWidth = article.clientWidth;
      scheduleLayout();
    }).observe(article);
  }
}

function currentTheme(): Theme {
  return document.documentElement.dataset.theme === "night" ? "night" : "light";
}

function readStoredTheme(): Theme | null {
  try {
    const stored: unknown = JSON.parse(localStorage.getItem(THEME_KEY) ?? "null");
    if (stored === null) return null;
    return stored === "night" || stored === "dark" ? "night" : "light";
  } catch {
    return null; // Storage is blocked or holds a foreign value.
  }
}

/** Apply a theme; CSS swaps the sun and moon icons from `data-theme`. */
function applyTheme(theme: Theme): void {
  document.documentElement.dataset.theme = theme;
  const label = theme === "night" ? "Switch to light grey edition" : "Switch to dark grey edition";
  for (const button of document.querySelectorAll("#theme, #themeSmall")) {
    button.setAttribute("aria-label", label);
  }
}

function swapTheme(): void {
  const root = document.documentElement;
  const theme = currentTheme() === "night" ? "light" : "night";
  root.toggleAttribute("data-theme-swap", true);
  applyTheme(theme);
  void root.offsetHeight; // Commit the new colors while transitions are off.
  root.toggleAttribute("data-theme-swap", false);
  try {
    localStorage.setItem(THEME_KEY, JSON.stringify(theme));
  } catch {
    // Storage is blocked; the choice lasts for this page only.
  }
}

/** Crossfade the whole page as one image; without view transitions, switch instantly. */
function toggleTheme(): void {
  if (!document.startViewTransition) {
    swapTheme();
    return;
  }
  document.startViewTransition(swapTheme);
}

export function initTheme(): void {
  applyTheme(currentTheme());
  for (const button of document.querySelectorAll("#theme, #themeSmall")) {
    button.addEventListener("click", toggleTheme);
  }
  window.addEventListener("pageshow", (event) => {
    if (!event.persisted) return;
    applyTheme(readStoredTheme() ?? currentTheme());
  });
}

function initNavigation(): void {
  const { prevHref, nextHref } = document.querySelector<HTMLElement>("main")?.dataset ?? {};
  const visit = (href: string | undefined): void => {
    if (href) window.location.assign(href);
  };

  document.querySelector("#back")?.addEventListener("click", () => visit(prevHref));
  document.querySelector("#forward")?.addEventListener("click", () => visit(nextHref));

  const chooser = document.querySelector<HTMLSelectElement>("#chooser");
  chooser?.addEventListener("change", () => visit(chooser.value));

  document.addEventListener("keydown", (event) => {
    if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;
    if (event.target instanceof Element && event.target.closest("input,select,textarea,button")) return;
    if (event.key === "ArrowLeft") visit(prevHref);
    else if (event.key === "ArrowRight") visit(nextHref);
  });

  // A page restored from the back/forward cache keeps its old theme and chooser value.
  window.addEventListener("pageshow", (event) => {
    if (!event.persisted) return;
    applyTheme(readStoredTheme() ?? currentTheme());
    for (const option of chooser?.options ?? []) option.selected = option.defaultSelected;
  });
}

/** Start the monograph chrome: paper textures, theme toggle, navigation, and margin notes. */
export function initMonograph(): void {
  applyPaperTextures();
  initTheme();
  initNavigation();
  initArticle();
}
