# peakda prod — OCI 서버 운영

AWS 무료 플랜 크레딧이 2026-10-14 전후로 소진되어 prod 를 OCI Always Free 서버 한 대로 옮긴다.

| 항목 | 값 |
|---|---|
| 서버 | OCI 오사카 `VM.Standard.A1.Flex` 2 OCPU / 12GB (ARM64), Ubuntu 24.04, 부트 200GB |
| 같은 서버의 다른 서비스 | 있음(최대 5GB). peakda prod 는 compose 메모리 상한 합계 2,560MB |
| 구성 | Caddy(HTTPS) · 앱 · PostgreSQL 16 · Redis · Alloy(앱 지표·로그 수집), `/opt/peakda` (ubuntu 소유, 750) |
| 관측 | Alloy → Grafana Cloud(`env="prod"`). 대시보드·알림은 `infra/grafana/apply.py`. 아래 "대시보드·알림" |
| 이미지 | `ghcr.io/peakda/peakda-server:<커밋 SHA>` (ARM64) |
| 배포 | `.github/workflows/deploy-prod-oci.yml` → SSH(배포 전용 키, `deploy-gate.sh` 로만 실행) → `deploy.sh` |
| 미디어 | OCI Object Storage `peakda-prod-media`(공개 읽기). `cdn.peakda.com` → Caddy → `media-cache`(nginx 디스크 캐시 2GB) → Object Storage |
| 미니게임 | `play.peakda.com` → Caddy → Cloudflare Workers `play-peakda.peakda.workers.dev`(웹소켓 `/ws` 포함). 게임 코드·배포는 별도 프로젝트 |
| 관리자 화면 | `admin.peakda.com`·`admin-dev.peakda.com` → Caddy 정적 서빙(`/opt/peakda/admin`). 아래 "관리자 화면" |
| 새해 일출 이벤트 | `sunrise.peakda.com` → Caddy → `peakda-sunrise` 컨테이너(`/opt/peakda-sunrise`, 별도 compose). 코드·배포는 `peakda/peakda-sunrise` 저장소 |
| 겨울 이벤트 | `winter.peakda.com` → Caddy → `peakda-winter` 컨테이너(`/opt/peakda-winter`, 별도 compose). 코드·배포는 `peakda/peakda-winter` 저장소. 두 이벤트 앱의 절차는 아래 "이벤트 앱" |
| 본 사이트 | `www.peakda.com`·`landing.peakda.com` → Caddy → `peakda-front` 컨테이너(`/opt/peakda-front`, 별도 compose, 상한 512MB). `peakda.com` 은 www 로 보낸다. 코드·배포는 `peakda/peakda-front` 저장소. 아래 "본 사이트" |
| 개발 서버 | `api-dev.peakda.com` 블록은 `/opt/peakda-dev/Caddy.public` 에 있고, 운영 배포가 Caddyfile 에 덧붙여 함께 검증한다 |
| 백업 | 6시간마다 PostgreSQL 덤프·Redis 스냅샷 → `peakda-prod-backup`(30일 보관) |
| DNS | 가비아 DNS (등록처와 같은 곳) |

`/opt/peakda` 파일

| 파일 | 출처 | 비고 |
|---|---|---|
| `docker-compose.yml`, `Caddyfile`, `media-cache.conf.template`, `alloy-config.alloy`, `backup.sh` | 배포 때 그 커밋에서 자동 갱신 | |
| `deploy.sh`, `deploy-gate.sh`, `deploy-admin-gate.sh` | 수동 복사 | 실행 중 덮어쓰지 않기 위해 자동 갱신하지 않는다 |
| `admin/<prod\|dev>/` | `deploy-admin-gate.sh` | 관리자 화면 릴리스(`releases/<sha>`)와 `current` 링크 |
| `.env` | `render-env.sh` 로 생성 | 권한 600. `APP_IMAGE` 줄만 `deploy.sh` 가 관리한다 |
| `data/`, `logs/` | 서버 | PostgreSQL·Redis 데이터, 백업 로그 |

Always Free 범위를 지킨다. 새 자원을 만들 때는 예산 알림과 무료 한도(블록 스토리지 200GB, Object Storage 20GB·월 5만 요청, A1 4 OCPU·24GB 합계)를 먼저 확인한다.

## 1. 초기 설정 (다운타임 없음)

명령은 저장소 루트에서 실행한다. `HOST=<prod 서버 IP>` (GitHub `production` 환경 변수 `OCI_HOST` 와 같은 값)

### 1-1. 서버 파일

```sh
ssh ubuntu@$HOST 'mkdir -p /opt/peakda/data /opt/peakda/logs'
scp infra/oci/{deploy.sh,deploy-gate.sh,backup.sh,docker-compose.yml,Caddyfile,media-cache.conf.template,alloy-config.alloy} ubuntu@$HOST:/opt/peakda/
ssh ubuntu@$HOST 'chmod 750 /opt/peakda/*.sh'
```

### 1-2. 배포 전용 SSH 키

키는 `deploy-gate.sh` 만 실행할 수 있다(`restrict` 로 포워딩·터미널도 막는다).

