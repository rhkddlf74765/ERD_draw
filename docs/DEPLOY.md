# 배포 절차

운영 서버 한 대에 Docker Compose로 배포한다. 이미지는 CI(`release-image`)가 main에서 한 번 빌드하고 스모크 테스트까지 통과시킨 것을 쓰고, 서버는 내려받아 실행만 한다.

## 1. 구조

```
[GitHub] main merge → release-image: 빌드 1회 → ghcr.io/<owner>/<repo>:sha-<커밋> → 그 digest로 스모크 테스트 → 통과하면 :latest
                                              │ docker compose pull
[VM]                                          ▼
  nginx :80  ── /.well-known/acme-challenge/ (인증서 갱신), 그 밖은 301 → https
  nginx :443 ── TLS(Let's Encrypt 인증서) → app:8080 (외부에 열지 않음, 서버 안에서만 127.0.0.1:8080)
  certbot   ── 12시간마다 갱신 확인(만료 30일 전부터 실제 갱신). nginx는 6시간마다 설정을 다시 읽어 새 인증서를 쓴다
        ├ PostgreSQL 18 (볼륨 postgres-data)
        └ Redis 8.2   (볼륨 redis-data)
  인증서: 볼륨 letsencrypt (certbot이 쓰고 nginx가 읽기 전용으로 읽음)
```

| 파일 | 역할 |
|---|---|
| `deploy/compose.yaml` | DB, Redis (개발·운영 공통) |
| `deploy/compose.prod.yaml` | 앱 환경변수, 의존 관계 (로컬·CI에서는 여기서 빌드) |
| `deploy/compose.server.yaml` | 서버 전용: 빌드 대신 GHCR 이미지, nginx, certbot, 컨테이너 로그 크기 제한 |
| `deploy/nginx/templates/default.conf.template` | nginx 설정. 시작할 때 `${DOMAIN}`을 채운다 |
| `deploy/aws/` | 자동 배포용 AWS 설정 원본: SSM 문서, 배포 역할 정책 (9장) |
| `.env` (서버에만 있음) | 비밀값과 서버 설정. git에 올리지 않는다 |

보안 헤더는 그 정책이 무엇에 따라 정해지는지로 나눈다.

| 헤더 | 맡는 곳 | 이유 |
|---|---|---|
| HSTS, HTTP → HTTPS 전환 | nginx | 전송(TLS) 정책이다. TLS를 처리하는 곳만 HTTPS 여부를 확실히 알고, 앱이 죽었을 때의 502에도 붙일 수 있다 |
| CSP, `X-Content-Type-Options`, `X-Frame-Options`, 캐시 제어 | 앱 (Spring Security) | 앱이 쓰는 스크립트와 화면에 따라 정해진다 |

서버 명령은 모두 아래 묶음을 쓴다. 이 문서에서는 `$COMPOSE`로 줄여 쓴다.

```bash
COMPOSE="docker compose --env-file .env -f deploy/compose.yaml -f deploy/compose.prod.yaml -f deploy/compose.server.yaml"
```

## 2. 준비

- VM: Ubuntu 24.04 LTS, 메모리 2GB 이상(앱·PostgreSQL·Redis를 한 대에서 띄운다), x86_64 또는 arm64. 고정 공인 IP
- 방화벽(보안 그룹): 22(SSH), 80, 443만 연다. 8080, 5432, 6379는 열지 않는다
- 도메인: DNS에 A 레코드(도메인 → VM 공인 IP). 인증서 발급 전에 반영되어 있어야 한다
- 인증서 계정 이메일: Let's Encrypt 계정 등록과 복구에 쓴다 (`LETSENCRYPT_EMAIL`)
- GitHub 토큰: 서버가 private 이미지를 받을 때 쓴다. Personal access token (classic), 권한은 `read:packages`만
- 이미지: `main`에 merge된 뒤 `release-image`가 **성공**해야 한다. 스모크 테스트에 실패한 커밋도 `sha-` 태그로 GHCR에 남으므로, 태그는 성공한 실행의 로그(`tested image: ...`)에서 확인한다

## 3. 처음 배포

### 3.1 Docker 설치 (서버)
Docker 공식 문서(Install Docker Engine on Ubuntu)의 apt 저장소 방식으로 Docker Engine과 Compose 플러그인을 설치한다. 그 뒤:

