import { esc } from "../lib/escape-html";
import { createSketchHelpers } from "./sketch";
import type { LabContext, LabKit, LabMountConfig, MetricRow, MountedLab } from "./types";

/**
 * Create the control-markup builders and mounting API handed to a lab initializer.
 *
 * @returns Shared `LabKit` control builders and `mount` entrypoint.
 */
export function createLabKit(): LabKit {
  return { range, check, action, mount };
}

function range(id: string, label: string, min: number, max: number, value: number, unit = ""): string {
  const safeId = esc(id);
  return `<label>${esc(label)}<output id="${safeId}Out" aria-hidden="true"></output><input type="range" id="${safeId}" aria-label="${esc(label)}" min="${min}" max="${max}" value="${value}" step="1" data-unit="${esc(unit)}"></label>`;
}

function check(id: string, label: string, on = false): string {
  return `<label class="check"><input type="checkbox" id="${esc(id)}" ${on ? "checked" : ""}>${esc(label)}</label>`;
}

function action(id: string, label: string): string {
  return `<button type="button" class="action" id="${esc(id)}">${esc(label)}</button>`;
}

function metrics(rows: readonly MetricRow[]): string {
  return `<dl class="metrics">${rows.map(([key, value]) => `<div><dt>${esc(key)}</dt><dd>${esc(value)}</dd></div>`).join("")}</dl>`;
}

function mount(root: HTMLElement, config: LabMountConfig): MountedLab {
  const titleId = `labTitle-${esc(root.dataset.lab ?? "00")}`;
  const deck = config.tabs.length
    ? `<div class="deck" role="group" aria-label="Lab modes">${config.tabs.map((tab) => `<button type="button">${esc(tab)}</button>`).join("")}</div>`
    : "";
  root.innerHTML = `<figure class="figure" aria-labelledby="${titleId}"><div class="frameHead"><span id="${titleId}">${esc(config.title)}</span><span>${esc(config.subtitle)}</span></div>
 ${deck}
 <div class="stage"><div class="visual"></div><div class="read"></div></div>
 <div class="ctrl">${config.controls}</div><figcaption class="note"><b>Explore</b> &nbsp;${esc(config.hint)}</figcaption></figure>`;

  const figure = requireElement(root, "figure.figure");
  const visual = requireElement(root, ".visual");
  const read = requireElement(root, ".read");
  const tabs = root.querySelectorAll<HTMLButtonElement>(".deck button");
  let mode = 0;

  const query = <T extends Element = HTMLElement>(selector: string): T | null => root.querySelector<T>(selector);

  const draw = (scrubbing: boolean): void => {
    tabs.forEach((tab, index) => tab.setAttribute("aria-pressed", String(mode === index)));
    syncOutputs(root);
    config.update(mode, createContext(root, visual, read, query, () => draw(false), scrubbing));
  };

  tabs.forEach((tab, index) => {
    tab.addEventListener("click", () => {
      mode = index;
      draw(false);
    });
  });
  // Attach to the rendered <figure> so replacing root.innerHTML on a retry discards old listeners.
  figure.addEventListener("input", ({ target }) => {
    draw(target instanceof HTMLInputElement && target.type === "range");
  });
  draw(false);

  return { redraw: () => draw(false), query };
}

function createContext(
  root: HTMLElement,
  visual: HTMLElement,
  read: HTMLElement,
  query: LabContext["query"],
  redraw: () => void,
  scrubbing: boolean,
): LabContext {
  return {
    ...createSketchHelpers(),
    root,
    query,
    redraw,
    num: (id) => Number(inputById(root, id).value),
    checked: (id) => inputById(root, id).checked,
    setDisabled(id, disabled) {
      inputById(root, id).disabled = disabled;
    },
    setVisual(html) {
      visual.innerHTML = html;
    },
    diagram(content, w = 360, h = 215, alt = "Architecture diagram") {
      visual.innerHTML = `<svg class="${scrubbing ? "ot-no-anim" : ""}" role="img" aria-label="${esc(alt)}" viewBox="0 0 ${w} ${h}">${content}</svg>`;
    },
    panel(title, rows, copy, statusCls = "") {
      const heading = statusCls ? `<span class="${statusCls}">${esc(title)}</span>` : esc(title);
      read.innerHTML = `<div class="read-title" aria-live="polite" aria-atomic="true">${heading}</div>${metrics(rows)}<p>${esc(copy)}</p>`;
    },
  };
}

function syncOutputs(root: HTMLElement): void {
  root.querySelectorAll<HTMLInputElement>(".ctrl input[type=range]").forEach((input) => {
    requireElement(root, `#${input.id}Out`).textContent = input.value + (input.dataset.unit ?? "");
  });
}

function requireElement(root: HTMLElement, selector: string): HTMLElement {
  const element = root.querySelector(selector);
  if (element instanceof HTMLElement) return element;
  throw new Error(`Lab plate is missing "${selector}"`);
}

function inputById(root: HTMLElement, id: string): HTMLInputElement {
  const element = requireElement(root, `#${id}`);
  if (element instanceof HTMLInputElement) return element;
  throw new Error(`Lab control "#${id}" is not an <input>`);
}
