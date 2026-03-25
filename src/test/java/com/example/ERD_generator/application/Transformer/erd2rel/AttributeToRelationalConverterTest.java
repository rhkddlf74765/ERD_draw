package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.application.Transformer.erd2rel.converter.AttributeToRelationalConverter;
import com.example.ERD_generator.application.Transformer.erd2rel.model.*;
import com.example.ERD_generator.common.type.AttributeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@ExtendWith(MockitoExtension.class)
class AttributeToRelationalConverterTest {

    private AttributeToRelationalConverter converter;

    @BeforeEach
    void setUp() {
        converter = new AttributeToRelationalConverter();
    }

    @Test
    @DisplayName("SingleAttribute 변환 테스트")
    void convertSingleAttribute() {
        // given
        Long userId = 1L;
        String ownerTable = "UserTable";
        SingleAttribute singleAttr = new SingleAttribute("age", userId, AttributeType.INT);
        AttributeConversionInput input = new AttributeConversionInput(ownerTable, singleAttr, userId);

        // when
        RelationalMappingBlueprint result = converter.convert(input);

        // then
        assertThat(result.getUserId()).isEqualTo(userId);
        assertThat(result.getTableSpecs()).isEmpty(); // 새로운 테이블 생성 X
        assertThat(result.getKeySpec()).isEmpty();    // 새로운 키 명세 X
        assertThat(result.getColumnSpecs()).hasSize(1);
        
        SchemaColumnSpec colSpec = result.getColumnSpecs().get(0);
        assertThat(colSpec.ownerTableName()).isEqualTo(ownerTable);
        assertThat(colSpec.column().getName()).isEqualTo("age");
        assertThat(colSpec.column().getType()).isEqualTo(AttributeType.INT);
    }

    @Test
    @DisplayName("MultiAttribute 변환 테스트")
    void convertMultiAttribute() {
        // given
        Long userId = 2L;
        String ownerTable = "UserTable";
        MultiAttribute multiAttr = new MultiAttribute("hobbies", userId, AttributeType.VARCHAR);
        AttributeConversionInput input = new AttributeConversionInput(ownerTable, multiAttr, userId);

        // when
        RelationalMappingBlueprint result = converter.convert(input);

        // then
        String expectedJunctionTable = ownerTable + "_hobbies";
        
        assertThat(result.getUserId()).isEqualTo(userId);
        assertThat(result.getTableSpecs()).hasSize(1);
        assertThat(result.getTableSpecs().get(0).tableName()).isEqualTo(expectedJunctionTable);
        assertThat(result.getTableSpecs().get(0).origin()).isEqualTo(SchemaTableSpec.TableOrigin.JUNCTION);

        assertThat(result.getColumnSpecs()).hasSize(1);
        SchemaColumnSpec colSpec = result.getColumnSpecs().get(0);
        assertThat(colSpec.ownerTableName()).isEqualTo(expectedJunctionTable);
        assertThat(colSpec.column().getName()).isEqualTo("hobbies");
        assertThat(colSpec.column().getType()).isEqualTo(AttributeType.VARCHAR);

        assertThat(result.getKeySpec()).hasSize(1);
        KeySpec keySpec = result.getKeySpec().get(0);
        assertThat(keySpec.subordinateTableName()).isEqualTo(expectedJunctionTable);
        assertThat(keySpec.dominantTableName()).containsExactly(ownerTable);
    }

    @Test
    @DisplayName("CompositeAttribute 변환 테스트")
    void convertCompositeAttribute() {
        // given
        Long userId = 3L;
        String ownerTable = "UserTable";
        CompositeAttribute compAttr = new CompositeAttribute("address", userId);
        SingleAttribute child1 = new SingleAttribute("city", userId, AttributeType.VARCHAR);
        SingleAttribute child2 = new SingleAttribute("zipcode", userId, AttributeType.INT);

        compAttr.addChild(child1);
        compAttr.addChild(child2);
        
        AttributeConversionInput input = new AttributeConversionInput(ownerTable, compAttr, userId);

        // when
        RelationalMappingBlueprint result = converter.convert(input);

        // then
        assertThat(result.getUserId()).isEqualTo(userId);
        assertThat(result.getTableSpecs()).isEmpty();
        assertThat(result.getKeySpec()).isEmpty();
        assertThat(result.getColumnSpecs()).hasSize(2);
        
        assertThat(result.getColumnSpecs())
                .extracting(spec -> spec.column().getName())
                .containsExactlyInAnyOrder("city", "zipcode");
                
        assertThat(result.getColumnSpecs())
                .extracting(SchemaColumnSpec::ownerTableName)
                .containsOnly(ownerTable);
    }
}
