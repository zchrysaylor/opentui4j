/** One hop, by way of Maven: XML, the internet, a broken ~/.m2, and the internet again. */
import { esc } from "../escape-html";
import { dim, err, note, screen, str, track, warn } from "./terminal";

const POM = `<dependency>
  <groupId>com.enterprise.hopper</groupId>
  <artifactId>hopper-starter-parent-bom-parent</artifactId>
  <version>1.0-FINAL-SNAPSHOT</version>
  <scope>provided</scope> <!-- by whom? -->
</dependency>`;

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
  const log = (level: keyof typeof LEVELS, message: string, hold = 2): void => raw(`${tag(level)} ${esc(message)}`, hold);
  const goal = (plugin: string, module: string, hold = 1): void => raw(info(`--- ${str(plugin)} @ ${note(module)} ---`), hold);
  // Both lines land in one tick: the flood is the joke, not any one file.
  const fetch = (file: string, size: string, speed: string): void => {
    raw(dim(`Downloading from central: .../maven2/${file}`), 0);
    raw(dim(`Downloaded from central: .../maven2/${file} (${size} at ${speed})`), 1);
  };

  raw("$ mvn clean install -DskipTests", 5);
  log("INFO", "Scanning for projects...", 3);
  log("WARNING", "'build.plugins.plugin.version' for clean is missing.", 3);
  log("WARNING", "It is highly recommended to fix these problems because they", 1);
  log("WARNING", "threaten the stability of your build.", 14);
  log("INFO", "Reactor Build Order:", 1);
  for (const module of ["hopper-parent", "hopper-parent-parent", "hopper-api", "hopper-api-impl", "hopper-commons-common", "hopper-app"])
    log("INFO", `  ${module}`, 1);
  log("INFO", "", 3);

  goal("clean:3.5.0:clean (default-clean)", "hopper-parent", 2);
  log("INFO", "Downloading 41 artifacts in order to delete a folder", 10);
  fetch("maven-clean-plugin-3.5.0.pom", "5.8 kB", "112 B/s");
  fetch("maven-plugins-44.pom", "9.4 kB", "98 B/s");
  fetch("maven-parent-44.pom", "52 kB", "1.1 kB/s");
  fetch("apache-34.pom", "24 kB", "804 B/s");
  fetch("plexus-utils-4.0.2.jar", "193 kB", "2.0 kB/s");
  fetch("plexus-utils-1.1.jar", "169 kB", "1.9 kB/s");
  fetch("commons-logging-99-empty.jar", "0 B", "0 B/s");
  log("INFO", "Deleting target (it did not exist)", 14);

  goal("enforcer:3.6.2:enforce (ban-fun)", "hopper-api-impl", 2);
  log("ERROR", "Failed to execute goal on project hopper-api-impl:", 2);
  log("ERROR", "Could not find artifact hopper-api:jar:1.0-FINAL-SNAPSHOT", 2);
  log("ERROR", "in nexus (http://nexus.corp.internal:8081) -> [Help 1]", 10);
  log("ERROR", "[Help 1] Have you tried turning ~/.m2 off and on again?", 20);

  // The only fix anyone has ever known.
  const fix = "$ rm -rf ~/.m2/repository && mvn clean install -U";
  raw(fix, 14);
  log("INFO", "Scanning for projects...", 2);
  log("INFO", "Downloading everything again, but with feeling", 10);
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
  raw(dim("Downloading from central: .../maven2/the-internet-1.0.pom"), 26, (t) => {
    // Sprints, then crawls.
    const done = total * Math.min(0.999, 1 - (1 - t) ** 3);
    return `Progress (1): ${done.toFixed(2)}/${total.toFixed(1)} GB`;
  });
  raw(dim("Downloaded from central: .../the-internet-1.0.pom (1.3 GB at 54 kB/s)"), 5);

  goal("resources:3.4.0:resources (default-resources)", "hopper-api-impl");
  log("WARNING", "Using platform encoding (Cp1252 actually) to copy resources,", 1);
  log("WARNING", "i.e. build is platform dependent!", 8);
  goal("compiler:3.14.1:compile (default-compile)", "hopper-api-impl");
  log("INFO", "Compiling 1 source file with 312 annotation processors", 8);
  goal("surefire:3.5.4:test (default-test)", "hopper-api-impl");
  log("INFO", "Tests are skipped.", 12);
  goal("shade:3.6.1:shade (default)", "hopper-app");
  log("WARNING", "module-info.class overlaps in 212 jars. Picking one.", 8);
  log("INFO", "Replacing hopper.jar (4 kB) with hopper-fat.jar (412 MB)", 14);
  goal("hopper:1.0-FINAL-SNAPSHOT:hop (default-hop)", "hopper-app", 1);
  return entries;
}

/** HTML frames shown one per tick. */
export interface MavenRun {
  readonly tickMs: number;
  /** Ends on the finished build. */
  readonly build: readonly string[];
  /** Someone types `/clear`; ends on an empty screen. */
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
  for (let n = 12; n < POM.length; n += 12) {
    const lines = xml(POM.slice(0, n));
    lines.push(`${lines.pop() ?? ""}█`);
    frames.push(screen(lines, before));
  }
  hold(screen(xml(POM), before), 14);

  const history = xml(POM);
  for (const { html, hold: ticks, progress } of script()) {
    history.push(html);
    for (let i = 0; i < ticks; i++)
      frames.push(screen(progress ? [...history.slice(-5), progress(i / ticks)] : history.slice(-6), before));
  }

  // The payoff: one hop.
  const running = history.slice(-6);
  hold(screen(running, before), 8);
  hold(screen(running, track(from, "▀")), 3);
  hold(screen(running, track(to, "▀")), 3);
  hold(screen(running, after), 12);

  const summary = (module: string, time: string): string =>
    info(`${module} ${dim(".".repeat(34 - module.length))} ${str("SUCCESS")} [${time.padStart(9)}]`);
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
    info("Total time:  06:42 h"),
  ];
  report.forEach((line, i) => {
    running.push(line);
    hold(screen(running.slice(-6), after), i === 6 ? 14 : 1);
  });
  const build = frames;

  frames = [];
  const command = "/clear";
  const prompt = (typed: string): string => screen([...running.slice(-5), `$ ${typed}█`], after);
  hold(prompt(""), 10);
  for (let n = 1; n <= command.length; n++) hold(prompt(command.slice(0, n)), 2);
  hold(prompt(command), 6);
  hold(screen([], after), 1);
  return { tickMs: 50, build, clear: frames };
}
