package com.example.ERD_generator.diagram.domain;

import com.example.ERD_generator.diagram.DiagramNodeType;
import com.example.ERD_generator.diagram.DiagramShape;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter @Setter
@Entity
@Table(name = "diagram_nodes")
public class DiagramNode {

    @JsonIgnore
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "persistence_id")
    private Long persistenceId;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "diagram_id", nullable = false)
    private WorkSpaceDiagram diagram;

    @Column(name = "node_id", nullable = false)
    private String id;

    @Column(nullable = false)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiagramNodeType nodeType = DiagramNodeType.ENTITY;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiagramShape shape = DiagramShape.ROUNDED_RECTANGLE;

    @Column(nullable = false)
    private boolean underlineLabel;

    @Column(nullable = false)
    private boolean canHaveAttributeChildren;

    private Double x;
    private Double y;
    private Double w;
    private Double h;

    @ElementCollection
    @CollectionTable(
            name = "diagram_node_attributes",
            joinColumns = @JoinColumn(name = "diagram_node_persistence_id", referencedColumnName = "persistence_id")
    )
    @Column(name = "attribute_value")
    @OrderColumn(name = "attribute_order")
    private List<String> attributes = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
            name = "diagram_node_fields",
            joinColumns = @JoinColumn(name = "diagram_node_persistence_id", referencedColumnName = "persistence_id")
    )
    @OrderColumn(name = "field_order")
    private List<DiagramField> fields = new ArrayList<>();

    public DiagramNode() {
    }

    public DiagramNode(
            String id,
            String label,
            DiagramNodeType nodeType,
            DiagramShape shape,
            boolean underlineLabel,
            boolean canHaveAttributeChildren,
            Double x,
            Double y,
            Double w,
            Double h,
            List<String> attributes
    ) {
        this(id, label, nodeType, shape, underlineLabel, canHaveAttributeChildren, x, y, w, h, attributes, List.of());
    }

    public DiagramNode(
            String id,
            String label,
            DiagramNodeType nodeType,
            DiagramShape shape,
            boolean underlineLabel,
            boolean canHaveAttributeChildren,
            Double x,
            Double y,
            Double w,
            Double h,
            List<String> attributes,
            List<DiagramField> fields
    ) {
        this.id = id;
        this.label = label;
        this.nodeType = nodeType == null ? DiagramNodeType.ENTITY : nodeType;
        this.shape = shape == null ? DiagramShape.ROUNDED_RECTANGLE : shape;
        this.underlineLabel = underlineLabel;
        this.canHaveAttributeChildren = canHaveAttributeChildren;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.attributes = attributes == null ? new ArrayList<>() : new ArrayList<>(attributes);
        this.fields = fields == null ? new ArrayList<>() : new ArrayList<>(fields);
    }


    public void setAttributes(List<String> attributes) {
        this.attributes = attributes == null ? new ArrayList<>() : new ArrayList<>(attributes);
    }

    public void setFields(List<DiagramField> fields) {
        this.fields = fields == null ? new ArrayList<>() : new ArrayList<>(fields);
    }
}
