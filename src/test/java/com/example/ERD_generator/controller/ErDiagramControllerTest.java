package com.example.ERD_generator.controller;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.diagram.application.port.in.ErDiagramUseCase;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.workSpace.WorkSpaceLifecycleService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@UnitTest
@DisplayName("ERD 다이어그램 API")
class ErDiagramControllerTest {

    private static final Long USER_ID = 10L;
    private static final Long WORKSPACE_ID = 20L;

    private WorkSpaceLifecycleService workSpaceLifecycleService;
    private ErDiagramUseCase erDiagramUseCase;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        workSpaceLifecycleService = mock(WorkSpaceLifecycleService.class);
        erDiagramUseCase = mock(ErDiagramUseCase.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ErDiagramController(
                        workSpaceLifecycleService,
                        erDiagramUseCase
                ))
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
    @DisplayName("ERD node position API persists only requested node position")
    void erdNodePositionApiPersistsOnlyRequestedNodePosition() throws Exception {
        when(erDiagramUseCase.moveNode(
                eq(WORKSPACE_ID),
                any(NodePositionChange.class)
        )).thenReturn(new NodeMoved("erd-node-1", 300, 200));

        mockMvc.perform(patch(
                        "/api/workspaces/{workspaceId}/diagrams/erd/nodes/{nodeId}/position",
                        WORKSPACE_ID,
                        "erd-node-1"
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "x": 300,
                                  "y": 200
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodeId").value("erd-node-1"))
                .andExpect(jsonPath("$.x").value(300))
                .andExpect(jsonPath("$.y").value(200));

        ArgumentCaptor<NodePositionChange> captor =
                ArgumentCaptor.forClass(NodePositionChange.class);
        verify(workSpaceLifecycleService).getRequiredWorkspace(WORKSPACE_ID, USER_ID);
        verify(erDiagramUseCase).moveNode(eq(WORKSPACE_ID), captor.capture());
        assertThat(captor.getValue().nodeId().value()).isEqualTo("erd-node-1");
        assertThat(captor.getValue().position().x()).isEqualTo(300);
        assertThat(captor.getValue().position().y()).isEqualTo(200);
    }

    @Test
    @DisplayName("ERD viewport API persists canvas viewport after pan or zoom is completed")
    void erdViewportApiPersistsCanvasViewportAfterPanOrZoomIsCompleted() throws Exception {
        DiagramViewportView viewport =
                new DiagramViewportView(40, 50, 1200, 800);
        when(erDiagramUseCase.updateViewport(WORKSPACE_ID, viewport))
                .thenReturn(viewport);

        mockMvc.perform(patch(
                        "/api/workspaces/{workspaceId}/diagrams/erd/canvas/viewport",
                        WORKSPACE_ID
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "x": 40,
                                  "y": 50,
                                  "width": 1200,
                                  "height": 800
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.x").value(40))
                .andExpect(jsonPath("$.y").value(50))
                .andExpect(jsonPath("$.width").value(1200))
                .andExpect(jsonPath("$.height").value(800));

        verify(workSpaceLifecycleService).getRequiredWorkspace(WORKSPACE_ID, USER_ID);
        verify(erDiagramUseCase).updateViewport(WORKSPACE_ID, viewport);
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