```bash
sudo usermod -aG docker $USER   # 다시 로그인하면 sudo 없이 docker를 쓸 수 있다
docker compose version          # v2.24 이상이어야 compose.server.yaml의 !reset을 읽는다
```

### 3.1.1 스왑 2GB (메모리 2GB 서버)
앱(JVM), PostgreSQL, Redis, nginx가 한 서버에서 돈다. 순간적으로 메모리가 몰릴 때 프로세스가 강제 종료되지 않도록 스왑을 둔다. `swappiness`를 낮춰 평소에는 거의 쓰지 않게 한다.

```bash
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile && sudo mkswap /swapfile && sudo swapon /swapfile
grep -q '^/swapfile ' /etc/fstab || echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab   # 재부팅해도 유지
echo 'vm.swappiness=10' | sudo tee /etc/sysctl.d/99-swappiness.conf && sudo sysctl -p /etc/sysctl.d/99-swappiness.conf
free -h   # Swap 2.0Gi
```

### 3.2 배포 파일 복사 (내 컴퓨터 → 서버)
서버에는 소스 전체가 필요 없다. compose 파일, nginx 설정, 스모크 테스트만 복사한다.

```bash
ssh <user>@<서버> 'mkdir -p ~/erd_draw'
scp -r deploy scripts .env.example <user>@<서버>:~/erd_draw/
# 또는 main과 정확히 같은 내용을 보내려면 저장소에서:
# git archive origin/main deploy scripts .env.example | ssh <user>@<서버> 'mkdir -p ~/erd_draw && tar -x -C ~/erd_draw'
```

### 3.3 `.env` 만들기 (서버)
비밀값은 서버에서 직접 만들고, 다른 곳(git, 채팅, 메모 앱)에 남기지 않는다.

```bash
cd ~/erd_draw
cp .env.example .env
chmod 600 .env
sed -i "s|^POSTGRES_PASSWORD=.*|POSTGRES_PASSWORD=$(openssl rand -hex 24)|" .env
sed -i "s|^JWT_SECRET_BASE64=.*|JWT_SECRET_BASE64=$(openssl rand -base64 32)|" .env
sed -i "s|^REDIS_PASSWORD=.*|REDIS_PASSWORD=$(openssl rand -hex 32)|" .env
sed -i "s|^ADMIN_PASSWORD=.*|ADMIN_PASSWORD=$(openssl rand -hex 16)|" .env
nano .env   # POSTGRES_DB, POSTGRES_USER, DOMAIN, APP_IMAGE, ADMIN_EMAIL, LETSENCRYPT_EMAIL을 채운다
```

- `POSTGRES_USER`는 아무 이름이나 된다. 테이블 스키마 이름(`DB_SCHEMA`, 기본 `erd`)과 같을 필요가 없다
- 관리자 비밀번호는 `grep ADMIN_PASSWORD .env`로 한 번 확인해 비밀번호 관리자에 옮긴다. 처음 기동 때만 쓰이며, 이후 바꿔도 이미 만든 계정에는 반영되지 않는다
- `JWT_SECRET_BASE64`를 바꾸면 모든 로그인이 풀린다
- 의견 알림 메일은 선택이다. 비워 두면 의견은 저장되고 메일만 보내지 않는다. 켜려면 `FEEDBACK_MAIL_ENABLED=true`와 `MAIL_USERNAME`, `MAIL_PASSWORD`, `FEEDBACK_MAIL_TO`를 넣는다
  - 발송에는 이 용도로만 쓰는 Gmail 계정을 쓴다. Gmail 앱 비밀번호는 발송뿐 아니라 메일함 전체에 접근할 수 있어, 개인 계정이면 값이 샐 때 피해가 서비스 밖으로 번진다
  - `MAIL_PASSWORD`에는 그 계정의 앱 비밀번호(2단계 인증을 켜야 만들 수 있다)를 넣는다
  - `.env`를 고친 뒤에는 앱 컨테이너를 다시 만들어야 적용된다: `$COMPOSE up -d app`

### 3.4 GHCR 로그인 (서버)
토큰이 셸 기록에 남지 않도록 입력받아 넘긴다.

```bash
read -rs GHCR_TOKEN && echo "$GHCR_TOKEN" | docker login ghcr.io -u <GitHub 사용자 이름> --password-stdin; unset GHCR_TOKEN
```

