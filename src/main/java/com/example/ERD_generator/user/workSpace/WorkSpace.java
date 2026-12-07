package com.example.ERD_generator.user.workSpace;

import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceCreateRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceUpdateRequest;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.user.User;
import jakarta.persistence.Access;
import jakarta.persistence.AccessType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 사용자가 소유하는 작업 공간을 나타내는 루트 엔티티이다.
 * <p>
 * 워크스페이스의 이름, 선택 여부, SQL 방언, 소유자, 생성/수정 시각 같은 메타데이터만 가진다.
 * 라인 편집과 다이어그램 변경은 별도 도메인과 서비스에서 처리하므로 이 엔티티는
 * {@link com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine} 컬렉션을 직접 들고 있지 않다.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Access(AccessType.FIELD)
@Table(name = "workspaces")
public class WorkSpace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private boolean selected;

    /**
     * 워크스페이스에서 SQL을 생성할 때 사용할 방언이다.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "sql_dialect", nullable = false, length = 20)
    private SqlDialect sqlDialect = SqlDialect.POSTGRESQL;

    /**
     * 단계별 실습용 작업 공간인지. 사용자마다 하나만 둘 수 있다(V4의 부분 유니크 인덱스).
     * 실습을 이어서 할 작업 공간을 이름이 아니라 이 값으로 찾는다.
     */
    @Column(nullable = false)
    private boolean practice;

    /**
     * 워크스페이스가 처음 저장된 시각이다.
     */
    @Column(nullable = false)
    private LocalDateTime createdAt;

    /**
     * 워크스페이스 메타데이터가 마지막으로 변경된 시각이다.
     */
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    /**
     * 이 워크스페이스를 소유한 사용자이다.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    /**
     * 워크스페이스 생성 요청으로 새 워크스페이스 엔티티를 생성한다.
     * <p>
     * 이름이 null이거나 blank이면 예외를 던지고, SQL 방언이 비어 있으면 PostgreSQL을 기본값으로 사용한다.
     * PostgreSQL은 지금 생성기가 구현된 유일한 방언이다.
     *
     * @param request 워크스페이스 생성 요청
     * @return 생성된 워크스페이스
     */
    public static WorkSpace create(WorkSpaceUpsertRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("workspace request is required");
        }

        String name = requireName(request.name());
        SqlDialect sqlDialect = request.sqlDialect() == null ? SqlDialect.POSTGRESQL : request.sqlDialect();
        return new WorkSpace(name, sqlDialect);
    }

    public static WorkSpace create(WorkspaceCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("workspace request is required");
        }

        String name = requireName(request.name());
        SqlDialect sqlDialect = request.sqlDialect() == null ? SqlDialect.POSTGRESQL : request.sqlDialect();
        return new WorkSpace(name, sqlDialect);
    }


    /**
     * 단계별 실습용 작업 공간을 만든다. SQL 방언은 실습 단계가 쓰는 PostgreSQL이다.
     *
     * @param name 작업 공간 이름
     * @return 실습 표시가 켜진 작업 공간
     * @throws IllegalArgumentException 이름이 비어 있는 경우
     */
    public static WorkSpace createPractice(String name) {
        WorkSpace workSpace = new WorkSpace(requireName(name), SqlDialect.POSTGRESQL);
        workSpace.practice = true;
        return workSpace;
    }

    /**
     * 팩터리 메서드에서만 사용하는 생성자이다.
     *
     * @param name 워크스페이스 이름
     * @param sqlDialect SQL 방언
     */
    private WorkSpace(String name, SqlDialect sqlDialect) {
        this.name = name;
        this.sqlDialect = sqlDialect;
    }

    /**
     * 워크스페이스 수정 요청을 현재 엔티티에 반영한다.
     * <p>
     * 이름이 null이거나 blank이면 이름은 변경하지 않고, SQL 방언이 null이면 방언도 변경하지 않는다.
     *
     * @param request 워크스페이스 수정 요청
     */
    public void update(WorkSpaceUpsertRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("workspace request is required");
        }
        if (!request.isNameBlank()) {
            this.name = request.name().trim();
        }
        if (request.sqlDialect() != null) {
            this.sqlDialect = request.sqlDialect();
        }
    }

    public void update(WorkspaceUpdateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("workspace request is required");
        }
        if (!request.isNameBlank()) {
            this.name = request.name().trim();
        }
        if (request.sqlDialect() != null) {
            this.sqlDialect = request.sqlDialect();
        }
    }

    /**
     * 워크스페이스 이름을 변경한다.
     *
     * @param name 새 이름
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 사용자가 현재 선택한 워크스페이스인지 표시한다.
     *
     * @param selected 선택 여부
     */
    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    /**
     * SQL 생성에 사용할 방언을 변경한다.
     *
     * @param sqlDialect SQL 방언
     */
    public void setSqlDialect(SqlDialect sqlDialect) {
        this.sqlDialect = sqlDialect;
    }

    /**
     * 워크스페이스의 소유자를 설정한다.
     *
     * @param owner 소유 사용자
     */
    public void setOwner(User owner) {
        this.owner = owner;
    }

    /**
     * 실습을 마친 작업 공간을 일반 작업 공간으로 남긴다. 새 이름으로 바꾸고 실습 표시를 끈다.
     * 표시를 끄면 다음 실습은 이 작업 공간이 아니라 새 실습 작업 공간에서 시작한다.
     *
     * @param name 남길 이름
     * @throws BusinessException 실습 작업 공간이 아닌 경우 (NOT_PRACTICE_WORKSPACE, 409)
     * @throws IllegalArgumentException 이름이 비어 있는 경우
     */
    public void keepAsWorkspace(String name) {
        if (!practice) {
            throw new BusinessException("Only the practice workspace can be kept this way.", ErrorCode.NOT_PRACTICE_WORKSPACE);
        }
        this.name = requireName(name);
        this.practice = false;
    }

    /**
     * 최초 저장 시 생성 시각과 수정 시각을 같은 값으로 초기화한다.
     */
    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    /**
     * 엔티티가 갱신될 때 수정 시각을 현재 시각으로 바꾼다.
     */
    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("workspace name is required");
        }
        return name.trim();
    }
}
