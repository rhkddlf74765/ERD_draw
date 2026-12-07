-- V3: 작업 공간을 지우면 딸린 데이터도 함께 지운다 (ON DELETE CASCADE, 2026-12-07)
--
-- 문제: 작업 공간을 지워도 줄·스키마·관계형 테이블·다이어그램·상태 행이 남았다. 이 테이블들은 workspace_id 값만
--   가지고 workspaces를 가리키는 외래 키가 없었고, 애플리케이션도 따로 지우지 않았다.
-- 결정: 딸린 데이터를 지우는 책임을 DB에 둔다. 딸린 데이터에는 삭제 때 지킬 비즈니스 규칙이 없고, 하위 테이블 20여 개의
--   삭제 순서를 코드로 다시 만들 필요가 없다. 휴지통·복구·감사 로그는 애플리케이션이 소프트 삭제로 맡고,
--   실제로 행을 지울 때만 이 CASCADE가 동작한다. 감사 로그 테이블은 workspaces에 CASCADE 외래 키를 걸면 안 된다.
-- 순서:
--   1. 부모가 자식을 소유하는 외래 키(22개)를 ON DELETE CASCADE로 다시 건다. 이름은 V1과 같게 둔다.
--      예: 테이블 → 컬럼, 컬럼 → 컬럼 제약(attribute_constraint.column_id), 그룹 → 멤버, 관계 → 참여자,
--      상위 클래스 행 → 하위 클래스 행(JOINED 상속), 복합 속성 → 하위 속성.
--   2. 다른 데이터를 가리키기만 하는 외래 키(8개: 멤버 → 컬럼, 참여자 → 엔티티, FK 그룹 → 참조 테이블 등)는
--      CASCADE로 바꾸지 않고 검사 시점만 커밋으로 미룬다(DEFERRABLE INITIALLY DEFERRED).
--      - CASCADE로 바꾸면 앱이 엔티티나 컬럼 하나를 지울 때 지금은 막히던 경우가, 가리키던 행을 조용히 지우는 것으로 바뀐다.
--      - 그대로(즉시 검사) 두면 작업 공간을 지울 때 막힌다. CASCADE는 경로마다 따로 실행되고 경로가 끝날 때마다 검사하므로,
--        엔티티 쪽 경로가 끝난 시점에 아직 지워지지 않은 참여자(관계 쪽 경로에서 지워질 행)가 엔티티를 가리키고 있다.
--      - 미루면 커밋 때 한 번 검사한다. 그때는 같은 작업 공간의 행이 모두 지워져 통과하고, 다른 경우의 위반은 여전히 막힌다.
--   3. ER 다이어그램 하위 3개 테이블의 erd_diagram_id에 외래 키를 건다(전에는 없었다). 걸기 전에 고아 행을 지운다.
--   4. 주인 작업 공간이 없는 최상위 행을 지운다. 1·3이 있어 그 아래 행도 함께 지워진다.
--      주인이 이미 없어 화면 어디서도 볼 수 없던 행이다.
--   5. 최상위 8개 테이블의 workspace_id에 workspaces 외래 키를 건다. 미뤄 둔 검사가 남아 있으면 ALTER TABLE을 할 수 없어서
--      먼저 SET CONSTRAINTS ALL IMMEDIATE로 검사를 끝낸다.
--   6. 외래 키 열 중 그 열로 시작하는 인덱스가 없는 곳(erd_diagram_favorite_style.workspace_id)에 인덱스를 둔다.
--   7. column_group(JOINED 상속의 부모)은 외래 키가 자식 → 부모 방향이라, 자식 그룹 행이 CASCADE나 관계형 모델 재생성 정리로
--      지워져도 부모 행이 남는다. 자식 3개 테이블에 커밋 때 실행되는 삭제 트리거를 두어 같은 id의 부모 행을 지우고,
--      이미 남아 있는 부모 행을 지운다. 커밋 때 실행하므로 Hibernate가 부모 행을 직접 지운 경우에는 지울 행이 없을 뿐 충돌하지 않는다.
-- workspaces.owner_id(사용자 삭제), users.selected_workspace_id(User.removeWorkSpace가 처리)는 바꾸지 않는다.