### 3.5 첫 인증서 발급 (처음 한 번)
nginx는 인증서 파일이 없으면 443 설정을 읽지 못해 뜨지 않는다. 그래서 nginx를 띄우기 전에, certbot이 직접 80 포트를 열어(standalone) 인증서를 받는다. 이후 갱신은 nginx가 떠 있는 상태에서 webroot 방식으로 한다.

```bash
source <(grep -E '^(DOMAIN|LETSENCRYPT_EMAIL)=' .env)

# 1) staging으로 먼저 확인한다. 실제 발급은 짧은 시간에 여러 번 실패하면 Let's Encrypt 한도에 걸린다
$COMPOSE run --rm -p 80:80 --entrypoint certbot certbot certonly --standalone --staging \
  -d "$DOMAIN" --email "$LETSENCRYPT_EMAIL" --agree-tos --no-eff-email

# 2) 성공하면 staging 인증서를 지우고 실제로 발급한다
$COMPOSE run --rm --entrypoint certbot certbot delete --cert-name "$DOMAIN" --non-interactive
$COMPOSE run --rm -p 80:80 --entrypoint certbot certbot certonly --standalone \
  -d "$DOMAIN" --email "$LETSENCRYPT_EMAIL" --agree-tos --no-eff-email
```

- standalone으로 받은 인증서도 갱신할 때는 `certbot` 서비스가 `--webroot`로 갱신한다(명령줄 옵션이 저장된 설정보다 앞선다)
- 실패하면 8장의 "인증서를 받지 못함"을 본다

### 3.6 실행과 확인
```bash
$COMPOSE pull
$COMPOSE up -d
$COMPOSE ps                      # app, db, redis, nginx, certbot이 running(db·redis는 healthy)
curl -sI http://$DOMAIN | head -3     # 301 → https://
```

내 컴퓨터에서 운영 주소로 스모크 테스트를 돌린다. 운영에서는 고정 계정으로 로그인만 한다. 테스트가 만든 작업 공간은 끝에 지우고 로그아웃하므로 데이터와 세션이 남지 않는다.

```bash
read -r SMOKE_EMAIL && read -rs SMOKE_PASSWORD && export SMOKE_EMAIL SMOKE_PASSWORD
BASE_URL=https://<도메인> node scripts/smoke-test.mjs
unset SMOKE_EMAIL SMOKE_PASSWORD
```

- 두 값을 빠뜨리면 운영에 `smoke-<시각>@example.com` 계정을 새로 만든다(CI용 방식). 하나만 넣으면 실패한다
- 비밀번호는 입력받아 넘긴다. 명령줄에 직접 쓰면 셸 기록에 남는다

#### 스모크 테스트 고정 계정 (처음 한 번)
- 운영 사이트에서 일반 회원가입으로 만든다(예: `smoke@<도메인>`, 이메일 인증이 없어 실제 메일함은 필요 없다). 관리자 권한이 없는 일반 계정이다
- 비밀번호는 `openssl rand -hex 24`처럼 길게 만들고 두 곳에만 둔다: 비밀번호 관리자(수동 확인용), GitHub Secrets `SMOKE_EMAIL`·`SMOKE_PASSWORD`(자동 배포용, `gh secret set SMOKE_PASSWORD`로 입력). 서버 `.env`에는 두지 않는다
- 운영 DB에는 다른 계정처럼 비밀번호의 BCrypt 해시만 저장된다
- 값이 새면: 비밀번호 변경 기능이 없으므로 새 고정 계정을 만들어 Secrets를 바꾸고, 예전 계정은 DB에서 지운다

## 4. 업데이트

평소에는 승인만 한다 (`deploy` workflow, 준비는 9장).

1. PR을 `main`에 merge하면 `release-image`가 이미지를 만들고 스모크 테스트한다
2. 성공하면 `deploy`가 시작되고 승인을 기다린다: Actions → 해당 실행 → **Review deployments** → `production` 체크 → **Approve and deploy**
3. `deploy`가 SSM으로 서버에서 그 커밋의 `deploy/`·`scripts/`를 맞추고 `scripts/deploy.sh sha-<커밋>`을 실행한 뒤, 운영 주소에서 고정 계정 스모크 테스트를 한다. 스모크가 실패하면 직전 이미지로 되돌리고 실행이 실패로 끝난다
   - 승인 전에 다음 merge가 오면 대기 중인 배포는 최신 커밋의 것으로 바뀐다
   - 실행 로그에 서버 출력(`[sync]`, `[deploy]`)이 그대로 나온다

