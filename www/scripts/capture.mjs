/** Videos, key frames and page checks of the site. Run with `--help` for usage. */
import { spawn } from "node:child_process";
import { once } from "node:events";
import { mkdir } from "node:fs/promises";
import { dirname, join, resolve } from "node:path";
import { parseArgs } from "node:util";
import ffmpeg from "@ffmpeg-installer/ffmpeg";
import { advance, launch, openFrozen, openWindow, pool, settled, withSite, WORKERS } from "./browser.mjs";

const USAGE = `Usage: bun run capture <command> [options]

  frames [path]         One PNG contact sheet of evenly spaced frames. For checking your own work.
  record [path]         An MP4 of every frame. For showing someone.
  until <path> <text>   Runs the page until <text> appears and prints how long that took on the page's clock.
  pages [path...]       Screenshots pages in light and dark, wide and narrow, and reports errors, bad links and
                        sideways scrolling. Without paths, checks every page the site links to.

  --out <path>          Where to write (default: a file or folder under out/, which Git ignores)
  --url <url>           Use this running site instead of starting a dev server
  --seconds <n>         How much page time to cover (default 10; for until, the limit, default 120)
  --count <n>           frames: how many (default 12)
  --fps <n>             record: frames per second (default 30)
  --clip <selector>     Show only this element, plus --pad pixels around it (default 24)
  --click <sel@sec>     Click an element at a moment, such as ".dv-hit@12.5". Repeatable.
  --theme <light|dark>  Default dark
  --width, --height     Window size (default 1280 by 900)
  --scale <n>           Device pixels per CSS pixel (default 1)`;

const { values: opt, positionals } = parseArgs({
  allowPositionals: true,
  options: {
    help: { type: "boolean" },
    out: { type: "string" },
    url: { type: "string" },
    seconds: { type: "string" },
    count: { type: "string", default: "12" },
    fps: { type: "string", default: "30" },
    clip: { type: "string" },
    pad: { type: "string", default: "24" },
    click: { type: "string", multiple: true, default: [] },
    theme: { type: "string", default: "dark" },
    width: { type: "string", default: "1280" },
    height: { type: "string", default: "900" },
    scale: { type: "string", default: "1" },
  },
});

const fail = (message) => {
  console.error(message);
  process.exit(1);
};
const positive = (name, fallback) => {
  const n = Number(opt[name] ?? fallback);
  return n > 0 ? n : fail(`--${name} must be a number above 0.`);
};

const [command, ...args] = positionals;
if (opt.help || !command) {
  console.log(USAGE);
  process.exit(opt.help ? 0 : 1);
}
if (opt.theme !== "light" && opt.theme !== "dark") fail("--theme must be light or dark.");

const viewport = { width: positive("width"), height: positive("height") };
const clicks = opt.click.map((click) => {
  const at = click.lastIndexOf("@");
  const seconds = Number(click.slice(at + 1));
  if (at < 1 || !(seconds >= 0)) fail(`--click needs a selector and a time, such as ".dv-hit@12.5". Got "${click}".`);
  return { selector: click.slice(0, at), ms: seconds * 1000 };
});

const clipOf = async (page) => {
  if (!opt.clip) return { x: 0, y: 0, ...viewport };
  // Whatever is on a frozen page is already there, so waiting for it would only delay the bad news.
  const box = await page.locator(opt.clip).first().boundingBox({ timeout: 1000 }).catch(() => null);
  if (!box) throw new Error(`Nothing visible matches --clip "${opt.clip}".`);
  const pad = Number(opt.pad);
  const x = Math.max(0, Math.floor(box.x - pad));
  const y = Math.max(0, Math.floor(box.y - pad));
  return { x, y, width: Math.ceil(box.width + pad * 2), height: Math.ceil(box.height + pad * 2) };
};

/** JPEGs of the page at `count` moments, `stepMs` apart. Each window takes one stretch, after replaying what led up to it. */
async function shoot(browser, url, count, stepMs) {
  const size = Math.ceil(count / WORKERS);
  const stretches = Array.from({ length: Math.ceil(count / size) }, (_, i) => i * size);
  const shots = await pool(stretches, async (first) => {
    const page = await openFrozen(browser, url, opt.theme, { viewport, deviceScaleFactor: positive("scale") });
    const cdp = await page.context().newCDPSession(page);
    const clip = { ...(await clipOf(page)), scale: 1 };
    const taken = [];
    for (let i = 0; i < Math.min(first + size, count); i++) {
      if (i > 0) await advance(page, stepMs, i * stepMs);
      for (const { selector, ms } of clicks)
        if (ms > (i - 1) * stepMs && ms <= i * stepMs) await page.locator(selector).first().dispatchEvent("click", {}, { timeout: 1000 });
      if (i < first) continue;
      const { data } = await cdp.send("Page.captureScreenshot", {
        format: "jpeg",
        quality: 95,
        optimizeForSpeed: true,
        captureBeyondViewport: true,
        clip,
      });
      taken.push(Buffer.from(data, "base64"));
    }
    await page.context().close();
    return taken;
  });
  return shots.flat();
}

async function encode(shots, fps, file) {
  const encoder = spawn(ffmpeg.path, [
    ..."-y -loglevel error -f image2pipe -c:v mjpeg -framerate".split(" "), String(fps), "-i", "-",
    // H.264 needs even dimensions.
    "-vf", "scale=trunc(iw/2)*2:trunc(ih/2)*2",
    ..."-c:v libx264 -preset veryfast -crf 18 -pix_fmt yuv420p -movflags +faststart".split(" "), file,
  ], { stdio: ["pipe", "inherit", "inherit"] });
  const closed = once(encoder, "close");
  // A failed encoder closes its input early; its exit code is the error worth reporting.
  encoder.stdin.on("error", () => {});
  encoder.stdin.end(Buffer.concat(shots));
  const [code] = await closed;
  if (code !== 0) throw new Error(`ffmpeg exited with code ${code}.`);
}

