package com.example.ERD_generator.diagram.application.service;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.applicationLayer.RelationalModelFreshnessService;
import com.example.ERD_generator.applicationLayer.WorkspaceRelationalModelGenerationService;
import com.example.ERD_generator.controller.workspace.WorkspaceAccessService;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramViewportChanged;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.application.port.in.result.RelationalNodeStyleChanged;
import com.example.ERD_generator.diagram.application.port.out.RelationalDiagramRepository;
import com.example.ERD_generator.diagram.domain.common.change.DiagramViewportChange;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.view.DiagramEdgeView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeStyleView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.relational.RelationalDiagram;
import com.example.ERD_generator.diagram.domain.relational.RelationalDiagramFactory;
import com.example.ERD_generator.diagram.domain.relational.change.RelationalNodeStyleChange;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeStylePolicy;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalDiagramView;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalTableNodeView;
import com.example.ERD_generator.relationalModel.state.RelationalModelState;
import com.example.ERD_generator.relationalModel.state.RelationalModelStateService;
import com.example.ERD_generator.relationalModel.state.SchemaModelStateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
@DisplayName("관계형 다이어그램 서비스")
class RelationalDiagramServiceTest {

    private static final Long USER_ID = 10L;
    private static final Long WORKSPACE_ID = 20L;

    private WorkspaceAccessService workspaceAccessService;
    private SchemaModelStateService schemaModelStateService;
    private RelationalModelStateService relationalModelStateService;
    private WorkspaceRelationalModelGenerationService generationService;
    private RelationalModelDiagramProjectionService projectionService;
    private RelationalDiagramRepository repository;
    private RelationalDiagramService service;

    @BeforeEach
    void setUp() {
        workspaceAccessService = mock(WorkspaceAccessService.class);
        schemaModelStateService = mock(SchemaModelStateService.class);
        relationalModelStateService = mock(RelationalModelStateService.class);
        generationService = mock(WorkspaceRelationalModelGenerationService.class);
        projectionService = mock(RelationalModelDiagramProjectionService.class);
        repository = mock(RelationalDiagramRepository.class);

        service = new RelationalDiagramService(
                workspaceAccessService,
                new RelationalModelFreshnessService(
                        schemaModelStateService,
                        relationalModelStateService,
                        generationService
                ),
                projectionService,
                new RelationalDiagramViewAssembler(),
                repository
        );
    }

    @Test
    @DisplayName("저장된 관계형 다이어그램이 현재 모델 버전과 같으면 다시 만들지 않고 저장된 것을 돌려준다")
    void shouldReturnStoredRelationalDiagramWithoutRegeneratingWhenDiagramMatchesCurrentRelationalModelVersion() {
        RelationalModelState modelState = new RelationalModelState(WORKSPACE_ID);
        modelState.markRegeneratedFrom(5L);
        RelationalDiagramView storedView = relationalView();

        when(schemaModelStateService.currentVersion(WORKSPACE_ID)).thenReturn(5L);
        when(relationalModelStateService.getOrCreate(WORKSPACE_ID)).thenReturn(modelState);
        when(repository.findByWorkspaceIdAndSourceVersion(WORKSPACE_ID, 1L))
                .thenReturn(Optional.of(storedView));

        RelationalDiagramView result = service.generateDiagram(USER_ID, WORKSPACE_ID);

        assertThat(result).isSameAs(storedView);
        verify(workspaceAccessService).ensureWorkspaceOwner(USER_ID, WORKSPACE_ID);
        verify(generationService, never()).regenerate(WORKSPACE_ID);
        verify(projectionService, never()).project(WORKSPACE_ID);
        verify(repository, never()).save(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.any()
        );
    }

    @Test
    @DisplayName("스키마 버전이 바뀌었으면 관계형 모델을 다시 만들고 새 다이어그램을 저장한다")
    void shouldRegenerateRelationalModelAndStoreNewDiagramWhenSchemaVersionChanged() {
        RelationalModelState modelState = new RelationalModelState(WORKSPACE_ID);
        RelationalDiagram projectedDiagram = new RelationalDiagramFactory(
                new RelationalNodeStylePolicy()
        ).create(WORKSPACE_ID);

        when(schemaModelStateService.currentVersion(WORKSPACE_ID)).thenReturn(3L);
        when(relationalModelStateService.getOrCreate(WORKSPACE_ID)).thenReturn(modelState);
        when(repository.findByWorkspaceIdAndSourceVersion(WORKSPACE_ID, 1L))
                .thenReturn(Optional.empty());
        when(projectionService.project(WORKSPACE_ID)).thenReturn(projectedDiagram);

        RelationalDiagramView result = service.generateDiagram(USER_ID, WORKSPACE_ID);

        assertThat(modelState.isMappedFrom(3L)).isTrue();
        assertThat(modelState.getRelationalModelVersion()).isEqualTo(1L);
        assertThat(result.nodes()).isEmpty();
        verify(generationService).regenerate(WORKSPACE_ID);
        verify(repository).save(WORKSPACE_ID, 1L, result);
    }

    @Test
    @DisplayName("노드 위치·스타일·화면 위치 변경은 소유자 확인 후 부분 변경으로 저장소에 맡긴다")
    void shouldDelegateNodePositionStyleAndViewportChangesAsPartialDiagramCommands() {
        NodePositionChange positionChange = new NodePositionChange(
                DiagramNodeId.of("rel-table-1"),
                new DiagramPosition(300, 200)
        );
        RelationalNodeStyleChange styleChange = new RelationalNodeStyleChange(
                DiagramNodeId.of("rel-table-1"),
                new DiagramNodeStyleView("TABLE", "#ffffff", "#111111", 240, 80)
        );
        DiagramViewportChange viewportChange = new DiagramViewportChange(
                10.0,
                20.0,
                null,
                null
        );

        when(repository.moveNode(WORKSPACE_ID, positionChange))
                .thenReturn(NodeMoved.from(positionChange));
        when(repository.changeNodeStyle(WORKSPACE_ID, styleChange))
                .thenReturn(new RelationalNodeStyleChanged("rel-table-1", styleChange.style()));
        when(repository.changeViewport(WORKSPACE_ID, viewportChange))
                .thenReturn(new DiagramViewportChanged(new DiagramViewportView(10, 20, 960, 540)));

        NodeMoved moved = service.moveNode(USER_ID, WORKSPACE_ID, positionChange);
        RelationalNodeStyleChanged styled = service.changeNodeStyle(USER_ID, WORKSPACE_ID, styleChange);
        DiagramViewportChanged viewport = service.changeViewport(USER_ID, WORKSPACE_ID, viewportChange);

        assertThat(moved.x()).isEqualTo(300);
        assertThat(styled.style()).isEqualTo(styleChange.style());
        assertThat(viewport.viewport().x()).isEqualTo(10);
        verify(workspaceAccessService, org.mockito.Mockito.times(3))
                .ensureWorkspaceOwner(USER_ID, WORKSPACE_ID);
    }

    private RelationalDiagramView relationalView() {
        return new RelationalDiagramView(
                List.of(new RelationalTableNodeView(
                        "rel-table-1",
                        "Customer",
                        0,
                        0,
                        "TABLE",
                        new DiagramNodeStyleView("TABLE", "#ffffff", "#111111", 240, 80),
                        List.of()
                )),
                List.<DiagramEdgeView>of(),
                DiagramViewportView.DEFAULT
        );
    }
}
