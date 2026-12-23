import { defineCollection, z } from "astro:content";
import { glob } from "astro/loaders";
import { LAB_IDS } from "./labs/types";

const chapters = defineCollection({
  loader: glob({ pattern: "**/*.mdx", base: "./src/content/chapters" }),
  schema: z.object({
    /** 1-based chapter index (1..14). */
    order: z.number().int().min(1).max(14),
    /** Short title used in page titles, `llms.txt`, and Markdown twins. */
    title: z.string(),
    /** Section eyebrow label shown in `.chapter-meta`. */
    topic: z.string(),
    /** Display headline HTML (may contain `<em>` and `&amp;` markup). */
    headlineHtml: z.string(),
    /** Introductory lead paragraph HTML (may contain `<code>`/`<em>`). */
    leadHtml: z.string(),
    /** Lab identifier matching a key in `LAB_IDS` (e.g. `"01"`..`"14"`). */
    labId: z.enum(LAB_IDS),
    /** Key repository source files rendered in `.refs`. */
    refs: z.array(z.string()),
  }),
});

const scrollback = defineCollection({
  loader: glob({ pattern: "**/*.{md,mdx}", base: "./src/content/scrollback" }),
  schema: z.object({
    title: z.string().trim().min(1),
    description: z.string().trim().min(1).optional(),
    date: z.coerce.date(),
    tags: z.array(z.string().trim().min(1)).default([]),
    draft: z.boolean().default(false),
  }),
});

const packages = defineCollection({
  loader: glob({ pattern: "**/*.mdx", base: "./src/content/packages" }),
  schema: z.object({
    id: z
      .string()
      .max(128)
      .regex(/^[a-z0-9]+(?:-[a-z0-9]+)*$/, "must be a lowercase, hyphenated package ID"),
    name: z.string().trim().min(1),
    summary: z.string().trim().min(1),
    kind: z.enum([
      "native-library",
      "library",
      "renderer",
      "component",
      "application",
      "tool",
      "integration",
      "examples",
      "documentation",
    ]),
    official: z.boolean(),
    order: z.number().int().optional(),
    version: z.string().trim().min(1).optional(),
    license: z.string().trim().min(1).default("MIT"),
    maintainers: z.array(z.string().trim().min(1)).optional(),
    source: z.object({
      url: z.string().url(),
      directory: z.string().trim().min(1).optional(),
    }),
    surfaces: z
      .array(
        z.object({
          name: z.string().trim().min(1),
          packageName: z.string().trim().min(1).optional(),
          docs: z.string().trim().min(1).optional(),
        }),
      )
      .optional(),
    distributions: z
      .array(
        z.object({
          type: z.enum(["maven", "source", "github-release"]),
          coordinate: z.string().trim().min(1).optional(),
          install: z.string().trim().min(1).optional(),
          label: z.string().trim().min(1).optional(),
        }),
      )
      .min(1),
    platforms: z
      .array(
        z.object({
          os: z.string().trim().min(1),
          architectures: z.string().trim().min(1),
          abi: z.string().trim().min(1).optional(),
        }),
      )
      .optional(),
    links: z
      .object({
        homepage: z.string().trim().min(1).optional(),
        docs: z.string().trim().min(1).optional(),
        issues: z.string().trim().min(1).optional(),
        changelog: z.string().trim().min(1).optional(),
      })
      .optional(),
    categories: z.array(z.string().trim().min(1)).min(1).max(3).optional(),
    status: z.enum(["active", "archived", "deprecated"]).default("active"),
  }),
});

const releases = defineCollection({
  loader: glob({ pattern: "**/*.md", base: "./src/content/releases" }),
  schema: z.object({
    version: z.string().regex(/^\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?$/, "must be a semver string"),
    date: z.coerce.date().transform((value) => value.toISOString().slice(0, 10)),
    summary: z.string().trim().min(1),
    opentuiVersion: z.string().trim().min(1).optional(),
  }),
});

/** Astro content collections for the opentui4j site. */
export const collections = { chapters, scrollback, packages, releases };