```sh
ssh-keygen -t ed25519 -N '' -C peakda-deploy -f ~/.ssh/peakda_deploy
ssh ubuntu@$HOST "echo 'restrict,command=\"/opt/peakda/deploy-gate.sh\" $(cat ~/.ssh/peakda_deploy.pub)' >> ~/.ssh/authorized_keys"

# 호스트 키는 서버에서 직접 본 지문과 비교한 뒤 등록한다
ssh ubuntu@$HOST 'ssh-keygen -lf /etc/ssh/ssh_host_ed25519_key.pub'
ssh-keyscan -t ed25519 $HOST 2>/dev/null | tee /dev/stderr | ssh-keygen -lf -

gh secret set OCI_DEPLOY_SSH_KEY --env production < ~/.ssh/peakda_deploy
ssh-keyscan -t ed25519 $HOST 2>/dev/null | gh secret set OCI_SSH_KNOWN_HOSTS --env production
gh variable set OCI_HOST --env production --body $HOST
rm ~/.ssh/peakda_deploy   # GitHub 에만 남긴다
```

### 1-3. Object Storage

```sh
NS=$(oci os ns get --query data --raw-output)
C=<compartment OCID>
oci os bucket create -c $C --name peakda-prod-media --public-access-type ObjectRead
oci os bucket create -c $C --name peakda-prod-backup
# 겨울 쿠폰 응모 캡처. 공개 접근을 켜지 않는다. 서버 .env 의 STORAGE_PRIVATE_BUCKET 이 비어 있으면 응모 API 가 503 을 준다.
oci os bucket create -c $C --name peakda-prod-private --public-access-type NoPublicAccess
oci os object-lifecycle-policy put -bn peakda-prod-backup --force --items \
  '[{"name":"expire-30d","action":"DELETE","timeAmount":30,"timeUnit":"DAYS","isEnabled":true}]'
# S3 호환 키. 사용자당 2개까지라 이름을 남겨 둔다. secret 은 이때 한 번만 보인다.
oci iam customer-secret-key create --user-id <user OCID> --display-name peakda-prod-storage
```

미디어 복사와 대조 (AWS 계정이 닫히기 전에, 컷오버 직전에 한 번 더 `sync` 한다)

```sh
MEDIA=~/peakda-media    # 저장소 밖
aws s3 sync s3://peakda-prod-media-<AWS 계정 ID> $MEDIA
AWS_ACCESS_KEY_ID=<key> AWS_SECRET_ACCESS_KEY=<secret> AWS_REQUEST_CHECKSUM_CALCULATION=when_required \
  aws s3 sync $MEDIA s3://peakda-prod-media --region ap-osaka-1 \
  --endpoint-url https://$NS.compat.objectstorage.ap-osaka-1.oraclecloud.com
# 양쪽 개수·총 크기가 같아야 한다
aws s3 ls s3://peakda-prod-media-<AWS 계정 ID> --recursive --summarize | tail -2
oci os object list -bn peakda-prod-media --all --query 'length(data)'
```

### 1-4. `.env`

AWS prod SSM 값을 그대로 읽고 AWS 전용 항목만 바꾼다. `JWT_SECRET`·OAuth·FCM 키는 원래 값 그대로 옮겨야 한다.

```sh
OCI_STORAGE_ACCESS_KEY=<key> OCI_STORAGE_SECRET_KEY=<secret> ACME_EMAIL=<메일> \
  infra/oci/render-env.sh ~/peakda-oci.env ghcr.io/peakda/peakda-server:<배포할 커밋 SHA>
scp ~/peakda-oci.env ubuntu@$HOST:/opt/peakda/.env && ssh ubuntu@$HOST chmod 600 /opt/peakda/.env
rm ~/peakda-oci.env
```

`.env` 를 통째로 새로 쓰므로 나중에 붙인 값(운영 "Grafana Cloud 연결" 의 GRAFANA_CLOUD_*)은 다시 넣어야 한다.

### 1-5. 백업 cron

```sh
ssh ubuntu@$HOST '(crontab -l 2>/dev/null; echo "0 */6 * * * /opt/peakda/backup.sh >> /opt/peakda/logs/backup.log 2>&1") | crontab -'
```

### 1-6. DNS 를 가비아로 (전파에 최대 48시간)

1. 가비아 DNS 관리 툴에 Route53 레코드(`aws route53 list-resource-record-sets --hosted-zone-id <hosted-zone-id>`)를
   **지금 대상 그대로** 옮긴다. `api` 는 ALB DNS 이름으로 CNAME, `cdn` 은 CloudFront 도메인으로 CNAME, apex·www 는 Vercel 값.
   ACM 검증용 CNAME 은 옮기지 않는다. TTL 은 가비아가 허용하는 가장 짧은 값으로 둔다(컷오버·롤백 반영 속도를 정한다)
2. 가비아에서 도메인 네임서버를 Route53 에서 가비아 DNS 로 바꾼다
3. `dig NS peakda.com +short` 가 가비아를 가리키고 `dig api.peakda.com` 이 그대로 ALB 로 풀리면 끝

## 2. 컷오버 (다운타임 20~30분)

