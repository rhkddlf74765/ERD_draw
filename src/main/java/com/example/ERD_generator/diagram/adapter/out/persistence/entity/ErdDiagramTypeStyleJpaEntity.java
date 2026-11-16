package com.example.ERD_generator.diagram.adapter.out.persistence.entity;

import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeShape;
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
        name = "erd_diagram_type_style",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_erd_diagram_type_style",
                columnNames = {"erd_diagram_id", "node_type"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ErdDiagramTypeStyleJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "erd_diagram_id", nullable = false)
    private Long erdDiagramId;

    @Enumerated(EnumType.STRING)
    @Column(name = "node_type", nullable = false, length = 40)
    private ErdNodeType nodeType;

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

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ErdDiagramTypeStyleJpaEntity(
            Long erdDiagramId,
            ErdNodeType nodeType,
            ErdNodeShape shape,
            String fillColor,
            String borderColor,
            double width,
            double height,
            LocalDateTime now
    ) {
        this.erdDiagramId = erdDiagramId;
        this.nodeType = nodeType;
        this.shape = shape;
        this.fillColor = fillColor;
        this.borderColor = borderColor;
        this.width = width;
        this.height = height;
        this.createdAt = now;
        this.updatedAt = now;
    }
}