특정 커밋을 다시 배포할 때: Actions → `deploy` → Run workflow (`deploy`, 40자리 커밋). `release-image`가 성공한 커밋만 받는다.

**비상 (Actions나 SSM을 쓸 수 없을 때)**: Session Manager(EC2 → 연결)로 서버에 들어가 직접 실행한다. 이때는 파일 동기화를 하지 않으므로, 배포 스크립트나 compose가 바뀐 커밋이면 서버의 `deploy/`·`scripts/`를 먼저 맞춘다(3.2의 `git archive` 명령). 운영 스모크 테스트는 내 컴퓨터에서 한다(3.6)

```bash
sudo -iu ubuntu
cd ~/erd_draw
scripts/deploy.sh sha-<커밋>
```

스크립트가 하는 일 (`scripts/deploy.sh`):

| 순서 | 동작 | 실패하면 |
|---|---|---|
| 1 | 태그 형식(`sha-` + 커밋 7~40자리) 확인, 동시 실행 잠금 | 아무것도 바꾸지 않고 종료 코드 1 |
| 2 | 새 이미지 받기 | 아무것도 바꾸지 않고 종료 코드 1 |
| 3 | DB 백업 (6장, 배포마다) | 아무것도 바꾸지 않고 종료 코드 1 |
| 4 | 지금 이미지를 `.deploy/previous`에 기록하고 `.env`의 `APP_IMAGE`를 바꾼 뒤 앱만 다시 띄운다 | - |
| 5 | 앱이 새 이미지로 떠 있고 `http://127.0.0.1:8080/login`이 200을 주는지 최대 3분 확인 | 이전 이미지로 자동 복귀하고 종료 코드 1. 복귀도 실패하면 종료 코드 2(사람이 확인) |
| 6 | `.deploy/history`에 결과 한 줄 | - |

- 스크립트는 기동까지만 확인한다. 로그인 이후 흐름은 고정 계정이 필요한데, 계정 값은 서버에 두지 않으므로 `deploy` workflow(또는 비상 시 내 컴퓨터)가 스모크 테스트를 한다

- `latest`는 쓰지 않는다. 지금 무엇이 떠 있는지와 어디로 되돌릴지가 태그로 남아야 하기 때문이다
- 지금 상태 확인: `scripts/deploy.sh --status` (지금·이전 이미지, 최근 백업 3개, 최근 이력 5줄)
- 새 마이그레이션이 들어간 버전은 앱이 시작할 때 Flyway가 적용한다. 기동이 실패해 이전 이미지로 돌아가도 이미 적용된 마이그레이션은 남는다(5장)

### 4.1 Flyway 도입 버전의 첫 배포 (한 번만)
Flyway 도입 전의 DB는 Hibernate(`ddl-auto=update`)가 만든 테이블만 있고 Flyway 이력 테이블이 없다. 이 상태에서 새 버전이 뜨면 Flyway가 "V1(도입 시점의 스키마)이 이미 적용됨"으로 표시만 하고(baseline) V1을 실행하지 않는다. 데이터는 바뀌지 않는다.

```bash
# 1) 백업 (6장)
# 2) 4번의 적용 명령으로 새 버전 실행
# 3) baseline 표시 확인: version 1, type BASELINE, success t
$COMPOSE exec -T db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "select version, type, success from erd.flyway_schema_history"'
```

- 앱이 `Schema-validation` 오류로 뜨지 않으면, DB 스키마가 도입 시점의 엔티티와 다르다(예: 도입 전 버전에서 바뀐 엔티티가 반영되지 않은 DB). 백업으로 되돌리고 원인을 확인한다
- 시작 로그의 `Flyway upgrade recommended: PostgreSQL 18 ... not been tested` 경고는 Flyway 11.7이 PostgreSQL 17까지만 공식 지원해서 나온다. 테스트와 스모크 테스트는 PostgreSQL 18에서 통과했다

