/** One hop, by way of Maven: XML, the internet, a broken ~/.m2, and the internet again. */
import { esc } from "../escape-html";
import {
  dim,
  err,
  gone,
  note,
  reveal,
  ROWS,
  screen,
  slammed,
  str,
  track,
  visible,
  warn,
} from "./terminal";

const TICK_MS = 50;

const POM = `<dependency>
  <groupId>com.enterprise.hopper</groupId>
  <artifactId>hopper-starter-parent-bom-parent</artifactId>
  <version>1.0-FINAL-SNAPSHOT</version>`;
const POM_JOKE = "  <scope>provided</scope> <!-- by whom? -->";
const POM_END = "</dependency>";

/** A joke's time in the air, in ticks: it floats while the stream crawls, slams, and everything holds still. */
const AIRBORNE = 19;
const HIT_STOP = 6;

/** The most characters to stream while a joke is up. */
const CRAWL = 58;
/** How much of the crawl is over after a share of the airtime (both 0..1): it brakes, then inches along. */
const crawl = (t: number): number => 0.6 * t + 0.4 * (1 - (1 - t) ** 6);
/** A build pausing for at least this many ticks pauses in slow motion as well. */
const PAUSE = 10;

/** Dims markup, including a tag that is still being typed. */
const xml = (source: string): string[] =>
  source.split("\n").map((line) =>
    line
      .split(/(<!--.*|<[^>]*>?)/)
      .map((part) => (part.startsWith("<") ? dim(esc(part)) : esc(part)))
      .join(""),
  );

interface Entry {
  readonly html: string;
  readonly hold: number;
  /** Maven's transient transfer line, given how far through the hold we are (0..1). */
  readonly progress?: (t: number) => string;
  /** Lifts off the page in slow motion instead of scrolling by unnoticed. */
  readonly joke?: true;
}

const LEVELS = {
  INFO: note,
  WARNING: warn,
  ERROR: err,
};
const tag = (level: keyof typeof LEVELS): string => `[${LEVELS[level](level)}]`;
const info = (html: string): string => `${tag("INFO")} ${html}`;
const RULE = info(dim("-".repeat(58)));

