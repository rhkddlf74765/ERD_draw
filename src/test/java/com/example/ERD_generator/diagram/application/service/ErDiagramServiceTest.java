package com.example.ERD_generator.diagram.application.service;

import com.example.ERD_generator.support.UnitTest;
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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("ERD 다이어그램 서비스")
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
    @DisplayName("다이어그램을 조회하면 현재 상태를 돌려주고 저장하지 않는다")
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
    @DisplayName("스키마 변경으로 다이어그램이 바뀌면 다이어그램을 저장하고 변경 내용을 돌려준다")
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
    @DisplayName("스키마 변경이 다이어그램을 바꾸지 않으면 저장하지 않는다")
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
    @DisplayName("스키마 변경 내용이 없으면 다이어그램을 불러오기 전에 예외가 발생한다")
    void shouldRejectNullSchemaMutationBeforeLoadingAggregate() {
        assertThatThrownBy(() -> useCase.applySchemaMutation(WORKSPACE_ID, null))
                .isInstanceOf(NullPointerException.class);

        assertThat(repository.findCount()).isZero();
        assertThat(repository.saveCount()).isZero();
    }

    @Test
    @DisplayName("노드를 이동하면 위치를 저장하고 적용된 위치를 돌려준다")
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
    @DisplayName("노드 스타일을 바꾸면 다이어그램을 저장하고 적용된 스타일을 돌려준다")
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
    @DisplayName("자동 배치하면 모든 노드의 위치를 다시 계산해 저장하고 새 위치를 돌려준다")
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
    @DisplayName("다이어그램 저장을 요청하면 요청한 노드 위치와 스타일을 반영해 저장하고 바뀐 상태를 돌려준다")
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
    @DisplayName("워크스페이스에 다이어그램이 없으면 모든 기능에서 예외가 발생하고 아무것도 저장하지 않는다")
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
