# ERD Generator Architecture

## Current Concurrency Scope

The project currently handles concurrency only partially.

- Request-level atomicity is handled with Spring transactions.
- ERD and relational diagram persistence entities use JPA `@Version`.
- Frontend line commands are queued within a single browser tab.
- Workspace-wide concurrent editing across multiple tabs or users is not fully controlled yet.

## System Architecture

```mermaid
flowchart TB
    User[User Browser]

    subgraph Frontend["Frontend - React CSR + Thymeleaf SSR"]
        SSR[Thymeleaf Pages<br/>landing/login/signup/workspace-select]
        Entry[workspace.entry.jsx<br/>Workspace State Owner]
        WorkspaceView[WorkspaceView]
        TopBar[TopBar<br/>Settings / Workspace / Logout]
        WorkspaceModal[WorkspaceModal<br/>create/select/rename/delete]
        DslEditor[DSL Editor<br/>Lines]
        ErdPanel[ERD Panel]
        RelPanel[Relational Diagram Panel]
        SqlPanel[SQL Panel]
        Services[Services/API Layer]
        DomainFE[Frontend Domain<br/>line / erd / relational / sql]
    end

    subgraph Backend["Backend - Spring Boot"]
        AuthController[AuthController]
        WorkspaceController[WorkSpaceController]
        WorkspaceEditorController[WorkspaceEditorController]
        SchemaController[WorkspaceSchemaCommandController]
        ErdController[ErDiagramController]
        RelModelController[RelationalModelController]
        RelDiagramController[RelationalDiagramController]
        SqlController[WorkspaceSqlCommandController]
        DialectController[SqlDialectController]

        subgraph AppLayer["Application / Orchestration"]
            SchemaOrchestrator[SchemaCommandOrchestrator]
            EditorLoad[WorkspaceEditorLoadService]
            RelModelRegen[RelationalModelRegenerationService]
            RelDiagramService[RelationalDiagramService]
            SqlGeneration[SqlGenerationApplicationService]
            WorkspaceLifecycle[WorkSpaceLifecycleService]
        end

        subgraph Domain["Domain Core"]
            Workspace[Workspace]
            Lines[WorkspaceLine]
            SchemaElement[SchemaElement<br/>Entity / Attribute / Relationship]
            ErdDomain[ER Diagram Domain]
            RelModel[Relational Model<br/>SchemaTable / SchemaColumn]
            RelDiagram[Relational Diagram Domain]
            SqlDomain[SQL Generation Domain]
        end

        subgraph Persistence["Persistence"]
            JpaRepos[JPA Repositories]
            ErdStorage[ERD Structured Tables]
            RelDiagramJson[Relational Diagram JSON]
            RelModelTables[Relational Model Tables]
            SqlProjection[SQL Projection Queries]
        end

        DB[(PostgreSQL)]
    end

    User --> SSR
    SSR --> Entry
    Entry --> WorkspaceView
    WorkspaceView --> TopBar
    WorkspaceView --> WorkspaceModal
    WorkspaceView --> DslEditor
    WorkspaceView --> ErdPanel
    WorkspaceView --> RelPanel
    WorkspaceView --> SqlPanel
    WorkspaceView --> Services
    Services --> DomainFE

    Services --> AuthController
    Services --> WorkspaceController
    Services --> WorkspaceEditorController
    Services --> SchemaController
    Services --> ErdController
    Services --> RelModelController
    Services --> RelDiagramController
    Services --> SqlController
    Services --> DialectController

    WorkspaceController --> WorkspaceLifecycle
    WorkspaceEditorController --> EditorLoad
    SchemaController --> SchemaOrchestrator
    RelModelController --> RelModelRegen
    RelDiagramController --> RelDiagramService
    SqlController --> SqlGeneration

    SchemaOrchestrator --> SchemaElement
    SchemaOrchestrator --> Lines
    SchemaOrchestrator --> ErdDomain
    RelModelRegen --> RelModel
    RelDiagramService --> RelModel
    RelDiagramService --> RelDiagram
    SqlGeneration --> SqlProjection
    SqlGeneration --> SqlDomain
    WorkspaceLifecycle --> Workspace
    EditorLoad --> Workspace
    EditorLoad --> Lines
    EditorLoad --> ErdDomain

    Workspace --> JpaRepos
    Lines --> JpaRepos
    SchemaElement --> JpaRepos
    ErdDomain --> ErdStorage
    RelModel --> RelModelTables
    RelDiagram --> RelDiagramJson
    SqlProjection --> RelModelTables

    JpaRepos --> DB
    ErdStorage --> DB
    RelModelTables --> DB
    RelDiagramJson --> DB
```

## Main Use Case Flow

```mermaid
sequenceDiagram
    participant FE as Frontend
    participant SC as SchemaCommandOrchestrator
    participant ER as ER Diagram
    participant RM as Relational Model
    participant RD as Relational Diagram
    participant SQL as SQL Generation
    participant DB as PostgreSQL

    FE->>SC: DSL line create/update/delete
    SC->>DB: line 저장/수정/삭제
    SC->>DB: schema element 생성/수정/삭제
    SC->>ER: ERD projection 변경
    ER->>DB: ERD node/edge 저장
    SC-->>FE: line result + ERD patch

    FE->>RD: Draw Relational Diagram 요청
    RD->>RM: schema version 확인
    RM->>DB: schema element -> relational model 재생성 필요 시 저장
    RD->>DB: relational model projection 조회
    RD->>DB: relational diagram JSON 저장/조회
    RD-->>FE: relational diagram view

    FE->>SQL: Get SQL 요청
    SQL->>DB: SQL projection queries로 relational model 조회
    SQL->>SQL: server-side workspace dialect 기준 SQL 생성
    SQL-->>FE: statements
```