function script(): Entry[] {
  const entries: Entry[] = [];
  const raw = (html: string, hold = 1, progress?: Entry["progress"]): void => {
    entries.push({ html, hold, ...(progress && { progress }) });
  };
  const log = (level: keyof typeof LEVELS, message: string, hold = 2): void =>
    raw(`${tag(level)} ${esc(message)}`, hold);
  const joke = (html: string): void => {
    entries.push({ html, hold: 0, joke: true });
  };
  const quip = (level: keyof typeof LEVELS, message: string): void =>
    joke(`${tag(level)} ${esc(message)}`);
  const goal = (plugin: string, module: string, hold = 1): void =>
    raw(info(`--- ${str(plugin)} @ ${note(module)} ---`), hold);
  // Both lines land in one tick: the flood is the joke, not any one file.
  const fetch = (file: string, size: string, speed: string): void => {
    raw(dim(`Downloading from central: .../maven2/${file}`), 0);
    raw(
      dim(`Downloaded from central: .../maven2/${file} (${size} at ${speed})`),
      1,
    );
  };

  xml(POM_JOKE).forEach(joke);
  for (const line of xml(POM_END)) raw(line, 6);
  raw("$ mvn clean install -DskipTests", 5);
  log("INFO", "Scanning for projects...", 3);
  log("WARNING", "'build.plugins.plugin.version' for clean is missing.", 3);
  log(
    "WARNING",
    "It is highly recommended to fix these problems because they",
    1,
  );
  log("WARNING", "threaten the stability of your build.", 14);
  log("INFO", "Reactor Build Order:", 1);
  for (const module of [
    "hopper-parent",
    "hopper-parent-parent",
    "hopper-api",
    "hopper-api-impl",
    "hopper-commons-common",
    "hopper-app",
  ])
    log("INFO", `  ${module}`, 1);
  log("INFO", "", 3);

  goal("clean:3.5.0:clean (default-clean)", "hopper-parent", 2);
  quip("INFO", "Downloading 69 artifacts in order to delete a folder");
  fetch("maven-clean-plugin-3.5.0.pom", "5.8 kB", "112 B/s");
  fetch("maven-plugins-44.pom", "9.4 kB", "98 B/s");
  fetch("maven-parent-44.pom", "52 kB", "1.1 kB/s");
  fetch("apache-34.pom", "24 kB", "804 B/s");
  fetch("plexus-utils-4.0.2.jar", "193 kB", "2.0 kB/s");
  fetch("plexus-utils-1.1.jar", "169 kB", "1.9 kB/s");
  fetch("maven-shared-utils-3.4.2.jar", "151 kB", "1.7 kB/s");
  fetch("maven-shared-utils-0.1.jar", "155 kB", "1.6 kB/s");
  fetch("commons-io-2.18.0.jar", "538 kB", "4.4 kB/s");
  fetch("commons-io-20030203.000550.jar", "63 kB", "512 B/s");
  fetch("jsr305-3.0.2.jar", "20 kB", "209 B/s");
  fetch("junit-3.8.1.jar", "121 kB", "1.3 kB/s");
  fetch("commons-logging-99-empty.jar", "0 B", "0 B/s");
  log("INFO", "Deleting target (it did not exist)");

  goal("enforcer:3.6.2:enforce (ban-fun)", "hopper-api-impl", 2);
  log("ERROR", "Failed to execute goal on project hopper-api-impl:", 2);
  log("ERROR", "Could not find artifact hopper-api:jar:1.0-FINAL-SNAPSHOT", 2);
  log("ERROR", "in nexus (http://nexus.corp.internal:8081) -> [Help 1]", 10);
  quip("ERROR", "[Help 1] Have you tried turning ~/.m2 off and on again?");

  // The only fix anyone has ever known.
  const fix = "$ rm -rf ~/.m2/repository && mvn clean install -U";
  raw(fix, 14);
  log("INFO", "Scanning for projects...", 2);
  log("INFO", "Downloading everything again, but with fervour");
  const again: readonly (readonly [string, string, string])[] = [
    ["maven-clean-plugin-3.5.0.pom", "5.8 kB", "61 B/s"],
    ["plexus-utils-4.0.2.jar", "193 kB", "1.2 kB/s"],
    ["plexus-utils-1.1.jar", "169 kB", "1.1 kB/s"],
    ["guava-33.5.0-jre.jar", "3.0 MB", "44 kB/s"],
    ["guava-r03.jar", "935 kB", "31 kB/s"],
    ["commons-lang-2.6.jar", "284 kB", "9.7 kB/s"],
    ["xercesImpl-2.12.2.jar", "1.4 MB", "38 kB/s"],
    ["xml-apis-1.4.01.jar", "221 kB", "8.0 kB/s"],
  ];
  for (const args of again) fetch(...args);
  const total = 1.3;
  raw(
    dim("Downloading from central: .../maven2/the-internet-1.0.pom"),
    26,
    (t) => {
      // Sprints, then crawls.
      const done = total * Math.min(0.999, 1 - (1 - t) ** 3);
      return `Progress (1): ${done.toFixed(2)}/${total.toFixed(1)} GB`;
    },
  );
  raw(
    dim(
      "Downloaded from central: .../the-internet-1.0.pom (1.3 GB at 54 kB/s)",
    ),
    5,
  );

  goal("resources:3.4.0:resources (default-resources)", "hopper-api-impl");
  log(
    "WARNING",
    "Using platform encoding (Cp1252 actually) to copy resources,",
    1,
  );
  log("WARNING", "i.e. build is platform dependent!", 8);
  goal("compiler:3.14.1:compile (default-compile)", "hopper-api-impl");
  quip("INFO", "Compiling 1 source file with 420 annotation processors");
  goal("surefire:3.5.4:test (default-test)", "hopper-api-impl");
  log("INFO", "Tests are skipped.", 12);
  goal("shade:3.6.1:shade (default)", "hopper-app");
  log("WARNING", "module-info.class overlaps in 212 jars. Picking one.");
  log("WARNING", "maven-shade-plugin has detected that some files are", 1);
  log("WARNING", "present in two or more JARs. When this happens, only one", 1);
  log("WARNING", "single version of the file is copied to the uber jar.", 1);
  log(
    "WARNING",
    "Usually this is not harmful and you can skip these warnings.",
    6,
  );
  log("INFO", "Replacing hopper.jar (4 kB) with hopper-fat.jar (412 MB)");
  goal("hopper:1.0-FINAL-SNAPSHOT:hop (default-hop)", "hopper-app", 1);
  return entries;
}

/** A line in the air, over the frames from `at` until `at + (airMs + stopMs) / tickMs`. */
export interface Joke {
  readonly html: string;
  /** The frame it lifts off in. */
  readonly at: number;
  /** The terminal rows it leaves and lands in; the stream crawls on underneath. */
  readonly from: number;
  readonly to: number;
  readonly airMs: number;
  readonly stopMs: number;
}

/** HTML frames shown one per tick. */
export interface MavenRun {
  readonly tickMs: number;
  /** Ends on the finished build. */
  readonly build: readonly string[];
  /** In order, and never overlapping. */
  readonly jokes: readonly Joke[];
  /** Someone types `clear`; ends on an empty screen. */
  readonly clear: readonly string[];
}

