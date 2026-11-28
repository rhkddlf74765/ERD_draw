# 배포 절차

운영 서버 한 대에 Docker Compose로 배포한다. 이미지는 CI(`publish-image`)가 만들고, 서버는 내려받아 실행만 한다.

## 1. 구조

```
[GitHub] main merge → publish-image → ghcr.io/<owner>/<repo>:sha-<커밋>, :latest
                                              │ docker compose pull
[VM]                                          ▼
  Caddy :80 :443 ── HTTPS 인증서 자동 발급·갱신(Let's Encrypt), HTTP → HTTPS
    └ app:8080 (외부에 열지 않음, 서버 안에서만 127.0.0.1:8080)
        ├ PostgreSQL 18 (볼륨 postgres-data)
        └ Redis 8.2   (볼륨 redis-data)
```

| 파일 | 역할 |
|---|---|
| `deploy/compose.yaml` | DB, Redis (개발·운영 공통) |
| `deploy/compose.prod.yaml` | 앱 환경변수, 의존 관계 (로컬·CI에서는 여기서 빌드) |
| `deploy/compose.server.yaml` | 서버 전용: 빌드 대신 GHCR 이미지, Caddy, 컨테이너 로그 크기 제한 |
| `deploy/caddy/Caddyfile` | 도메인(`DOMAIN`)과 앱 연결 |
| `.env` (서버에만 있음) | 비밀값과 서버 설정. git에 올리지 않는다 |

서버 명령은 모두 아래 묶음을 쓴다. 이 문서에서는 `$COMPOSE`로 줄여 쓴다.

```bash
COMPOSE="docker compose --env-file .env -f deploy/compose.yaml -f deploy/compose.prod.yaml -f deploy/compose.server.yaml"
```

## 2. 준비

- VM: Ubuntu 24.04 LTS, 메모리 2GB 이상(앱·PostgreSQL·Redis를 한 대에서 띄운다), x86_64 또는 arm64. 고정 공인 IP
- 방화벽(보안 그룹): 22(SSH), 80, 443만 연다. 8080, 5432, 6379는 열지 않는다
- 도메인: DNS에 A 레코드(도메인 → VM 공인 IP). 인증서 발급 전에 반영되어 있어야 한다
- GitHub 토큰: 서버가 private 이미지를 받을 때 쓴다. Personal access token (classic), 권한은 `read:packages`만
- 이미지: `main`에 merge된 뒤 `publish-image`가 성공해야 한다. 태그는 Actions 로그나 저장소의 Packages에서 확인한다

## 3. 처음 배포

### 3.1 Docker 설치 (서버)
Docker 공식 문서(Install Docker Engine on Ubuntu)의 apt 저장소 방식으로 Docker Engine과 Compose 플러그인을 설치한다. 그 뒤:

```bash
sudo usermod -aG docker $USER   # 다시 로그인하면 sudo 없이 docker를 쓸 수 있다
docker compose version          # v2.24 이상이어야 compose.server.yaml의 !reset을 읽는다
```

### 3.2 배포 파일 복사 (내 컴퓨터 → 서버)
서버에는 소스 전체가 필요 없다. compose 파일, Caddyfile, 스모크 테스트만 복사한다.

```bash
ssh <user>@<서버> 'mkdir -p ~/erd_draw'
scp -r deploy scripts .env.example <user>@<서버>:~/erd_draw/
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
nano .env   # POSTGRES_DB, POSTGRES_USER, DOMAIN, APP_IMAGE, ADMIN_EMAIL을 채운다
```

- `POSTGRES_USER`는 아무 이름이나 된다. 테이블 스키마 이름(`DB_SCHEMA`, 기본 `erd`)과 같을 필요가 없다
- 관리자 비밀번호는 `grep ADMIN_PASSWORD .env`로 한 번 확인해 비밀번호 관리자에 옮긴다. 처음 기동 때만 쓰이며, 이후 바꿔도 이미 만든 계정에는 반영되지 않는다
- `JWT_SECRET_BASE64`를 바꾸면 모든 로그인이 풀린다

