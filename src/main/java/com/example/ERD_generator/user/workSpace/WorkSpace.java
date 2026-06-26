package com.example.ERD_generator.user.workSpace;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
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
 * WorkSpace 메타데이터 및 다이어그램 수명주기 관리
 * <p>
 * 성능 최적화를 위해 {@link com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine}에 대한 직접적인 List를 소유하지 않는다.
 * <br>
 * 라인의 삽입/삭제/정렬 등의 상태 변경 흐름에는 직접 관여하지 않는다.
 * <br>
 * 또한 다이어그램 역시 직접적으로 상태 변경에 관여하지 않는다.
 * <br>
 * WorkSpaceLine에 관한 정렬, 삽입 위치 계산, 리밸런싱 같은 정책을 알 필요가 없기 때문에 이에 관여하지 않는다.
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
     * 워크스페이스의 설정 가능 값
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "sql_dialect", nullable = false, length = 20)
    private SqlDialectType sqlDialect = SqlDialectType.MYSQL;

    /**
     * 로그를 위해 생성 시점과 업데이트 된 시점을 기록한다.
     */
    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    /**
     * 워크스페이스의 소유주인 사용자와 One to One JPA 영속 관계를 가진다.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    public static WorkSpace create(String name) {
        return new WorkSpace(name);

    }

    private WorkSpace(String name) {
        this.name = name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public void setSqlDialect(SqlDialectType sqlDialect) {
        this.sqlDialect = sqlDialect;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

}
