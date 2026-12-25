# opentui4j

Java 25 bindings for OpenTUI (Maven, repo root) and their website (Astro, `www/`).

## Batch independent calls

When several reads or searches don't depend on each other's results, send them in one turn, as parallel tool calls or one combined command. Each extra turn costs seconds; a search costs about 0.1s.

## Java

- While iterating, run one test class (about 2s):
  `./mvnw -o -pl opentui4j -am test -Dtest=AsciiFontTest -Dsurefire.failIfNoSpecifiedTests=false`
- Before finishing, run everything (about 7s): `./mvnw -o test`
- Add `clean` only for a release, or after renaming, moving or deleting a class. It adds several seconds and `-T1C` doesn't win them back.
- Drop `-o` if Maven reports a missing dependency.

## Website

Run these in `www/`.

- `bun run verify` type-checks and builds at the same time. Use it instead of `check` followed by `build`.
- `bun run capture` looks at the site in a real browser. Don't write a new recorder or screenshot script. `--help` lists the options.
  - `frames /`: a contact sheet of key frames. Use it to check your own work.
  - `record /`: an MP4. Use it when the user wants to see motion, or to hunt a glitch that could fall between key frames.
  - `until / "BUILD SUCCESS"`: how long the page takes to show some text, without waiting that long.
  - `pages`: every page in light and dark, wide and narrow, with errors and sideways scrolling reported.
- `capture` starts and stops its own dev server. For any other server, poll until it answers; don't `sleep` a fixed time.
- For a check `capture` can't do, import the helpers in `scripts/browser.mjs`: `pool` runs pages in parallel, and `openFrozen` with `advance` skips through animations.
- `capture` runs on a fake clock, so it can't show dropped frames. Measure smoothness in real time.
