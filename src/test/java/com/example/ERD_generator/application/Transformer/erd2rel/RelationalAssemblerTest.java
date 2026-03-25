package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.application.Transformer.erd2rel.model.*;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationalAssembler;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationshipLinker;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RelationalAssemblerTest {

    @Mock
    private RelationshipLinker relationshipLinker;

    @Mock
    private RelationalService relationalService;

    @InjectMocks
    private RelationalAssembler assembler;

    private final Long userId = 1L;

    @Test
    @DisplayName("새로운 테이블과 컬럼 생성 및 조립 테스트")
    void assembleNewTableAndColumns() {
        RelationalMappingBlueprint blueprint = new RelationalMappingBlueprint(userId);
        blueprint.addTableSpec(new SchemaTableSpec("User", SchemaTableSpec.TableOrigin.GENERAL));
        
        SchemaColumn col = new SchemaColumn("id", AttributeType.INT);
        blueprint.addColumnSpec(new SchemaColumnSpec(col, "User"));

        Map<String, SchemaTable> externalTables = new HashMap<>();
        RelationalMappingContext context = new RelationalMappingContext(externalTables);

        SchemaTable newTable = new SchemaTable("User", userId);
        when(relationalService.createTable("User")).thenReturn(newTable);

        RelationalMappingResult result = assembler.assemble(blueprint, context);

        assertThat(result.getUserId()).isEqualTo(userId);
        assertThat(result.getCreatedTables()).hasSize(1);
        assertThat(result.getCreatedTables().get(0).getTableName()).isEqualTo("User");
        assertThat(result.getCreatedTables().get(0).getColumns()).containsExactly(col);

        verify(relationalService, times(1)).createTable("User");
    }

    @Test
    @DisplayName("기존 외부 테이블에 컬럼 추가 및 관계 연결 조립 테스트")
    void assembleExistingTableAndLink() {
        RelationalMappingBlueprint blueprint = new RelationalMappingBlueprint(userId);
        
        SchemaColumn col = new SchemaColumn("user_id", AttributeType.INT);
        blueprint.addColumnSpec(new SchemaColumnSpec(col, "Order"));
        
        KeySpec keySpec = new KeySpec(
                List.of("User"), 
                "Order", 
                com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType.ONE_TO_MANY,
                new KeySpecConstraint(true, false)
        );
        blueprint.addKeySpec(keySpec);

        SchemaTable userTable = new SchemaTable("User", userId);
        SchemaTable orderTable = new SchemaTable("Order", userId);
        
        Map<String, SchemaTable> externalTables = new HashMap<>();
        externalTables.put("User", userTable);
        externalTables.put("Order", orderTable);
        
        RelationalMappingContext context = new RelationalMappingContext(externalTables);

        RelationalMappingResult result = assembler.assemble(blueprint, context);

        assertThat(result.getCreatedTables()).containsExactlyInAnyOrder(userTable, orderTable);
        assertThat(orderTable.getColumns()).containsExactly(col);
        
        verify(relationshipLinker, times(1)).link(eq(orderTable), eq(List.of(userTable)), eq(keySpec));
        verify(relationalService, never()).createTable(anyString());
    }
}