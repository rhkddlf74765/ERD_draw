#!/usr/bin/env bash
# 백업 파일이 실제로 복원되는지 확인한다 (docs/DEPLOY.md 6.1). 서버의 배포 폴더(예: ~/erd_draw)에서 실행한다.
#
#   scripts/verify-backup.sh                 가장 최근 백업
#   scripts/verify-backup.sh backups/<파일>   지정한 백업
#
# 운영 DB와 별개인 임시 PostgreSQL 컨테이너(운영과 같은 이미지, 네트워크 없음)에 복원하고,
# 스키마의 테이블 목록과 행 수를 운영 DB와 비교한 뒤 임시 컨테이너를 지운다.
# 운영 DB에는 읽기(SELECT)만 한다. 백업을 서버 밖으로 옮기지 않는다(회원 정보가 들어 있다).
#
# 종료 코드: 0 복원 성공이고 테이블 목록이 같음, 1 그 밖의 경우
# 행 수 차이는 실패로 보지 않는다. 백업 뒤에 쓰인 데이터일 수 있어서 목록으로만 보여 준다.
#
# 서버가 아닌 곳에서 시험할 때만 쓰는 환경변수:
#   DEPLOY_COMPOSE_FILES   compose 파일 목록 (기본: 서버 구성, deploy.sh와 같다)

set -euo pipefail

cd "$(dirname "$0")/.."

readonly ENV_FILE=.env
readonly BACKUP_DIR=backups
read -ra COMPOSE_FILES <<< "${DEPLOY_COMPOSE_FILES:--f deploy/compose.yaml -f deploy/compose.prod.yaml -f deploy/compose.server.yaml}"

log() { echo "[verify] $*"; }
fail() { echo "[verify] 실패: $*" >&2; exit 1; }
compose() { docker compose --env-file "$ENV_FILE" "${COMPOSE_FILES[@]}" "$@"; }

backup=${1:-$(ls -1t "$BACKUP_DIR"/*.dump 2>/dev/null | head -n 1 || true)}
[ -n "$backup" ] || fail "$BACKUP_DIR/에 백업 파일이 없다"
[ -s "$backup" ] || fail "백업 파일이 없거나 비어 있다: $backup"

schema=$(grep -E '^DB_SCHEMA=' "$ENV_FILE" | tail -n 1 | cut -d= -f2- || true)
schema=${schema:-erd}
[[ "$schema" =~ ^[a-z_][a-z0-9_]*$ ]] || fail "스키마 이름 형식이 이상하다: $schema"

# 운영 DB와 같은 이미지를 쓴다. 다른 버전이면 복원이 되더라도 운영에서 된다는 보장이 아니다
image=$(compose config --images db 2>/dev/null | head -n 1)
[ -n "$image" ] || fail "운영 compose에서 db 이미지를 찾지 못했다"

container="erd-backup-verify-$$"
cleanup() { docker rm -f "$container" > /dev/null 2>&1 || true; }
trap cleanup EXIT

log "백업: $backup ($(du -h "$backup" | cut -f1))"
log "임시 DB 시작: $image (컨테이너 $container, 네트워크 없음, 메모리 256MB)"
docker run -d --rm --name "$container" --network none --memory 256m \
  -e POSTGRES_PASSWORD="$(openssl rand -hex 16)" -e POSTGRES_DB=verify \
  "$image" > /dev/null

for _ in $(seq 1 30); do
  # 초기화 중 한 번 재시작하므로 접속이 실제로 되는지로 확인한다
  docker exec "$container" psql -U postgres -d verify -Atc 'select 1' > /dev/null 2>&1 && break
  sleep 2
done
docker exec "$container" psql -U postgres -d verify -Atc 'select 1' > /dev/null 2>&1 || fail "임시 DB가 60초 안에 뜨지 않았다"

log "복원"
# 소유자·권한은 운영 사용자 이름에 묶여 있으므로 빼고 복원한다. 오류가 하나라도 나면 멈춘다
docker exec -i "$container" pg_restore -U postgres -d verify --no-owner --no-privileges --exit-on-error < "$backup" \
  || fail "pg_restore가 실패했다"

# 테이블마다 행 수를 한 번의 쿼리로 센다 (이름 순서, "테이블|행 수")
count_sql="select string_agg(format('select %L as t, count(*) as n from %I.%I', table_name, table_schema, table_name), ' union all ' order by table_name)
           from information_schema.tables where table_schema = '$schema' and table_type = 'BASE TABLE'"
count_rows() {  # $1: 실행할 셸 명령(psql을 부르는), 결과: "테이블|행 수" 줄들
  local query
  query=$("$@" -Atc "$count_sql")
  [ -n "$query" ] || return 0
  "$@" -AtF '|' -c "select t, n from ($query) c order by t"
}
prod_psql() { compose exec -T db sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"' psql "$@"; }
temp_psql() { docker exec "$container" psql -v ON_ERROR_STOP=1 -U postgres -d verify "$@"; }

restored=$(count_rows temp_psql)
production=$(count_rows prod_psql)
[ -n "$restored" ] || fail "복원한 DB의 $schema 스키마에 테이블이 없다"

restored_tables=$(cut -d'|' -f1 <<< "$restored")
production_tables=$(cut -d'|' -f1 <<< "$production")
log "테이블: 복원 $(wc -l <<< "$restored_tables")개, 운영 $(wc -l <<< "$production_tables")개"

if [ "$restored_tables" != "$production_tables" ]; then
  echo "[verify] 테이블 목록이 다르다 (< 복원, > 운영):"
  diff <(echo "$restored_tables") <(echo "$production_tables") || true
  fail "테이블 목록이 운영과 다르다. 백업 뒤 마이그레이션이 적용됐거나 백업이 불완전하다"
fi

different=$(diff <(echo "$restored") <(echo "$production") | grep -E '^[<>]' || true)
if [ -n "$different" ]; then
  echo "[verify] 행 수가 다른 테이블 (< 복원, > 운영. 백업 뒤에 쓰인 데이터일 수 있다):"
  echo "$different"
else
  log "모든 테이블의 행 수가 운영과 같다"
fi
log "flyway 이력(복원): $(temp_psql -Atc "select string_agg(version || ':' || success, ' ' order by installed_rank) from $schema.flyway_schema_history")"
log "성공: $backup 은 복원된다"
