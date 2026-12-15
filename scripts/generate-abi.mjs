#!/usr/bin/env bun
/**
 * Generates Java 27 FFM bindings for OpenTUI's checked C ABI (opentui.h)
 * from OpenTUI's compiler-verified native-abi.generated.ts metadata.
 *
 * Outputs into opentui4j-sys/src/main/java/io/github/zchrysaylor/opentui4j/sys/:
 *   - OpenTuiConstants.java
 *   - OpenTuiStructs.java
 *   - OpenTuiSymbols.java
 */
import { mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { createHash } from "node:crypto";
import { resolve, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const rootDir = resolve(here, "..");
const outDir = resolve(rootDir, "opentui4j-sys/src/main/java/io/github/zchrysaylor/opentui4j/sys");
mkdirSync(outDir, { recursive: true });

const abiPath =
  process.argv[2] ??
  resolve(
    process.env.HOME ?? "",
    ".fetchamajig/backshop/anomalyco/opentui/packages/core/src/native-abi.generated.ts"
  );

const abi = await import(abiPath);

function toPascalCase(name) {
  return name.replace(/(^|_)([a-z0-9])/g, (_, __, ch) => ch.toUpperCase());
}

function toCamelCase(name) {
  const pascal = name.replace(/_([a-z0-9])/g, (_, ch) => ch.toUpperCase());
  return pascal.charAt(0).toLowerCase() + pascal.slice(1);
}

const JAVA_KEYWORDS = new Set([
  "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char",
  "class", "const", "continue", "default", "do", "double", "else", "enum",
  "extends", "final", "finally", "float", "for", "goto", "if", "implements",
  "import", "instanceof", "int", "interface", "long", "native", "new",
  "package", "private", "protected", "public", "return", "short", "static",
  "strictfp", "super", "switch", "synchronized", "this", "throw", "throws",
  "transient", "try", "void", "volatile", "while",
]);

function safeIdent(name) {
  return JAVA_KEYWORDS.has(name) ? `${name}_` : name;
}

/**
 * One table for every ABI scalar type: its Java type, FFM layout for downcalls/upcalls, GraalVM foreign
 * canonical name, and (for struct fields) the unaligned accessor constant and element stride in bytes.
 */
const POINTER = { java: "MemorySegment", layout: "ValueLayout.ADDRESS", foreign: "void*" };
const ABI_TYPES = {
  ptr: POINTER,
  buffer: POINTER,
  void: { java: "void", layout: null, foreign: "void" },
  u8: { java: "byte", layout: "ValueLayout.JAVA_BYTE", foreign: "jbyte", accessor: "U8", stride: 1 },
  u16: { java: "short", layout: "ValueLayout.JAVA_SHORT", foreign: "jshort", accessor: "U16", stride: 2 },
  i32: { java: "int", layout: "ValueLayout.JAVA_INT", foreign: "jint", accessor: "I32", stride: 4 },
  u32: { java: "int", layout: "ValueLayout.JAVA_INT", foreign: "jint", accessor: "I32", stride: 4 },
  i64: { java: "long", layout: "ValueLayout.JAVA_LONG", foreign: "jlong", accessor: "I64", stride: 8 },
  u64: { java: "long", layout: "ValueLayout.JAVA_LONG", foreign: "jlong", accessor: "I64", stride: 8 },
  f32: { java: "float", layout: "ValueLayout.JAVA_FLOAT", foreign: "jfloat", accessor: "F32", stride: 4 },
  f64: { java: "double", layout: "ValueLayout.JAVA_DOUBLE", foreign: "jdouble", accessor: "F64", stride: 8 },
};

function abiType(t) {
  const entry = ABI_TYPES[t];
  if (!entry) {
    throw new Error(`Unsupported ABI type: ${t}`);
  }
  return entry;
}

/** The Java {@code FunctionDescriptor} expression for a downcall or callback signature. */
function descriptor(sig) {
  const args = sig.args.map((a) => abiType(a).layout);
  return sig.returns === "void"
    ? `FunctionDescriptor.ofVoid(${args.join(", ")})`
    : `FunctionDescriptor.of(${[abiType(sig.returns).layout, ...args].join(", ")})`;
}

/** Distinct GraalVM foreign signatures, in first-seen order. */
function uniqueSigs(sigs) {
  const unique = new Map();
  for (const sig of sigs) {
    const returnType = abiType(sig.returns).foreign;
    const parameterTypes = sig.args.map((a) => abiType(a).foreign);
    const key = `${returnType}(${parameterTypes.join(",")})`;
    if (!unique.has(key)) {
      unique.set(key, { returnType, parameterTypes });
    }
  }
  return [...unique.values()];
}

// ---------------------------------------------------------------------------
// 1. OpenTuiConstants.java
// ---------------------------------------------------------------------------
{
  const lines = [
    "// Generated from OpenTUI opentui.h (ABI v2). Do not edit manually.",
    "package io.github.zchrysaylor.opentui4j.sys;",
    "",
    "/**",
    " * Raw C ABI constants from {@code opentui.h}.",
    " */",
    "public final class OpenTuiConstants {",
    "    private OpenTuiConstants() {}",
    "",
  ];
  for (const [name, value] of Object.entries(abi.nativeConstants)) {
    if (value > 2147483647) {
      lines.push(`    public static final int ${name} = (int) 0x${value.toString(16).toUpperCase()}L;`);
    } else {
      lines.push(`    public static final int ${name} = ${value};`);
    }
  }
  const headerPath = resolve(rootDir, "opentui4j-sys/src/main/resources/META-INF/opentui/opentui.h");
  const headerSha256 = createHash("sha256").update(readFileSync(headerPath)).digest("hex");
  lines.push(`    /** SHA-256 of the opentui.h header these bindings were generated from. */`);
  lines.push(`    public static final String OPENTUI_HEADER_SHA256 = "${headerSha256}";`);
  lines.push("}", "");
  writeFileSync(resolve(outDir, "OpenTuiConstants.java"), lines.join("\n"));
}

// ---------------------------------------------------------------------------
// 2. OpenTuiStructs.java
// ---------------------------------------------------------------------------
{
  const lines = [
    "// Generated from OpenTUI opentui.h (ABI v2). Do not edit manually.",
    "package io.github.zchrysaylor.opentui4j.sys;",
    "",
    "import java.lang.foreign.MemoryLayout;",
    "import java.lang.foreign.MemorySegment;",
    "import java.lang.foreign.SegmentAllocator;",
    "import java.lang.foreign.ValueLayout;",
    "",
    "/**",
    " * Exact memory layouts, field offsets, allocators, and typed accessors for every",
    " * struct in {@code opentui.h}. All sizes, alignments, and offsets are compiler-verified",
    " * against OpenTUI's C ABI across macOS, Linux, and Windows.",
    " */",
    "public final class OpenTuiStructs {",
    "    private OpenTuiStructs() {}",
    "",
    "    private static final ValueLayout.OfByte U8 = ValueLayout.JAVA_BYTE;",
    "    private static final ValueLayout.OfShort U16 = ValueLayout.JAVA_SHORT_UNALIGNED;",
    "    private static final ValueLayout.OfInt I32 = ValueLayout.JAVA_INT_UNALIGNED;",
    "    private static final ValueLayout.OfLong I64 = ValueLayout.JAVA_LONG_UNALIGNED;",
    "    private static final ValueLayout.OfFloat F32 = ValueLayout.JAVA_FLOAT_UNALIGNED;",
    "    private static final ValueLayout.OfDouble F64 = ValueLayout.JAVA_DOUBLE_UNALIGNED;",
    "",
  ];

  for (const [structName, layout] of Object.entries(abi.nativeLayouts)) {
    const className = toPascalCase(structName);
    const hasStructSize = "struct_size" in layout.fields;
    const hasAbiVersion = "abi_version" in layout.fields;

    lines.push(`    /** C struct {@code ${structName}} (size=${layout.size}, align=${layout.alignment}). */`);
    lines.push(`    public static final class ${className} {`);
    lines.push(`        private ${className}() {}`);
    lines.push(`        public static final int SIZE = ${layout.size};`);
    lines.push(`        public static final int ALIGNMENT = ${layout.alignment};`);
    lines.push(`        public static final MemoryLayout LAYOUT = MemoryLayout.sequenceLayout(SIZE, ValueLayout.JAVA_BYTE).withByteAlignment(ALIGNMENT);`);
    lines.push("");

    for (const [fieldName, info] of Object.entries(layout.fields)) {
      const constName = fieldName.toUpperCase() + "_OFFSET";
      lines.push(`        public static final long ${constName} = ${info.offset}L;`);
    }
    lines.push("");

    const header = [
      ...(hasStructSize ? ["seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);"] : []),
      ...(hasAbiVersion ? ["seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);"] : []),
    ];
    lines.push(
      header.length === 0
        ? `        public static MemorySegment init(MemorySegment seg) { return seg.fill((byte) 0); }`
        : `        public static MemorySegment init(MemorySegment seg) { seg.fill((byte) 0); ${header.join(" ")} return seg; }`
    );
    lines.push(`        public static MemorySegment allocate(SegmentAllocator allocator) { return init(allocator.allocate(SIZE, ALIGNMENT)); }`);
    lines.push(
      header.length === 0
        ? `        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) { return allocator.allocate(SIZE * count, ALIGNMENT).fill((byte) 0); }`
        : `        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) { MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT); for (long i = 0; i < count; i++) { init(slice(array, i)); } return array; }`
    );
    lines.push(`        public static MemorySegment slice(MemorySegment array, long index) { return array.asSlice(index * SIZE, SIZE); }`);
    lines.push("");

    for (const [fieldName, info] of Object.entries(layout.fields)) {
      const methodBase = safeIdent(toCamelCase(fieldName));
      const offsetConst = fieldName.toUpperCase() + "_OFFSET";
      const t = info.type;

      const arrayMatch = /^\[(\d+)\](.+)$/.exec(t);
      const scalar = ABI_TYPES[t];
      if (scalar?.accessor) {
        const { java, accessor } = scalar;
        lines.push(`        public static ${java} ${methodBase}(MemorySegment seg) { return seg.get(${accessor}, ${offsetConst}); }`);
        lines.push(`        public static void ${methodBase}(MemorySegment seg, ${java} v) { seg.set(${accessor}, ${offsetConst}, v); }`);
      } else if (arrayMatch) {
        const count = Number(arrayMatch[1]);
        const elemType = arrayMatch[2];
        const elem = ABI_TYPES[elemType];
        lines.push(`        public static MemorySegment ${methodBase}(MemorySegment seg) { return seg.asSlice(${offsetConst}, ${info.size}L); }`);
        if (elem?.accessor) {
          const { java, accessor, stride } = elem;
          const at = stride === 1 ? `${offsetConst} + i` : `${offsetConst} + (long) i * ${stride}L`;
          lines.push(`        public static ${java} ${methodBase}At(MemorySegment seg, int i) { return seg.get(${accessor}, ${at}); }`);
          lines.push(`        public static void ${methodBase}At(MemorySegment seg, int i, ${java} v) { seg.set(${accessor}, ${at}, v); }`);
          if (elemType === "u16" && count === 4) {
            lines.push(`        public static void ${methodBase}(MemorySegment seg, short w0, short w1, short w2, short w3) {`);
            lines.push(`            seg.set(U16, ${offsetConst}, w0);`);
            lines.push(`            seg.set(U16, ${offsetConst} + 2L, w1);`);
            lines.push(`            seg.set(U16, ${offsetConst} + 4L, w2);`);
            lines.push(`            seg.set(U16, ${offsetConst} + 6L, w3);`);
            lines.push(`        }`);
          }
        } else {
          const elemClass = toPascalCase(elemType);
          lines.push(`        public static MemorySegment ${methodBase}At(MemorySegment seg, int i) { return seg.asSlice(${offsetConst} + (long) i * ${elemClass}.SIZE, ${elemClass}.SIZE); }`);
        }
      } else {
        // Embedded struct
        lines.push(`        public static MemorySegment ${methodBase}(MemorySegment seg) { return seg.asSlice(${offsetConst}, ${info.size}L); }`);
      }
    }

    lines.push("    }");
    lines.push("");
  }

  lines.push("}", "");
  writeFileSync(resolve(outDir, "OpenTuiStructs.java"), lines.join("\n"));
}

// ---------------------------------------------------------------------------
// 3. OpenTuiSymbols.java
// ---------------------------------------------------------------------------
{
  const lines = [
    "// Generated from OpenTUI opentui.h (ABI v2). Do not edit manually.",
    "package io.github.zchrysaylor.opentui4j.sys;",
    "",
    "import java.lang.foreign.FunctionDescriptor;",
    "import java.lang.foreign.Linker;",
    "import java.lang.foreign.MemorySegment;",
    "import java.lang.foreign.SymbolLookup;",
    "import java.lang.foreign.ValueLayout;",
    "import java.lang.invoke.MethodHandle;",
    "",
    "/**",
    ` * Raw Java 27 FFM downcall bindings for all ${Object.keys(abi.nativeSymbols).length} C ABI functions in {@code opentui.h}.`,
    " */",
    "public final class OpenTuiSymbols {",
    "    private static final Linker LINKER = Linker.nativeLinker();",
    "",
    "    private OpenTuiSymbols() {}",
    "",
    "    private static MethodHandle downcall(String name, FunctionDescriptor descriptor) {",
    "        SymbolLookup lookup = OpenTuiLibrary.lookup();",
    "        MemorySegment addr = lookup.find(name).orElseThrow(() ->",
    '            new UnsatisfiedLinkError("OpenTUI native symbol not found: " + name));',
    "        return LINKER.downcallHandle(addr, descriptor);",
    "    }",
    "",
    "    private static RuntimeException rethrow(Throwable t) {",
    "        if (t instanceof RuntimeException re) return re;",
    "        if (t instanceof Error e) throw e;",
    "        return new RuntimeException(t);",
    "    }",
    "",
  ];

  // Group symbols into lazy Initialization-on-Demand Holder classes by subsystem so apps only bind the FFM downcall
  // stubs they actually call (cutting JVM cold-start latency sharply while keeping MethodHandle constants JIT-inlined
  // and GraalVM Native Image runtime-initialization metadata exact).
  function holderClassFor(symName) {
    if (symName.startsWith("ot_context_")) return "ContextHandles";
    if (symName.startsWith("ot_scene_")) {
      if (symName.includes("text")) return "SceneTextHandles";
      if (symName.includes("scroll")) return "SceneScrollHandles";
      if (/(slider|arrow|editor|image|crop|video)/.test(symName)) return "SceneWidgetHandles";
      return "SceneHandles";
    }
    if (symName.startsWith("ot_session_")) {
      if (/(split|set_screen|sync_detached)/.test(symName)) return "SessionSplitHandles";
      if (/(image|kitty)/.test(symName)) return "SessionImageHandles";
      return "SessionHandles";
    }
    if (symName.startsWith("ot_buffer_")) return "BufferHandles";
    if (symName.startsWith("ot_text_buffer_")) return "TextBufferHandles";
    if (symName.startsWith("ot_edit_")) return "EditBufferHandles";
    if (symName.startsWith("ot_editor_")) return "EditorViewHandles";
    if (symName.startsWith("ot_syntax_")) return "SyntaxHandles";
    if (symName.startsWith("ot_markdown_")) return "MarkdownHandles";
    if (symName.startsWith("ot_image_")) return "ImageHandles";
    if (symName.startsWith("ot_video_")) return "VideoHandles";
    if (symName.startsWith("ot_audio_")) return "AudioHandles";
    if (symName.startsWith("ot_embedded_")) return "EmbeddedHandles";
    if (symName.startsWith("ot_clipboard_")) return "ClipboardHandles";
    if (symName.startsWith("ot_unicode_")) return "UnicodeHandles";
    if (symName.startsWith("ot_terminal_")) return "TerminalHandles";
    return "OtherHandles";
  }

  const holderGroups = new Map();
  for (const [symName, sig] of Object.entries(abi.nativeSymbols)) {
    const holder = holderClassFor(symName);
    let group = holderGroups.get(holder);
    if (!group) {
      group = [];
      holderGroups.set(holder, group);
    }
    group.push([symName, sig]);
  }
  const holderNames = [...holderGroups.keys()];

  for (const [holder, entries] of holderGroups.entries()) {
    lines.push(`    private static final class ${holder} {`);
    for (const [symName, sig] of entries) {
      lines.push(`        static final MethodHandle ${symName} = downcall("${symName}", ${descriptor(sig)});`);
    }
    lines.push("    }");
    lines.push("");
  }

  for (const [symName, sig] of Object.entries(abi.nativeSymbols)) {
    const holder = holderClassFor(symName);
    const javaRet = abiType(sig.returns).java;
    const params = sig.args.map((a, i) => `${abiType(a).java} a${i}`).join(", ");
    const argNames = sig.args.map((_, i) => `a${i}`).join(", ");
    const call = `${holder}.${symName}.invokeExact(${argNames});`;
    const body = javaRet === "void" ? call : `return (${javaRet}) ${call}`;
    lines.push(`    public static ${javaRet} ${symName}(${params}) {`);
    lines.push(`        try { ${body} } catch (Throwable t) { throw rethrow(t); }`);
    lines.push("    }");
    lines.push("");
  }

  // Also emit callback FunctionDescriptors
  lines.push("    /** Callback FunctionDescriptors for FFM upcall stubs. */");
  lines.push("    public static final class CallbackDescriptors {");
  lines.push("        private CallbackDescriptors() {}");
  for (const [cbName, sig] of Object.entries(abi.nativeCallbacks)) {
    lines.push(`        public static final FunctionDescriptor ${cbName.toUpperCase()} = ${descriptor(sig)};`);
  }
  lines.push("    }");

  lines.push("}", "");
  writeFileSync(resolve(outDir, "OpenTuiSymbols.java"), lines.join("\n"));

  // Expose holder class names to the GraalVM Native Image metadata block below.
  globalThis.__opentuiHolderClasses = holderNames.map((h) => `io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols$${h}`);
}

// ---------------------------------------------------------------------------
// 4. GraalVM Native Image reachability-metadata.json & native-image.properties
// ---------------------------------------------------------------------------
{
  const niDir = resolve(
    rootDir,
    "opentui4j-sys/src/main/resources/META-INF/native-image/io.github.zchrysaylor/opentui4j-sys"
  );
  mkdirSync(niDir, { recursive: true });

  // One signature object per line keeps the file reviewable; JSON.parse sees the same document as before.
  const signatures = (sigs) => uniqueSigs(sigs).map((sig) => `      ${JSON.stringify(sig)}`).join(",\n");
  const metadata = [
    "{",
    '  "foreign": {',
    '    "downcalls": [',
    signatures(Object.values(abi.nativeSymbols)),
    "    ],",
    '    "upcalls": [',
    signatures(Object.values(abi.nativeCallbacks)),
    "    ]",
    "  },",
    '  "resources": [',
    '    { "glob": "META-INF/opentui/opentui.h" },',
    '    { "glob": "META-INF/opentui/native/**" }',
    "  ]",
    "}",
    "",
  ].join("\n");

  writeFileSync(resolve(niDir, "reachability-metadata.json"), metadata);

  const runtimeInitClasses = [
    "io.github.zchrysaylor.opentui4j.sys.OpenTuiLibrary",
    ...globalThis.__opentuiHolderClasses,
    "io.github.zchrysaylor.opentui4j.sys.OpenTuiCallbacks",
  ].join(",");

  writeFileSync(
    resolve(niDir, "native-image.properties"),
    [
      "# Generated by scripts/generate-abi.mjs. Do not edit manually.",
      `Args = -H:+UnlockExperimentalVMOptions -H:+ForeignAPISupport --enable-native-access=ALL-UNNAMED --initialize-at-run-time=${runtimeInitClasses}`,
      "",
    ].join("\n")
  );
}

console.log(
  `Generated OpenTuiConstants (${Object.keys(abi.nativeConstants).length}), ` +
    `OpenTuiStructs (${Object.keys(abi.nativeLayouts).length}), ` +
    `OpenTuiSymbols (${Object.keys(abi.nativeSymbols).length}), ` +
    `and GraalVM Native Image metadata`
);
