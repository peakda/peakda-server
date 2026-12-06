#!/bin/bash
# 배포 키의 forced command. "deploy <커밋 SHA> <GitHub actor>" 만 deploy.sh 로 넘긴다(stdin 의 GHCR 토큰도 그대로).
set -euo pipefail

read -r cmd sha actor extra <<< "${SSH_ORIGINAL_COMMAND:-}"

if [[ "$cmd" != deploy || ! "$sha" =~ ^[0-9a-f]{40}$ || ! "${actor:-}" =~ ^[A-Za-z0-9][A-Za-z0-9-]*(\[bot\])?$ || -n "${extra:-}" ]]; then
  echo "허용되지 않은 명령이다: deploy <sha> <actor> 만 받는다" >&2
  exit 1
fi

exec /opt/peakda/deploy.sh "$sha" "$actor"
