package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.application.Transformer.erd2rel.model.*;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationalContextLoader;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RelationalContextLoaderTest {

    @Mock
    private SchemaTableRepository schemaTableRepository;

    @InjectMocks
    private RelationalContextLoader contextLoader;

    private RelationalMappingBlueprint blueprint;
    private final Long userId = 1L;

    @BeforeEach
    void setUp() {
        blueprint = new RelationalMappingBlueprint(userId);
    }

    @Test
    @DisplayName("생성될 테이블만 존재하는 경우 외부 로딩 없음")
    void loadNoExternalTables() {
        blueprint.addTableSpec(new SchemaTableSpec("NewTable", SchemaTableSpec.TableOrigin.GENERAL));

        RelationalMappingContext context = contextLoader.load(blueprint, userId);

        assertThat(context.externalTables()).isEmpty();
    }

    @Test
    @DisplayName("생성되지 않은 테이블을 참조할 경우 외부 테이블 로드 (ColumnSpec)")
    void loadExternalTablesFromColumnSpec() {
        blueprint.addColumnSpec(new SchemaColumnSpec(null, "ExistingTable"));

        SchemaTable existingTable = new SchemaTable("ExistingTable", userId);
        when(schemaTableRepository.findByTableNameAndUserIdIn(Set.of("ExistingTable"), userId))
                .thenReturn(List.of(existingTable));

        RelationalMappingContext context = contextLoader.load(blueprint, userId);

        assertThat(context.externalTables()).containsOnlyKeys("ExistingTable");
    }

    @Test
    @DisplayName("생성되지 않은 테이블을 참조할 경우 외부 테이블 로드 (KeySpec)")
    void loadExternalTablesFromKeySpec() {
        blueprint.addKeySpec(new KeySpec(
                List.of("DominantTable"), 
                "SubordinateTable", 
                com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType.ONE_TO_MANY,
                new KeySpecConstraint(true, false)
        ));

        SchemaTable dominant = new SchemaTable("DominantTable", userId);
        SchemaTable subordinate = new SchemaTable("SubordinateTable", userId);
        
        when(schemaTableRepository.findByTableNameAndUserIdIn(Set.of("DominantTable", "SubordinateTable"), userId))
                .thenReturn(List.of(dominant, subordinate));

        RelationalMappingContext context = contextLoader.load(blueprint, userId);

        assertThat(context.externalTables()).containsOnlyKeys("DominantTable", "SubordinateTable");
    }

    @Test
    @DisplayName("필수 외부 테이블을 찾을 수 없는 경우 예외 발생")
    void loadExternalTablesNotFound() {
        blueprint.addColumnSpec(new SchemaColumnSpec(null, "MissingTable"));

        when(schemaTableRepository.findByTableNameAndUserIdIn(Set.of("MissingTable"), userId))
                .thenReturn(List.of()); // 빈 리스트 반환

        assertThatThrownBy(() -> contextLoader.load(blueprint, userId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("필요한 외부 테이블을 찾을 수 없음");
    }
}