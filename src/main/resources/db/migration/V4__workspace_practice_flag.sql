-- V4: 실습 작업 공간을 이름이 아니라 표시(practice)로 구분한다 (2026-12-07)
--
-- 지금까지 실습 버튼은 'Tutorial - Practice' 이름으로 실습 작업 공간을 찾아 다시 썼다. 사용자가 같은 이름의 작업 공간을
-- 만들거나 실습 작업 공간의 이름을 바꾸면 구분할 수 없어서, 실습 여부를 열로 둔다.
-- 1. 열을 추가한다. 기존 작업 공간은 실습이 아니다(false).
-- 2. 기존 실습 작업 공간을 표시한다. 사용자마다 그 이름의 작업 공간 중 가장 먼저 만든 것 하나만 표시한다(3의 제약 때문).
-- 3. 사용자당 실습 작업 공간은 하나다. 실습 시작을 빠르게 두 번 눌러도 둘이 생기지 않게 DB가 막는다.
--    실습이 아닌 작업 공간의 이름 중복은 그대로 허용한다.

ALTER TABLE workspaces ADD COLUMN practice boolean NOT NULL DEFAULT false;

UPDATE workspaces w
SET practice = true
WHERE w.name = 'Tutorial - Practice'
  AND w.id = (
      SELECT min(x.id) FROM workspaces x
      WHERE x.owner_id = w.owner_id AND x.name = 'Tutorial - Practice'
  );

CREATE UNIQUE INDEX uk_workspaces_owner_practice ON workspaces (owner_id) WHERE practice;
