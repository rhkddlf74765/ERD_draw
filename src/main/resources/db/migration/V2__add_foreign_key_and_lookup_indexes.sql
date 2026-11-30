-- V2: 외래 키 참조 컬럼과 조회 조건 컬럼에 인덱스 추가 (성능 개선 단계 S2, 2026-11-30)
--
-- 이유: PostgreSQL은 외래 키를 만들 때 참조하는 쪽(자식) 컬럼에 인덱스를 만들지 않는다.
--   부모 행을 지우면 행마다 자식 테이블을 검사하는데, 인덱스가 없으면 자식 테이블 전체를 훑는다.
--   관계형 모델 재생성은 이전 모델을 지우고 다시 만들므로, 다른 사용자의 데이터가 쌓일수록 느려졌다
--   (측정: 다른 작업 공간 100개에서 컬럼 600개 삭제 1문장이 약 3초, 대부분 외래 키 검사).
-- 원칙: 참조 컬럼으로 시작하는 인덱스가 없는 외래 키에는 모두 인덱스를 둔다 (18개). 이미 같은 컬럼으로
--   시작하는 유니크 인덱스가 있는 외래 키(예: primary_key_column_member.group_id)는 그 인덱스를 쓰므로 추가하지 않는다.
--   외래 키가 아닌 조회 조건 컬럼 3개도 추가한다 (지연 로딩·외부 테이블 조회가 전체 테이블을 훑었다).
-- 데이터는 바꾸지 않는다. CONCURRENTLY는 쓰지 않는다(트랜잭션 안에서 실행, 데이터가 작아 쓰기가 막히는 시간이 짧다).
-- 큰 테이블에 인덱스를 추가할 때는 CONCURRENTLY와 트랜잭션 밖 실행이 필요하다.

-- 1. 외래 키 참조 컬럼 (18개)
-- 관계형 모델: 컬럼·테이블을 지울 때의 외래 키 검사 (재생성 정리 삭제)
CREATE INDEX idx_attribute_constraint_column_id ON attribute_constraint (column_id);
CREATE INDEX idx_primary_key_column_member_column_id ON primary_key_column_member (column_id);
CREATE INDEX idx_foreign_key_column_member_local_column_id ON foreign_key_column_member (local_column_id);
CREATE INDEX idx_foreign_key_column_member_referenced_column_id ON foreign_key_column_member (referenced_column_id);
CREATE INDEX idx_composite_column_member_column_id ON composite_column_member (column_id);
CREATE INDEX idx_constraint_column_column_id ON constraint_column (column_id);
CREATE INDEX idx_foreign_key_column_group_table_id ON foreign_key_column_group (table_id);
CREATE INDEX idx_foreign_key_column_group_referenced_table_id ON foreign_key_column_group (referenced_table_id);
CREATE INDEX idx_composite_column_group_table_id ON composite_column_group (table_id);
CREATE INDEX idx_table_constraint_referenced_table_id ON table_constraint (referenced_table_id);
CREATE INDEX idx_constraint_column_constraint_id ON constraint_column (constraint_id);
CREATE INDEX idx_constraint_roles_constraint_id ON constraint_roles (constraint_id);
-- ER 모델: 속성별 제약 지연 로딩, 요소를 지울 때의 외래 키 검사
CREATE INDEX idx_attribute_constraint_attribute_id ON attribute_constraint (attribute_id);
CREATE INDEX idx_attribute_element_parent_attribute_id ON attribute_element (parent_attribute_id);
CREATE INDEX idx_relationship_participant_relation_id ON relationship_participant (relation_id);
CREATE INDEX idx_relationship_participant_entity_id ON relationship_participant (entity_id);
-- 사용자·작업 공간
CREATE INDEX idx_users_selected_workspace_id ON users (selected_workspace_id);
CREATE INDEX idx_workspaces_owner_id ON workspaces (owner_id);

-- 2. 외래 키가 아닌 조회 조건 (3개)
-- 엔티티별 속성 지연 로딩
CREATE INDEX idx_attribute_element_owner_id ON attribute_element (owner_id);
-- 재생성 중 외부 테이블 이름 조회(workspace_id + table_name), 정리 삭제의 작업 공간 조건(workspace_id만 써도 앞 컬럼이라 이 인덱스를 쓴다)
CREATE INDEX idx_schema_table_workspace_id_table_name ON schema_table (workspace_id, table_name);
-- 작업 공간의 스키마 요소 전체 조회
CREATE INDEX idx_schema_element_workspace_id ON schema_element (workspace_id);
