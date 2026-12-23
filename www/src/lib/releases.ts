import type { CollectionEntry } from "astro:content";

export interface SemverParts {
  major: number;
  minor: number;
  patch: number;
  prerelease: string;
}

export function parseSemver(version: string): SemverParts {
  const [core = "", prerelease = ""] = version.split("-", 2);
  const [major = 0, minor = 0, patch = 0] = core.split(".").map((part) => Number.parseInt(part, 10) || 0);
  return { major, minor, patch, prerelease };
}

/** Descending semver comparator (newest first; stable sorts before prerelease of same version). */
export function compareSemverDesc(a: string, b: string): number {
  const pa = parseSemver(a);
  const pb = parseSemver(b);
  if (pa.major !== pb.major) return pb.major - pa.major;
  if (pa.minor !== pb.minor) return pb.minor - pa.minor;
  if (pa.patch !== pb.patch) return pb.patch - pa.patch;
  if (pa.prerelease === pb.prerelease) return 0;
  if (!pa.prerelease) return -1;
  if (!pb.prerelease) return 1;
  return pb.prerelease.localeCompare(pa.prerelease);
}

/** Minor release line label matching opentui.com (e.g. `0.3.0` -> `0.3.x`). */
export function releaseLine(version: string): string {
  const { major, minor } = parseSemver(version);
  return `${major}.${minor}.x`;
}

export function sortReleases(entries: readonly CollectionEntry<"releases">[]): CollectionEntry<"releases">[] {
  return [...entries].sort((a, b) => compareSemverDesc(a.data.version, b.data.version));
}