### 4.2 스키마 변경 (개발)
- 스키마는 Flyway만 바꾼다. 앱의 Hibernate는 엔티티와 스키마가 맞는지 검사만 하고(`ddl-auto=validate`), 다르면 시작하지 않는다
- 엔티티를 바꾸면 같은 변경에서 `V<다음 번호>__<설명>.sql`을 추가한다. 이미 merge된 마이그레이션 파일은 고치지 않는다(체크섬이 달라져 앱이 시작하지 않는다)
- enum 필드에 값을 추가하면 마이그레이션으로 그 컬럼의 CHECK 제약(`<테이블>_<컬럼>_check`)도 바꾼다. 바꾸지 않으면 새 값을 저장할 때 실패한다
- 스키마 이름(`erd.`)은 파일에 쓰지 않는다. `DB_SCHEMA` 설정으로 정해진다
- 통합 테스트는 매 컨텍스트마다 빈 스키마에 마이그레이션을 처음부터 적용하므로, 엔티티와 마이그레이션이 다르면 테스트에서 먼저 드러난다

## 5. 롤백

Actions → `deploy` → Run workflow (`rollback`) → 승인. 서버에서 아래를 실행하고 운영 스모크 테스트까지 한다. 비상 시에는 Session Manager로 직접 실행한다.

```bash
scripts/deploy.sh --rollback
```

- 마지막 배포 직전의 이미지(`.deploy/previous`)로 앱을 되돌리고 기동을 확인한다. 성공하면 기록을 맞바꾸므로, 한 번 더 실행하면 원래 이미지로 돌아간다
- 롤백 이미지가 뜨지 않으면 원래 이미지로 돌아가고 종료 코드 1이다
- 특정 태그로 가려면 `scripts/deploy.sh sha-<커밋>`을 쓴다(백업도 함께 한다)

**이미지만 되돌린다. DB 구조는 되돌아가지 않는다.**
- 이전 버전은 DB에 자기보다 새 마이그레이션이 적용되어 있어도 무시하고 뜬다(Flyway 기본값). 테이블·컬럼·인덱스를 추가만 한 마이그레이션이면 이것으로 충분하다
- 새 마이그레이션이 컬럼을 지우거나 바꿨다면 이전 버전의 Hibernate 검사에서 시작이 실패한다. 이때는 6장의 백업으로 복원한다. 복원하면 배포 이후에 쓴 데이터는 사라진다

## 6. 백업과 복원

배포 스크립트가 배포마다 `backups/backup-<시각>-before-<태그>.dump`로 백업한다(권한 600). 복원 도구로 읽히는지 확인하고, 최근 10개만 남긴다(오래된 것부터 삭제).

```bash
# 따로 백업할 때 (서버)
$COMPOSE exec -T db sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > backups/backup-$(date +%Y%m%d-%H%M%S)-manual.dump

# 복원 (앱을 멈추고 한다)
$COMPOSE stop app
$COMPOSE exec -T db sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --clean --if-exists' < backups/backup-<시각>-before-<태그>.dump
$COMPOSE start app
```

- 복원은 앱 이미지도 그 백업 시점의 버전(파일 이름의 태그 직전 버전, `--status`의 이력 참고)으로 맞춘 뒤 한다. 새 마이그레이션이 적용되기 전의 DB이기 때문이다
- 백업 파일은 서버 밖(내 컴퓨터 등)에도 복사해 둔다. 서버 디스크가 망가지면 함께 사라진다

### 6.1 백업이 복원되는지 확인
배포 스크립트는 백업이 복원 도구로 "읽히는지"까지만 본다. 실제로 복원되는지는 아래로 확인한다(배포 후, 마이그레이션이 들어간 배포 후, 한 달에 한 번 정도).

```bash
scripts/verify-backup.sh                 # 가장 최근 백업
scripts/verify-backup.sh backups/<파일>   # 지정한 백업
```

- 운영 DB와 별개인 임시 컨테이너(운영과 같은 PostgreSQL 이미지, 네트워크 없음, 메모리 256MB)에 복원하고, 테이블 목록과 행 수를 운영 DB와 비교한 뒤 임시 컨테이너를 지운다. 운영 DB에는 읽기만 하고, 백업은 서버 밖으로 옮기지 않는다
- 성공 기준: 복원 오류 없음, 테이블 목록이 운영과 같음. 행 수 차이는 백업 뒤에 쓰인 데이터일 수 있어 목록으로만 보여 준다
- 테이블 목록이 다르면 백업 뒤에 마이그레이션이 적용된 것인지(배포 직전 백업은 새 마이그레이션 전이다) 먼저 본다

## 7. 하지 말 것

