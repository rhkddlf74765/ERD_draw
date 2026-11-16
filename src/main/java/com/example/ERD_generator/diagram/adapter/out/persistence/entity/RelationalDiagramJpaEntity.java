package com.example.ERD_generator.diagram.adapter.out.persistence.entity;

import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
        name = "relational_diagram",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_relational_diagram_workspace",
                columnNames = "workspace_id"
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RelationalDiagramJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "source_relational_model_version", nullable = false)
    private long sourceRelationalModelVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "document", nullable = false, columnDefinition = "jsonb")
    private JsonNode document;

    @Column(name = "viewport_x", nullable = false)
    private double viewportX;

    @Column(name = "viewport_y", nullable = false)
    private double viewportY;

    @Column(name = "viewport_width", nullable = false)
    private double viewportWidth;

    @Column(name = "viewport_height", nullable = false)
    private double viewportHeight;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    public RelationalDiagramJpaEntity(
            Long workspaceId,
            long sourceRelationalModelVersion,
            JsonNode document,
            DiagramViewportView viewport,
            LocalDateTime now
    ) {
        this.workspaceId = workspaceId;
        this.sourceRelationalModelVersion = sourceRelationalModelVersion;
        this.document = document;
        applyViewport(viewport);
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void updateDocument(
            JsonNode document,
            long sourceRelationalModelVersion,
            DiagramViewportView viewport,
            LocalDateTime now
    ) {
        this.document = document;
        this.sourceRelationalModelVersion = sourceRelationalModelVersion;
        applyViewport(viewport);
        this.updatedAt = now;
    }

    public void updateDocument(JsonNode document, LocalDateTime now) {
        this.document = document;
        this.updatedAt = now;
    }

    public DiagramViewportView changeViewport(
            Double x,
            Double y,
            Double width,
            Double height,
            LocalDateTime now
    ) {
        DiagramViewportView changed = new DiagramViewportView(
                x == null ? viewportX : x,
                y == null ? viewportY : y,
                width == null ? viewportWidth : width,
                height == null ? viewportHeight : height
        );

        applyViewport(changed);
        this.updatedAt = now;
        return changed;
    }

    public void changeViewport(DiagramViewportView viewport, LocalDateTime now) {
        applyViewport(viewport);
        this.updatedAt = now;
    }

    public DiagramViewportView viewport() {
        return new DiagramViewportView(
                viewportX,
                viewportY,
                viewportWidth,
                viewportHeight
        );
    }

    private void applyViewport(DiagramViewportView viewport) {
        this.viewportX = viewport.x();
        this.viewportY = viewport.y();
        this.viewportWidth = viewport.width();
        this.viewportHeight = viewport.height();
    }
}
