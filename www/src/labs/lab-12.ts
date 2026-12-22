import type { LabContext, LabInitializer } from "./types";

interface RovingItem {
  readonly label: string;
  disabled: boolean;
}

/** Indices refer to `items`; `-1` means none. */
interface RovingState {
  readonly items: readonly RovingItem[];
  readonly preferred: number;
  focused: number;
  tabStop: number;
}

interface DialogState {
  depth: number;
  lastEscape: string;
}

type ActionLabels = readonly [a: string, b: string, c: string, d: string];

const MAX_DIALOGS = 3;

const freshRoving = (): RovingState => ({
  items: [
    { label: "Alpha", disabled: false },
    { label: "Beta", disabled: false },
    { label: "Gamma", disabled: true },
    { label: "Delta", disabled: false },
    { label: "Epsilon", disabled: false },
  ],
  focused: 0,
  tabStop: 0,
  preferred: 3,
});

const freshDialogs = (): DialogState => ({ depth: 1, lastEscape: "—" });

const enabledIndices = ({ items }: RovingState): number[] =>
  items.flatMap((item, idx) => (item.disabled ? [] : [idx]));

/** Mirrors `RovingCollection.reconcile()`: active → preferred → retained tab stop → first enabled. */
function reconcile(state: RovingState): void {
  const enabled = enabledIndices(state);
  if (state.focused >= 0 && !enabled.includes(state.focused)) {
    state.focused = enabled.find((idx) => idx > state.focused) ?? enabled.at(-1) ?? -1;
  }
  state.tabStop =
    [state.focused, state.preferred, state.tabStop].find((idx) => enabled.includes(idx)) ?? enabled[0] ?? -1;
}

function moveFocus(state: RovingState, delta: -1 | 1, loop: boolean): void {
  const enabled = enabledIndices(state);
  const current = state.focused >= 0 ? state.focused : state.tabStop;
  const edge = delta < 0 === loop ? enabled.at(-1) : enabled[0];
  state.focused = enabled[enabled.indexOf(current) + delta] ?? edge ?? state.focused;
}

function setActionLabels(ctx: LabContext, [a, b, c, d]: ActionLabels): void {
  const setLabel = (id: string, label: string): void => {
    const button = ctx.query(id);
    if (button) button.textContent = label;
  };
  setLabel("#btnA", a);
  setLabel("#btnB", b);
  setLabel("#btnC", c);
  setLabel("#btnD", d);
}

function setControlHidden(ctx: LabContext, selector: string, hidden: boolean): void {
  const label = ctx.query(selector)?.parentElement;
  if (label) label.hidden = hidden;
}

function rovingItemHtml(state: RovingState, item: RovingItem, idx: number): string {
  const isActive = idx === state.focused;
  const isStop = idx === state.tabStop;
  const isPreferred = idx === state.preferred;
  const cls = item.disabled ? "is-off" : isActive ? "is-active" : isStop ? "is-stop" : "";
  const tag = item.disabled
    ? "disabled"
    : isActive
      ? "focus · tab=0"
      : isStop
        ? isPreferred
          ? "pref · tab=0"
          : "tab=0"
        : isPreferred
          ? "preferred"
          : "tab=-1";
  return `<button type="button" class="roving-item ${cls}" data-ridx="${idx}" tabindex="${isStop ? 0 : -1}" aria-disabled="${item.disabled}"><span>${item.label}</span><span class="tag">${tag}</span></button>`;
}

function drawRoving(ctx: LabContext, state: RovingState, redraw: () => void): void {
  setActionLabels(ctx, ["← Prev", "Next →", state.focused >= 0 ? "Blur group" : "Focus stop", "Reset"]);

  // Replacing the strip drops DOM focus, so remember which item held it.
  const activeElement = document.activeElement;
  const refocusIdx =
    activeElement instanceof HTMLElement && ctx.root.contains(activeElement) ? activeElement.dataset.ridx : undefined;

  reconcile(state);
  const items = state.items.map((item, idx) => rovingItemHtml(state, item, idx)).join("");
  ctx.setVisual(
    `<div class="roving-strip">${items}</div><div class="tiny">Click enabled item to focus · Shift-click or click disabled item to toggle disable.</div>`,
  );

  state.items.forEach((item, idx) => {
    ctx.query<HTMLButtonElement>(`[data-ridx="${idx}"]`)?.addEventListener("click", (event) => {
      if (item.disabled || event.shiftKey) item.disabled = !item.disabled;
      else state.focused = idx;
      redraw();
    });
  });
  if (refocusIdx !== undefined) ctx.query(`[data-ridx="${refocusIdx}"]`)?.focus({ preventScroll: true });

  ctx.panel(
    "Single tab-stop invariant",
    [
      ["Active focus", state.items[state.focused]?.label ?? "blurred (outside group)"],
      ["Tab stop (tab=0)", state.items[state.tabStop]?.label ?? "none"],
      ["Preferred stop", state.items[state.preferred]?.label ?? "none"],
      ["loopFocus", ctx.checked("loopf") ? "true (wraps)" : "false (clamps)"],
    ],
    "When focused, active owns tab=0. Blur the group to watch tab=0 fall back to preferred (Delta); Shift-click any item (or click Gamma) to toggle disabled.",
  );
}