- `docker compose down -v`: 볼륨까지 지워 DB, 세션, 인증서가 모두 사라진다. 멈출 때는 `$COMPOSE down`(볼륨 유지)이나 `stop`
- 이미 적용된 마이그레이션 파일 수정: 체크섬이 달라져 앱이 시작하지 않는다. 바꿀 것은 새 파일로 만든다 (4.2)
- `flyway clean`: 스키마의 모든 테이블을 지운다. 운영 설정은 clean을 막아 두었고(Spring Boot 기본값), 테스트 설정에서만 허용한다
- 인증서 볼륨(`letsencrypt`) 삭제: 재발급이 필요하고, 짧은 시간에 여러 번 재발급하면 Let's Encrypt 한도에 걸린다
- 8080·5432·6379 포트를 방화벽에서 여는 것

## 8. 문제 해결

| 증상 | 확인할 것 |
|---|---|
| 인증서를 받지 못함 (`Challenge failed`, `Timeout during connect`) | DNS A 레코드가 이 서버 IP인지(`dig +short <도메인>`), 방화벽에서 80이 열렸는지, 첫 발급 때 nginx가 80을 쓰고 있지 않은지(`$COMPOSE stop nginx`) |
| nginx가 뜨지 않음 (`cannot load certificate`) | 3.5의 첫 발급을 하지 않았거나 `DOMAIN`이 발급받은 이름과 다르다(`$COMPOSE run --rm --entrypoint certbot certbot certificates`) |
| 인증서 갱신 확인 | `$COMPOSE run --rm --entrypoint certbot certbot renew --webroot -w /var/www/certbot --dry-run` |
| 502 Bad Gateway | 앱이 아직 기동 중인지(`$COMPOSE logs app`), DB·Redis가 healthy인지 |
| 로그인해도 다시 로그인 화면 | HTTPS로 접속했는지. 인증 쿠키가 `Secure`라 HTTP로는 쿠키가 저장되지 않는다 |
| compose가 `.env에 ...을 넣어야 한다`로 멈춤 | 메시지에 나온 값이 `.env`에 비어 있다 |
| 보안 이벤트 확인 | `$COMPOSE logs app \| grep SecurityError` (코드별 집계: `\| grep -o 'code=[A-Z_]*' \| sort \| uniq -c`) |

## 9. 자동 배포 준비 (처음 한 번)

main merge 후 사람이 승인하면 GitHub Actions가 서버에 배포하도록 AWS와 GitHub을 설정한다. Actions는 AWS 키를 저장하지 않고 OIDC로 잠깐 쓰는 자격 증명을 받으며, 서버에는 SSH가 아니라 SSM으로 명령을 보낸다. 보낼 수 있는 명령은 배포 전용 문서(`deploy/aws/ssm-deploy-document.yaml`) 하나뿐이다.

```
[GitHub] production 환경(승인 필요, main만) ─OIDC→ [AWS] 배포 역할 ─ssm:SendCommand→ 문서 erd-draw-deploy → [서버] deploy.sh
```

| 파일 | 내용 |
|---|---|
| `deploy/aws/ssm-deploy-document.yaml` | 배포 전용 SSM 문서. `deploy`(그 커밋의 `deploy/`·`scripts/` 동기화 후 `deploy.sh sha-<7자리>`), `rollback`(`deploy.sh --rollback`)만 받는다 |
| `deploy/aws/github-deploy-role-trust.json` | 배포 역할을 쓸 수 있는 주체: 이 저장소의 `production` 환경에서 실행된 작업만 |
| `deploy/aws/github-deploy-role-policy.json` | 배포 역할의 권한: 그 문서를 그 인스턴스에만 실행, 실행 결과 조회 |

`<ACCOUNT_ID>`(AWS 콘솔 오른쪽 위 계정 메뉴의 12자리), `<REGION>`(예: `ap-northeast-2`), `<INSTANCE_ID>`(`i-…`)는 붙여 넣을 때 실제 값으로 바꾼다. 저장소에는 넣지 않는다.

### 9.1 서버를 SSM에 연결
- EC2 인스턴스에 `AmazonSSMManagedInstanceCore` 정책을 가진 역할을 붙인다(EC2 → 인스턴스 → 작업 → 보안 → IAM 역할 수정)
- Systems Manager → Fleet Manager에서 인스턴스가 Online인지 확인한다. Ubuntu 공식 이미지는 에이전트가 설치되어 있다

