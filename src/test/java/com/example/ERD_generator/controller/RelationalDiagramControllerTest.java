package com.example.ERD_generator.controller;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.applicationLayer.RelationalModelRegenerationResponse;
import com.example.ERD_generator.applicationLayer.RelationalModelRegenerationUseCase;
import com.example.ERD_generator.diagram.application.port.in.RelationalDiagramUseCase;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramViewportChanged;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.application.port.in.result.RelationalNodeStyleChanged;
import com.example.ERD_generator.diagram.domain.common.change.DiagramViewportChange;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.view.DiagramEdgeView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeStyleView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;
import com.example.ERD_generator.diagram.domain.relational.change.RelationalNodeStyleChange;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalColumnItemView;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalDiagramView;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalTableNodeView;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@UnitTest
@DisplayName("관계형 다이어그램 API")
class RelationalDiagramControllerTest {

    private static final Long USER_ID = 10L;
    private static final Long WORKSPACE_ID = 20L;

    private RelationalDiagramUseCase relationalDiagramUseCase;
    private RelationalModelRegenerationUseCase regenerationUseCase;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        relationalDiagramUseCase = mock(RelationalDiagramUseCase.class);
        regenerationUseCase = mock(RelationalModelRegenerationUseCase.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new RelationalDiagramController(relationalDiagramUseCase),
                        new RelationalModelController(regenerationUseCase)
                )
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();

        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken(userDetails(), null)
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("relational diagram API returns table nodes with column items")
    void relationalDiagramApiReturnsTableNodesWithColumnItems() throws Exception {
        when(relationalDiagramUseCase.generateDiagram(USER_ID, WORKSPACE_ID))
                .thenReturn(relationalDiagramView());

        mockMvc.perform(post("/api/workspaces/{workspaceId}/diagrams/relational", WORKSPACE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodes[0].id").value("rel-table-1"))
                .andExpect(jsonPath("$.nodes[0].name").value("Customer"))
                .andExpect(jsonPath("$.nodes[0].columns[0].schemaId").value(100))
                .andExpect(jsonPath("$.nodes[0].columns[0].name").value("id"))
                .andExpect(jsonPath("$.nodes[0].columns[0].primaryKey").value(true))
                .andExpect(jsonPath("$.viewport.width").value(960));

        verify(relationalDiagramUseCase).generateDiagram(USER_ID, WORKSPACE_ID);
    }

    @Test
    @DisplayName("relational diagram node position API persists only requested node position")
    void relationalDiagramNodePositionApiPersistsOnlyRequestedNodePosition() throws Exception {
        when(relationalDiagramUseCase.moveNode(
                org.mockito.ArgumentMatchers.eq(USER_ID),
                org.mockito.ArgumentMatchers.eq(WORKSPACE_ID),
                org.mockito.ArgumentMatchers.any(NodePositionChange.class)
        )).thenReturn(new NodeMoved("rel-table-1", 300, 200));

        mockMvc.perform(patch(
                        "/api/workspaces/{workspaceId}/diagrams/relational/nodes/{nodeId}/position",
                        WORKSPACE_ID,
                        "rel-table-1"
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "x": 300,
                                  "y": 200
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodeId").value("rel-table-1"))
                .andExpect(jsonPath("$.x").value(300))
                .andExpect(jsonPath("$.y").value(200));

        ArgumentCaptor<NodePositionChange> captor =
                ArgumentCaptor.forClass(NodePositionChange.class);
        verify(relationalDiagramUseCase).moveNode(
                org.mockito.ArgumentMatchers.eq(USER_ID),
                org.mockito.ArgumentMatchers.eq(WORKSPACE_ID),
                captor.capture()
        );
        assertThat(captor.getValue().nodeId().value()).isEqualTo("rel-table-1");
        assertThat(captor.getValue().position().x()).isEqualTo(300);
        assertThat(captor.getValue().position().y()).isEqualTo(200);
    }

    @Test
    @DisplayName("relational diagram node style API persists only requested node style")
    void relationalDiagramNodeStyleApiPersistsOnlyRequestedNodeStyle() throws Exception {
        DiagramNodeStyleView style = new DiagramNodeStyleView(
                "TABLE",
                "#ffffff",
                "#111111",
                240,
                90
        );
        when(relationalDiagramUseCase.changeNodeStyle(
                org.mockito.ArgumentMatchers.eq(USER_ID),
                org.mockito.ArgumentMatchers.eq(WORKSPACE_ID),
                org.mockito.ArgumentMatchers.any(RelationalNodeStyleChange.class)
        )).thenReturn(new RelationalNodeStyleChanged("rel-table-1", style));

        mockMvc.perform(patch(
                        "/api/workspaces/{workspaceId}/diagrams/relational/nodes/{nodeId}/style",
                        WORKSPACE_ID,
                        "rel-table-1"
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shape": "TABLE",
                                  "fillColor": "#ffffff",
                                  "borderColor": "#111111",
                                  "width": 240,
                                  "height": 90
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodeId").value("rel-table-1"))
                .andExpect(jsonPath("$.style.shape").value("TABLE"))
                .andExpect(jsonPath("$.style.fillColor").value("#ffffff"));

        ArgumentCaptor<RelationalNodeStyleChange> captor =
                ArgumentCaptor.forClass(RelationalNodeStyleChange.class);
        verify(relationalDiagramUseCase).changeNodeStyle(
                org.mockito.ArgumentMatchers.eq(USER_ID),
                org.mockito.ArgumentMatchers.eq(WORKSPACE_ID),
                captor.capture()
        );
        assertThat(captor.getValue().nodeId().value()).isEqualTo("rel-table-1");
        assertThat(captor.getValue().style().width()).isEqualTo(240);
    }

    @Test
    @DisplayName("relational diagram viewport API persists only provided viewport fields")
    void relationalDiagramViewportApiPersistsOnlyProvidedViewportFields() throws Exception {
        when(relationalDiagramUseCase.changeViewport(
                org.mockito.ArgumentMatchers.eq(USER_ID),
                org.mockito.ArgumentMatchers.eq(WORKSPACE_ID),
                org.mockito.ArgumentMatchers.any(DiagramViewportChange.class)
        )).thenReturn(new DiagramViewportChanged(
                new DiagramViewportView(40, 50, 960, 540)
        ));

        mockMvc.perform(patch(
                        "/api/workspaces/{workspaceId}/diagrams/relational/canvas/viewport",
                        WORKSPACE_ID
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "x": 40,
                                  "y": 50
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewport.x").value(40))
                .andExpect(jsonPath("$.viewport.y").value(50))
                .andExpect(jsonPath("$.viewport.width").value(960));

        ArgumentCaptor<DiagramViewportChange> captor =
                ArgumentCaptor.forClass(DiagramViewportChange.class);
        verify(relationalDiagramUseCase).changeViewport(
                org.mockito.ArgumentMatchers.eq(USER_ID),
                org.mockito.ArgumentMatchers.eq(WORKSPACE_ID),
                captor.capture()
        );
        assertThat(captor.getValue().x()).isEqualTo(40);
        assertThat(captor.getValue().y()).isEqualTo(50);
        assertThat(captor.getValue().width()).isNull();
        assertThat(captor.getValue().height()).isNull();
    }

    @Test
    @DisplayName("relational model regeneration API returns regenerated model state")
    void relationalModelRegenerationApiReturnsRegeneratedModelState() throws Exception {
        when(regenerationUseCase.regenerate(USER_ID, WORKSPACE_ID))
                .thenReturn(new RelationalModelRegenerationResponse(
                        WORKSPACE_ID,
                        7L,
                        3L,
                        true
                ));

        mockMvc.perform(post("/api/workspaces/{workspaceId}/relational-models/regenerate", WORKSPACE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workspaceId").value(WORKSPACE_ID))
                .andExpect(jsonPath("$.mappedSchemaVersion").value(7))
                .andExpect(jsonPath("$.relationalModelVersion").value(3))
                .andExpect(jsonPath("$.regenerated").value(true));

        verify(regenerationUseCase).regenerate(USER_ID, WORKSPACE_ID);
    }

    private RelationalDiagramView relationalDiagramView() {
        return new RelationalDiagramView(
                List.of(new RelationalTableNodeView(
                        "rel-table-1",
                        "Customer",
                        10,
                        20,
                        "TABLE",
                        new DiagramNodeStyleView("TABLE", "#ffffff", "#111111", 240, 90),
                        List.of(new RelationalColumnItemView(
                                100L,
                                "id",
                                "BIGINT",
                                true,
                                false,
                                false
                        ))
                )),
                List.<DiagramEdgeView>of(),
                DiagramViewportView.DEFAULT
        );
    }

    private UserDetails userDetails() {
        User user = User.builder()
                .email("alice@example.com")
                .password("encoded")
                .name("Alice")
                .role(Role.USER)
                .build();
        user.setId(USER_ID);
        return new UserDetails(user);
    }
}
