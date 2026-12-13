#!/usr/bin/env bash
set -euo pipefail

VERSION="${OPENTUI_VERSION:-0.9.17}"
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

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

PLATFORM="${1:-$(detect_platform)}"
ASSET="opentui-native-v${VERSION}-${PLATFORM}.zip"
DEST="${ROOT_DIR}/native/lib/${PLATFORM}"
TMP_ZIP="$(mktemp -t "opentui-native.XXXXXX.zip")"
trap 'rm -f "$TMP_ZIP"' EXIT

mkdir -p "$DEST"

URL="https://github.com/anomalyco/opentui/releases/download/v${VERSION}/${ASSET}"
echo "Downloading ${URL}..."
curl -fsSL "$URL" -o "$TMP_ZIP"
unzip -o -q "$TMP_ZIP" -d "$DEST"

echo "Installed OpenTUI native library v${VERSION} (${PLATFORM}) into ${DEST}"
ls -lh "$DEST" | grep -E "opentui\.(dylib|so|dll|h)" || true
