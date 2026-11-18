package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.application.Transformer.erd2rel.converter.AttributeToRelationalConverter;
import com.example.ERD_generator.application.Transformer.erd2rel.model.AttributeConversionInput;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpec;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaColumnSpec;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaTableSpec;
import com.example.ERD_generator.common.type.AttributeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@UnitTest
@DisplayName("속성의 관계형 변환")
class AttributeToRelationalConverterTest {

    private AttributeToRelationalConverter converter;

    @BeforeEach
    void setUp() {
        converter = new AttributeToRelationalConverter();
    }

    @Test
    @DisplayName("convert single attribute")
    void convertSingleAttribute() {
        Long workspaceId = 1L;
        String ownerTable = "UserTable";
        SingleAttribute singleAttr = new SingleAttribute("age", workspaceId, AttributeType.INT);
        AttributeConversionInput input = new AttributeConversionInput(ownerTable, singleAttr, workspaceId);

        RelationalMappingBlueprint result = converter.convert(input);

        assertThat(result.getWorkspaceId()).isEqualTo(workspaceId);
        assertThat(result.getTableSpecs()).isEmpty();
        assertThat(result.getKeySpec()).isEmpty();
        assertThat(result.getColumnSpecs()).hasSize(1);

        SchemaColumnSpec colSpec = result.getColumnSpecs().get(0);
        assertThat(colSpec.ownerTableName()).isEqualTo(ownerTable);
        assertThat(colSpec.column().getName()).isEqualTo("age");
        assertThat(colSpec.column().getType()).isEqualTo(AttributeType.INT);
    }

    @Test
    @DisplayName("convert multi attribute")
    void convertMultiAttribute() {
        Long workspaceId = 2L;
        String ownerTable = "UserTable";
        MultiAttribute multiAttr = new MultiAttribute("hobbies", workspaceId, AttributeType.VARCHAR);
        AttributeConversionInput input = new AttributeConversionInput(ownerTable, multiAttr, workspaceId);

        RelationalMappingBlueprint result = converter.convert(input);
        String expectedJunctionTable = ownerTable + "_hobbies";

        assertThat(result.getWorkspaceId()).isEqualTo(workspaceId);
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
        assertThat(keySpec.subordinatePrimaryKeyColumnNames()).containsExactly("hobbies");
    }

    @Test
    @DisplayName("convert composite attribute")
    void convertCompositeAttribute() {
        Long workspaceId = 3L;
        String ownerTable = "UserTable";
        CompositeAttribute compAttr = new CompositeAttribute("address", workspaceId);
        SingleAttribute child1 = new SingleAttribute("city", workspaceId, AttributeType.VARCHAR);
        SingleAttribute child2 = new SingleAttribute("zipcode", workspaceId, AttributeType.INT);

        compAttr.addChild(child1);
        compAttr.addChild(child2);

        AttributeConversionInput input = new AttributeConversionInput(ownerTable, compAttr, workspaceId);
        RelationalMappingBlueprint result = converter.convert(input);

        assertThat(result.getWorkspaceId()).isEqualTo(workspaceId);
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
