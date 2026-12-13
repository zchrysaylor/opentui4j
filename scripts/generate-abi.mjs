#!/usr/bin/env bun
/**
 * Generates Java 27 FFM bindings for OpenTUI's checked C ABI (opentui.h)
 * from OpenTUI's compiler-verified native-abi.generated.ts metadata.
 *
 * Outputs into opentui-sys/src/main/java/io/opentui/sys/:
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
const outDir = resolve(rootDir, "opentui-sys/src/main/java/io/opentui/sys");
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

function abiTypeToJava(t) {
  switch (t) {
    case "ptr":
    case "buffer":
      return "MemorySegment";
    case "u8":
      return "byte";
    case "u16":
      return "short";
    case "i32":
    case "u32":
      return "int";
    case "i64":
    case "u64":
      return "long";
    case "f32":
      return "float";
    case "f64":
      return "double";
    case "void":
      return "void";
    default:
      throw new Error(`Unsupported ABI type: ${t}`);
  }
}

function abiTypeToLayout(t) {
  switch (t) {
    case "ptr":
    case "buffer":
      return "ValueLayout.ADDRESS";
    case "u8":
      return "ValueLayout.JAVA_BYTE";
    case "u16":
      return "ValueLayout.JAVA_SHORT";
    case "i32":
    case "u32":
      return "ValueLayout.JAVA_INT";
    case "i64":
    case "u64":
      return "ValueLayout.JAVA_LONG";
    case "f32":
      return "ValueLayout.JAVA_FLOAT";
    case "f64":
      return "ValueLayout.JAVA_DOUBLE";
    default:
      throw new Error(`Unsupported ABI layout type: ${t}`);
  }
}

// ---------------------------------------------------------------------------
// 1. OpenTuiConstants.java
// ---------------------------------------------------------------------------
{
  const lines = [
    "// Generated from OpenTUI opentui.h (ABI v2). Do not edit manually.",
    "package io.opentui.sys;",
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
  const headerPath = resolve(rootDir, "opentui-sys/src/main/resources/META-INF/opentui/opentui.h");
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
    "package io.opentui.sys;",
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

    lines.push(`        public static MemorySegment init(MemorySegment seg) {`);
    lines.push(`            seg.fill((byte) 0);`);
    if (hasStructSize) {
      lines.push(`            seg.set(I32, STRUCT_SIZE_OFFSET, SIZE);`);
    }
    if (hasAbiVersion) {
      lines.push(`            seg.set(I32, ABI_VERSION_OFFSET, OpenTuiConstants.OT_CONTEXT_ABI_VERSION);`);
    }
    lines.push(`            return seg;`);
    lines.push(`        }`);
    lines.push("");

    lines.push(`        public static MemorySegment allocate(SegmentAllocator allocator) {`);
    lines.push(`            return init(allocator.allocate(SIZE, ALIGNMENT));`);
    lines.push(`        }`);
    lines.push("");

    lines.push(`        public static MemorySegment allocateArray(SegmentAllocator allocator, long count) {`);
    lines.push(`            MemorySegment array = allocator.allocate(SIZE * count, ALIGNMENT);`);
    if (hasStructSize || hasAbiVersion) {
      lines.push(`            for (long i = 0; i < count; i++) {`);
      lines.push(`                init(slice(array, i));`);
      lines.push(`            }`);
    } else {
      lines.push(`            array.fill((byte) 0);`);
    }
    lines.push(`            return array;`);
    lines.push(`        }`);
    lines.push("");

    lines.push(`        public static MemorySegment slice(MemorySegment array, long index) {`);
    lines.push(`            return array.asSlice(index * SIZE, SIZE);`);
    lines.push(`        }`);
    lines.push("");

    for (const [fieldName, info] of Object.entries(layout.fields)) {
      const methodBase = safeIdent(toCamelCase(fieldName));
      const offsetConst = fieldName.toUpperCase() + "_OFFSET";
      const t = info.type;

      if (t === "u8") {
        lines.push(`        public static byte ${methodBase}(MemorySegment seg) { return seg.get(U8, ${offsetConst}); }`);
        lines.push(`        public static void ${methodBase}(MemorySegment seg, byte v) { seg.set(U8, ${offsetConst}, v); }`);
      } else if (t === "u16") {
        lines.push(`        public static short ${methodBase}(MemorySegment seg) { return seg.get(U16, ${offsetConst}); }`);
        lines.push(`        public static void ${methodBase}(MemorySegment seg, short v) { seg.set(U16, ${offsetConst}, v); }`);
      } else if (t === "i32" || t === "u32") {
        lines.push(`        public static int ${methodBase}(MemorySegment seg) { return seg.get(I32, ${offsetConst}); }`);
        lines.push(`        public static void ${methodBase}(MemorySegment seg, int v) { seg.set(I32, ${offsetConst}, v); }`);
      } else if (t === "i64" || t === "u64") {
        lines.push(`        public static long ${methodBase}(MemorySegment seg) { return seg.get(I64, ${offsetConst}); }`);
        lines.push(`        public static void ${methodBase}(MemorySegment seg, long v) { seg.set(I64, ${offsetConst}, v); }`);
      } else if (t === "f32") {
        lines.push(`        public static float ${methodBase}(MemorySegment seg) { return seg.get(F32, ${offsetConst}); }`);
        lines.push(`        public static void ${methodBase}(MemorySegment seg, float v) { seg.set(F32, ${offsetConst}, v); }`);
      } else if (t === "f64") {
        lines.push(`        public static double ${methodBase}(MemorySegment seg) { return seg.get(F64, ${offsetConst}); }`);
        lines.push(`        public static void ${methodBase}(MemorySegment seg, double v) { seg.set(F64, ${offsetConst}, v); }`);
      } else if (t.startsWith("[")) {
        const match = /^\[(\d+)\](.+)$/.exec(t);
        const count = Number(match[1]);
        const elemType = match[2];
        lines.push(`        public static MemorySegment ${methodBase}(MemorySegment seg) { return seg.asSlice(${offsetConst}, ${info.size}L); }`);
        if (elemType === "u16") {
          lines.push(`        public static short ${methodBase}At(MemorySegment seg, int i) { return seg.get(U16, ${offsetConst} + (long) i * 2L); }`);
          lines.push(`        public static void ${methodBase}At(MemorySegment seg, int i, short v) { seg.set(U16, ${offsetConst} + (long) i * 2L, v); }`);
          if (count === 4) {
            lines.push(`        public static void ${methodBase}(MemorySegment seg, short w0, short w1, short w2, short w3) {`);
            lines.push(`            seg.set(U16, ${offsetConst}, w0);`);
            lines.push(`            seg.set(U16, ${offsetConst} + 2L, w1);`);
            lines.push(`            seg.set(U16, ${offsetConst} + 4L, w2);`);
            lines.push(`            seg.set(U16, ${offsetConst} + 6L, w3);`);
            lines.push(`        }`);
          }
        } else if (elemType === "u32") {
          lines.push(`        public static int ${methodBase}At(MemorySegment seg, int i) { return seg.get(I32, ${offsetConst} + (long) i * 4L); }`);
          lines.push(`        public static void ${methodBase}At(MemorySegment seg, int i, int v) { seg.set(I32, ${offsetConst} + (long) i * 4L, v); }`);
        } else if (elemType === "f32") {
          lines.push(`        public static float ${methodBase}At(MemorySegment seg, int i) { return seg.get(F32, ${offsetConst} + (long) i * 4L); }`);
          lines.push(`        public static void ${methodBase}At(MemorySegment seg, int i, float v) { seg.set(F32, ${offsetConst} + (long) i * 4L, v); }`);
        } else if (elemType === "f64") {
          lines.push(`        public static double ${methodBase}At(MemorySegment seg, int i) { return seg.get(F64, ${offsetConst} + (long) i * 8L); }`);
          lines.push(`        public static void ${methodBase}At(MemorySegment seg, int i, double v) { seg.set(F64, ${offsetConst} + (long) i * 8L, v); }`);
        } else if (elemType === "u8") {
          lines.push(`        public static byte ${methodBase}At(MemorySegment seg, int i) { return seg.get(U8, ${offsetConst} + i); }`);
          lines.push(`        public static void ${methodBase}At(MemorySegment seg, int i, byte v) { seg.set(U8, ${offsetConst} + i, v); }`);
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
    "package io.opentui.sys;",
    "",
    "import java.lang.foreign.FunctionDescriptor;",
    "import java.lang.foreign.Linker;",
    "import java.lang.foreign.MemorySegment;",
    "import java.lang.foreign.SymbolLookup;",
    "import java.lang.foreign.ValueLayout;",
    "import java.lang.invoke.MethodHandle;",
    "",
    "/**",
    " * Raw Java 27 FFM downcall bindings for all 293 C ABI functions in {@code opentui.h}.",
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
  ];

  // Emit lazy Holder-backed or static MethodHandles and static wrapper methods
  // Using a nested static Holder ensures class loading OpenTuiSymbols doesn't fail before library path is configured.
  lines.push("    private static final class Handles {");
  for (const [symName, sig] of Object.entries(abi.nativeSymbols)) {
    const retLayout = sig.returns === "void" ? null : abiTypeToLayout(sig.returns);
    const argLayouts = sig.args.map(abiTypeToLayout);
    const desc =
      retLayout === null
        ? `FunctionDescriptor.ofVoid(${argLayouts.join(", ")})`
        : argLayouts.length === 0
          ? `FunctionDescriptor.of(${retLayout})`
          : `FunctionDescriptor.of(${retLayout}, ${argLayouts.join(", ")})`;
    lines.push(`        static final MethodHandle ${symName} = downcall("${symName}", ${desc});`);
  }
  lines.push("    }");
  lines.push("");

  for (const [symName, sig] of Object.entries(abi.nativeSymbols)) {
    const javaRet = abiTypeToJava(sig.returns);
    const params = sig.args.map((a, i) => `${abiTypeToJava(a)} a${i}`).join(", ");
    const argNames = sig.args.map((_, i) => `a${i}`).join(", ");
    lines.push(`    public static ${javaRet} ${symName}(${params}) {`);
    lines.push("        try {");
    if (javaRet === "void") {
      lines.push(`            Handles.${symName}.invokeExact(${argNames});`);
    } else {
      lines.push(`            return (${javaRet}) Handles.${symName}.invokeExact(${argNames});`);
    }
    lines.push("        } catch (Throwable t) {");
    lines.push("            if (t instanceof RuntimeException re) throw re;");
    lines.push("            if (t instanceof Error e) throw e;");
    lines.push("            throw new RuntimeException(t);");
    lines.push("        }");
    lines.push("    }");
    lines.push("");
  }

  // Also emit callback FunctionDescriptors
  lines.push("    /** Callback FunctionDescriptors for FFM upcall stubs. */");
  lines.push("    public static final class CallbackDescriptors {");
  lines.push("        private CallbackDescriptors() {}");
  for (const [cbName, sig] of Object.entries(abi.nativeCallbacks)) {
    const retLayout = sig.returns === "void" ? null : abiTypeToLayout(sig.returns);
    const argLayouts = sig.args.map(abiTypeToLayout);
    const desc =
      retLayout === null
        ? `FunctionDescriptor.ofVoid(${argLayouts.join(", ")})`
        : `FunctionDescriptor.of(${retLayout}, ${argLayouts.join(", ")})`;
    lines.push(`        public static final FunctionDescriptor ${cbName.toUpperCase()} = ${desc};`);
  }
  lines.push("    }");

  lines.push("}", "");
  writeFileSync(resolve(outDir, "OpenTuiSymbols.java"), lines.join("\n"));
}

