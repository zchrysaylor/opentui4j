/** Fast building blocks for looking at the site in a real browser. `capture.mjs` is the command line; import these for custom checks. */
import { spawn } from "node:child_process";
import { createServer } from "node:net";
import { availableParallelism } from "node:os";
import { fileURLToPath } from "node:url";
import { chromium } from "playwright-core";

const WWW = fileURLToPath(new URL("..", import.meta.url));
const EPOCH = Date.UTC(2026, 0, 1);

/** How many pages to work on at once. Open them all in one browser: starting several is slower. */
export const WORKERS = Math.min(8, availableParallelism());

/** Uses installed Chrome, else a browser from `bunx playwright-core install chromium-headless-shell`. */
export const launch = () => chromium.launch({ channel: "chrome" }).catch(() => chromium.launch());

const freePort = () =>
  new Promise((resolve, reject) => {
    const probe = createServer().once("error", reject);
    probe.listen(0, "127.0.0.1", () => {
      const { port } = probe.address();
      probe.close(() => resolve(port));
    });
  });

/** Runs `use(origin)` against `url`, or against a dev server that lives only as long as the call. */
export async function withSite(url, use) {
  if (url) return use(new URL(url).origin);
  const port = await freePort();
  const origin = `http://localhost:${port}`;
  let log = "";
  const server = spawn("node_modules/.bin/astro", ["dev", "--port", String(port)], { cwd: WWW });
  for (const stream of [server.stdout, server.stderr]) stream.on("data", (chunk) => (log += chunk));
  const stop = () => server.kill();
  process.once("exit", stop);
  try {
    const deadline = Date.now() + 30_000;
    // Ready means it answers, which is usually under a second. Never sleep a fixed time instead.
    while (!(await fetch(origin).then((r) => r.ok, () => false))) {
      if (server.exitCode !== null || Date.now() > deadline) throw new Error(`The dev server did not start:\n${log}`);
      await new Promise((r) => setTimeout(r, 50));
    }
    return await use(origin);
  } finally {
    process.off("exit", stop);
    stop();
  }
}

/** Maps `items` through `work`, at most `limit` at a time, keeping their order. */
export async function pool(items, work, limit = WORKERS) {
  const results = [];
  let next = 0;
  const worker = async () => {
    while (next < items.length) {
      const i = next++;
      results[i] = await work(items[i], i);
    }
  };
  await Promise.all(Array.from({ length: Math.min(limit, items.length) }, worker));
  return results;
}

/** A window of its own whose visitor has picked `theme`, "light" or "dark". */
export async function openWindow(browser, theme, options = {}) {
  const context = await browser.newContext({ colorScheme: theme, ...options });
  await context.addInitScript((picked) => {
    try {
      localStorage.setItem("opentui4j.guide.theme", JSON.stringify(picked));
    } catch {
      // Storage is blocked: the page shows its default.
    }
  }, theme === "light" ? "light" : "night");
  return context;
}

/** Resolves once fonts are in and painted. */
export const settled = (page) =>
  page.evaluate(async () => {
    await document.fonts.ready;
    await new Promise((r) => requestAnimationFrame(() => requestAnimationFrame(r)));
  });

/**
 * Opens `url` with time standing still; only `advance` moves it. Seconds of animation then take milliseconds to
 * reach, and every run sees the same frames. It says nothing about dropped frames: measure those in real time.
 */
export async function openFrozen(browser, url, theme, options) {
  // Frozen pages must not share a window: Playwright keeps one clock per window.
  const page = await (await openWindow(browser, theme, options)).newPage();
  await page.clock.install({ time: EPOCH });
  // The clock ticks until it is paused, and can only be paused ahead of where it has got to. An hour is always ahead.
  await page.clock.pauseAt(EPOCH + 3_600_000);
  await page.goto(url);
  await page.evaluate(() => document.fonts.ready.then(() => {}));
  await poseAnimations(page, 0);
  return page;
}

/** Moves a frozen page forward by `ms`; `now` is the time since it opened, after the move. */
export async function advance(page, ms, now) {
  await page.clock.runFor(ms);
  await poseAnimations(page, now);
}

/** The fake clock drives scripts but not CSS or Web Animations, so those are paused and posed by hand. */
const poseAnimations = (page, now) =>
  page.evaluate((now) => {
    const started = (window.captureStarted ??= new WeakMap());
    for (const animation of document.getAnimations()) {
      if (!started.has(animation)) {
        // One the page paused is one the page poses itself.
        if (animation.playState !== "running") continue;
        started.set(animation, now);
        animation.pause();
      }
      const time = now - started.get(animation);
      if (time >= animation.effect.getComputedTiming().endTime) animation.finish();
      else animation.currentTime = time;
    }
  }, now);