function drawDialogs(ctx: LabContext, { depth, lastEscape }: DialogState): void {
  setActionLabels(ctx, ["+ Push Dialog", "Esc (Close Top)", "Clear Stack", "Reset"]);

  let svg =
    ctx.sBox(14, 14, 332, 172, "line", 0.06) + ctx.sTxt(24, 30, "App.root() · Trigger (focus restore target)", "dim");
  for (let layer = 0; layer < depth; layer++) {
    const x = 24 + layer * 14;
    const y = 42 + layer * 24;
    const z = 1000 + layer * 10;
    const isTop = layer === depth - 1;
    const col = isTop ? "accent" : "blue";
    svg += ctx.sBox(x, y, 312 - layer * 28, 132 - layer * 24, col, isTop ? 0.2 : 0.1);
    svg += ctx.sTxt(x + 10, y + 16, `Layer ${layer} · z=${z}/${z + 1}/${z + 2}`, col);
    if (isTop) svg += ctx.sTxt(x + 10, y + 33, "onKeyPrepend: Tab trapped in Popup", "");
  }
  if (depth === 0) svg += ctx.sTxt(180, 106, "No open dialogs — focus restored", "good", "middle");
  ctx.diagram(svg, 360, 198, "Stacked DialogCoordinator layers");

  ctx.panel(
    depth ? `Topmost z=${1000 + (depth - 1) * 10 + 2}` : "Stack empty",
    [
      ["Open depth", String(depth)],
      ["Escape policy", ctx.checked("allowEsc") ? "cancelable close" : "preventDefault() (vetoed)"],
      ["Last Escape", lastEscape],
      ["Focus target", depth ? `Popup #${depth - 1}` : "restored to Trigger"],
    ],
    "Escape is always consumed by DialogCoordinator (preventDefault + stopPropagation) even when a listener vetoes closing.",
  );
}

/** Lab 12: drive a roving tab stop and a stacked modal dialog coordinator. */
export const initLab: LabInitializer = (root, kit) => {
  let roving = freshRoving();
  let dialogs = freshDialogs();
  let currentTab = 0;

  const mounted = kit.mount(root, {
    title: "12 / Roving & Dialog lab",
    subtitle: "RovingCollection & DialogCoordinator",
    tabs: ["Roving Tab Stop", "Dialog Stack"],
    controls:
      kit.action("btnA", "← Prev") +
      kit.action("btnB", "Next →") +
      kit.action("btnC", "Blur / Disable") +
      kit.action("btnD", "Reset") +
      kit.check("loopf", "loopFocus", true) +
      kit.check("allowEsc", "Allow Escape", true),
    hint: "Blur or disable items in Roving Tab Stop to watch tab=0 fall back to preferred (Delta); switch to Dialog Stack to test Escape/focus-trap stacking.",
    update: (mode, ctx) => {
      currentTab = mode;
      setControlHidden(ctx, "#loopf", mode !== 0);
      setControlHidden(ctx, "#allowEsc", mode !== 1);
      if (mode === 0) drawRoving(ctx, roving, () => ctx.redraw());
      else drawDialogs(ctx, dialogs);
    },
  });

  const isChecked = (id: string): boolean => mounted.query<HTMLInputElement>(`#${id}`)?.checked ?? false;
  const onAction = (id: string, onRoving: () => void, onDialogs: () => void): void => {
    mounted.query<HTMLButtonElement>(`#${id}`)?.addEventListener("click", () => {
      if (currentTab === 0) onRoving();
      else onDialogs();
      mounted.redraw();
    });
  };

  onAction(
    "btnA",
    () => moveFocus(roving, -1, isChecked("loopf")),
    () => {
      dialogs = { depth: Math.min(MAX_DIALOGS, dialogs.depth + 1), lastEscape: "—" };
    },
  );
  onAction(
    "btnB",
    () => moveFocus(roving, 1, isChecked("loopf")),
    () => {
      if (dialogs.depth === 0) return;
      if (isChecked("allowEsc")) {
        dialogs.depth--;
        dialogs.lastEscape = `closed layer ${dialogs.depth}`;
      } else {
        dialogs.lastEscape = "VETOED (still consumed)";
      }
    },
  );
  onAction(
    "btnC",
    () => {
      roving.focused = roving.focused >= 0 ? -1 : roving.tabStop;
    },
    () => {
      dialogs = { depth: 0, lastEscape: "cleared" };
    },
  );
  onAction(
    "btnD",
    () => {
      roving = freshRoving();
    },
    () => {
      dialogs = freshDialogs();
    },
  );
};
