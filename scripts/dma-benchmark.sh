#!/usr/bin/env bash
set -euo pipefail

CONFIG="${1:-client.properties}"
TMP_D="${CONFIG}.tmp"

run_client() {
  local mode="$1"
  cp "$CONFIG" "$TMP_D"
  if [[ "$mode" == "dma" ]]; then
    sed -i '' 's/^useDma=.*/useDma=true/' "$TMP_D"
  else
    sed -i '' 's/^useDma=.*/useDma=false/' "$TMP_D"
  fi
  /usr/bin/time -p mvn -q -Dmaven.repo.local=.m2 -DskipTests exec:java -Dexec.args="client $TMP_D"
}

echo "=== DMA run ==="
run_client dma
echo
echo "=== non-DMA run ==="
run_client nodma

rm -f "$TMP_D"
