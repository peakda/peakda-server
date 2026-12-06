#!/bin/bash
# 관리자 화면(peakda-admin 저장소의 정적 빌드) 배포 전용 SSH 키의 forced command. 환경마다 키를 따로 두고
# authorized_keys 에서 그 키가 배포할 수 있는 환경을 인자로 묶는다. dev 키가 새도 prod 화면은 바꿀 수 없다.
#   restrict,command="/opt/peakda/deploy-admin-gate.sh prod" ssh-ed25519 AAAA... peakda-admin-deploy-prod
#   restrict,command="/opt/peakda/deploy-admin-gate.sh dev" ssh-ed25519 AAAA... peakda-admin-deploy-dev
#
# "deploy-admin <prod|dev> <40자리 커밋 SHA>" 만 받는다. 빌드 결과(dist 안의 파일)를 tar.gz 로 묶어 stdin 으로 보낸다.
#   tar -C dist -czf - . | ssh peakda-admin "deploy-admin prod <sha>"
#
# /opt/peakda/admin/<env>/releases/<sha> 에 풀고 current 링크를 바꾼다. Caddy 는 /srv/admin/<env>/current 를 서빙한다.
# 링크는 상대 경로라 컨테이너 안(/srv/admin)에서도 그대로 풀린다. 최근 릴리스 5개만 남긴다.
# 키가 새어도 셸을 얻거나 이 디렉터리 밖에 파일을 쓸 수 없다.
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

# 일반 파일과 디렉터리만 받는다. 링크·장치 파일, 절대 경로, '..' 가 든 항목은 풀기 전에 거절한다.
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

# 새 링크를 만들고 rename 으로 바꿔 끼운다. 바꾸는 순간에도 current 가 없는 때가 없다.
ln -sfn "releases/$sha" "$ENV_DIR/current.new"
mv -T "$ENV_DIR/current.new" "$ENV_DIR/current"
log "$env → $sha"

# 지금 쓰는 릴리스를 빼고 오래된 것부터 지운다.
mapfile -t old < <(ls -1t "$RELEASES" | grep -E '^[0-9a-f]{40}$' | grep -vx "$sha" | tail -n +"$KEEP_RELEASES")
for name in "${old[@]}"; do
  rm -rf "${RELEASES:?}/$name"
done
