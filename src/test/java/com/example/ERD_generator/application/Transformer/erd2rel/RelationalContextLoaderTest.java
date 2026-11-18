package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeyIdentifyingPolicy;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpec;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpecConstraint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingContext;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaColumnSpec;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaTableSpec;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationalContextLoader;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@UnitTest
@DisplayName("관계형 변환 컨텍스트 로딩")
class RelationalContextLoaderTest {

    @Mock
    private SchemaTableRepository schemaTableRepository;

    @InjectMocks
    private RelationalContextLoader contextLoader;

    private RelationalMappingBlueprint blueprint;
    private final Long workspaceId = 1L;

    @BeforeEach
    void setUp() {
        blueprint = new RelationalMappingBlueprint(workspaceId);
    }

    @Test
    @DisplayName("no external tables when only new tables exist")
    void loadNoExternalTables() {
        blueprint.addTableSpec(new SchemaTableSpec("NewTable", SchemaTableSpec.TableOrigin.GENERAL));

        RelationalMappingContext context = contextLoader.load(blueprint, workspaceId);

        assertThat(context.externalTables()).isEmpty();
    }

    @Test
    @DisplayName("loads external tables referenced by column specs")
    void loadExternalTablesFromColumnSpec() {
        blueprint.addColumnSpec(new SchemaColumnSpec(null, "ExistingTable"));

        SchemaTable existingTable = new SchemaTable("ExistingTable", workspaceId);
        when(schemaTableRepository.findByTableNameAndWorkspaceIdIn(Set.of("ExistingTable"), workspaceId))
                .thenReturn(List.of(existingTable));

        RelationalMappingContext context = contextLoader.load(blueprint, workspaceId);

        assertThat(context.externalTables()).containsOnlyKeys("ExistingTable");
    }

    @Test
    @DisplayName("loads external tables referenced by key specs")
    void loadExternalTablesFromKeySpec() {
        blueprint.addKeySpec(new KeySpec(
                List.of("DominantTable"),
                "SubordinateTable",
                RelationMappingType.ONE_TO_MANY,
                KeyIdentifyingPolicy.IDENTIFY,
                new KeySpecConstraint(true, false)
        ));

        SchemaTable dominant = new SchemaTable("DominantTable", workspaceId);
        SchemaTable subordinate = new SchemaTable("SubordinateTable", workspaceId);

        when(schemaTableRepository.findByTableNameAndWorkspaceIdIn(
                Set.of("DominantTable", "SubordinateTable"),
                workspaceId
        )).thenReturn(List.of(dominant, subordinate));

        RelationalMappingContext context = contextLoader.load(blueprint, workspaceId);

        assertThat(context.externalTables()).containsOnlyKeys("DominantTable", "SubordinateTable");
    }

    @Test
    @DisplayName("throws when required external table is missing")
    void loadExternalTablesNotFound() {
        blueprint.addColumnSpec(new SchemaColumnSpec(null, "MissingTable"));

        when(schemaTableRepository.findByTableNameAndWorkspaceIdIn(Set.of("MissingTable"), workspaceId))
                .thenReturn(List.of());

        assertThatThrownBy(() -> contextLoader.load(blueprint, workspaceId))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
