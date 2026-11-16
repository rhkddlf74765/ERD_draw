package com.example.ERD_generator.diagram.adapter.out.persistence.entity;

import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;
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

@Entity
@Table(
        name = "erd_diagram",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_erd_diagram_workspace",
                columnNames = "workspace_id"
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ErdDiagramJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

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

    public ErdDiagramJpaEntity(Long workspaceId, LocalDateTime now) {
        this.workspaceId = workspaceId;
        applyViewport(DiagramViewportView.DEFAULT);
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void changeViewport(DiagramViewportView viewport, LocalDateTime now) {
        applyViewport(viewport);
        this.updatedAt = now;
    }

    public void touch(LocalDateTime now) {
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