/** One build that hops the block between two columns, and the tidying up afterwards. */
export function maven(from: number, to: number): MavenRun {
  let frames: string[] = [];
  const before = track(from);
  const after = track(to);
  const hold = (frame: string, count: number): void => {
    for (let i = 0; i < count; i++) frames.push(frame);
  };

  hold(screen([], before), 3);
  const typed = `${POM}\n${POM_JOKE}`;
  for (let n = 12; n < typed.length; n += 12) {
    const lines = xml(typed.slice(0, n));
    lines.push(`${lines.pop() ?? ""}█`);
    frames.push(screen(lines, before));
  }

  const history = xml(POM);
  const entries = script();
  const jokes: Joke[] = [];

  /** Floats a joke over the crawling stream, and returns how many of the lines after it were finished. */
  const float = (html: string, following: readonly Entry[]): number => {
    const shown = (budget: number): string[] => {
      const lines: string[] = [];
      for (const entry of following) {
        if (budget <= 0) break;
        const length = visible(entry.html);
        lines.push(
          budget < length ? `${reveal(entry.html, budget)}█` : entry.html,
        );
        budget -= length;
      }
      return lines;
    };
    const length = Math.min(
      CRAWL,
      following.reduce((sum, entry) => sum + visible(entry.html), 0),
    );
    const at = frames.length;
    const row = (below: number): number =>
      Math.min(ROWS, history.length + 1 + below) - 1 - below;
    let below: string[] = [];
    for (let tick = 0; tick < AIRBORNE + HIT_STOP; tick++) {
      below = shown(Math.round(length * crawl(Math.min(1, tick / AIRBORNE))));
      frames.push(
        screen([...history, gone(html), ...below].slice(-ROWS), before),
      );
    }
    jokes.push({
      html,
      at,
      from: row(0),
      to: row(below.length),
      airMs: AIRBORNE * TICK_MS,
      stopMs: HIT_STOP * TICK_MS,
    });
    // The last line may be half typed: the stream picks up by finishing it.
    return Math.max(0, below.length - 1);
  };

  for (let i = 0; i < entries.length; i++) {
    const entry = entries[i]!;
    if (entry.joke) {
      const rest = entries.slice(i + 1);
      const stop = rest.findIndex(
        (next, n) =>
          next.joke || next.progress || (rest[n - 1]?.hold ?? 0) >= PAUSE,
      );
      const finished = float(entry.html, stop < 0 ? rest : rest.slice(0, stop));
      history.push(
        slammed(entry.html),
        ...rest.slice(0, finished).map((next) => next.html),
      );
      i += finished;
      continue;
    }
    history.push(entry.html);
    const { hold: ticks, progress } = entry;
    for (let t = 0; t < ticks; t++)
      frames.push(
        screen(
          progress
            ? [...history.slice(1 - ROWS), progress(t / ticks)]
            : history.slice(-ROWS),
          before,
        ),
      );
  }

  // The payoff: one hop.
  const running = history.slice(-ROWS);
  hold(screen(running, before), 8);
  hold(screen(running, track(from, true)), 3);
  hold(screen(running, track(to, true)), 3);
  hold(screen(running, after), 12);

  const summary = (module: string, time: string): string =>
    info(
      `${module} ${dim(".".repeat(34 - module.length))} ${str("SUCCESS")} [${time.padStart(9)}]`,
    );
  const report = [
    info("Reactor Summary for hopper-parent 1.0-FINAL-SNAPSHOT:"),
    summary("hopper-parent", "01:58 min"),
    summary("hopper-parent-parent", "0.412 s"),
    summary("hopper-api", "1.208 s"),
    summary("hopper-api-impl", "02:21 h"),
    summary("hopper-commons-common", "04:19 h"),
    summary("hopper-app", "0.070 s"),
    RULE,
    info(str("BUILD SUCCESS")),
    RULE,
    info("Total time:  40 d 00:01 h"),
  ];
  report.forEach((line, i) => {
    running.push(line);
    hold(screen(running.slice(-ROWS), after), i === 6 ? 14 : 1);
  });
  const build = frames;

  frames = [];
  const command = "clear";
  const prompt = (typed: string): string =>
    screen([...running.slice(1 - ROWS), `$ ${typed}█`], after);
  hold(prompt(""), 10);
  for (let n = 1; n <= command.length; n++)
    hold(prompt(command.slice(0, n)), 2);
  hold(prompt(command), 6);
  hold(screen([], after), 1);
  return { tickMs: TICK_MS, build, jokes, clear: frames };
}
