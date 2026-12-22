import type { LabInitializer } from "./types";

const MAX_BATCH = 8;

/** Lab 11: explore split-footer geometry and batched scrollback commits. */
export const initLab: LabInitializer = (root, kit) => {
  let queued = 0;
  let committed = 0;

  const mounted = kit.mount(root, {
    title: "11 / Split-footer layout",
    subtitle: "Main-screen scrollback + pinned footer",
    tabs: [],
    controls:
      kit.range("termh", "Terminal rows", 14, 30, 24, " rows") +
      kit.range("footh", "Footer height", 0, 10, 5, " rows") +
      kit.range("seed", "Seeded history", 0, 14, 6, " rows") +
      kit.action("addsb", "+ Queue 2") +
      kit.action("flushsb", "Flush frame") +
      kit.action("clrsb", "Clear"),
    hint: "Adjust terminal rows, footer height, and history—or queue and flush snapshots—to inspect pinnedRenderOffset and batch commits.",
    update: (_mode, ctx) => {
      const history = ctx.num("seed") + committed;
      const termRows = ctx.num("termh");
      const footerRows = Math.min(ctx.num("footh"), termRows);
      const offset = termRows - footerRows;
      const visibleHistory = Math.min(offset, history);
      const scrolledOff = Math.max(0, history - offset);
      const rowH = 172 / termRows;

      let svg = ctx.sBox(24, 14, 312, 172, "line", 0.05);
      if (visibleHistory > 0) {
        const historyPx = visibleHistory * rowH;
        svg += ctx.sBox(24, 14, 312, historyPx, "green", 0.18, 0);
        if (historyPx >= 13) {
          const overflow = scrolledOff ? `, +${scrolledOff} TTY` : "";
          svg += ctx.sTxt(34, 14 + historyPx / 2 + 4, `Scrollback (${visibleHistory} vis${overflow})`, "good");
        }
      }
      const gap = offset - visibleHistory;
      if (gap * rowH >= 14) {
        const gapY = 14 + (visibleHistory + gap / 2) * rowH + 4;
        svg += ctx.sTxt(180, gapY, `unused main screen (${gap} rows)`, "dim", "middle");
      }
      const footerY = 14 + offset * rowH;
      if (footerRows > 0) {
        const footerPx = footerRows * rowH;
        svg += ctx.sBox(24, footerY, 312, footerPx, "accent", 0.22, 0);
        svg += ctx.sLine(24, footerY, 336, footerY, "accent", "", 1.6);
        if (footerPx >= 13) {
          const labelY = 14 + (offset + footerRows / 2) * rowH + 4;
          svg += ctx.sTxt(34, labelY, `Pinned Footer (${footerRows} rows @ y=${offset})`, "accent");
        }
      }
      svg += ctx.sTxt(18, footerY + 3, String(offset), "accent", "end");
      ctx.diagram(svg, 360, 198, "Split-footer terminal geometry");

      ctx.panel(
        footerRows === 0 ? "Left split mode" : "Split active",
        [
          ["alternateScreen", "false (main screen)"],
          ["splitHeight", `${footerRows} rows`],
          ["pinnedRenderOffset", `row ${offset}`],
          ["Queued / committed", `${queued} queued (max ${MAX_BATCH}/frame) · ${committed} flushed`],
          ["Cell budget", "writeLimit / 24 B"],
        ],
        `renderSplit() commits up to ${MAX_BATCH} queued snapshots above row ${offset} and repaints the live footer in one flicker-free write.`,
      );
    },
  });

  const onAction = (id: string, run: () => void): void => {
    mounted.query<HTMLButtonElement>(`#${id}`)?.addEventListener("click", () => {
      run();
      mounted.redraw();
    });
  };
  onAction("addsb", () => {
    queued += 2;
  });
  onAction("flushsb", () => {
    const batch = Math.min(queued, MAX_BATCH);
    queued -= batch;
    committed += batch;
  });
  onAction("clrsb", () => {
    queued = 0;
    committed = 0;
  });
};
