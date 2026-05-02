package com.example.ERD_generator.diagram;

import com.example.ERD_generator.user.WorkSpace;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Access;
import jakarta.persistence.AccessType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "workspace_diagrams")
@Inheritance(strategy = InheritanceType.JOINED)
@Access(AccessType.FIELD)
public abstract class WorkspaceDiagram {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "diagram", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderColumn(name = "node_order")
    private List<DiagramNode> nodes = new ArrayList<>();

    @OneToMany(mappedBy = "diagram", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderColumn(name = "edge_order")
    private List<DiagramEdge> edges = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public DiagramData getDiagramData() {
        return new DiagramData(nodes, edges);
    }

    public void setDiagramData(DiagramData diagramData) {
        DiagramData safeDiagramData = diagramData == null ? DiagramData.empty() : diagramData;

        nodes.clear();
        for (DiagramNode node : safeDiagramData.getNodes()) {
            if (node == null) {
                continue;
            }
            node.setDiagram(this);
            nodes.add(node);
        }

        edges.clear();
        for (DiagramEdge edge : safeDiagramData.getEdges()) {
            if (edge == null) {
                continue;
            }
            edge.setDiagram(this);
            edges.add(edge);
        }
    }

    public abstract WorkSpace getWorkspace();

    public abstract void setWorkspace(WorkSpace workspace);

    public Long getWorkspaceId() {
        WorkSpace workspace = getWorkspace();
        return workspace == null ? null : workspace.getId();
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
