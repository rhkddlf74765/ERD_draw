set search_path to stagging_schema;

CREATE TABLE users (
    id bigint generated always as identity primary key,
    email text not null unique,
    password text not null,
    name text not null,
    role text not null,
    selected_workspace_id bigint
);

CREATE TABLE workspaces (
    id bigint generated always as identity primary key,
    owner_id bigint not null,
    name varchar(100) not null,
    dsl_content text,
    relational_model_content text,
    sql_content text,
    selected boolean not null,
    display_mode varchar(20) not null,
    realtime_enabled boolean not null,
    created_at timestamp not null,
    updated_at timestamp not null,
    constraint fk_workspace_owner foreign key (owner_id) references users(id)
        on delete cascade
);

alter table users
add constraint fk_selected_workspace foreign key (selected_workspace_id)
references workspaces(id);
