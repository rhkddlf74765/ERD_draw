package com.example.ERD_generator.diagram.domain;

import jakarta.persistence.Access;
import jakarta.persistence.AccessType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 워크스페이스에 속한 다이어그램의 공통 기반 엔티티이다.
 * <p>
 * ERD 다이어그램과 관계형 다이어그램은 단일 테이블 상속 구조를 공유한다.
 * 워크스페이스와의 결합을 낮추기 위해 {@code WorkSpace} 엔티티를 직접 참조하지 않고 workspaceId만 저장한다.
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
     * 워크스페이스 엔티티 그래프 로딩을 피하기 위한 워크스페이스 식별자이다.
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

    /**
     * 현재 노드와 엣지 목록을 다이어그램 데이터 값으로 조립한다.
     *
     * @return 다이어그램 데이터
     */
    public DiagramData getDiagramData() {
        return DiagramData.create(this);
    }

    /**
     * 전달된 다이어그램 데이터로 전체 배치를 다시 계산한다.
     * <p>
     * 현재는 TDD placeholder로 남아 있어 호출하면 예외가 발생한다.
     *
     * @param diagramData 재계산에 사용할 다이어그램 데이터
     */
    public void recalculate(DiagramData diagramData) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram recalculation");
    }

    /**
     * 다이어그램 데이터를 통째로 교체한다.
     * <p>
     * 현재는 TDD placeholder로 남아 있어 호출하면 예외가 발생한다.
     *
     * @param diagramData 교체할 다이어그램 데이터
     */
    public void setDiagramData(DiagramData diagramData) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram data replacement");
    }

    /**
     * 다이어그램에 노드를 추가한다.
     * <p>
     * 현재는 TDD placeholder로 남아 있어 호출하면 예외가 발생한다.
     *
     * @param node 추가할 노드
     */
    public void createNode(DiagramNode node) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram node creation");
    }

    /**
     * 기존 다이어그램 노드를 수정한다.
     * <p>
     * 현재는 TDD placeholder로 남아 있어 호출하면 예외가 발생한다.
     *
     * @param node 수정할 노드
     */
    public void updateNode(DiagramNode node) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram node update");
    }

    /**
     * 지정한 노드를 삭제한다.
     * <p>
     * 현재는 TDD placeholder로 남아 있어 호출하면 예외가 발생한다.
     *
     * @param nodeId 삭제할 노드 id
     */
    public void deleteNode(String nodeId) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram node deletion");
    }

    /**
     * 다이어그램에 엣지를 추가한다.
     * <p>
     * 현재는 TDD placeholder로 남아 있어 호출하면 예외가 발생한다.
     *
     * @param edge 추가할 엣지
     */
    public void createEdge(DiagramEdge edge) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram edge creation");
    }

    /**
     * 특정 노드와 연결된 엣지를 새 엣지 목록으로 교체한다.
     * <p>
     * 현재는 TDD placeholder로 남아 있어 호출하면 예외가 발생한다.
     *
     * @param nodeId 기준 노드 id
     * @param replacementEdges 교체할 엣지 목록
     */
    public void replaceEdgesConnectedTo(String nodeId, List<DiagramEdge> replacementEdges) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram edge replacement");
    }

    /**
     * 특정 노드로 들어오는 엣지를 삭제한다.
     * <p>
     * 현재는 TDD placeholder로 남아 있어 호출하면 예외가 발생한다.
     *
     * @param nodeId 대상 노드 id
     */
    public void deleteIncomingEdgesTo(String nodeId) {
        throw new UnsupportedOperationException("TDD placeholder: implement diagram incoming edge deletion");
    }

    /**
     * 하위 다이어그램 엔티티가 사용할 워크스페이스 지정 생성자이다.
     *
     * @param workspaceId 워크스페이스 id
     */
    protected WorkSpaceDiagram(Long workspaceId) {
        if (workspaceId == null) {
            throw new NullPointerException("workspaceId is null");
        }
        this.workspaceId = workspaceId;
    }

    /**
     * 최초 저장 시 생성 시각과 수정 시각을 초기화한다.
     */
    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    /**
     * 엔티티가 갱신될 때 수정 시각을 현재 시각으로 바꾼다.
     */
    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
