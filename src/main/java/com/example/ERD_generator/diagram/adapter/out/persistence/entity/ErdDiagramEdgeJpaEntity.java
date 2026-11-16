package com.example.ERD_generator.diagram.adapter.out.persistence.entity;

import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.style.EdgeLineType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "erd_diagram_edge",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_erd_diagram_edge_key",
                columnNames = {"erd_diagram_id", "edge_id"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ErdDiagramEdgeJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "erd_diagram_id", nullable = false)
    private Long erdDiagramId;

    @Column(name = "edge_id", nullable = false, length = 80)
    private String edgeId;

    @Column(name = "source_node_id", nullable = false, length = 80)
    private String sourceNodeId;

    @Column(name = "target_node_id", nullable = false, length = 80)
    private String targetNodeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 30)
    private EdgeDirection direction;

    @Column(name = "label_source", nullable = false)
    private String labelSource;

    @Column(name = "label_middle", nullable = false)
    private String labelMiddle;

    @Column(name = "label_target", nullable = false)
    private String labelTarget;

    @Enumerated(EnumType.STRING)
    @Column(name = "line_type", nullable = false, length = 30)
    private EdgeLineType lineType;

    @Column(name = "color", nullable = false, length = 40)
    private String color;

    @Column(name = "width", nullable = false)
    private double width;

    @Column(name = "source_cardinality", length = 30)
    private String sourceCardinality;

    @Column(name = "source_participation", length = 30)
    private String sourceParticipation;

    @Column(name = "target_cardinality", length = 30)
    private String targetCardinality;

    @Column(name = "target_participation", length = 30)
    private String targetParticipation;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ErdDiagramEdgeJpaEntity(
            Long erdDiagramId,
            String edgeId,
            String sourceNodeId,
            String targetNodeId,
            EdgeDirection direction,
            String labelSource,
            String labelMiddle,
            String labelTarget,
            EdgeLineType lineType,
            String color,
            double width,
            String sourceCardinality,
            String sourceParticipation,
            String targetCardinality,
            String targetParticipation,
            LocalDateTime now
    ) {
        this.erdDiagramId = erdDiagramId;
        this.edgeId = edgeId;
        this.sourceNodeId = sourceNodeId;
        this.targetNodeId = targetNodeId;
        this.direction = direction;
        this.labelSource = labelSource;
        this.labelMiddle = labelMiddle;
        this.labelTarget = labelTarget;
        this.lineType = lineType;
        this.color = color;
        this.width = width;
        this.sourceCardinality = sourceCardinality;
        this.sourceParticipation = sourceParticipation;
        this.targetCardinality = targetCardinality;
        this.targetParticipation = targetParticipation;
        this.createdAt = now;
        this.updatedAt = now;
    }
}
