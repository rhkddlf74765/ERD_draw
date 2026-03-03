-- set search path
set search_path to stagging_schema;

-------------------User------------------------------------------

-- user 테이블
-- 사용자를 식별 가능한 최소한의 정보와 생성, 업데이트 한 날짜와 현재 활성화된 상태인지 확인가능
-- 보안을 위해 패스워드는 암호화된 형태로 저장된다.
-- 사용자가 삭제될 경우 is_activate는 false가 되며 user_archive 테이블에 추가된다.
CREATE TABLE users (
    id bigint generated always as identity primary key ,
    username text not null,
    email text not null,
    password_hash text not null,
    created_at timestamp not null,
    updated_at timestamp not null,
    is_activate boolean not null
);

-------------------SchemaElement------------------------------------------

-- schemaElement를 가리키는 ERD를 위해 존재하는 객체를 저장하기 위한 최상위 테이블
-- SchemaElement를 상속하는 객체 타입별로 다른 테이블이 존재하며 schema_element 테이블에는 타입을 저장한다.
-- join table 전략 사용
-- 사용자 별로 생성하고 관리하는 스키마가 다르므로 users 테이블을 참조한다.
CREATE TABLE schema_element (
    id bigint generated always as identity primary key,
    name text not null,
    type text not null,
    user_id bigint not null,

    constraint fk_schema_user foreign key (user_id) references users(id)
                            on delete cascade
);

-------------------QueryLineResolver------------------------------------------

-- Line number와 생성된 객체가 매핑된 테이블
create table query_line_mapping (
    user_id bigint not null,
    line_number int not null,
    element_id bigint,

    primary key (user_id, line_number),

    -- user가 삭제되면 user 정보가 삭제된다.
    constraint fk_line_mapper_user foreign key (user_id) references users (id)
                                on delete cascade ,
    -- schema_element가 삭제되면 element_id는 null이 된다.
    -- cascade로 설정할 경우 실수로 인해 데이터가 삭제되는 것을 방지한다.
    constraint fk_line_mapper_schema foreign key (element_id) references schema_element (id)
                                on delete set null
);

-------------------EntityType------------------------------------------

create table entity_element (
    -- id는 pk이면서 동시에 fk (SchemaElement 상속)
    id bigint primary key ,

    constraint fk_entity_schema foreign key (id) references schema_element(id)
                            on delete cascade
);

-------------------RelationshipType------------------------------------------

create table relation_element (
    -- id는 pk이면서 동시에 fk (SchemaElement 상속)
    id bigint primary key ,
    mapping_type text ,

    constraint fk_relation_schema foreign key (id) references schema_element (id)
                              on delete cascade
);

-------------------RelationshipParticipant------------------------------------------

create table relationship_participant (
    id bigint primary key ,
    -- 참여자가 속한 RelationshipType
    relation_id bigint,
    -- 참여자가 가리키는 EntityType
    entity_id bigint,
    cardinality text,
    participation text,
    role_type text,

    -- relationshipType이 삭제되면 관련된 참여자들은 모두 삭제된다.
    constraint fk_participant_relation foreign key (relation_id) references relation_element(id)
                                      on delete cascade ,
    -- entityType이 삭제되면 entity를 가리키던 참여자는 삭제된다.
    -- 참여자가 삭제되어 관계에 참여하는 엔티티의 개수가 1개 이하일 경우 관계가 성립하지 않는다.
    -- 해당 로직은 비즈니스 로직에서 구현한다.
    constraint fk_participant_entity foreign key (entity_id) references entity_element (id)
                                      on delete cascade
);

-------------------Attribute------------------------------------------

-- attribute 객체가 저장된다.
-- attribute의 종류 (kind)에 따라 하위 테이블에도 저장된다.
-- join table 전략 사용
CREATE TABLE attribute_element (
    -- id는 pk이면서 동시에 fk (SchemaElement 상속)
    id bigint primary key ,
    -- attribute에 composite pattern을 적용하기 위해 존재
    -- 트리 구조로 attribute를 표현 가능하도록 자신을 참조한다.
    parent_id bigint ,

    -- attribute 종류를 구분하기 위해 존재
    kind text not null,

    constraint fk_attribute_schema foreign key (id) references schema_element(id)
                               on delete cascade ,
    constraint fk_attribute_parent_attribute foreign key(parent_id) references attribute_element(id)
                               on delete cascade
);

CREATE TABLE composite_attribute (
    -- id는 pk이면서 동시에 fk
    -- attribute_element를 가리키고 이는 본질적으로 SchemaElement를 의미하게 된다.
    id bigint primary key ,

    constraint fk_composite_attribute foreign key (id) references attribute_element (id)
                                 on delete cascade

);

CREATE TABLE multi_attribute (
    -- id는 pk이면서 동시에 fk
    -- attribute_element를 가리키고 이는 본질적으로 SchemaElement를 의미하게 된다.
    id bigint primary key ,
    data_type text not null ,
    min_count int default 0,
    max_count int default 5,

    constraint fk_multi_valued_attribute foreign key (id) references attribute_element(id)
                             on delete cascade
);

create table single_attribute (
    -- id는 pk이면서 동시에 fk
    -- attribute_element를 가리키고 이는 본질적으로 SchemaElement를 의미하게 된다.
    id bigint primary key ,
    data_type text not null ,

    constraint fk_single_valued_attribute foreign key (id) references attribute_element(id)
                              on delete cascade
);

-------------------Constraint------------------------------------------
-- attribute와 relationalColumn 클래스 두 곳에서 사용한다.
-- attribute와 column에 대해 독립적인 constraint 테이블을 만들 경우
-- 발생하는 데이터 중복을 피하기 위해 두 클래스를 모두 지원한다.
create table attribute_constraint (
    id bigint generated always as identity primary key ,
    type text not null,
    constraint_value text ,
    attribute_id bigint,
    column_id bigint,

    constraint fk_constraint_attribute foreign key (attribute_id) references attribute_element(id)
                                  on delete cascade
);

-------------------RelationalTable------------------------------------------
-- 관계형 모델의 table 클래스
create table relational_table (
    id bigint generated always as identity primary key ,
    user_id bigint,
    table_name text not null,

    -- user가 삭제되면 RelationalTable도 삭제된다.
    constraint fk_table_user foreign key (user_id) references users (id)
                              on delete cascade
);

-------------------RelationalColumn------------------------------------------
-- 관계형 모델의 column 클래스
create table relational_column (
    id bigint generated always as identity primary key ,
    name text not null,
    type text not null,
    table_id bigint,
    -- table의 pk를 빠르게 가져오기 위해 존재
    is_primary_key boolean not null,

    -- 테이블이 삭제되면 관련된 컬럼은 모두 삭제된다.
    constraint fk_column_table foreign key (table_id) references relational_table(id)
                               on delete cascade
);

-------------------PK table------------------------------------------
-- RelationalTable의 PK를 빠르게 가져올 수 있도록 하는 테이블
-- RelationalTable이 가지는 pk를 테이블 수준에서 저장하도록 한다.
create table table_pks (
    table_id bigint,
    column_id bigint,

    primary key (table_id, column_id),

    constraint fk_pk_repo_table foreign key (table_id) references relational_table (id)
                       on delete cascade ,
    constraint fk_pk_repo_column foreign key (column_id) references relational_column (id)
                       on delete cascade
);

-- attribute_constraint 테이블의 column_id의 fk 제약조건 추가
alter table attribute_constraint
add constraint fk_constraint_column foreign key (column_id) references relational_column (id)
on delete cascade ;


