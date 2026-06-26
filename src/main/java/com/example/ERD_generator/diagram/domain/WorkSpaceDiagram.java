package com.example.ERD_generator.diagram.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * {@link com.example.ERD_generator.user.workSpace.WorkSpace}가 가지는 다이어그램을 나타낸다.
 * 다이어그램 관련 비즈니스 로직은 WorkSpace와의 결합도를 줄이기 위해 외래키 참조를 통해 가리키도록 한다.
 * 소유자인 WorkSpace의 존재가 확정된 이후에는 workspace와 독립적으로 업데이트 될 수 있다.
 * WorkSpace에서 다이어그램을 꺼내는 방식 대신, 다이어그램 repository에서 workspaceId로 별도 조회할 수 있다.
 */
@Entity
@Table(
        name = "workspace_diagrams",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_workspace_diagram_type", columnNames = {"workspace_id", "diagram_type"})
        }
)
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "diagram_type")
@Access(AccessType.FIELD)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class WorkSpaceDiagram {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * {@link com.example.ERD_generator.user.workSpace.WorkSpace}를 가볍게 하기 위해
     * JPA 직접 연관을 갖지 않고 외래키 참조로 워크스페이스를 가리킨다.
     */
    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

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

    public DiagramData getDiagramData() {
        return DiagramData.create(this);
    }

    /**
     * 다이어그램 전체를 재계산한다.
     * @param diagramData
     */
    public void recalculate(DiagramData diagramData) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram recalculation");
    }

    /**
     *
     * @param diagramData
     */
    public void setDiagramData(DiagramData diagramData) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram data replacement");
    }

    /**
     * 다이어그램에 노드를 추가한다. 중복되는 노드가 존재하지 않도록한다.
     * @param node
     */
    public void createNode(DiagramNode node) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram node creation");
    }

    /**
     * 기존 다이어그램의 노드를 변경한다.
     * @param node
     */
    public void updateNode(DiagramNode node) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram node update");
    }

    public void deleteNode(String nodeId) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram node deletion");
    }

    public void createEdge(DiagramEdge edge) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram edge creation");
    }

    public void replaceEdgesConnectedTo(String nodeId, List<DiagramEdge> replacementEdges) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram edge replacement");
    }

    public void deleteIncomingEdgesTo(String nodeId) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram incoming edge deletion");
    }


    protected WorkSpaceDiagram(Long workspaceId) {
        if (workspaceId == null) {
            throw new NullPointerException("workspaceId is null");
        }
        this.workspaceId = workspaceId;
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
