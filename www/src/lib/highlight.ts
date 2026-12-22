import { esc } from "./escape-html";

/** Languages understood by {@link highlight}. */
export type CodeLang = "java" | "xml" | "text";

const JAVA_KEYWORDS =
  "public|private|protected|final|static|class|interface|record|enum|sealed|permits|extends|implements|void|return|if|else|for|while|switch|case|default|try|catch|finally|throw|throws|new|this|super|null|true|false|var|boolean|byte|short|int|long|float|double|import|package|synchronized|volatile|instanceof";

// Groups: 1 comment, 2 string/char, 3 member call, 4 keyword, 5 bare call, 6 number.
const JAVA_TOKENS = new RegExp(
  `(\\/\\/[^\\n]*|\\/\\*[\\s\\S]*?\\*\\/)|("(?:\\\\.|[^"\\\\\\n])*"|'(?:\\\\.|[^'\\\\\\n])*')|(?<=\\.)([A-Za-z_][\\w$]*)(?=\\s*\\()|(?<!\\.)\\b(${JAVA_KEYWORDS})\\b|\\b([A-Za-z_][\\w$]*)(?=\\s*\\()|\\b(0x[0-9A-Fa-f_]+L?|\\d+(?:[._]\\d+)*[fFdDlL]?)\\b`,
  "g",
);

// Groups: 1 comment, 2 ${property}, 3 tag open, 4 tag close, 5 attribute string.
const XML_TOKENS =
  /(<!--[\s\S]*?-->)|(\$\{[^}]+\})|(<\/?[A-Za-z_][\w:.-]*)|(\/?>)|("(?:\\.|[^"\\\n])*")/g;

/**
 * Insert `<wbr>` break opportunities after `.`, `,`, and `/` inside `<code>` elements.
 *
 * @param html - HTML fragment, typically a table cell.
 * @returns The fragment with breakable inline code.
 */
export function wbrCode(html: string): string {
  return html.replace(
    /<code>([\s\S]*?)<\/code>/g,
    (_match, code: string) => `<code>${code.replace(/([.,/])(?=[^\s<])/g, "$1<wbr>")}</code>`,
  );
}

function javaClass(match: RegExpMatchArray): string {
  if (match[1]) return "tok-cm";
  if (match[2]) return "tok-st";
  if (match[3] || match[5]) return "tok-fn";
  return match[4] ? "tok-kw" : "tok-nu";
}

function xmlClass(match: RegExpMatchArray): string {
  if (match[1]) return "tok-cm";
  if (match[2]) return "tok-nu";
  return match[3] || match[4] ? "tok-kw" : "tok-st";
}

function wrapTokens(
  code: string,
  tokens: RegExp,
  classify: (match: RegExpMatchArray) => string,
): string {
  let out = "";
  let last = 0;
  for (const match of code.matchAll(tokens)) {
    const [token] = match;
    out += `${esc(code.slice(last, match.index))}<span class="${classify(match)}">${esc(token)}</span>`;
    last = match.index + token.length;
  }
  return out + esc(code.slice(last));
}

/**
 * Highlight source code into `.tok-*` spans.
 *
 * @param code - Raw source text.
 * @param lang - Source language; `"text"` only escapes.
 * @returns HTML for the contents of a `<code>` element.
 */
export function highlight(code: string, lang: CodeLang = "java"): string {
  switch (lang) {
    case "text":
      return esc(code);
    case "xml":
      return wrapTokens(code, XML_TOKENS, xmlClass);
    case "java":
      return wrapTokens(code, JAVA_TOKENS, javaClass);
  }
}
