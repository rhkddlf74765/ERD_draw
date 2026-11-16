package com.example.ERD_generator.diagram.adapter.out.persistence.entity;

import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeShape;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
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
        name = "erd_diagram_node",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_erd_diagram_node_key",
                columnNames = {"erd_diagram_id", "node_id"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ErdDiagramNodeJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "erd_diagram_id", nullable = false)
    private Long erdDiagramId;

    @Column(name = "node_id", nullable = false, length = 80)
    private String nodeId;

    @Column(name = "schema_element_id", nullable = false)
    private Long schemaElementId;

    @Enumerated(EnumType.STRING)
    @Column(name = "node_type", nullable = false, length = 40)
    private ErdNodeType nodeType;

    @Column(name = "label", nullable = false)
    private String label;

    @Column(name = "position_x", nullable = false)
    private double positionX;

    @Column(name = "position_y", nullable = false)
    private double positionY;

    @Enumerated(EnumType.STRING)
    @Column(name = "shape", nullable = false, length = 40)
    private ErdNodeShape shape;

    @Column(name = "fill_color", nullable = false, length = 40)
    private String fillColor;

    @Column(name = "border_color", nullable = false, length = 40)
    private String borderColor;

    @Column(name = "width", nullable = false)
    private double width;

    @Column(name = "height", nullable = false)
    private double height;

    @Column(name = "identifier", nullable = false)
    private boolean identifier;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ErdDiagramNodeJpaEntity(
            Long erdDiagramId,
            String nodeId,
            Long schemaElementId,
            ErdNodeType nodeType,
            String label,
            DiagramPosition position,
            ErdNodeStyle style,
            boolean identifier,
            LocalDateTime now
    ) {
        this.erdDiagramId = erdDiagramId;
        this.nodeId = nodeId;
        this.schemaElementId = schemaElementId;
        this.nodeType = nodeType;
        this.label = label;
        this.positionX = position.x();
        this.positionY = position.y();
        this.identifier = identifier;
        applyStyle(style);
        this.createdAt = now;
        this.updatedAt = now;
    }

    public ErdDiagramNodeJpaEntity(
            Long erdDiagramId,
            String nodeId,
            Long schemaElementId,
            ErdNodeType nodeType,
            String label,
            DiagramPosition position,
            ErdNodeStyle style,
            LocalDateTime now
    ) {
        this(
                erdDiagramId,
                nodeId,
                schemaElementId,
                nodeType,
                label,
                position,
                style,
                false,
                now
        );
    }

    public void moveTo(DiagramPosition position, LocalDateTime now) {
        this.positionX = position.x();
        this.positionY = position.y();
        this.updatedAt = now;
    }

    public void changeContent(
            String label,
            DiagramPosition position,
            ErdNodeStyle style,
            boolean identifier,
            LocalDateTime now
    ) {
        this.label = label;
        this.positionX = position.x();
        this.positionY = position.y();
        this.identifier = identifier;
        applyStyle(style);
        this.updatedAt = now;
    }

    public ErdNodeStyle style() {
        return new ErdNodeStyle(
                shape,
                fillColor,
                borderColor,
                width,
                height
        );
    }

    private void applyStyle(ErdNodeStyle style) {
        this.shape = style.shape();
        this.fillColor = style.fillColor();
        this.borderColor = style.borderColor();
        this.width = style.width();
        this.height = style.height();
    }
}
