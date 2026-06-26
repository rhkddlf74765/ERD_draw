package com.example.ERD_generator.diagram.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity
@Table(name = "diagram_edges")
public class DiagramEdge {

    @JsonIgnore
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "persistence_id")
    private Long persistenceId;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "diagram_id", nullable = false)
    private WorkSpaceDiagram diagram;

    @Column(name = "from_node", nullable = false)
    private String from;

    @Column(name = "to_node", nullable = false)
    private String to;

    @Column(name = "from_field")
    private String fromField;

    @Column(name = "to_field")
    private String toField;

    private String label;
    private String type;

    public DiagramEdge() {
    }

    public DiagramEdge(String from, String to, String label, String type) {
        this.from = from;
        this.to = to;
        this.label = label;
        this.type = type;
    }

    public DiagramEdge(String from, String to, String fromField, String toField, String label, String type) {
        this.from = from;
        this.to = to;
        this.fromField = fromField;
        this.toField = toField;
        this.label = label;
        this.type = type;
    }

}
