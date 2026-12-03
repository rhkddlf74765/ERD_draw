#!/usr/bin/env bash
# 배포 전용 SSM 문서(erd-draw-deploy)를 운영 서버에서 실행하고, 끝날 때까지 기다려 출력과 결과를 돌려준다 (deploy workflow용).
#
#   .github/scripts/ssm-run.sh deploy <40자리 커밋>
#   .github/scripts/ssm-run.sh rollback
#
# 필요한 환경변수: DEPLOY_INSTANCE_ID. AWS 자격 증명과 리전은 앞 단계(configure-aws-credentials)가 넣는다.
# 종료 코드: 서버 명령이 성공하면 0, 실패·시간 초과·취소면 1

set -euo pipefail

readonly DOCUMENT=erd-draw-deploy
# 문서의 실행 제한(900초)보다 조금 길게 기다린다
readonly WAIT_SECONDS=960

action=${1:?Action(deploy|rollback)이 필요하다}
commit=${2:-none}
: "${DEPLOY_INSTANCE_ID:?DEPLOY_INSTANCE_ID가 필요하다}"

command_id=$(aws ssm send-command \
  --document-name "$DOCUMENT" \
  --instance-ids "$DEPLOY_INSTANCE_ID" \
  --parameters "Action=$action,Commit=$commit" \
  --comment "github run $GITHUB_RUN_ID: $action ${commit:0:7}" \
  --query Command.CommandId --output text)
echo "SSM command: $command_id ($action ${commit:0:7})"

status=Pending
deadline=$((SECONDS + WAIT_SECONDS))
while [ "$SECONDS" -lt "$deadline" ]; do
  sleep 10
  # 보낸 직후에는 실행 기록이 아직 없을 수 있다(InvocationDoesNotExist). 그때는 다음 차례에 다시 본다
  status=$(aws ssm get-command-invocation --command-id "$command_id" --instance-id "$DEPLOY_INSTANCE_ID" \
    --query Status --output text 2>/dev/null) || continue
  case "$status" in
    Pending|InProgress|Delayed) continue ;;
    *) break ;;
  esac
done

aws ssm get-command-invocation --command-id "$command_id" --instance-id "$DEPLOY_INSTANCE_ID" \
  --query '[StandardOutputContent, StandardErrorContent]' --output text || true
echo "SSM status: $status"
[ "$status" = Success ]