-- 1. 소유 외래 키를 CASCADE로
ALTER TABLE attribute_constraint DROP CONSTRAINT fk43yw8jixn9ic6gjd0rrdciioj;
ALTER TABLE attribute_constraint ADD CONSTRAINT fk43yw8jixn9ic6gjd0rrdciioj FOREIGN KEY (attribute_id) REFERENCES single_attribute(id) ON DELETE CASCADE;
ALTER TABLE attribute_constraint DROP CONSTRAINT fkb81l9f9n2gh43hih9x8quf9ou;
ALTER TABLE attribute_constraint ADD CONSTRAINT fkb81l9f9n2gh43hih9x8quf9ou FOREIGN KEY (column_id) REFERENCES schema_column(id) ON DELETE CASCADE;
ALTER TABLE attribute_element DROP CONSTRAINT fkm1j0x5hkn2kpwqtyto5p03cav;
ALTER TABLE attribute_element ADD CONSTRAINT fkm1j0x5hkn2kpwqtyto5p03cav FOREIGN KEY (id) REFERENCES schema_element(id) ON DELETE CASCADE;
ALTER TABLE attribute_element DROP CONSTRAINT fk67a2l8n4uceeb6uyhaqo7a7vj;
ALTER TABLE attribute_element ADD CONSTRAINT fk67a2l8n4uceeb6uyhaqo7a7vj FOREIGN KEY (parent_attribute_id) REFERENCES attribute_element(id) ON DELETE CASCADE;
ALTER TABLE composite_attribute DROP CONSTRAINT fk5ja2rpt48y4mbc2pofrmprym0;
ALTER TABLE composite_attribute ADD CONSTRAINT fk5ja2rpt48y4mbc2pofrmprym0 FOREIGN KEY (id) REFERENCES attribute_element(id) ON DELETE CASCADE;
ALTER TABLE composite_column_group DROP CONSTRAINT fk6s6lvv67t7x9oejq62p6pv0r7;
ALTER TABLE composite_column_group ADD CONSTRAINT fk6s6lvv67t7x9oejq62p6pv0r7 FOREIGN KEY (id) REFERENCES column_group(id) ON DELETE CASCADE;
ALTER TABLE composite_column_group DROP CONSTRAINT fk68ic2fjqjpk3xhf9wq83mtuem;
ALTER TABLE composite_column_group ADD CONSTRAINT fk68ic2fjqjpk3xhf9wq83mtuem FOREIGN KEY (table_id) REFERENCES schema_table(id) ON DELETE CASCADE;
ALTER TABLE composite_column_member DROP CONSTRAINT fkffy9ufmvkpacdg58styeo8pqn;
ALTER TABLE composite_column_member ADD CONSTRAINT fkffy9ufmvkpacdg58styeo8pqn FOREIGN KEY (group_id) REFERENCES composite_column_group(id) ON DELETE CASCADE;
ALTER TABLE constraint_column DROP CONSTRAINT fkirapoxbqequv42pale528hu3c;
ALTER TABLE constraint_column ADD CONSTRAINT fkirapoxbqequv42pale528hu3c FOREIGN KEY (constraint_id) REFERENCES table_constraint(id) ON DELETE CASCADE;
ALTER TABLE constraint_roles DROP CONSTRAINT fkfyjgjb3iomb2q9akpjnrkkc16;
ALTER TABLE constraint_roles ADD CONSTRAINT fkfyjgjb3iomb2q9akpjnrkkc16 FOREIGN KEY (constraint_id) REFERENCES table_constraint(id) ON DELETE CASCADE;
ALTER TABLE entity_element DROP CONSTRAINT fkge6tp0n0ukni89x7dcvdor600;
ALTER TABLE entity_element ADD CONSTRAINT fkge6tp0n0ukni89x7dcvdor600 FOREIGN KEY (id) REFERENCES schema_element(id) ON DELETE CASCADE;
ALTER TABLE foreign_key_column_group DROP CONSTRAINT fkeafurtm6gdw4gsf8j27xv892v;
ALTER TABLE foreign_key_column_group ADD CONSTRAINT fkeafurtm6gdw4gsf8j27xv892v FOREIGN KEY (id) REFERENCES column_group(id) ON DELETE CASCADE;
ALTER TABLE foreign_key_column_group DROP CONSTRAINT fkls3r3vdqpx9v5idhb2ditgeie;
ALTER TABLE foreign_key_column_group ADD CONSTRAINT fkls3r3vdqpx9v5idhb2ditgeie FOREIGN KEY (table_id) REFERENCES schema_table(id) ON DELETE CASCADE;
ALTER TABLE foreign_key_column_member DROP CONSTRAINT fkp3iv2wd9f2t5mo0vid5lp3tn8;
ALTER TABLE foreign_key_column_member ADD CONSTRAINT fkp3iv2wd9f2t5mo0vid5lp3tn8 FOREIGN KEY (group_id) REFERENCES foreign_key_column_group(id) ON DELETE CASCADE;
ALTER TABLE multi_attribute DROP CONSTRAINT fko5lsv2ool969kufh2dcs0cuvm;
ALTER TABLE multi_attribute ADD CONSTRAINT fko5lsv2ool969kufh2dcs0cuvm FOREIGN KEY (id) REFERENCES attribute_element(id) ON DELETE CASCADE;
ALTER TABLE primary_key_column_member DROP CONSTRAINT fk2arsgvohkb59cmpbwqakgruln;
ALTER TABLE primary_key_column_member ADD CONSTRAINT fk2arsgvohkb59cmpbwqakgruln FOREIGN KEY (group_id) REFERENCES primary_key_group(id) ON DELETE CASCADE;
ALTER TABLE primary_key_group DROP CONSTRAINT fk764l2guj1obceq5l8m98xq936;
ALTER TABLE primary_key_group ADD CONSTRAINT fk764l2guj1obceq5l8m98xq936 FOREIGN KEY (id) REFERENCES column_group(id) ON DELETE CASCADE;
ALTER TABLE primary_key_group DROP CONSTRAINT fkaork30er2f7m6l4o8n7gqymnw;
ALTER TABLE primary_key_group ADD CONSTRAINT fkaork30er2f7m6l4o8n7gqymnw FOREIGN KEY (table_id) REFERENCES schema_table(id) ON DELETE CASCADE;
ALTER TABLE relation_element DROP CONSTRAINT fk4rehv2jyudlt77uck1u665aqv;
ALTER TABLE relation_element ADD CONSTRAINT fk4rehv2jyudlt77uck1u665aqv FOREIGN KEY (id) REFERENCES schema_element(id) ON DELETE CASCADE;
ALTER TABLE relationship_participant DROP CONSTRAINT fkbj6sryds33itj4d4v21rc211v;
ALTER TABLE relationship_participant ADD CONSTRAINT fkbj6sryds33itj4d4v21rc211v FOREIGN KEY (relation_id) REFERENCES relation_element(id) ON DELETE CASCADE;
ALTER TABLE schema_column DROP CONSTRAINT fk520llfhw9ox7w227x3farwxld;
ALTER TABLE schema_column ADD CONSTRAINT fk520llfhw9ox7w227x3farwxld FOREIGN KEY (table_id) REFERENCES schema_table(id) ON DELETE CASCADE;
ALTER TABLE single_attribute DROP CONSTRAINT fkb5o00hduq5bf101kntp9gkf7v;
ALTER TABLE single_attribute ADD CONSTRAINT fkb5o00hduq5bf101kntp9gkf7v FOREIGN KEY (id) REFERENCES attribute_element(id) ON DELETE CASCADE;