### 3.4 GHCR 로그인 (서버)
토큰이 셸 기록에 남지 않도록 입력받아 넘긴다.

```bash
read -rs GHCR_TOKEN && echo "$GHCR_TOKEN" | docker login ghcr.io -u <GitHub 사용자 이름> --password-stdin; unset GHCR_TOKEN
```

### 3.5 실행과 확인
```bash
$COMPOSE pull
$COMPOSE up -d
$COMPOSE ps                      # app, db, redis, caddy가 running(db·redis는 healthy)
$COMPOSE logs -f caddy           # "certificate obtained successfully"가 나오면 HTTPS 준비 완료
```

내 컴퓨터에서 운영 주소로 스모크 테스트를 돌린다. 실행마다 `smoke-<시각>@example.com` 계정과 작업 공간이 하나 생긴다.

```bash
BASE_URL=https://<도메인> node scripts/smoke-test.mjs
```

## 4. 업데이트

1. 새 커밋이 `main`에 merge되고 `publish-image`가 성공했는지 확인한다
2. 서버의 `.env`에서 `APP_IMAGE` 태그를 새 `sha-<커밋>`으로 바꾼다
3. 엔티티(테이블 구조)가 바뀐 버전이면 먼저 백업한다 (6장)
4. 적용과 확인

```bash
$COMPOSE pull app && $COMPOSE up -d app
$COMPOSE logs --tail=100 app
```

`latest`는 쓰지 않는다. 지금 무엇이 떠 있는지와 어디로 되돌릴지가 태그로 남아야 하기 때문이다.

## 5. 롤백

`.env`의 `APP_IMAGE`를 이전 `sha-` 태그로 되돌리고 4번의 적용 명령을 실행한다.
DB 구조는 되돌아가지 않는다. `ddl-auto=update`는 컬럼을 추가만 하므로, 이전 버전은 보통 그대로 뜬다. 데이터까지 되돌려야 하면 6장의 백업으로 복원한다.

## 6. 백업과 복원

```bash
# 백업 (서버). 엔티티를 바꾼 버전을 배포하기 전에 반드시 한다
$COMPOSE exec -T db sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > backup-$(date +%Y%m%d-%H%M).dump

# 복원 (앱을 멈추고 한다)
$COMPOSE stop app
$COMPOSE exec -T db sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --clean --if-exists' < backup-<시각>.dump
$COMPOSE start app
```

백업 파일은 서버 밖(내 컴퓨터 등)에도 복사해 둔다. 서버 디스크가 망가지면 함께 사라진다.

## 7. 하지 말 것

- `docker compose down -v`: 볼륨까지 지워 DB, 세션, 인증서가 모두 사라진다. 멈출 때는 `$COMPOSE down`(볼륨 유지)이나 `stop`
- 배포 후 엔티티 필드 이름 변경·삭제·타입 변경: `ddl-auto=update`가 반영하지 않는다. 필요하면 백업 후 진행한다 (README "알려진 한계")
- 인증서 볼륨(`caddy-data`) 삭제: 재발급이 필요하고, 짧은 시간에 여러 번 재발급하면 Let's Encrypt 한도에 걸린다
- 8080·5432·6379 포트를 방화벽에서 여는 것

## 8. 문제 해결

| 증상 | 확인할 것 |
|---|---|
| 인증서를 받지 못함 (caddy 로그에 `challenge failed`) | DNS A 레코드가 이 서버 IP인지(`dig +short <도메인>`), 방화벽에서 80·443이 열렸는지 |
| 502 Bad Gateway | 앱이 아직 기동 중인지(`$COMPOSE logs app`), DB·Redis가 healthy인지 |
| 로그인해도 다시 로그인 화면 | HTTPS로 접속했는지. 인증 쿠키가 `Secure`라 HTTP로는 쿠키가 저장되지 않는다 |
| compose가 `.env에 ...을 넣어야 한다`로 멈춤 | 메시지에 나온 값이 `.env`에 비어 있다 |
| 보안 이벤트 확인 | `$COMPOSE logs app \| grep SecurityError` (코드별 집계: `\| grep -o 'code=[A-Z_]*' \| sort \| uniq -c`) |
