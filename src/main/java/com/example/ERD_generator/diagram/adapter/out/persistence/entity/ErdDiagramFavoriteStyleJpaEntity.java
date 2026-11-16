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
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "erd_diagram_favorite_style")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ErdDiagramFavoriteStyleJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "node_type", nullable = false, length = 40)
    private ErdNodeType nodeType;

    @Column(name = "name", nullable = false)
    private String name;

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
}