-- 2. 가리키기만 하는 외래 키는 커밋 때 검사
ALTER TABLE composite_column_member ALTER CONSTRAINT fkehfjl2qwedtwb8d02rji3pya1 DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE constraint_column ALTER CONSTRAINT fkkpwa50x1wpjs319ybokwmlitt DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE foreign_key_column_group ALTER CONSTRAINT fkh0qjh66w6sv5val0lqbwrg8n6 DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE foreign_key_column_member ALTER CONSTRAINT fk7kr95m3pjd3qhgmm4o4d72q6r DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE foreign_key_column_member ALTER CONSTRAINT fkec7fci50xe2pjigs6omtkh1x4 DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE primary_key_column_member ALTER CONSTRAINT fkago6y7qnlf06fmlxocklvig52 DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE relationship_participant ALTER CONSTRAINT fkimw69lex0n5pb7kdksspvxkps DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE table_constraint ALTER CONSTRAINT fkgpqvbjgxrnyw2ow8e146rnnrl DEFERRABLE INITIALLY DEFERRED;

-- 3. ER 다이어그램 하위 테이블 → erd_diagram
DELETE FROM erd_diagram_node WHERE erd_diagram_id NOT IN (SELECT id FROM erd_diagram);
DELETE FROM erd_diagram_edge WHERE erd_diagram_id NOT IN (SELECT id FROM erd_diagram);
DELETE FROM erd_diagram_type_style WHERE erd_diagram_id NOT IN (SELECT id FROM erd_diagram);
ALTER TABLE erd_diagram_node ADD CONSTRAINT fk_erd_diagram_node_erd_diagram FOREIGN KEY (erd_diagram_id) REFERENCES erd_diagram(id) ON DELETE CASCADE;
ALTER TABLE erd_diagram_edge ADD CONSTRAINT fk_erd_diagram_edge_erd_diagram FOREIGN KEY (erd_diagram_id) REFERENCES erd_diagram(id) ON DELETE CASCADE;
ALTER TABLE erd_diagram_type_style ADD CONSTRAINT fk_erd_diagram_type_style_erd_diagram FOREIGN KEY (erd_diagram_id) REFERENCES erd_diagram(id) ON DELETE CASCADE;

