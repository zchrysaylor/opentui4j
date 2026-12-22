import type { LabInitializer } from "./types";

interface RenderableFamily {
  readonly tab: string;
  readonly title: string;
  readonly mock: string;
  readonly kind: string;
  readonly handles: string;
  readonly hooks: string;
  readonly note: string;
}

const FAMILIES: readonly RenderableFamily[] = [
  {
    tab: "Containers",
    title: "BoxRenderable · TextRenderable · ScrollBoxRenderable",
    mock: [
      "╭─ ScrollBox (sticky BOTTOM) ───╮",
      "│ [09:14] connected to peer     │█",
      "│ [09:15] synced 42 records     │░",
      "│ [09:15] ready for input       │░",
      "╰───────────────────────────────╯",
    ].join("\n"),
    kind: "BOX / TEXT",
    handles: "Node (+ internal BoxRenderable content)",
    hooks: "Hooks.SCROLL",
    note: "ScrollBoxRenderable redirects add/remove calls into its shrink(0) content column, supports overlay scrollbars and scrollChildIntoView, and passes wheel events to outer ScrollBoxes at bounds.",
  },
  {
    tab: "Editors",
    title: "InputRenderable · TextareaRenderable",
    mock: [
      "╭─ Textarea (EditBuffer + View) ╮",
      "│ public static void main() {   │",
      "│   var app = App.create(opts); │",
      "│   app.run();▏                 │",
      "╰───────────────────────────────╯",
    ].join("\n"),
    kind: "NodeKind.EDITOR",
    handles: "EditBuffer + EditorView",
    hooks: "Focus + Key + Mouse + Paste",
    note: "EditBufferRenderable + EditorCore share full Emacs keybindings, undo/redo, ANSI-stripped paste, drag selection, and cursor-change callbacks between InputRenderable and TextareaRenderable.",
  },
  {
    tab: "Lists & Table",
    title: "SelectRenderable · TabSelectRenderable · TextTableRenderable · SliderRenderable",
    mock: [
      " Name          │ Status  │  ms  ",
      "───────────────┼─────────┼──────",
      "▶ api-gateway  │ healthy │  14  ",
      "  auth-worker  │ healthy │  22  ",
      "  indexer      │ syncing │ 108  ",
    ].join("\n"),
    kind: "CUSTOM / SLIDER",
    handles: "OptionList (Java) or NodeKind.SLIDER",
    hooks: "Hooks.RENDER_SELF",
    note: "SelectRenderable, TabSelectRenderable, and TextTableRenderable paint directly via Painter with Cells.fit() truncation; SliderRenderable delegates rendering to native.",
  },
  {
    tab: "Code / Diff / MD",
    title: "LineNumberRenderable · CodeRenderable · DiffRenderable · MarkdownRenderable",
    mock: [
      " 1 │ @Test                       ",
      " 2 │ void rendersDiff() {        ",
      " 3 │+  assertTrue(ok);           ",
      " 4 │-  assertFalse(ok);          ",
      " 5 │ }                           ",
    ].join("\n"),
    kind: "BOX / TEXT_VIEW / CUSTOM",
    handles: "TextBuffer, TextView, SyntaxStyle, MarkdownDoc",
    hooks: "RENDER_SELF (LineNumber/Diff)",
    note: "CodeRenderable and MarkdownRenderable close all owned native TextBuffer/TextView/SyntaxStyle/MarkdownDoc handles inside onDestroy().",
  },
  {
    tab: "Surfaces",
    title:
      "ImageRenderable · VideoRenderable · EmbeddedTerminalRenderable · FrameBufferRenderable · AsciiFontRenderable · CustomRenderable",
    mock: [
      "╭─ EmbeddedTerminalRenderable ──╮",
      "│ $ ls -la                      │",
      "│ drwxr-xr-x  opentui4j-sys/    │",
      "│ drwxr-xr-x  opentui4j/        │",
      "╰───────────────────────────────╯",
    ].join("\n"),
    kind: "IMAGE / CUSTOM",
    handles: "ImageResource / EmbeddedTerminal + Buffer",
    hooks: "Hooks.RESIZE / RENDER_SELF",
    note: "EmbeddedTerminalRenderable and FrameBufferRenderable attach an offscreen Buffer via node.setSurface(buffer) and resize it in handleResize(); AsciiFontRenderable and CustomRenderable paint directly via Painter in handlePaint().",
  },
];

/** Lab 10: inspect the cells, native handles, and hooks of each Core renderable family. */
export const initLab: LabInitializer = (root, kit) => {
  kit.mount(root, {
    title: "10 / Renderable anatomy",
    subtitle: "Core renderable families",
    tabs: FAMILIES.map((family) => family.tab),
    controls: kit.check("hooks", "Show registered Hooks & ownership", true),
    hint: "Inspect each Core renderable family to see its rendered cells, NodeKind, native resources, and lifecycle hooks.",
    update: (mode, ctx) => {
      const family = FAMILIES[mode];
      if (!family) return;

      ctx.setVisual(
        `<div class="term-box" tabindex="0" role="region" aria-label="Renderable terminal preview">${ctx.esc(family.mock)}</div>`,
      );
      ctx.panel(
        family.title,
        [
          ["NodeKind", family.kind],
          ["Native handles", family.handles],
          ["Frame hooks", ctx.checked("hooks") ? family.hooks : "hidden"],
          ["Cleanup", "post-order onDestroy()"],
        ],
        family.note,
      );
    },
  });
};
