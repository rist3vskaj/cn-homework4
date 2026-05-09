#!/usr/bin/env bash
set -euo pipefail

OUT_DIR="${1:-client-files}"
COUNT="${2:-10}"
SIZE_MB="${3:-100}"

mkdir -p "$OUT_DIR"
echo "Generating ${COUNT} file(s), ${SIZE_MB}MB each in $OUT_DIR"

for i in $(seq 1 "$COUNT"); do
  file="$OUT_DIR/file_${i}.bin"
  if [[ -f "$file" ]]; then
    echo "Skip existing $file"
    continue
  fi
  dd if=/dev/urandom of="$file" bs=1m count="$SIZE_MB" status=progress
done

echo "Done."
