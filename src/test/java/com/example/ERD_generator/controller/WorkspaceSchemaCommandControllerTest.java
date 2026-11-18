package com.example.ERD_generator.controller;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.application.dto.responseDTO.LineAndDiagramCommandResponse;
import com.example.ERD_generator.applicationLayer.LineCommandResult;
import com.example.ERD_generator.applicationLayer.SchemaCommandOrchestrator;
import com.example.ERD_generator.controller.workspace.WorkspaceAccessService;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramStructureChanged;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeStyleView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeView;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserDetails;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@UnitTest
@DisplayName("워크스페이스 스키마 명령 API")
class WorkspaceSchemaCommandControllerTest {

    private static final Long USER_ID = 10L;
    private static final Long WORKSPACE_ID = 20L;

    private SchemaCommandOrchestrator schemaCommandOrchestrator;
    private WorkspaceAccessService workspaceAccessService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        schemaCommandOrchestrator = mock(SchemaCommandOrchestrator.class);
        workspaceAccessService = mock(WorkspaceAccessService.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new WorkspaceSchemaCommandController(
                        schemaCommandOrchestrator,
                        workspaceAccessService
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
    @DisplayName("line create API returns created blank line and ERD structure patch")
    void lineCreateApiReturnsCreatedBlankLineAndErdStructurePatch() throws Exception {
        LineAndDiagramCommandResponse response =
                new LineAndDiagramCommandResponse(
                        new LineCommandResult.LineCreated(
                                true,
                                new LineCommandResult.BlankLineInserted(
                                        "line-2",
                                        1024L,
                                        List.of()
                                )
                        ),
                        DiagramStructureChanged.created(
                                List.of(new DiagramNodeView(
                                        "node-1",
                                        "User",
                                        10,
                                        20,
                                        "ENTITY",
                                        new DiagramNodeStyleView(
                                                "RECTANGLE",
                                                "#ffffff",
                                                "#111111",
                                                160,
                                                80
                                        )
                                )),
                                List.of()
                        )
                );

        when(schemaCommandOrchestrator.upsertLine(eq(WORKSPACE_ID), any()))
                .thenReturn(response);

        mockMvc.perform(post("/api/workspaces/{workspaceId}/lines", WORKSPACE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lineId": "line-1",
                                  "lineNumber": 1,
                                  "content": "Entity User",
                                  "indent": 0
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lineResult.isSuccess").value(true))
                .andExpect(jsonPath("$.lineResult.nextBlankLine.lineId").value("line-2"))
                .andExpect(jsonPath("$.lineResult.nextBlankLine.sortKeyValue").value(1024))
                .andExpect(jsonPath("$.diagramResult.addedNodes[0].id").value("node-1"))
                .andExpect(jsonPath("$.diagramResult.addedNodes[0].type").value("ENTITY"));

        verify(workspaceAccessService).ensureSelectedWorkspace(USER_ID, WORKSPACE_ID);
        verify(schemaCommandOrchestrator).upsertLine(eq(WORKSPACE_ID), any());
    }

    @Test
    @DisplayName("same text line update API returns next blank line without ERD patch")
    void sameTextLineUpdateApiReturnsNextBlankLineWithoutErdPatch() throws Exception {
        LineAndDiagramCommandResponse response =
                new LineAndDiagramCommandResponse(
                        LineCommandResult.LineUpdated.sameText(
                                new LineCommandResult.BlankLineInserted(
                                        "line-2",
                                        2048L,
                                        List.of()
                                )
                        ),
                        DiagramStructureChanged.empty()
                );

        when(schemaCommandOrchestrator.upsertLine(eq(WORKSPACE_ID), any()))
                .thenReturn(response);

        mockMvc.perform(post("/api/workspaces/{workspaceId}/lines", WORKSPACE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lineId": "line-1",
                                  "lineNumber": 1,
                                  "content": "Entity User",
                                  "indent": 0
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lineResult.isSuccess").value(true))
                .andExpect(jsonPath("$.lineResult.nextBlankLine.lineId").value("line-2"))
                .andExpect(jsonPath("$.lineResult.deletedLineIds").isArray())
                .andExpect(jsonPath("$.lineResult.deletedLineIds").isEmpty())
                .andExpect(jsonPath("$.diagramResult.addedNodes").isEmpty())
                .andExpect(jsonPath("$.diagramResult.removedNodeIds").isEmpty());
    }

    @Test
    @DisplayName("replace line update API returns deleted line ids and removed diagram ids")
    void replaceLineUpdateApiReturnsDeletedLineIdsAndRemovedDiagramIds() throws Exception {
        LineAndDiagramCommandResponse response =
                new LineAndDiagramCommandResponse(
                        LineCommandResult.LineUpdated.replace(
                                true,
                                List.of("line-2", "line-3")
                        ),
                        DiagramStructureChanged.removed(
                                List.of("node-2", "node-3"),
                                List.of("edge-1")
                        )
                );

        when(schemaCommandOrchestrator.upsertLine(eq(WORKSPACE_ID), any()))
                .thenReturn(response);

        mockMvc.perform(post("/api/workspaces/{workspaceId}/lines", WORKSPACE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lineId": "line-1",
                                  "lineNumber": 1,
                                  "content": "Relation Own [User ONE TOTAL] -- [Post MANY TOTAL]",
                                  "indent": 0
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lineResult.isSuccess").value(true))
                .andExpect(jsonPath("$.lineResult.deletedLineIds[0]").value("line-2"))
                .andExpect(jsonPath("$.lineResult.deletedLineIds[1]").value("line-3"))
                .andExpect(jsonPath("$.diagramResult.removedNodeIds[0]").value("node-2"))
                .andExpect(jsonPath("$.diagramResult.disconnectedEdgeIds[0]").value("edge-1"));
    }

    @Test
    @DisplayName("line delete API returns deleted line ids and created blank line when needed")
    void lineDeleteApiReturnsDeletedLineIdsAndCreatedBlankLineWhenNeeded() throws Exception {
        LineAndDiagramCommandResponse response =
                new LineAndDiagramCommandResponse(
                        new LineCommandResult.LineDeleted(
                                List.of("line-1"),
                                new LineCommandResult.BlankLineInserted(
                                        "line-blank",
                                        0L,
                                        List.of()
                                )
                        ),
                        DiagramStructureChanged.removed(
                                List.of("node-1"),
                                List.of()
                        )
                );

        when(schemaCommandOrchestrator.deleteLine(eq(WORKSPACE_ID), any()))
                .thenReturn(response);

        mockMvc.perform(delete("/api/workspaces/{workspaceId}/lines", WORKSPACE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lineId": "line-1"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lineResult.deletedLineIds[0]").value("line-1"))
                .andExpect(jsonPath("$.lineResult.createdBlankLine.lineId").value("line-blank"))
                .andExpect(jsonPath("$.diagramResult.removedNodeIds[0]").value("node-1"));

        verify(workspaceAccessService).ensureSelectedWorkspace(USER_ID, WORKSPACE_ID);
        verify(schemaCommandOrchestrator).deleteLine(eq(WORKSPACE_ID), any());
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