데이터 이관은 `infra/scripts/migrate-data.sh`(PR #117)로 한다. 절차의 근거는 `infra/scripts/data-migration.md`.
RDS·ElastiCache 는 프라이빗이라 원본 쪽은 RDS 접근이 이미 허용된 dev EC2 에서 실행한다.

```sh
# 2-0. 서버에 PostgreSQL·Redis 만 먼저 띄운다 (앱은 아직)
ssh ubuntu@$HOST 'cd /opt/peakda && docker compose up -d postgres redis'

# 2-1. 원본 동결 + 안전망 (다운타임 시작)
aws application-autoscaling register-scalable-target --service-namespace ecs \
  --resource-id service/peakda-prod/peakda-prod --scalable-dimension ecs:service:DesiredCount \
  --min-capacity 0 --max-capacity 0
aws ecs update-service --cluster peakda-prod --service peakda-prod --desired-count 0 > /dev/null
aws ecs wait services-stable --cluster peakda-prod --services peakda-prod
aws rds create-db-snapshot --db-instance-identifier peakda-prod --db-snapshot-identifier peakda-prod-pre-oci

# 2-2. 컷오버 동안만 dev EC2 가 ElastiCache 에 닿게 한다 (legacy 라 terraform 과 어긋나도 된다)
aws ec2 authorize-security-group-ingress --group-id <peakda-prod-redis-sg> \
  --protocol tcp --port 6379 --source-group <peakda-dev-app-sg>
```

2-3. dev EC2 에서 export (SSM Session Manager 로 접속)

```sh
git clone --depth 1 -b feature/117 https://github.com/peakda/peakda-server.git /tmp/mig
docker build -f /tmp/mig/infra/scripts/Dockerfile.data-migration --build-arg PG_MAJOR=16 \
  -t peakda-data-migration /tmp/mig/infra/scripts
# SOURCE_* 값은 data-migration.md "준비" 대로 로컬에서 구해 세션에 export 한다
docker run --rm --network host -v /tmp/out:/work/out -e SOURCE_PGHOST -e SOURCE_PGUSER -e SOURCE_PGPASSWORD \
  -e SOURCE_PGSSLMODE -e SOURCE_REDIS_URL peakda-data-migration export --dir /work/out
# 마지막 줄의 --expect-sums 값을 적어 둔다. 산출물은 S3 를 거쳐 로컬로 받는다
aws s3 cp /tmp/out s3://peakda-dev-storage-<AWS 계정 ID>/postgres/oci-cutover/ --recursive
```

2-4. OCI 서버에서 import

```sh
aws s3 cp s3://peakda-dev-storage-<AWS 계정 ID>/postgres/oci-cutover/ ~/peakda-mig/ --recursive
scp -r ~/peakda-mig ubuntu@$HOST:/opt/peakda/data/migration
ssh ubuntu@$HOST
  git clone --depth 1 -b feature/117 https://github.com/peakda/peakda-server.git /tmp/mig
  docker build -f /tmp/mig/infra/scripts/Dockerfile.data-migration --build-arg PG_MAJOR=16 \
    -t peakda-data-migration /tmp/mig/infra/scripts
  # .env 를 셸로 source 하지 않는다. 공백이 든 값(JAVA_OPTS)이 명령으로 실행된다.
  export TARGET_PGPASSWORD="$(sed -n 's/^SPRING_DATASOURCE_PASSWORD=//p' /opt/peakda/.env)"
  docker run --rm --network peakda_default -v /opt/peakda/data/migration:/work/out \
    -e TARGET_PGHOST=postgres -e TARGET_PGUSER=peakda -e TARGET_PGPASSWORD \
    -e TARGET_PGSSLMODE=disable -e TARGET_REDIS_URL=redis://redis:6379 \
    peakda-data-migration import --dir /work/out --expect-sums <2-3 의 값>
```

`PostgreSQL: 원본 지문과 일치`, `Redis 되읽기: Redis 일치` 가 나와야 한다. 아니면 멈추고 롤백한다.

```sh
# 2-5. dev EC2 에서 export 이후 원본에 쓰기가 없었는지 확인
docker run --rm --network host -v /tmp/out:/work/out -e SOURCE_PGHOST -e SOURCE_PGUSER -e SOURCE_PGPASSWORD \
  -e SOURCE_PGSSLMODE -e SOURCE_REDIS_URL peakda-data-migration verify --dir /work/out --side source
```

2-6. 가비아 DNS 에서 `api`·`cdn` 을 서버 IP 로 가는 A 레코드로 바꾼다.
2-7. GitHub Actions 에서 **Deploy Production (OCI)** 를 실행한다(`gh workflow run deploy-prod-oci.yml --ref main`).
     Caddy 가 이때 인증서를 받으므로 2-6 이 먼저다. 워크플로는 서버 IP 로 고정해 헬스체크한다.
2-8. 앱에서 로그인 유지, 명소 목록, 이미지 표시·업로드를 확인한다. 여기까지가 다운타임이다.
2-9. 옛 DNS TTL 이 지난 뒤 2-5 를 한 번 더 돌려 옛 주소로 들어간 쓰기가 없는지 확인한다.

## 3. 롤백

- **2-7 전**: 가비아 레코드를 원래 대상(ALB·CloudFront)으로 되돌리고, 오토스케일링 2~8·desired 2 로 ECS 를 올린다.
  원본은 읽기만 했으므로 무손실이다
- **2-7 뒤(서버가 쓰기를 받은 뒤)**: 서버 앱을 멈추고(`docker compose stop app caddy`), 같은 도구로 방향을 바꿔
  서버 → RDS 로 옮긴 뒤 위와 같이 되돌린다(`data-migration.md` 의 롤백)

## 4. 정리 (전환 확인 후)

- [x] `deploy-prod.yml`(ECS)을 지우고 `deploy-prod-oci.yml` 을 운영 배포로 둔다 (2026-12-05)
- [ ] AWS 계정이 닫히기 전에 RDS 최종 스냅샷의 덤프와 서버 백업 한 부를 **Oracle·AWS 밖**에 보관한다
- [x] 서버의 `/opt/peakda/data/migration` 과 로컬 `~/peakda-mig`, `~/peakda-media` 를 지운다(개인정보) (2026-12-05)
- [ ] dev EC2 의 `/tmp/out`, S3 `postgres/oci-cutover/` 를 지운다. AWS 계정이 닫히면 함께 사라진다

## 운영

| 할 일 | 명령 |
|---|---|
| 상태 | `ssh ubuntu@$HOST 'cd /opt/peakda && docker compose ps && free -m'` |
| 대시보드 | Grafana `peakda / 운영 개요` (아래 "대시보드·알림") |
| 로그 | Grafana Cloud Explore (아래 "로그 보기"). 급할 때는 `ssh ubuntu@$HOST 'cd /opt/peakda && docker compose logs --tail 200 app'` |
| 수집기 상태 | `ssh ubuntu@$HOST 'cd /opt/peakda && docker compose logs --tail 50 alloy'` (warn 이상만 찍힌다) |
| DB 접속 | `ssh -L 15432:127.0.0.1:5432 ubuntu@$HOST` 후 `psql -h 127.0.0.1 -p 15432 -U peakda peakda` |
| 백업 확인 | `oci os object list -bn peakda-prod-backup --all --query 'data[-4:].name'` |
| 스크립트 갱신 | `deploy.sh`·`deploy-gate.sh`·`deploy-admin-gate.sh` 가 바뀌면 **그 커밋을 배포하기 전에** 1-1(관리자 게이트는 "관리자 화면" 2)의 `scp` 를 다시 한다 |
| 설정 반영 | 배포가 `Caddyfile`·`media-cache.conf.template`·`alloy-config.alloy` 를 받아 반영한다. Caddyfile 은 쓰기 전에 검증하고 틀리면 배포를 멈춘다. 반영에 성공한 설정만 `/opt/peakda/.applied/` 에 해시로 남겨, 반영 전에 실패한 배포를 다시 돌려도 빠지지 않는다. 이 기록이 없는 첫 배포에서는 Caddy reload 와 미디어 캐시·수집기 재시작이 한 번씩 일어난다(cdn 이 몇 초 끊길 수 있다) |

### 로그 보기 (Grafana Cloud)

Grafana Cloud → Explore → Loki 데이터 소스(`grafanacloud-<스택>-logs`)에서 시간 범위를 고르고 아래 쿼리를 쓴다.
보존 기간은 스택 설정상 31일이다(무료 플랜 안내는 14일). 운영 개요 대시보드의 "요청 ID" 칸에 값을 넣어도 된다.
컨테이너 json-file 로그는 배포로 컨테이너가 바뀌면 지워지지만 Loki 로 이미 보낸 로그는 남는다.

| 보고 싶은 것 | 쿼리 |
|---|---|
| 앱 에러 (스택트레이스 포함) | `{env="prod", container="peakda-app", level="ERROR"}` |
| 경고까지 | `{env="prod", container="peakda-app", level=~"ERROR\|WARN"}` |
| 요청 하나의 전체 흐름 (앱 + Caddy) | `{env="prod"} \| request_id="<ID>"` |
| 5xx 응답 | `{env="prod", container="peakda-caddy"} \| status=~"5.."` |
| 특정 로거 | `{env="prod", container="peakda-app"} \| logger=~".*scheduler.*"` |
| 본문 검색 | `{env="prod", container="peakda-app"} \|= "FCM"` |

- 요청 ID 는 Caddy 가 요청마다 만들어 앱에 넘기고, 앱이 로그(`requestId`)와 응답 헤더 `X-Request-Id` 에 싣는다.
  클라이언트가 오류 화면에 이 값을 보여 주면 제보 하나로 바로 찾을 수 있다. `@Async` 작업(알림 발송·수동 잡)도 같은 ID 를 잇는다
- 라벨은 `env`·`container`·`level` 만 있다. `request_id`·`logger`·`thread`·`status` 는 structured metadata 라 `|` 뒤에서 거른다
- 같은 서버의 다른 서비스 로그는 보내지 않는다(compose 프로젝트 `peakda` 컨테이너만 수집)
- 외부로 나가는 로그에서 개인정보를 가린다. Caddy 접근 로그는 IP 를 /24(IPv6 /48) 대역까지만 남기고 쿼리의
  `lat`·`lng`·`min/maxLat`·`min/maxLng`·`email`·`code`·`state` 를 지운다(`Caddyfile`). 앱 로그는 토큰·OAuth 코드를 가리고
  좌표를 소수 둘째 자리(약 1km), 이메일을 첫 글자+도메인으로 줄인다(`SensitiveLogMasker`). PostgreSQL 느린 쿼리의
  바인드 값 줄은 버린다(`alloy-config.alloy`). 새 API 에 위치·연락처 파라미터를 추가하면 이 세 곳을 같이 본다

### 대시보드·알림

정의는 `infra/grafana/apply.py` 가 원본이다. Grafana UI 에서 고친 내용은 다음 반영 때 덮어쓴다(알림 규칙·경로는 UI 에서 읽기 전용).

| 대시보드 | 보는 것 |
|---|---|
| `peakda / 운영 개요` | 상태 타일(앱 상태·5xx 비율·가장 느린 API p95·에러 로그·잡 실패·스케줄러 마지막 성공·쿼터 소진·힙·DB 대기·서버 메모리 여유·루트 디스크·Grafana 한도). 타일을 누르면 관련 로그·대시보드로 간다. "요청 ID" 칸에 `X-Request-Id` 를 넣으면 그 요청의 앱·Caddy 로그 |
| `peakda / 배치 잡` | 잡별 마지막 성공 후 경과·24시간 성공/실패/스킵·소요 p95. 잡 이름을 누르면 그 잡의 로그 |
| `peakda / 외부 API` | 쿼터 소비·소진·레이트리밋 차단, 외부 API 로그 |

알림은 이메일 하나로 받는다. 제목이 `[긴급]`·`[경고]`·`[정보]` 로 시작하고 해소되면 `[해소]` 가 붙는다.
긴급은 30초 안에 보내고 1시간마다 다시 보낸다. 나머지는 30분 단위로 묶고 12시간마다 다시 보낸다.

| 심각도 | 알림 |
|---|---|
| 긴급 | 앱 다운 또는 지표 수집 끊김 (서버·수집기가 멈춰도 울린다) |
| 경고 | 5xx 비율 5% 초과, 앱 에러 로그 급증, 배치 잡 실패, 스케줄러 정지 의심(6시간 동안 성공한 잡 없음), DB 커넥션 대기, 힙 90% 초과, 서버 메모리 여유 10% 미만, 루트 디스크 85% 초과 |
| 정보 | 외부 API 쿼터 소진, Grafana 지표·로그 한도 70% 초과 |

잡별 미실행 감시는 Spring Batch 이관(PEAK-111) 때 잡별 주기 기준으로 다시 만든다.

```sh
# 반영. 토큰은 ~/.config/peakda/grafana-token (서비스 계정 peakda-provisioning, Admin)
GRAFANA_URL=https://<스택>.grafana.net PEAKDA_ALERT_EMAILS=<받을 메일>[,<메일>] infra/grafana/apply.py
infra/grafana/apply.py --dry-run     # 반영하지 않고 build/grafana 에 JSON 만 만든다
```

**무료 한도 (지표 활성 시계열 10,000 · 로그 월 50GB)**
- 수집기는 대시보드·알림이 쓰는 지표만 허용 목록으로 보낸다(`alloy-config.alloy`). 앱은 600 개 넘게 내고 계속 늘지만
  200 개 안팎만 나간다(2026-10-05 실측 155 개 + 기동 시 미리 만드는 잡 카운터). 패널·알림에 새 지표를 쓰려면 허용 목록에 먼저 넣는다
- 스케줄러 지표의 잡 이름 라벨은 `job_name` 이다(`job` 은 스크레이프 대상 `peakda-server`)
- 로그는 컨테이너마다 초당 100줄을 넘는 만큼 버린다. 에러가 루프를 돌아도 한도를 태우지 않게 하려는 것이다
- 운영 개요의 "지표 한도 사용"·"로그 월 한도 사용" 타일과 한도 70% 알림으로 본다. 늘었다면 Grafana 의
  Cardinality management 대시보드에서 어느 지표인지 찾는다

### Grafana Cloud 연결

Loki·Mimir 주소와 사용자 ID 는 스택 고유 값이라 저장소에 두지 않는다. grafana.com → 스택 → Prometheus·Loki 의 Details 에서 본다. 토큰은 grafana.com 의 Access Policy `peakda-prod-collector`
(realm: peakda 스택, scope: `metrics:write`·`logs:write`)에서 발급한다. 토큰 원본은 서버 `.env` 와 발급한 사람의
`~/.config/peakda/grafana-collector-token`(600) 뿐이고 저장소·AWS 에는 두지 않는다. 잃어버리면 같은 정책에서 새로 발급한다.

```sh
# 1. deploy.sh 가 바뀐 커밋이면 배포 전에 올린다(위 "스크립트 갱신")
scp infra/oci/deploy.sh ubuntu@$HOST:/opt/peakda/ && ssh ubuntu@$HOST 'chmod 750 /opt/peakda/*.sh'

# 2. .env 의 GRAFANA_CLOUD_* 를 바꿔 넣는다(다시 돌려도 중복되지 않는다). 토큰은 명령행 인자가 아니라 stdin 으로 넘긴다
#    토큰 파일: grafana.com → Access Policies → peakda-prod-collector → Add token 을 복사한 뒤
#    pbpaste > ~/.config/peakda/grafana-collector-token && chmod 600 ~/.config/peakda/grafana-collector-token
KEY="$(cat ~/.config/peakda/grafana-collector-token)"
ssh ubuntu@$HOST 'cd /opt/peakda && umask 077 && t=$(mktemp .env.XXXXXX) && { grep -v "^GRAFANA_CLOUD_" .env; cat; } > "$t" && mv "$t" .env' << EOF
GRAFANA_CLOUD_PROM_URL=<Prometheus remote write 주소>
GRAFANA_CLOUD_PROM_USER=<Prometheus 사용자 ID>
GRAFANA_CLOUD_LOKI_URL=<Loki push 주소>
GRAFANA_CLOUD_LOKI_USER=<Loki 사용자 ID>
GRAFANA_CLOUD_API_KEY=$KEY
EOF
unset KEY

# 3. 배포한다 (gh workflow run deploy-prod-oci.yml --ref main). 값만 바꿨다면 ssh 로 docker compose up -d alloy
# 4. 수집기 메모리를 본다. 상한 128m 에 붙어 있으면 올리고 compose 머리 주석의 합계도 고친다
ssh ubuntu@$HOST 'docker stats --no-stream peakda-alloy'
```

- `render-env.sh`(1-4)로 `.env` 를 다시 만들면 GRAFANA_CLOUD_* 가 빠진다. 그 뒤에는 2 를 다시 한다
- 토큰을 바꿀 때도 2 를 다시 하고 `docker compose up -d alloy` 를 한다. 수집기 지표에서 전송 성공을 확인한 뒤 옛 토큰을 폐기한다.
  Loki 응답 코드가 204, 지표 전송 실패가 0 이면 된다(Alloy 이미지에는 curl 이 없어 bash 로 읽는다)

  ```sh
  ssh ubuntu@$HOST "docker exec peakda-alloy bash -c 'exec 3<>/dev/tcp/127.0.0.1/12345; printf \"GET /metrics HTTP/1.0\r\n\r\n\" >&3; cat <&3' \
    | grep -E '^(loki_write_request_duration_seconds_count|prometheus_remote_storage_samples_failed_total)'"
  ```
- `.env` 에 값이 없거나 틀려도 수집기만 전송에 실패하고 서비스는 그대로 돈다. 그때는 "앱 다운 또는 지표 수집 끊김" 알림이 울린다

### 메일 발송 (OCI Email Delivery)

출시 알림 메일(백오피스 "출시 알림 신청" → 전체 발송)은 OCI Email Delivery 의 SMTP 로 보낸다. 앱은 `MAIL_ENABLED=true` 일 때만
실제로 보내고, 꺼져 있으면 발송 요청 자체를 거절한다(신청이 아무에게도 안 간 채 지워지지 않게).

1. OCI 콘솔(오사카) → Developer Services → Email Delivery
   - **Email Domains**: `peakda.com` 을 만들고 DKIM 을 생성한다. 콘솔이 주는 CNAME 을 가비아 DNS 에 넣는다
   - **SPF**: 콘솔 안내의 `include:` 값을 가비아의 `peakda.com` TXT 에 넣는다. 이미 `v=spf1` TXT 가 있으면 새로 만들지 말고 그 줄에 합친다
   - **Approved Senders**: `no-reply@peakda.com` 을 등록한다(`MAIL_FROM_ADDRESS` 와 같아야 한다)
   - 무료 한도(일·초당 발송량)는 같은 화면의 Limits 에서 확인한다. 초과하면 `.env` 에 `LAUNCH_ALERT_SEND_INTERVAL`(기본 `200ms`)을 넣어 간격을 늘린다
2. Identity → 발송용 사용자 → **SMTP Credentials** 를 만든다. 비밀번호는 만들 때 한 번만 보이니 바로 2-3 에 넣는다
3. `.env` 에 넣고 앱을 다시 띄운다

```sh
ssh ubuntu@$HOST 'cd /opt/peakda && umask 077 && t=$(mktemp .env.XXXXXX) && { grep -v "^MAIL_" .env; cat; } > "$t" && mv "$t" .env' << 'EOF'
MAIL_ENABLED=true
MAIL_HOST=smtp.email.ap-osaka-1.oci.oraclecloud.com
MAIL_PORT=587
MAIL_USERNAME=<SMTP Credentials 사용자명>
MAIL_PASSWORD=<SMTP Credentials 비밀번호>
MAIL_FROM_ADDRESS=no-reply@peakda.com
EOF
# 값만 바꿨다면: ssh ubuntu@$HOST 'cd /opt/peakda && docker compose up -d app'
```

- 확인은 백오피스의 "테스트 발송"으로 본인 주소에 한 통 보내 본다. 스팸함으로 가면 DKIM·SPF 가 아직 반영되지 않은 것이다
- `render-env.sh`(1-4)로 `.env` 를 다시 만들면 `MAIL_*` 가 빠진다. 그 뒤에는 3 을 다시 한다
- SMTP 가 안 돼도 앱 헬스체크는 영향받지 않는다(`management.health.mail.enabled: false`). 발송만 실패하고, 일시 오류가 10건 연속되면 발송이 "중단"으로 끝난다.
  주소 형식 오류·수신 거부는 그 신청만 남기고 계속 보낸다
- 보내는 중에 멈추려면 백오피스 발송 이력의 "멈춤"을 누른다. 지금 보내는 한 통까지만 나가고 남은 신청은 그대로다
- 발송 잡(`launch-alert-dispatch`)이나 스케줄러가 꺼져 있으면 발송 요청을 받지 않는다

### Sign in with Apple (iOS 앱)

iOS 앱의 Apple 로그인(`POST /api/auth/app/apple`)은 `APPLE_ENABLED=true` 일 때만 받는다. 로그인 자체(identity token
검증)는 애플 공개키로 하므로 키가 필요 없지만, 회원 탈퇴 때 애플 토큰을 폐기하는 데(애플 필수 요건) Sign in with Apple
키(`.p8`)가 필요하다. 켜 두고 키를 빠뜨리거나 키가 깨져 있으면 **앱이 기동하지 않는다**.

1. Apple Developer → Certificates, IDs & Profiles
   - **Identifiers**: App ID `com.peakda.app` 에 Sign in with Apple 이 켜져 있어야 한다
   - **Keys**: Sign in with Apple 키(Primary App ID `com.peakda.app`). `.p8` 은 만들 때 한 번만 받을 수 있으니 비밀번호 관리자에 보관한다
   - Team ID 는 Membership details, Key ID 는 Keys 화면에서 본다. 둘은 비밀값이 아니다
2. `.env` 에 넣고 앱을 다시 띄운다. compose `.env` 는 여러 줄 값을 받지 못하므로 `.p8` 을 base64 한 줄로 넣는다.
   키 원문이 명령줄·셸 기록에 남지 않도록 로컬에서 표준 입력으로 넘긴다

```sh
{
  echo "APPLE_ENABLED=true"
  echo "APPLE_TEAM_ID=<Team ID>"
  echo "APPLE_KEY_ID=<Key ID>"
  echo "APPLE_PRIVATE_KEY_BASE64=$(base64 < AuthKey_<Key ID>.p8 | tr -d '\n')"
} | ssh ubuntu@$HOST 'cd /opt/peakda && umask 077 && t=$(mktemp .env.XXXXXX) && { grep -v "^APPLE_" .env; cat; } > "$t" && mv "$t" .env'
# 이미 애플 로그인이 들어간 버전이 돌고 있을 때만 다시 띄운다. 그 전이면 다음 배포가 새 값으로 띄운다
ssh ubuntu@$HOST 'cd /opt/peakda && docker compose up -d app'
```

- 넣기 전에 로컬에서 값이 온전한지 본다(키 내용은 출력하지 않는다). `-----BEGIN PRIVATE KEY-----` 가 나와야 한다
  ```sh
  base64 < AuthKey_<Key ID>.p8 | tr -d '\n' | base64 -d | head -1
  ```
- 키가 깨진 채 켜면 새 버전이 기동에 실패해 `deploy.sh` 가 직전 이미지로 되돌린다. 서비스는 계속 돌지만 배포는 실패한다

- 확인: 아래 요청이 `APPLE_IDENTITY_TOKEN_INVALID`(401)이면 켜진 것이다. `OAUTH2_PROVIDER_NOT_SUPPORTED`(400)이면 아직 꺼져 있다
  ```sh
  curl -s -X POST https://api.peakda.com/api/auth/app/apple -H 'Content-Type: application/json' \
    -d '{"identityToken":"x","authorizationCode":"x","nonce":"x"}'
  ```
- 키를 교체(유출 등)할 때는 Keys 에서 새 키를 만들고 `APPLE_KEY_ID`·`APPLE_PRIVATE_KEY_BASE64` 를 바꾼 뒤 옛 키를 Revoke 한다.
  저장해 둔 애플 리프레시 토큰은 키와 묶여 있지 않아 그대로 폐기할 수 있다
- 탈퇴 때 애플 폐기 호출이 실패하면 `Apple token revoke failed` 로그가 남고 `apple_tokens` 행이 지워지지 않는다
- `render-env.sh`(1-4)로 `.env` 를 다시 만들면 `APPLE_*` 가 빠진다. 그 뒤에는 2 를 다시 한다

### 이벤트 앱 (sunrise·winter)

각 저장소의 `infra/oci/deploy.sh` 를 로컬에서 실행해 올린다. 메모리 상한은 256MB 씩이고 `peakda` compose 합계와 별도다.
사용자는 `www.peakda.com/sunrise`·`/winter` 로 들어오고 peakda-front 가 아래 주소로 넘기므로, Caddy 에서 www 로 리다이렉트하지 않는다(무한 반복).

1. 가비아 DNS 에 `<이름>` A 레코드(서버 IP)를 넣는다
2. `ssh peakda-prod 'sudo install -d -o ubuntu -g ubuntu -m 750 /opt/peakda-<이름>'` 뒤 앱 저장소에서 `infra/oci/deploy.sh`
3. `Caddyfile` 에 블록이 들어간 커밋을 운영 배포한다. `https://<이름>.peakda.com` 이 열리는지 본다

- 3 이 먼저 나가도 다른 도메인은 그대로 돌고 그 주소만 열리지 않는다. 다만 인증서 발급 재시도 간격이 점점 길어지므로,
  DNS 를 나중에 넣었다면 `ssh peakda-prod 'docker exec peakda-caddy caddy reload --force --config /etc/caddy/Caddyfile'` 로 바로 다시 받는다
- 되돌리기는 앱 저장소에서 이전 커밋을 다시 배포한다. 운영 배포가 일주일 넘은 이미지를 지우므로 서버의 이전 이미지에 기대지 않는다

### 본 사이트 (peakda-front)

Vercel 에서 옮긴 `www.peakda.com` 이다. `main` 에 올리면 GitHub Actions 가 이미지를 만들어 배포한다. 서버에서는 `deploy-gate.sh` 만 실행된다.

처음 연결할 때는 아래 순서를 지킨다. DNS 보다 3 이 먼저 나가면 인증서 발급에 실패하고 재시도 간격이 점점 길어진다.

1. 앱을 먼저 띄우고 서버 안에서 확인한다: `ssh peakda-prod 'docker exec peakda-caddy wget -qO- http://peakda-front:3000/map | head -c 300'`
2. 가비아 DNS 의 `@`·`www`·`landing` 을 서버 IP 로 가는 A 레코드로 바꾼다
3. `Caddyfile` 에 블록이 들어간 커밋을 운영 배포한다. `https://www.peakda.com/map` 이 열리는지 본다

- Vercel 로 되돌리려면 DNS 를 원래 값으로 바꾼다: `@` 는 A `216.198.79.1`, `www`·`landing` 은 CNAME `c5a10da6d4d67f90.vercel-dns-017.com`
- 앱이 서버에서 `api.peakda.com` 을 부른다. 컨테이너에서 이 주소가 닿지 않으면 화면은 떠도 명소·축제 상세가 열리지 않는다

### 관리자 화면 (peakda-admin)

관리자 화면은 `peakda/peakda-admin` 저장소의 정적 빌드다. 같은 Caddy 가 `admin.peakda.com`(prod)·`admin-dev.peakda.com`(dev)으로
`/opt/peakda/admin/<prod|dev>/current` 를 서빙하고, 화면은 API(`api.peakda.com`·`api-dev.peakda.com`)를 CORS 로 직접 부른다.
배포는 peakda-admin 의 워크플로가 빌드를 tar 로 묶어 `deploy-admin-gate.sh` 로 보낸다. 게이트는 `releases/<sha>` 에 풀고
`current` 링크를 바꾸며 최근 5개만 남긴다. 컨테이너는 늘지 않는다.

1. 가비아 DNS 에 `admin`·`admin-dev` A 레코드(서버 IP)를 넣는다. Caddy 가 첫 요청 전에 인증서를 받으므로 2 보다 먼저 한다
2. 디렉터리와 게이트를 둔다. **Caddyfile·compose 에 admin 이 들어간 커밋을 배포하기 전에** 한다.
   디렉터리가 없으면 compose 가 root 소유로 만들어 게이트(ubuntu)가 쓰지 못한다.
   그 커밋의 첫 운영 배포는 Caddy 마운트가 바뀌어 컨테이너를 다시 만든다. api·cdn·play·api-dev 가 몇 초 끊기고
   열린 웹소켓(play `/ws`)이 끊기므로 사용이 적은 시간에 배포한다

```sh
ssh ubuntu@$HOST 'mkdir -p /opt/peakda/admin/prod/releases /opt/peakda/admin/dev/releases'
scp infra/oci/deploy-admin-gate.sh ubuntu@$HOST:/opt/peakda/ && ssh ubuntu@$HOST 'chmod 750 /opt/peakda/deploy-admin-gate.sh'
```

3. 환경마다 배포 키를 만든다. authorized_keys 의 인자로 그 키가 배포할 환경을 묶어, dev 키로는 prod 화면을 바꿀 수 없다

```sh
for env in prod dev; do
  ssh-keygen -t ed25519 -N '' -C peakda-admin-deploy-$env -f ~/.ssh/peakda_admin_$env
  ssh ubuntu@$HOST "echo 'restrict,command=\"/opt/peakda/deploy-admin-gate.sh $env\" $(cat ~/.ssh/peakda_admin_$env.pub)' >> ~/.ssh/authorized_keys"
done
# GitHub 환경 이름은 peakda-admin 워크플로에 맞춘다. 호스트 키는 1-2 처럼 지문을 확인한 뒤 등록한다
gh secret set OCI_ADMIN_DEPLOY_SSH_KEY -R peakda/peakda-admin --env production < ~/.ssh/peakda_admin_prod
gh secret set OCI_ADMIN_DEPLOY_SSH_KEY -R peakda/peakda-admin --env development < ~/.ssh/peakda_admin_dev
for env in production development; do
  ssh-keyscan -t ed25519 $HOST 2>/dev/null | gh secret set OCI_SSH_KNOWN_HOSTS -R peakda/peakda-admin --env $env
  gh variable set OCI_HOST -R peakda/peakda-admin --env $env --body $HOST
done
rm ~/.ssh/peakda_admin_prod ~/.ssh/peakda_admin_dev   # GitHub 에만 남긴다
```

4. 두 환경 `.env` 의 `CORS_ALLOWED_ORIGINS` 끝에 관리자 주소를 쉼표로 덧붙이고 앱을 다시 띄운다.
   prod(`/opt/peakda/.env`)에는 `https://admin.peakda.com`, dev(`/opt/peakda-dev/.env`)에는 `https://admin-dev.peakda.com`.
   dev `.env` 는 값이 작은따옴표로 묶여 있으니 따옴표 안에 넣는다
5. 관리자 화면에서 시작한 로그인(`client=admin-web`)이 돌아갈 곳을 `ADMIN_WEB_BASE_URL` 로 넣고 앱을 다시 띄운다.
   prod 는 `render-env.sh` 가 `https://admin.peakda.com/` 을 넣는다. 값이 없으면 앱이 뜨지 않으므로 dev 는 직접 넣는다

```sh
ssh ubuntu@$HOST "cd /opt/peakda && grep -q '^ADMIN_WEB_BASE_URL=' .env || echo 'ADMIN_WEB_BASE_URL=https://admin.peakda.com/' >> .env"
ssh ubuntu@$HOST "cd /opt/peakda-dev && grep -q '^ADMIN_WEB_BASE_URL=' .env || echo \"ADMIN_WEB_BASE_URL='https://admin-dev.peakda.com/'\" >> .env"
```

- 확인: `curl -sI https://admin.peakda.com/` 가 200·`Cache-Control: no-cache`, 화면에서 소셜 로그인 후 관리자 화면으로 돌아오는지 본다
- 되돌리기: 서버에서 이전 릴리스로 링크만 바꾼다. Caddy 재시작은 필요 없다

```sh
ssh ubuntu@$HOST 'cd /opt/peakda/admin/prod && ls -1t releases'   # 이전 SHA 확인
ssh ubuntu@$HOST 'cd /opt/peakda/admin/prod && ln -sfn releases/<이전 SHA> current.new && mv -T current.new current'
```

- `render-env.sh`(1-4)로 `.env` 를 다시 만들면 덧붙인 CORS 주소가 빠진다. 그 뒤에는 4 를 다시 한다

### 백업 복원

```sh
# 덤프를 받아 서버로 옮긴 뒤, 앱을 멈추고 빈 DB 에 복원한다
oci os object get -bn peakda-prod-backup --name <ts>/peakda-<ts>.dump --file peakda.dump
scp peakda.dump ubuntu@$HOST:/opt/peakda/data/
ssh ubuntu@$HOST
  cd /opt/peakda && docker compose stop app
  docker exec peakda-postgres psql -U peakda -d postgres -c 'DROP DATABASE peakda WITH (FORCE)' -c 'CREATE DATABASE peakda'
  docker cp data/peakda.dump peakda-postgres:/tmp/ && docker exec peakda-postgres \
    pg_restore -U peakda -d peakda --no-owner --no-acl --single-transaction --exit-on-error /tmp/peakda.dump
  docker compose up -d app
```
