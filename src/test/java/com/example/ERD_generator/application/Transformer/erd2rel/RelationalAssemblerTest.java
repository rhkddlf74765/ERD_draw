package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.Transformer.erd2rel.model.*;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationalAssembler;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationshipLinker;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.relationalModel.service.RelationalService;
import com.example.ERD_generator.common.type.AttributeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RelationalAssemblerTest {

    @Mock
    private RelationshipLinker relationshipLinker;

    @Mock
    private RelationalService relationalService;

    @Mock
    private SchemaTableRepository tableRepository;

    @InjectMocks
    private RelationalAssembler assembler;

    private final Long userId = 1L;

    @Test
    @DisplayName("성공: 새로운 테이블 생성, 컬럼 추가 및 DB 저장 프로세스 검증")
    void assemble_CreateNewTableAndColumns_Success() {
        // Given
        RelationalMappingBlueprint blueprint = new RelationalMappingBlueprint(userId);
        blueprint.addTableSpec(new SchemaTableSpec("User", SchemaTableSpec.TableOrigin.GENERAL));

        SchemaColumn col = new SchemaColumn("name", AttributeType.VARCHAR);
        blueprint.addColumnSpec(new SchemaColumnSpec(col, "User"));

        RelationalMappingContext context = new RelationalMappingContext(new HashMap<>());
        SchemaTable newTable = new SchemaTable("User", userId);

        when(relationalService.createTable("User")).thenReturn(newTable);

        // When
        RelationalMappingResult result = assembler.assemble(blueprint, context);

        // Then
        assertThat(result.getUserId()).isEqualTo(userId);
        assertThat(result.getCreatedTables()).hasSize(1);
        assertThat(result.getCreatedTables().get(0).getColumns()).contains(col);

        // 링커 작업 전 saveAll 호출 여부 확인
        verify(tableRepository).saveAll(anyList());
        verify(relationalService).createTable("User");
    }

    @Test
    @DisplayName("성공: 기존 테이블 활용 및 관계 연결(RelationshipLinker) 호출 검증")
    void assemble_LinkExistingTables_Success() {
        // Given
        RelationalMappingBlueprint blueprint = new RelationalMappingBlueprint(userId);
        KeySpec keySpec = new KeySpec(
                List.of("Parent"),
                "Child",
                RelationMappingType.ONE_TO_MANY,
                KeyIdentifyingPolicy.IDENTIFY, // 정책 추가
                new KeySpecConstraint(true, false)
        );
        blueprint.addKeySpec(keySpec);

        SchemaTable parentTable = new SchemaTable("Parent", userId);
        SchemaTable childTable = new SchemaTable("Child", userId);

        Map<String, SchemaTable> externalTables = new HashMap<>();
        externalTables.put("Parent", parentTable);
        externalTables.put("Child", childTable);

        RelationalMappingContext context = new RelationalMappingContext(externalTables);

        // When
        assembler.assemble(blueprint, context);

        // Then
        // 1. 관계 연결 로직이 올바른 인자로 호출되었는지 확인
        verify(relationshipLinker, times(1))
                .link(eq(childTable), anyList(), eq(keySpec));

        // 2. 새로운 테이블이 없으므로 createTable은 호출되지 않아야 함
        verify(relationalService, never()).createTable(anyString());
    }

    @Test
    @DisplayName("실패: 존재하지 않는 테이블에 컬럼을 추가하려 할 경우 예외 발생")
    void assemble_AddColumnToMissingTable_ThrowsException() {
        // Given
        RelationalMappingBlueprint blueprint = new RelationalMappingBlueprint(userId);
        SchemaColumn col = new SchemaColumn("ghost_col", AttributeType.INT);
        blueprint.addColumnSpec(new SchemaColumnSpec(col, "NonExistentTable"));

        RelationalMappingContext context = new RelationalMappingContext(new HashMap<>());

        // When & Then
        assertThatThrownBy(() -> assembler.assemble(blueprint, context))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("컬럼을 추가할 테이블이 존재하지 않음");
    }

    @Test
    @DisplayName("성공: 가변 레지스트리가 Context의 외부 테이블을 올바르게 포함하는지 확인")
    void assemble_ShouldIncludeContextTablesInResult() {
        // Given
        SchemaTable externalTable = new SchemaTable("External", userId);
        RelationalMappingContext context = new RelationalMappingContext(Map.of("External", externalTable));
        RelationalMappingBlueprint blueprint = new RelationalMappingBlueprint(userId);

        // When
        RelationalMappingResult result = assembler.assemble(blueprint, context);

        // Then
        assertThat(result.getCreatedTables()).contains(externalTable);
    }
}