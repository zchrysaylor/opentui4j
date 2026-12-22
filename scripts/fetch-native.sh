#!/usr/bin/env bash
# Usage: fetch-native.sh [--all | <platform>]   (default: the host platform)
set -euo pipefail

VERSION="${OPENTUI_VERSION:-0.9.19}"
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
HEADER="${ROOT_DIR}/opentui4j-sys/src/main/resources/META-INF/opentui/opentui.h"
ALL_PLATFORMS=(
  darwin-arm64 darwin-x64
  linux-x64 linux-arm64 linux-x64-musl linux-arm64-musl
  windows-x64 windows-arm64
)

detect_platform() {
  local os arch
  os="$(uname -s | tr '[:upper:]' '[:lower:]')"
  arch="$(uname -m | tr '[:upper:]' '[:lower:]')"

  case "$os" in
    darwin*) os="darwin" ;;
    linux*)  os="linux" ;;
    msys*|mingw*|cygwin*) os="windows" ;;
    *) echo "Unsupported OS: $os" >&2; exit 1 ;;
  esac

  case "$arch" in
    arm64|aarch64) arch="arm64" ;;
    x86_64|amd64)  arch="x64" ;;
    *) echo "Unsupported arch: $arch" >&2; exit 1 ;;
  esac

  echo "${os}-${arch}"
}

# Hashes stdin, so the output never includes a file name
sha256() {
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum | cut -d ' ' -f 1
  else
    shasum -a 256 | cut -d ' ' -f 1
  fi
}

fetch() {
  local platform="$1"
  local asset="opentui-native-v${VERSION}-${platform}.zip"
  local url="https://github.com/anomalyco/opentui/releases/download/v${VERSION}/${asset}"
  local dest="${ROOT_DIR}/native/lib/${platform}"
  local zip="${TMP_DIR}/${asset}"
  local found

  echo "Downloading ${url}..."
  curl -fsSL "$url" -o "$zip"

  # Check the ABI before anything is installed
  found="$(unzip -p "$zip" opentui.h | sha256)"
  if [[ "$found" != "$EXPECTED_HEADER_SHA256" ]]; then
    echo "ABI mismatch: opentui.h in ${asset} has sha256 ${found}," >&2
    echo "but the bindings were generated from ${EXPECTED_HEADER_SHA256} (${HEADER})" >&2
    exit 1
  fi

  mkdir -p "$dest"
  unzip -o -q "$zip" -d "$dest"
  rm -f "$zip"

  echo "Installed OpenTUI native library v${VERSION} (${platform}) into ${dest}"
  ls -lh "$dest" | grep -E "opentui\.(dylib|so|dll|h)" || true
}

if [[ $# -gt 1 ]]; then
  echo "Usage: $0 [--all | <platform>]" >&2
  exit 2
fi

case "${1:-}" in
  --all) PLATFORMS=("${ALL_PLATFORMS[@]}") ;;
  "")    PLATFORMS=("$(detect_platform)") ;;
  -*)    echo "Usage: $0 [--all | <platform>]" >&2; exit 2 ;;
  *)     PLATFORMS=("$1") ;;
esac

EXPECTED_HEADER_SHA256="$(sha256 < "$HEADER")"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

for platform in "${PLATFORMS[@]}"; do
  fetch "$platform"
done