-- 4. 주인 작업 공간이 없는 행 지우기
DELETE FROM script_line WHERE workspace_id NOT IN (SELECT id FROM workspaces);
DELETE FROM schema_element WHERE workspace_id NOT IN (SELECT id FROM workspaces);
DELETE FROM schema_table WHERE workspace_id NOT IN (SELECT id FROM workspaces);
DELETE FROM erd_diagram WHERE workspace_id NOT IN (SELECT id FROM workspaces);
DELETE FROM relational_diagram WHERE workspace_id NOT IN (SELECT id FROM workspaces);
DELETE FROM schema_model_state WHERE workspace_id NOT IN (SELECT id FROM workspaces);
DELETE FROM relational_model_state WHERE workspace_id NOT IN (SELECT id FROM workspaces);
DELETE FROM erd_diagram_favorite_style WHERE workspace_id NOT IN (SELECT id FROM workspaces);

-- 5. 최상위 테이블 → workspaces
SET CONSTRAINTS ALL IMMEDIATE;
ALTER TABLE script_line ADD CONSTRAINT fk_script_line_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE;
ALTER TABLE schema_element ADD CONSTRAINT fk_schema_element_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE;
ALTER TABLE schema_table ADD CONSTRAINT fk_schema_table_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE;
ALTER TABLE erd_diagram ADD CONSTRAINT fk_erd_diagram_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE;
ALTER TABLE relational_diagram ADD CONSTRAINT fk_relational_diagram_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE;
ALTER TABLE schema_model_state ADD CONSTRAINT fk_schema_model_state_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE;
ALTER TABLE relational_model_state ADD CONSTRAINT fk_relational_model_state_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE;
ALTER TABLE erd_diagram_favorite_style ADD CONSTRAINT fk_erd_diagram_favorite_style_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE;

-- 6. 인덱스
CREATE INDEX idx_erd_diagram_favorite_style_workspace_id ON erd_diagram_favorite_style (workspace_id);

-- 7. 자식 그룹 행을 지우면 column_group 부모 행도 지운다
CREATE FUNCTION delete_column_group_parent() RETURNS trigger
    LANGUAGE plpgsql
    SET search_path FROM CURRENT
AS $$
BEGIN
    DELETE FROM column_group WHERE id = OLD.id;
    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER trg_primary_key_group_delete_parent
    AFTER DELETE ON primary_key_group DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION delete_column_group_parent();
CREATE CONSTRAINT TRIGGER trg_foreign_key_column_group_delete_parent
    AFTER DELETE ON foreign_key_column_group DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION delete_column_group_parent();
CREATE CONSTRAINT TRIGGER trg_composite_column_group_delete_parent
    AFTER DELETE ON composite_column_group DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION delete_column_group_parent();

DELETE FROM column_group
WHERE id NOT IN (SELECT id FROM primary_key_group)
  AND id NOT IN (SELECT id FROM foreign_key_column_group)
  AND id NOT IN (SELECT id FROM composite_column_group);
