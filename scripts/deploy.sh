#!/usr/bin/env bash
# 운영 서버 배포 (docs/DEPLOY.md 4·5장). 서버의 배포 폴더(예: ~/erd_draw)에서 실행한다.
#
#   scripts/deploy.sh sha-<커밋>   백업 → 새 이미지로 교체 → 기동 확인. 실패하면 이전 이미지로 자동 복귀
#   scripts/deploy.sh --rollback   기록된 이전 이미지로 되돌린다 (이미지만. DB는 백업으로 따로 복원)
#   scripts/deploy.sh --status     지금 이미지, 이전 이미지, 최근 이력과 백업
#
# 종료 코드: 0 성공, 1 실패했지만 이전 상태로 돌아감(또는 아무것도 바꾸지 않음), 2 복귀도 실패(사람이 봐야 함)
# 운영 스모크 테스트는 여기서 하지 않는다. 고정 계정 값은 서버에 두지 않기 때문이다(GitHub Secrets).
#
# 서버가 아닌 곳에서 시험할 때만 쓰는 환경변수:
#   DEPLOY_COMPOSE_FILES   compose 파일 목록 (기본: 서버 구성)
#   DEPLOY_HEALTH_URL      기동 확인 주소 (기본: http://127.0.0.1:8080/login)
#   DEPLOY_HEALTH_TIMEOUT  기동 확인 최대 대기 초 (기본: 180)

set -euo pipefail

cd "$(dirname "$0")/.."

readonly ENV_FILE=.env
readonly STATE_DIR=.deploy
readonly BACKUP_DIR=backups
readonly KEEP_BACKUPS=10
readonly TAG_PATTERN='^sha-[0-9a-f]{7,40}$'
readonly HEALTH_URL="${DEPLOY_HEALTH_URL:-http://127.0.0.1:8080/login}"
readonly HEALTH_TIMEOUT="${DEPLOY_HEALTH_TIMEOUT:-180}"
read -ra COMPOSE_FILES <<< "${DEPLOY_COMPOSE_FILES:--f deploy/compose.yaml -f deploy/compose.prod.yaml -f deploy/compose.server.yaml}"

log() { echo "[deploy] $*"; }
fail() { echo "[deploy] 실패: $*" >&2; exit 1; }
compose() { docker compose --env-file "$ENV_FILE" "${COMPOSE_FILES[@]}" "$@"; }

# .env의 APP_IMAGE 값 (예: ghcr.io/owner/repo:sha-1a2b3c4)
current_image() {
  local image
  image=$(grep -E '^APP_IMAGE=' "$ENV_FILE" | tail -n 1 | cut -d= -f2-)
  [[ "$image" =~ :sha-[0-9a-f]+$ ]] || fail ".env의 APP_IMAGE가 '<이미지>:sha-<커밋>' 형식이 아니다"
  echo "$image"
}

# .env의 APP_IMAGE만 바꾼다. 임시 파일에 쓰고 권한(600)을 맞춘 뒤 한 번에 바꿔 끼워, 중간에 끊겨도 .env가 깨지지 않게 한다
write_image() {
  local image=$1 tmp
  tmp=$(mktemp "$ENV_FILE.XXXXXX")
  sed "s|^APP_IMAGE=.*|APP_IMAGE=$image|" "$ENV_FILE" > "$tmp"
  chmod --reference="$ENV_FILE" "$tmp"
  mv "$tmp" "$ENV_FILE"
}

history_line() { echo "$(date '+%Y-%m-%d %H:%M:%S') $*" >> "$STATE_DIR/history"; }

# DB 전체를 pg_dump 사용자 지정 형식으로 백업하고, 복원 도구로 읽히는지 확인한다. 최근 KEEP_BACKUPS개만 남긴다
backup_db() {
  local label=$1 file
  mkdir -p "$BACKUP_DIR"
  file="$BACKUP_DIR/backup-$(date '+%Y%m%d-%H%M%S')-before-$label.dump"
  log "DB 백업: $file"
  compose exec -T db sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > "$file" || fail "pg_dump가 실패했다: $file"
  chmod 600 "$file"
  [ -s "$file" ] || fail "백업 파일이 비어 있다: $file"
  compose exec -T db pg_restore --list < "$file" > /dev/null || fail "백업 파일을 읽을 수 없다: $file"
  ls -1t "$BACKUP_DIR"/backup-*.dump | tail -n +$((KEEP_BACKUPS + 1)) | xargs -r rm -f --
  LAST_BACKUP=$file
}

# 앱 컨테이너가 주어진 이미지로 떠 있고 HEALTH_URL이 200을 줄 때까지 기다린다
wait_healthy() {
  local image=$1 deadline container running
  deadline=$((SECONDS + HEALTH_TIMEOUT))
  while [ "$SECONDS" -lt "$deadline" ]; do
    container=$(compose ps -q app 2>/dev/null || true)
    if [ -n "$container" ]; then
      running=$(docker inspect -f '{{.Config.Image}} {{.State.Status}}' "$container" 2>/dev/null || true)
      if [ "$running" = "$image running" ] && curl -fs -o /dev/null --max-time 5 "$HEALTH_URL"; then
        return 0
      fi
    fi
    sleep 3
  done
  return 1
}

# 앱만 주어진 이미지로 다시 띄우고 기동을 확인한다. DB·Redis·nginx는 건드리지 않는다
switch_to() {
  local image=$1
  write_image "$image"
  compose up -d --no-deps app
  wait_healthy "$image"
}

