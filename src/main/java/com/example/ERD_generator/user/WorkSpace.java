package com.example.ERD_generator.user;

import jakarta.persistence.Access;
import jakarta.persistence.AccessType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Access(AccessType.FIELD)
@Table(name = "workspaces")
public class WorkSpace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Lob
    @Column(name = "dsl_content")
    private String dslContent;

    @Lob
    @Column(name = "relational_model_content")
    private String relationalModelContent;

    @Lob
    @Column(name = "sql_content")
    private String sqlContent;

    @Column(nullable = false)
    private boolean selected;

    @Column(nullable = false, length = 20)
    private String displayMode;

    @Column(nullable = false)
    private boolean realtimeEnabled;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Builder
    public WorkSpace(
            String name,
            String dslContent,
            String relationalModelContent,
            String sqlContent,
            boolean selected,
            String displayMode,
            boolean realtimeEnabled
    ) {
        this.name = name;
        this.dslContent = dslContent;
        this.relationalModelContent = relationalModelContent;
        this.sqlContent = sqlContent;
        this.selected = selected;
        this.displayMode = displayMode == null ? "BOTH" : displayMode;
        this.realtimeEnabled = realtimeEnabled;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (displayMode == null) {
            displayMode = "BOTH";
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
