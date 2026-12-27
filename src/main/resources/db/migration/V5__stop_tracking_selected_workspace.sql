-- V5: 선택된 작업 공간을 앱이 더 이상 쓰지 않아도 저장과 삭제가 되게 한다 (#53, 2026-12-27)
--
-- 배경: 편집기가 주소의 작업 공간 id로 작업 공간을 열게 되어, 앱은 workspaces.selected와
--   users.selected_workspace_id를 읽지도 쓰지도 않는다.
-- 두 컬럼은 이번 릴리스에서 지우지 않는다. 앱이 시작할 때 엔티티와 DB 컬럼을 대조하므로(ddl-auto=validate),
--   지우면 롤백한 이전 이미지가 기동하지 못한다. 컬럼 삭제는 다음 릴리스에서 한다(#62).
-- 순서:
--   1. workspaces.selected에 기본값 false를 둔다. 새 앱은 이 컬럼에 값을 넣지 않는데 NOT NULL이라 기본값이 없으면 저장이 실패한다.
--   2. users.selected_workspace_id 외래 키를 ON DELETE SET NULL로 다시 건다. 전에는 User.removeWorkSpace가 지우기 전에
--      이 값을 비웠다. 새 앱은 비우지 않으므로, 예전에 선택했던 작업 공간을 지울 때 DB가 비운다. 이름은 V1과 같게 둔다.
-- 이전 이미지와의 호환: 이전 이미지는 selected 값을 직접 넣고, 지우기 전에 selected_workspace_id를 스스로 비운다.
--   그래서 기본값과 SET NULL이 쓰이지 않을 뿐 동작은 같다.

-- 1. selected 기본값
ALTER TABLE workspaces ALTER COLUMN selected SET DEFAULT false;

-- 2. 선택된 작업 공간 외래 키를 SET NULL로
ALTER TABLE users DROP CONSTRAINT fknniu10capphsx1kj3wscc4035;
ALTER TABLE users ADD CONSTRAINT fknniu10capphsx1kj3wscc4035 FOREIGN KEY (selected_workspace_id) REFERENCES workspaces(id) ON DELETE SET NULL;
