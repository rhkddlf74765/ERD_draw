package com.example.ERD_generator.diagram.application.service;

import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult;
import com.example.ERD_generator.application.schema.source.EntityTypeSource;
import com.example.ERD_generator.diagram.application.port.in.ErDiagramUseCase;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramLayoutRearranged;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramStructureChanged;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.application.port.in.result.NodeStyleChanged;
import com.example.ERD_generator.diagram.application.port.out.ErDiagramRepository;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.layout.strategy.GridLayoutStrategy;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeStyleView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;
import com.example.ERD_generator.diagram.domain.erd.ErDiagram;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramFactory;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;
import com.example.ERD_generator.diagram.domain.erd.change.ErdNodeStyleChange;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeShape;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStylePolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ErDiagramServiceTest {

    private static final Long WORKSPACE_ID = 1L;

    private FakeErDiagramRepository repository;
    private ErDiagram diagram;
    private ErDiagramUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new FakeErDiagramRepository();
        diagram = new ErDiagramFactory(
                new ErdNodeStylePolicy()
        ).create(WORKSPACE_ID);
        repository.add(diagram);
        useCase = new ErDiagramService(
                repository,
                new GridLayoutStrategy()
        );
    }

    @Test
    // 다이어그램 View를 반환할 수 있다.
    // CQRS를 위해 프론트에서 바로 다이어그램을 요청할 경우 사용할 수 있다.
    void shouldReturnCurrentDiagramSnapshotWithoutSavingAggregate() {
        createEntityProjection(100L, "Customer");

        DiagramView result = useCase.getDiagram(WORKSPACE_ID);

        assertThat(result.nodes())
                .singleElement()
                .satisfies(node -> {
                    assertThat(node.name()).isEqualTo("Customer");
                    assertThat(node.type()).isEqualTo(ErdNodeType.ENTITY.name());
                });
        assertThat(repository.saveCount()).isZero();
    }

    @Test
    // 스키마 도메인 객체가 변경될 경우 다이어그램의 요소가 변경될 수 있다.
    void shouldSaveAggregateAndReturnPatchWhenSchemaMutationChangesDiagram() {
        SchemaMutationResult mutation = createEntityMutation(100L, "Customer");

        DiagramStructureChanged result = useCase.applySchemaMutation(
                WORKSPACE_ID,
                mutation
        );

        assertThat(result.addedNodes()).hasSize(1);
        assertThat(result.isEmpty()).isFalse();
        assertThat(repository.saveCount()).isEqualTo(1);
        assertThat(repository.lastSaved()).isSameAs(diagram);
    }

    @Test
    // 스키마 도메인 객체가 변경되지 않아, 다이어그램이 변경되지 않을 경우 저장하지 않는다.
    void shouldNotSaveAggregateWhenSchemaMutationProducesNoDiagramChange() {
        SchemaMutationResult mutation = new SchemaMutationResult.SchemaDeleteResult(
                java.util.List.of(),
                java.util.List.of(999L)
        );

        DiagramStructureChanged result = useCase.applySchemaMutation(
                WORKSPACE_ID,
                mutation
        );

        assertThat(result.isEmpty()).isTrue();
        assertThat(repository.saveCount()).isZero();
    }

    @Test
    void shouldRejectNullSchemaMutationBeforeLoadingAggregate() {
        assertThatThrownBy(() -> useCase.applySchemaMutation(WORKSPACE_ID, null))
                .isInstanceOf(NullPointerException.class);

        assertThat(repository.findCount()).isZero();
        assertThat(repository.saveCount()).isZero();
    }

    @Test
    // 특정 다이어그램 노드의 위치를 변경시킬 수 있고 변경된 위치를 나타내는 응답을 할 수 있어야 한다.
    void shouldMoveNodeSaveAggregateAndReturnAppliedPosition() {
        DiagramNodeId nodeId = createEntityProjection(100L, "Customer");
        NodePositionChange change = new NodePositionChange(
                nodeId,
                new DiagramPosition(320, 180)
        );

        NodeMoved result = useCase.moveNode(WORKSPACE_ID, change);

        assertThat(result.nodeId()).isEqualTo(nodeId.value());
        assertThat(result.x()).isEqualTo(320);
        assertThat(result.y()).isEqualTo(180);
        assertThat(diagram.nodes().getFirst().getPosition())
                .isEqualTo(change.position());
        assertThat(repository.nodePositionUpdateCount()).isEqualTo(1);
    }

    @Test
    // 특정 다이어그램 노드의 스타일을 변경할 수 있고 변경 사항을 반환할 수 있어야 한다.
    void shouldChangeNodeStyleSaveAggregateAndReturnAppliedStyle() {
        DiagramNodeId nodeId = createEntityProjection(100L, "Customer");
        ErdNodeStyle style = new ErdNodeStyle(
                ErdNodeShape.CIRCLE,
                "#eeeeee",
                "#111111",
                90,
                90
        );

        NodeStyleChanged result = useCase.changeNodeStyle(
                WORKSPACE_ID,
                new ErdNodeStyleChange(nodeId, style)
        );

        assertThat(result.nodeId()).isEqualTo(nodeId.value());
        assertThat(result.style().shape()).isEqualTo(ErdNodeShape.CIRCLE.name());
        assertThat(diagram.nodes().getFirst().getStyle()).isEqualTo(style);
        assertThat(repository.saveCount()).isEqualTo(1);
    }

    @Test
    // 다이어그램 노드의 위치를 전부 재계산 한 후 저장할 수 있어야 한다.
    void shouldRearrangeEveryNodeSaveAggregateAndReturnNewPositions() {
        createEntityProjection(100L, "Customer");
        createEntityProjection(200L, "Order");

        DiagramLayoutRearranged result = useCase.rearrangeLayout(WORKSPACE_ID);

        assertThat(result.positions()).hasSize(2);
        assertThat(diagram.nodes())
                .allSatisfy(node ->
                        assertThat(node.getPosition()).isNotEqualTo(DiagramPosition.ORIGIN)
                );
        assertThat(repository.saveCount()).isEqualTo(1);
    }

    @Test
    // 다이어그램 노드 스타일의 변경으로 인해 저장될 경우, 복원이 제대로 이루어져야 한다.
    void shouldApplyRequestedNodeStateSaveAggregateAndReturnUpdatedSnapshot() {
        DiagramNodeId nodeId = createEntityProjection(100L, "Customer");
        DiagramNodeStyleView requestedStyle = new DiagramNodeStyleView(
                ErdNodeShape.CIRCLE.name(),
                "#eeeeee",
                "#111111",
                90,
                90
        );
        DiagramView request = new DiagramView(
                java.util.List.of(
                        new DiagramNodeView(
                                nodeId.value(),
                                "Customer",
                                400,
                                240,
                                ErdNodeType.ENTITY.name(),
                                requestedStyle
                        )
                ),
                java.util.List.of()
        );

        DiagramView result = useCase.saveDiagram(WORKSPACE_ID, request);

        assertThat(result.nodes())
                .singleElement()
                .satisfies(node -> {
                    assertThat(node.x()).isEqualTo(400);
                    assertThat(node.y()).isEqualTo(240);
                    assertThat(node.style()).isEqualTo(requestedStyle);
                });
        assertThat(repository.saveCount()).isEqualTo(1);
    }

    @Test
    void shouldRejectEveryUseCaseWhenWorkspaceDiagramDoesNotExist() {
        Long missingWorkspaceId = 999L;

        assertThatThrownBy(() -> useCase.getDiagram(missingWorkspaceId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Diagram not found");
        assertThatThrownBy(() -> useCase.applySchemaMutation(
                missingWorkspaceId,
                createEntityMutation(100L, "Customer")
        )).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> useCase.moveNode(
                missingWorkspaceId,
                new NodePositionChange(
                        DiagramNodeId.of("node"),
                        DiagramPosition.ORIGIN
                )
        )).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> useCase.changeNodeStyle(
                missingWorkspaceId,
                new ErdNodeStyleChange(
                        DiagramNodeId.of("node"),
                        ErdNodeStyle.defaultOf(ErdNodeType.ENTITY)
                )
        )).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> useCase.rearrangeLayout(missingWorkspaceId))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> useCase.saveDiagram(
                missingWorkspaceId,
                new DiagramView(java.util.List.of(), java.util.List.of())
        )).isInstanceOf(IllegalArgumentException.class);

        assertThat(repository.saveCount()).isZero();
    }

    private DiagramNodeId createEntityProjection(Long elementId, String name) {
        diagram.syncWithSchemaMutation(createEntityMutation(elementId, name));
        return diagram.bindingMappings().get(elementId);
    }

    private SchemaMutationResult createEntityMutation(Long elementId, String name) {
        return new SchemaMutationResult.SchemaCreateResult(
                elementId,
                new EntityTypeSource(elementId, name)
        );
    }

    private static final class FakeErDiagramRepository
            implements ErDiagramRepository {

        private final Map<Long, ErDiagram> diagrams = new HashMap<>();
        private int findCount;
        private int saveCount;
        private int nodePositionUpdateCount;
        private ErDiagram lastSaved;

        void add(ErDiagram diagram) {
            diagrams.put(diagram.getWorkspaceId(), diagram);
        }

        int findCount() {
            return findCount;
        }

        int saveCount() {
            return saveCount;
        }

        int nodePositionUpdateCount() {
            return nodePositionUpdateCount;
        }

        ErDiagram lastSaved() {
            return lastSaved;
        }

        @Override
        public Optional<ErDiagram> findByWorkspaceId(Long workspaceId) {
            findCount++;
            return Optional.ofNullable(diagrams.get(workspaceId));
        }

        @Override
        public ErDiagram getOrCreateByWorkspaceId(Long workspaceId) {
            findCount++;
            ErDiagram diagram = diagrams.get(workspaceId);

            if (diagram == null) {
                throw new IllegalArgumentException(
                        "Diagram not found: " + workspaceId
                );
            }

            return diagram;
        }

        @Override
        public void save(ErDiagram diagram) {
            saveCount++;
            lastSaved = diagram;
            diagrams.put(diagram.getWorkspaceId(), diagram);
        }

        @Override
        public void applyStructureChange(
                Long workspaceId,
                DiagramStructureChanged changed,
                ErDiagram diagram
        ) {
            save(diagram);
        }

        @Override
        public Optional<DiagramView> findViewByWorkspaceId(Long workspaceId) {
            findCount++;
            return Optional.ofNullable(diagrams.get(workspaceId))
                    .map(ErDiagram::snapshot);
        }

        @Override
        public void updateNodePosition(
                Long workspaceId,
                DiagramNodeId nodeId,
                DiagramPosition position
        ) {
            nodePositionUpdateCount++;
        }

        @Override
        public void updateViewport(
                Long workspaceId,
                DiagramViewportView viewport
        ) {
        }
    }
}