deploy() {
  local tag=$1 from to repo old_previous
  [[ "$tag" =~ $TAG_PATTERN ]] || fail "태그는 sha-<커밋 7~40자리>여야 한다: $tag"
  from=$(current_image)
  repo=${from%:*}
  to="$repo:$tag"
  if [ "$from" = "$to" ]; then
    log "이미 $tag가 배포되어 있다. 기동만 확인한다"
    wait_healthy "$to" || { echo "[deploy] 지금 이미지가 응답하지 않는다" >&2; exit 2; }
    exit 0
  fi

  # 받지 못하면 아무것도 바꾸지 않고 끝낸다
  log "이미지 받기: $to"
  docker pull -q "$to" > /dev/null || fail "이미지를 받지 못했다(태그가 없거나 GHCR 로그인 필요): $to"

  backup_db "$tag"
  old_previous=$(cat "$STATE_DIR/previous" 2>/dev/null || true)
  echo "$from" > "$STATE_DIR/previous"

  log "교체: ${from##*:} → $tag"
  if switch_to "$to"; then
    history_line "deploy ${from##*:} -> $tag ok backup=$LAST_BACKUP"
    log "성공: $tag"
    exit 0
  fi

  log "새 이미지가 ${HEALTH_TIMEOUT}초 안에 응답하지 않았다. 최근 로그:"
  compose logs --tail=50 app || true
  log "이전 이미지로 복귀: ${from##*:}"
  if switch_to "$from"; then
    # 배포 전과 같은 상태이므로 이전 이미지 기록도 되살린다. 그래야 --rollback이 지금 이미지로 "되돌리는" 일이 없다
    if [ -n "$old_previous" ]; then
      echo "$old_previous" > "$STATE_DIR/previous"
    else
      rm -f "$STATE_DIR/previous"
    fi
    history_line "deploy ${from##*:} -> $tag failed, restored ${from##*:} backup=$LAST_BACKUP"
    echo "[deploy] 실패: $tag가 뜨지 않아 ${from##*:}로 되돌렸다. DB는 마이그레이션이 적용됐을 수 있다(백업: $LAST_BACKUP)" >&2
    exit 1
  fi
  history_line "deploy ${from##*:} -> $tag failed, restore failed backup=$LAST_BACKUP"
  echo "[deploy] 복귀도 실패했다. 사람이 확인해야 한다. 백업: $LAST_BACKUP (docs/DEPLOY.md 6장)" >&2
  exit 2
}

rollback() {
  local from to latest
  [ -s "$STATE_DIR/previous" ] || fail "되돌릴 이전 이미지 기록이 없다($STATE_DIR/previous)"
  from=$(current_image)
  to=$(cat "$STATE_DIR/previous")
  latest=$(ls -1t "$BACKUP_DIR"/backup-*.dump 2>/dev/null | head -n 1 || true)

  log "롤백: ${from##*:} → ${to##*:} (이미지만. DB는 그대로)"
  if switch_to "$to"; then
    # 한 번 더 롤백하면 원래대로 돌아가도록 이전 기록을 바꿔 둔다
    echo "$from" > "$STATE_DIR/previous"
    history_line "rollback ${from##*:} -> ${to##*:} ok"
    log "성공: ${to##*:}. 데이터 형식까지 되돌려야 하면 백업으로 복원한다: ${latest:-없음} (docs/DEPLOY.md 6장)"
    exit 0
  fi

  log "롤백 이미지가 응답하지 않아 원래 이미지로 돌아간다: ${from##*:}"
  compose logs --tail=50 app || true
  if switch_to "$from"; then
    history_line "rollback ${from##*:} -> ${to##*:} failed, restored ${from##*:}"
    echo "[deploy] 실패: ${to##*:}가 뜨지 않아 ${from##*:}로 되돌렸다" >&2
    exit 1
  fi
  history_line "rollback ${from##*:} -> ${to##*:} failed, restore failed"
  echo "[deploy] 원래 이미지로도 복귀하지 못했다. 사람이 확인해야 한다. 최근 백업: ${latest:-없음}" >&2
  exit 2
}

status() {
  echo "지금:   $(current_image)"
  echo "이전:   $(cat "$STATE_DIR/previous" 2>/dev/null || echo 없음)"
  echo "최근 백업:"
  ls -1t "$BACKUP_DIR"/backup-*.dump 2>/dev/null | head -n 3 | sed 's/^/  /' || true
  echo "최근 이력:"
  tail -n 5 "$STATE_DIR/history" 2>/dev/null | sed 's/^/  /' || true
}

main() {
  [ $# -eq 1 ] || fail "사용법: scripts/deploy.sh sha-<커밋> | --rollback | --status"
  [ -f "$ENV_FILE" ] || fail "$ENV_FILE이 없다. 배포 폴더에서 실행한다"
  mkdir -p "$STATE_DIR"

  if [ "$1" = "--status" ]; then
    status
    exit 0
  fi

  # 두 배포가 동시에 .env와 컨테이너를 바꾸지 않게 한다 (사람과 자동 배포가 겹치는 경우)
  exec 9> "$STATE_DIR/lock"
  flock -n 9 || fail "다른 배포가 진행 중이다"

  case "$1" in
    --rollback) rollback ;;
    *) deploy "$1" ;;
  esac
}

main "$@"
