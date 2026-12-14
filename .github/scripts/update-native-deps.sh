#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
ENV_FILE="$ROOT/engine/native/versions.env"
DOWNLOADS="$(mktemp -d)"
trap 'rm -rf "$DOWNLOADS"' EXIT

KEYS="FFMPEG DAV1D FREETYPE FRIBIDI HARFBUZZ LIBASS MBEDTLS LIBXML2"

cd "$ROOT"
START="$(git rev-parse HEAD)"
BASE="$(gh api "repos/{owner}/{repo}" --jq .default_branch)"
git config user.name "github-actions[bot]"
git config user.email "41898282+github-actions[bot]@users.noreply.github.com"

page() {
  curl -fsSL --retry 3 --retry-delay 3 "$1"
}

newest() {
  sort -uV | tail -n1
}

github_release() {
  gh api "repos/$1/releases?per_page=100" --jq '.[] | select((.draft | not) and (.prerelease | not)) | .tag_name' \
    | sed -nE "s/^$2\$/\1/p" \
    | newest
}

current_version() {
  grep -E "^$1_VERSION=" "$ENV_FILE" | cut -d= -f2
}

latest_version() {
  case "$1" in
    FFMPEG)
      page https://ffmpeg.org/releases/ \
        | grep -oE 'ffmpeg-[0-9]+(\.[0-9]+)+\.tar\.xz' \
        | sed -E 's/^ffmpeg-//; s/\.tar\.xz$//' \
        | newest
      ;;
    DAV1D)
      page https://downloads.videolan.org/pub/videolan/dav1d/ \
        | grep -oE 'href="[0-9]+(\.[0-9]+)+/"' \
        | grep -oE '[0-9]+(\.[0-9]+)+' \
        | newest
      ;;
    FREETYPE)
      page https://download.savannah.gnu.org/releases/freetype/ \
        | grep -oE 'freetype-[0-9]+(\.[0-9]+)+\.tar\.xz' \
        | sed -E 's/^freetype-//; s/\.tar\.xz$//' \
        | newest
      ;;
    FRIBIDI)
      github_release fribidi/fribidi 'v([0-9]+(\.[0-9]+)+)'
      ;;
    HARFBUZZ)
      github_release harfbuzz/harfbuzz '([0-9]+(\.[0-9]+)+)'
      ;;
    LIBASS)
      github_release libass/libass '([0-9]+(\.[0-9]+)+)'
      ;;
    MBEDTLS)
      github_release Mbed-TLS/mbedtls 'mbedtls-(3\.6\.[0-9]+)'
      ;;
    LIBXML2)
      local series
      series="$(page https://download.gnome.org/sources/libxml2/ \
        | grep -oE 'href="[0-9]+\.[0-9]+/"' \
        | grep -oE '[0-9]+\.[0-9]+' \
        | newest)"
      page "https://download.gnome.org/sources/libxml2/$series/" \
        | grep -oE 'libxml2-[0-9]+(\.[0-9]+)+\.tar\.xz' \
        | sed -E 's/^libxml2-//; s/\.tar\.xz$//' \
        | newest
      ;;
  esac
}

tarball_url() {
  case "$1" in
    FFMPEG) echo "https://ffmpeg.org/releases/ffmpeg-$2.tar.xz" ;;
    DAV1D) echo "https://downloads.videolan.org/pub/videolan/dav1d/$2/dav1d-$2.tar.xz" ;;
    FREETYPE) echo "https://download.savannah.gnu.org/releases/freetype/freetype-$2.tar.xz" ;;
    FRIBIDI) echo "https://github.com/fribidi/fribidi/releases/download/v$2/fribidi-$2.tar.xz" ;;
    HARFBUZZ) echo "https://github.com/harfbuzz/harfbuzz/releases/download/$2/harfbuzz-$2.tar.xz" ;;
    LIBASS) echo "https://github.com/libass/libass/releases/download/$2/libass-$2.tar.xz" ;;
    MBEDTLS) echo "https://github.com/Mbed-TLS/mbedtls/releases/download/mbedtls-$2/mbedtls-$2.tar.bz2" ;;
    LIBXML2) echo "https://download.gnome.org/sources/libxml2/${2%.*}/libxml2-$2.tar.xz" ;;
  esac
}

is_newer() {
  [ "$1" != "$2" ] && [ "$(printf '%s\n%s\n' "$1" "$2" | sort -V | tail -n1)" = "$2" ]
}

open_pull_requests() {
  gh pr list --state open --json number,headRefName \
    --jq ".[] | select(.headRefName | startswith(\"$1\")) | .number"
}

update_dependency() {
  local key="$1" current="$2" latest="$3"
  local name branch prefix url file sha number

  name="$(echo "$key" | tr '[:upper:]' '[:lower:]')"
  prefix="native-deps/$name-"
  branch="$prefix$latest"

  url="$(tarball_url "$key" "$latest")"

  if git ls-remote --exit-code --heads origin "$branch" >/dev/null 2>&1; then
    if [ -n "$(gh pr list --state all --head "$branch" --json number --jq '.[].number')" ]; then
      echo "$key $latest already has a pull request, skipping"
      return
    fi
  else
    file="$DOWNLOADS/$(basename "$url")"
    if ! curl -fsSL --retry 5 --retry-delay 3 -o "$file" "$url"; then
      echo "warning: could not download $url" >&2
      return
    fi
    sha="$(sha256sum "$file" | cut -d' ' -f1)"

    git switch -q -C "$branch" "$START"
    sed -i -E "s/^${key}_VERSION=.*/${key}_VERSION=$latest/; s/^${key}_SHA256=.*/${key}_SHA256=$sha/" "$ENV_FILE"
    git add "$ENV_FILE"
    git commit -q -m "Update $name from $current to $latest"
    git push -q origin "$branch"
    git switch -q --detach "$START"
  fi

  gh pr create --base "$BASE" --head "$branch" \
    --title "Update $name from $current to $latest" \
    --body "Bumps \`${key}_VERSION\` in \`engine/native/versions.env\` from $current to $latest.

The checksum was computed from the tarball at $url. Compare it with the checksum or signature published by the project before merging.

Patches in \`engine/native/patches\` may need rework for the new version. Run the \`Build Lucky ARM64\` workflow on this branch to check that the native build still passes."

  for number in $(open_pull_requests "$prefix"); do
    if [ "$(gh pr view "$number" --json headRefName --jq .headRefName)" != "$branch" ]; then
      gh pr close "$number" --delete-branch --comment "Superseded by the update to $latest."
    fi
  done
}

for key in $KEYS; do
  current="$(current_version "$key")"
  latest="$(latest_version "$key" || true)"
  if [ -z "$latest" ]; then
    echo "warning: could not find the latest $key version" >&2
    continue
  fi
  if is_newer "$current" "$latest"; then
    echo "$key: $current -> $latest"
    update_dependency "$key" "$current" "$latest"
  else
    echo "$key: $current is up to date"
  fi
done
