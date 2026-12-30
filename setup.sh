#!/bin/bash
set -eu
mkdir -p "${CHAIN_TOOLS:-$PWD/.tools}"
cd "${CHAIN_TOOLS:-$PWD/.tools}"
fetch() {
  if ! echo "$2  $1" | "$3" -c --status 2>/dev/null; then
    curl -fSL --retry 2 "$4" -o "$1"
  fi
  echo "$2  $1" | "$3" -c
  unzip -oq "$1"
}
base=https://dl.google.com/android/repository
fetch platform-35_r02.zip 0bb560a90a7a2cbd0dd8348224d518b638fe7949 sha1sum "$base/platform-35_r02.zip"
fetch build-tools_r35_linux.zip 2cfaa0bbb2336e9ec18ed3ecea84fa2e2af607bc sha1sum "$base/build-tools_r35_linux.zip"
fetch kotlin.zip 0352c0a45bd22f80f6b26e485cd04da8047baa5de54865281fb9f89a4a7bcf2a sha256sum https://github.com/JetBrains/kotlin/releases/download/v2.0.21/kotlin-compiler-2.0.21.zip
kotlinc/bin/kotlinc -version
