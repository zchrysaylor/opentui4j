import { getCollection } from "astro:content";
import type { APIRoute } from "astro";
import { CHAPTERS, chapterCanonicalPath, pad2, PART_HEADINGS } from "../lib/chapters";
import { inlineMarkdown } from "../lib/markdown";

/** Serve the `/llms.txt` index of every chapter's Markdown twin. */
export const GET: APIRoute = async ({ site }) => {
  if (!site) throw new Error("Astro `site` must be configured to generate /llms.txt");
  const entries = await getCollection("chapters");
  const fullUrl = new URL("/llms-full.txt", site);
  const sections = PART_HEADINGS.map((heading, partIndex) => {
    const items = CHAPTERS.filter((chapter) => chapter.partIndex === partIndex).flatMap(({ order }) => {
      const entry = entries.find(({ data }) => data.order === order);
      if (!entry) return [];
      const { title, topic, leadHtml } = entry.data;
      const url = new URL(`${chapterCanonicalPath(order)}.md`, site);
      return [`- [${pad2(order)}. ${title}](${url}): ${topic}. ${inlineMarkdown(leadHtml)}`];
    });
    return `## ${heading}\n\n${items.join("\n")}`;
  });

  const body = `# opentui4j

> Architecture guide to opentui4j: zero-JNI Java bindings for OpenTUI Core over the Foreign Function & Memory API, with a renderable framework and headless parts.

Every chapter is available as Markdown at the URLs below, or fetch the complete monograph in one file at [llms-full.txt](${fullUrl}).

${sections.join("\n\n")}
`;
  return new Response(body, { headers: { "Content-Type": "text/plain; charset=utf-8" } });
};