async function contactSheet(browser, shots, stepMs, file) {
  const page = await browser.newPage({ viewport: { width: 1600, height: 100 } });
  const cells = shots.map((shot, i) =>
    `<figure><img src="data:image/jpeg;base64,${shot.toString("base64")}"><figcaption>${((i * stepMs) / 1000).toFixed(2)}s</figcaption></figure>`);
  await page.setContent(`<style>body{margin:8px;display:grid;grid-template-columns:repeat(3,1fr);gap:8px;font:14px monospace}
    figure{margin:0}img{width:100%;display:block}</style>${cells.join("")}`);
  await page.screenshot({ path: file, fullPage: true });
}

/** Every page reachable from the home page by links. */
async function crawl(origin) {
  const found = new Set(["/"]);
  for (let batch = ["/"]; batch.length; ) {
    const pages = await pool(batch, (path) => fetch(origin + path).then((r) => r.text()));
    batch = [];
    for (const [, href] of pages.join("").matchAll(/<a\b[^>]*?\shref="([^"]+)"/g)) {
      const url = new URL(href, origin);
      if (url.origin !== origin || /\.\w+$/.test(url.pathname) && !url.pathname.startsWith("/releases/")) continue;
      if (!found.has(url.pathname)) batch.push(url.pathname);
      found.add(url.pathname);
    }
  }
  return [...found];
}

async function checkPages(browser, origin, paths, folder) {
  const jobs = paths.flatMap((path) =>
    ["light", "dark"].flatMap((theme) => [1440, 390].map((width) => ({ path, theme, width }))));
  await mkdir(folder, { recursive: true });
  const problems = await pool(jobs, async ({ path, theme, width }) => {
    const name = `${path.replace(/^\/|\/$/g, "").replaceAll("/", "_") || "home"}-${theme}-${width}`;
    const found = [];
    // Reduced motion shows each page at rest, so screenshots compare from run to run.
    const context = await openWindow(browser, theme, { viewport: { width, height: 1000 }, reducedMotion: "reduce" });
    const page = await context.newPage();
    page.on("pageerror", (error) => found.push(error.message));
    page.on("console", (message) => message.type() === "error" && found.push(message.text()));
    const response = await page.goto(origin + path);
    if (!response?.ok()) found.push(`answered ${response?.status()}`);
    await settled(page);
    const extra = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);
    if (extra > 0) found.push(`scrolls sideways by ${extra}px`);
    await page.screenshot({ path: join(folder, `${name}.png`), fullPage: true });
    await context.close();
    return found.map((problem) => `${name}: ${problem}`);
  });
  return { shots: jobs.length, problems: problems.flat() };
}

const target = async (fallback) => {
  const file = resolve(opt.out ?? join("out", fallback));
  await mkdir(dirname(file), { recursive: true });
  return file;
};

const began = performance.now();
const took = () => `in ${((performance.now() - began) / 1000).toFixed(1)}s`;
const commands = {
  async frames(browser, origin) {
    const count = Math.round(positive("count"));
    const stepMs = (positive("seconds", 10) * 1000) / Math.max(1, count - 1);
    const file = await target("frames.png");
    const shots = await shoot(browser, new URL(args[0] ?? "/", origin).href, count, stepMs);
    await contactSheet(browser, shots, stepMs, file);
    console.log(`${file}: ${count} frames ${took()}`);
  },
  async record(browser, origin) {
    const fps = positive("fps");
    const seconds = positive("seconds", 10);
    const file = await target("recording.mp4");
    const count = Math.max(1, Math.round(seconds * fps));
    await encode(await shoot(browser, new URL(args[0] ?? "/", origin).href, count, 1000 / fps), fps, file);
    console.log(`${file}: ${seconds}s of video, ${count} frames ${took()}`);
  },
  async until(browser, origin) {
    const [path, text] = args;
    if (!path || !text) throw new Error("until needs a path and the text to wait for.");
    const limit = positive("seconds", 120) * 1000;
    const step = 250;
    const page = await openFrozen(browser, new URL(path, origin).href, opt.theme, { viewport });
    let now = 0;
    while (!(await page.evaluate((text) => document.body.innerText.includes(text), text))) {
      if (now >= limit) throw new Error(`"${text}" did not appear within ${limit / 1000}s of page time.`);
      await advance(page, step, (now += step));
    }
    console.log(`"${text}" appeared after ${now / 1000}s of page time, found ${took()}`);
  },
  async pages(browser, origin) {
    const folder = await target("pages");
    const { shots, problems } = await checkPages(browser, origin, args.length ? args : await crawl(origin), folder);
    for (const problem of problems) console.log(problem);
    console.log(`${folder}: ${shots} screenshots, ${problems.length} problems ${took()}`);
    if (problems.length) process.exitCode = 1;
  },
};

if (!Object.hasOwn(commands, command)) fail(`Unknown command "${command}".\n\n${USAGE}`);
const launching = launch();
try {
  await withSite(opt.url, async (origin) => commands[command](await launching, origin));
} catch (error) {
  console.error(error.message);
  process.exitCode = 1;
} finally {
  await launching.then((browser) => browser.close(), () => {});
}
