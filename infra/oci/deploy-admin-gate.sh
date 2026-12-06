#!/bin/bash
# 관리자 화면 배포 키의 forced command. 인자는 그 키가 배포할 수 있는 환경(prod|dev)이다.
# 사용법: tar -C dist -czf - . | ssh <host> "deploy-admin <prod|dev> <커밋 SHA>"
# 키 등록과 되돌리기는 operations.md "관리자 화면".
set -euo pipefail

ADMIN_DIR=/opt/peakda/admin
# 관리자 빌드는 수 MB·수백 파일이다. 같은 디스크의 DB 를 지키려고 받은 크기·푼 크기·항목 수 모두 상한을 둔다.
MAX_BYTES=$((50 * 1024 * 1024))
MAX_UNPACKED_BYTES=$((200 * 1024 * 1024))
MAX_ENTRIES=20000
UPLOAD_TIMEOUT=120
KEEP_RELEASES=5

log() { echo "[deploy-admin] $(date -Is) $*"; }
die() {
  log "ERROR: $*" >&2
  exit 1
}

ALLOWED_ENV="${1:-}"
[[ "$ALLOWED_ENV" =~ ^(prod|dev)$ ]] || die "authorized_keys 의 command 에 이 키가 배포할 환경(prod|dev)을 적는다"

read -r cmd env sha extra <<< "${SSH_ORIGINAL_COMMAND:-}"
if [[ "$cmd" != deploy-admin || ! "${env:-}" =~ ^(prod|dev)$ || ! "${sha:-}" =~ ^[0-9a-f]{40}$ || -n "${extra:-}" ]]; then
  die "허용되지 않은 명령이다: deploy-admin <prod|dev> <sha> 만 받는다"
fi
[[ "$env" == "$ALLOWED_ENV" ]] || die "이 키는 $ALLOWED_ENV 만 배포할 수 있다"

ENV_DIR="$ADMIN_DIR/$env"
RELEASES="$ENV_DIR/releases"
mkdir -p "$RELEASES"

# 같은 환경에 배포 두 개가 겹치면 링크가 엉킨다.
exec 9> "$ENV_DIR/.lock"
flock -n 9 || die "$env 배포가 이미 진행 중이다"

# 강제 종료된 배포가 남긴 작업 디렉터리를 치운다(점으로 시작해 아래 정리 대상에 안 잡힌다).
find "$RELEASES" -maxdepth 1 -name '.incoming-*' -mmin +60 -exec rm -rf {} +

umask 022
WORK="$(mktemp -d "$RELEASES/.incoming-XXXXXX")"
trap 'rm -rf "$WORK"' EXIT

# 상한보다 1바이트 더 읽어 보고 넘치면 거절한다. 입력을 닫지 않는 연결이 잠금을 쥐고 있지 못하게 시간도 제한한다.
timeout "$UPLOAD_TIMEOUT" head -c "$((MAX_BYTES + 1))" > "$WORK/dist.tar.gz" \
  || die "빌드를 ${UPLOAD_TIMEOUT}초 안에 다 받지 못했다"
size="$(stat -c %s "$WORK/dist.tar.gz")"
((size > 0)) || die "stdin 으로 받은 빌드가 없다"
((size <= MAX_BYTES)) || die "빌드가 ${MAX_BYTES} 바이트를 넘는다"

# 압축을 풀면 크기가 수백 배가 될 수 있다. 풀기 전에 푼 크기와 항목 수를 센다(상한까지만 읽는다).
unpacked="$( (gzip -dc "$WORK/dist.tar.gz" 2> /dev/null || true) | head -c "$((MAX_UNPACKED_BYTES + 1))" | wc -c)"
((unpacked <= MAX_UNPACKED_BYTES)) || die "푼 크기가 ${MAX_UNPACKED_BYTES} 바이트를 넘는다"
entries="$( (tar -tzf "$WORK/dist.tar.gz" 2> /dev/null || true) | head -n "$((MAX_ENTRIES + 1))" | wc -l)"
((entries <= MAX_ENTRIES)) || die "항목이 ${MAX_ENTRIES} 개를 넘는다"

listing="$(tar -tzvf "$WORK/dist.tar.gz")" || die "tar.gz 형식이 아니다"
while IFS= read -r line; do
  [[ -z "$line" ]] && continue
  [[ "${line:0:1}" == "-" || "${line:0:1}" == "d" ]] || die "파일·디렉터리가 아닌 항목이 있다: $line"
done <<< "$listing"
while IFS= read -r name; do
  [[ -z "$name" ]] && continue
  [[ "$name" != /* ]] || die "절대 경로 항목이 있다: $name"
  [[ "/$name/" != */../* ]] || die "'..' 가 든 항목이 있다: $name"
done <<< "$(tar -tzf "$WORK/dist.tar.gz")"

mkdir "$WORK/out"
tar -xzf "$WORK/dist.tar.gz" -C "$WORK/out" --no-same-owner --no-same-permissions
[[ -f "$WORK/out/index.html" ]] || die "index.html 이 없다. dist 안에서 묶었는지 확인한다"
# 아카이브의 권한(예: 0000 디렉터리)이 남으면 Caddy 가 못 읽거나 나중 정리의 rm 이 실패한다.
chmod -R u+rwX,go+rX "$WORK/out"

# 같은 커밋을 다시 배포하면 이미 있는 릴리스를 그대로 쓴다. 지우고 다시 풀면 그사이 current 가 빈 곳을 가리킨다.
target="$RELEASES/$sha"
if [[ -d "$target" ]]; then
  log "$sha 는 이미 있다. 링크만 바꾼다"
else
  mv "$WORK/out" "$target"
fi
# 정리와 되돌리기가 배포 순서로 보도록 빌드 시각 대신 배포 시각을 남긴다.
touch "$target"

# rename 으로 바꿔 current 가 비는 순간이 없게 한다. 상대 경로라 컨테이너 안(/srv/admin)에서도 풀린다.
ln -sfn "releases/$sha" "$ENV_DIR/current.new"
mv -T "$ENV_DIR/current.new" "$ENV_DIR/current"
log "$env → $sha"

mapfile -t old < <(ls -1t "$RELEASES" | grep -E '^[0-9a-f]{40}$' | grep -vx "$sha" | tail -n +"$KEEP_RELEASES")
for name in "${old[@]}"; do
  rm -rf "${RELEASES:?}/$name"
done
