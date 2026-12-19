package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeyIdentifyingPolicy;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpec;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpecConstraint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingContext;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingResult;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaColumnSpec;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaTableSpec;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationalAssembler;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationshipLinker;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.relationalModel.service.RelationalService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@UnitTest
@DisplayName("관계형 모델 조립")
class RelationalAssemblerTest {

    @Mock
    private RelationshipLinker relationshipLinker;

    @Mock
    private RelationalService relationalService;

    @Mock
    private SchemaTableRepository tableRepository;

    @InjectMocks
    private RelationalAssembler assembler;

    private final Long workspaceId = 1L;

    @Test
    @DisplayName("assembler creates a workspace table and attaches requested columns")
    void assemblerCreatesWorkspaceTableAndAttachesRequestedColumns() {
        RelationalMappingBlueprint blueprint = new RelationalMappingBlueprint(workspaceId);
        blueprint.addTableSpec(new SchemaTableSpec("User", SchemaTableSpec.TableOrigin.GENERAL));

        SchemaColumn col = new SchemaColumn("name", AttributeType.VARCHAR);
        blueprint.addColumnSpec(new SchemaColumnSpec(col, "User"));

        RelationalMappingContext context = new RelationalMappingContext(new HashMap<>());
        SchemaTable newTable = new SchemaTable("User", workspaceId);

        when(relationalService.createTable("User", workspaceId)).thenReturn(newTable);

        RelationalMappingResult result = assembler.assemble(blueprint, context);

        assertThat(result.getWorkspaceId()).isEqualTo(workspaceId);
        assertThat(result.getCreatedTables()).hasSize(1);
        assertThat(result.getCreatedTables().get(0).getColumns()).contains(col);
        verify(tableRepository).saveAll(anyList());
        verify(relationalService).createTable("User", workspaceId);
    }

    @Test
    @DisplayName("assembler links existing tables without creating duplicate tables")
    void assemblerLinksExistingTablesWithoutCreatingDuplicateTables() {
        RelationalMappingBlueprint blueprint = new RelationalMappingBlueprint(workspaceId);
        KeySpec keySpec = new KeySpec(
                List.of("Parent"),
                "Child",
                RelationMappingType.ONE_TO_MANY,
                KeyIdentifyingPolicy.IDENTIFY,
                new KeySpecConstraint(true, false)
        );
        blueprint.addKeySpec(keySpec);

        SchemaTable parentTable = new SchemaTable("Parent", workspaceId);
        SchemaTable childTable = new SchemaTable("Child", workspaceId);

        Map<String, SchemaTable> externalTables = new HashMap<>();
        externalTables.put("Parent", parentTable);
        externalTables.put("Child", childTable);

        RelationalMappingContext context = new RelationalMappingContext(externalTables);

        assembler.assemble(blueprint, context);

        verify(relationshipLinker, times(1)).link(eq(childTable), anyList(), eq(keySpec));
        verify(relationalService, never()).createTable(anyString(), anyLong());
    }

    @Test
    @DisplayName("assembler rejects column specs whose owner table is missing")
    void assemblerRejectsColumnSpecsWhoseOwnerTableIsMissing() {
        RelationalMappingBlueprint blueprint = new RelationalMappingBlueprint(workspaceId);
        SchemaColumn col = new SchemaColumn("ghost_col", AttributeType.INT);
        blueprint.addColumnSpec(new SchemaColumnSpec(col, "NonExistentTable"));

        RelationalMappingContext context = new RelationalMappingContext(new HashMap<>());

        assertThatThrownBy(() -> assembler.assemble(blueprint, context))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("assembler includes preloaded context tables in result")
    void assemblerIncludesPreloadedContextTablesInResult() {
        SchemaTable externalTable = new SchemaTable("External", workspaceId);
        RelationalMappingContext context = new RelationalMappingContext(Map.of("External", externalTable));
        RelationalMappingBlueprint blueprint = new RelationalMappingBlueprint(workspaceId);

        RelationalMappingResult result = assembler.assemble(blueprint, context);

        assertThat(result.getCreatedTables()).contains(externalTable);
    }
}
