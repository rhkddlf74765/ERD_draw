package com.example.ERD_generator.diagram.adapter.out.persistence.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(
        name = "workspace_diagram",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_workspace_diagram_type",
                        columnNames = {
                                "workspace_id",
                                "diagram_type"
                        }
                )
        }
)
@Getter
@RequiredArgsConstructor
public class DiagramJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "diagram_type", nullable = false)
    private DiagramPersistenceType diagramType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "document", columnDefinition = "jsonb", nullable = false)
    private JsonNode document;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    @Column(
            name = "version",
            nullable = false
    )
    private Long version;

    public DiagramJpaEntity(
            Long id,
            Long workspaceId,
            DiagramPersistenceType diagramType,
            JsonNode document,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.workspaceId =
                Objects.requireNonNull(workspaceId);
        this.diagramType =
                Objects.requireNonNull(diagramType);
        this.document =
                Objects.requireNonNull(document);
        this.createdAt =
                Objects.requireNonNull(createdAt);
        this.updatedAt =
                Objects.requireNonNull(updatedAt);
    }

    public void updateDocument(
            JsonNode document,
            LocalDateTime updatedAt
    ) {
        this.document =
                Objects.requireNonNull(document);

        this.updatedAt =
                Objects.requireNonNull(updatedAt);
    }
}