### 9.2 SSM 문서 만들기
Systems Manager → 문서 → 문서 생성 → 명령 또는 세션
- 이름 `erd-draw-deploy`, 대상 유형 `/AWS::EC2::Instance`, 문서 형식 YAML
- 내용: `deploy/aws/ssm-deploy-document.yaml` 전체
- 문서를 고치면 새 버전을 만들고 기본 버전으로 지정한다(실행은 기본 버전으로 한다)

### 9.3 GitHub OIDC 공급자와 배포 역할
1. IAM → 자격 증명 공급자 → 공급자 추가: OpenID Connect, URL `https://token.actions.githubusercontent.com`, 대상 `sts.amazonaws.com`
2. IAM → 역할 → 역할 생성 → 웹 자격 증명: 공급자 `token.actions.githubusercontent.com`, 대상 `sts.amazonaws.com`, GitHub 조직 `rhkddlf74765`, 저장소 `ERD_draw`. 권한은 고르지 않고 이름 `erd-draw-github-deploy`로 만든다
3. 만든 역할 → 신뢰 관계 편집: `github-deploy-role-trust.json`으로 바꾼다. 마법사가 만든 조건은 저장소의 모든 브랜치를 허용하므로 `production` 환경으로 좁힌다
   - `sub` 조건은 이름 뒤에 계정·저장소의 고유 번호가 붙은 형식(`repo:<owner>@<owner_id>/<repo>@<repo_id>:environment:production`)이다. 이 저장소는 GitHub이 이 형식으로 토큰을 발급한다(`gh api repos/<owner>/<repo>/actions/oidc/customization/sub`의 `sub_claim_prefix`). 이름만 쓴 형식(`repo:<owner>/<repo>:...`)이면 로그인이 `Not authorized to perform sts:AssumeRoleWithWebIdentity`로 거부된다
   - 고유 번호는 이름을 바꾸거나 같은 이름으로 저장소를 다시 만들어도 바뀌지 않으므로, 지운 저장소와 같은 이름으로 만든 다른 저장소가 이 역할을 쓰지 못한다
4. 권한 → 인라인 정책 생성 → JSON: `github-deploy-role-policy.json` (이름 `erd-draw-deploy-command`)

### 9.4 SSM 문서 직접 실행으로 확인
Systems Manager → Run Command → 명령 실행 → `erd-draw-deploy`
- `Action` deploy, `Commit` 지금 배포된 커밋의 40자리 SHA, 대상 인스턴스 직접 선택. 이미 배포된 이미지면 `deploy.sh`는 교체 없이 기동만 확인하므로, 바뀌는 것은 동기화된 `deploy/`·`scripts/`뿐이다
- 출력: 명령 기록 → 인스턴스 → 출력 보기. `[sync] 완료`와 `[deploy] 이미 sha-…가 배포되어 있다. 기동만 확인한다`가 보이고 상태가 성공이면 된다
- 잘못된 값(`Commit`에 `abc`)은 실행 전에 거부되는지 본다

### 9.5 GitHub 설정
- 환경 `production`: 필수 승인자(본인), 배포 브랜치 `main`만, 자기 승인 허용(혼자 하는 프로젝트)
- 환경 변수: `AWS_REGION`, `PRODUCTION_URL`(운영 주소)
- 환경 Secrets(식별자): `AWS_DEPLOY_ROLE_ARN`(배포 역할 ARN, 계정 ID 포함), `DEPLOY_INSTANCE_ID`. 비밀번호는 아니지만 공개 저장소의 실행 로그에 남지 않게 Secrets로 둔다. 변수로 두면 단계 환경변수로 로그에 그대로 출력된다
- 환경 Secrets: 스모크 테스트 고정 계정(3.6). 값은 다시 입력한다(저장소 Secrets의 값은 읽을 수 없다)
  ```bash
  gh secret set SMOKE_EMAIL --env production
  gh secret set SMOKE_PASSWORD --env production
  ```
  옮긴 뒤 저장소 단위의 `SMOKE_EMAIL`·`SMOKE_PASSWORD`는 지운다(`gh secret delete <이름>`). 한 곳에만 둔다

### 9.6 되돌리기
- 자동 배포를 멈추려면: 배포 역할의 신뢰 관계에서 문장을 지우거나 역할을 지운다. GitHub에서 배포가 AWS 로그인 단계에서 실패하고, 서버는 그대로다
- 모두 걷어내려면: 역할, OIDC 공급자, SSM 문서, GitHub `production` 환경을 지운다. 서버의 SSM 역할(9.1)은 Session Manager 접속에도 쓰므로 남겨도 된다
