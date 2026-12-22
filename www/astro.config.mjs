import { defineConfig } from "astro/config";
import mdx from "@astrojs/mdx";
import sitemap from "@astrojs/sitemap";

export default defineConfig({
  site: "https://opentui4j.dev",
  output: "static",
  trailingSlash: "never",
  devToolbar: { enabled: false },
  integrations: [mdx(), sitemap()],
  markdown: {
    syntaxHighlight: false,
  },
  vite: {
    build: {
      cssMinify: true,
    },
  },
});