// ---------------------------------------------------------------------------
// 4. GraalVM Native Image reachability-metadata.json & native-image.properties
// ---------------------------------------------------------------------------
{
  function abiTypeToForeignCanonical(t) {
    switch (t) {
      case "ptr":
      case "buffer":
        return "void*";
      case "u8":
        return "jbyte";
      case "u16":
        return "jshort";
      case "i32":
      case "u32":
        return "jint";
      case "i64":
      case "u64":
        return "jlong";
      case "f32":
        return "jfloat";
      case "f64":
        return "jdouble";
      case "void":
        return "void";
      default:
        throw new Error(`Unsupported ABI type for GraalVM foreign metadata: ${t}`);
    }
  }

  const downcallMap = new Map();
  for (const sig of Object.values(abi.nativeSymbols)) {
    const returnType = abiTypeToForeignCanonical(sig.returns);
    const parameterTypes = sig.args.map(abiTypeToForeignCanonical);
    const key = `${returnType}(${parameterTypes.join(",")})`;
    if (!downcallMap.has(key)) {
      downcallMap.set(key, { returnType, parameterTypes });
    }
  }

  const upcallMap = new Map();
  for (const sig of Object.values(abi.nativeCallbacks)) {
    const returnType = abiTypeToForeignCanonical(sig.returns);
    const parameterTypes = sig.args.map(abiTypeToForeignCanonical);
    const key = `${returnType}(${parameterTypes.join(",")})`;
    if (!upcallMap.has(key)) {
      upcallMap.set(key, { returnType, parameterTypes });
    }
  }

  const niDir = resolve(
    rootDir,
    "opentui-sys/src/main/resources/META-INF/native-image/io.opentui/opentui-sys"
  );
  mkdirSync(niDir, { recursive: true });

  const metadata = {
    foreign: {
      downcalls: [...downcallMap.values()],
      upcalls: [...upcallMap.values()],
    },
    resources: [
      { glob: "META-INF/opentui/opentui.h" },
      { glob: "META-INF/opentui/native/**" },
    ],
  };

  writeFileSync(
    resolve(niDir, "reachability-metadata.json"),
    JSON.stringify(metadata, null, 2) + "\n"
  );

  writeFileSync(
    resolve(niDir, "native-image.properties"),
    [
      "# Generated by scripts/generate-abi.mjs. Do not edit manually.",
      "Args = -H:+UnlockExperimentalVMOptions -H:+ForeignAPISupport --enable-native-access=ALL-UNNAMED --initialize-at-run-time=io.opentui.sys.OpenTuiLibrary,io.opentui.sys.OpenTuiSymbols$Handles,io.opentui.sys.OpenTuiCallbacks",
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
