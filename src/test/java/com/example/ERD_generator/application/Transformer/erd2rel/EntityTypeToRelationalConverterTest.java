package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.application.Transformer.erd2rel.converter.AttributeToRelationalConverter;
import com.example.ERD_generator.application.Transformer.erd2rel.converter.EntityTypeToRelationalConverter;
import com.example.ERD_generator.application.Transformer.erd2rel.model.AttributeConversionInput;
import com.example.ERD_generator.application.Transformer.erd2rel.model.MappingRequest;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaTableSpec;
import com.example.ERD_generator.common.type.AttributeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;


@ExtendWith(MockitoExtension.class)
@UnitTest
@DisplayName("엔티티 타입의 관계형 변환")
public class EntityTypeToRelationalConverterTest {

    @Mock
    private AttributeToRelationalConverter attributeToRelationalConverter;

    @InjectMocks
    private EntityTypeToRelationalConverter entityTypeToRelationalConverter;

    @Test
    @DisplayName("EntityType 변환 테스트")
    void convertEntityType() {
        Long userId = 1L;
        String entityName = "User";
        EntityType entityType = new EntityType(entityName, userId);

        SingleAttribute attr1 = new SingleAttribute("id", userId, AttributeType.INT);
        SingleAttribute attr2 = new SingleAttribute("name", userId, AttributeType.VARCHAR);

        entityType.addAttribute(attr1);
        entityType.addAttribute(attr2);

        MappingRequest<EntityType> request = new MappingRequest<>(entityType, userId);

        //when
        RelationalMappingBlueprint result = entityTypeToRelationalConverter.convert(request);

        // then
        assertThat(request.workspaceId()).isEqualTo(userId);

        assertThat(result.getTableSpecs()).hasSize(1);
        SchemaTableSpec tableSpec = result.getTableSpecs().get(0);
        assertThat(tableSpec.tableName()).isEqualTo(entityName);
        assertThat(tableSpec.origin()).isEqualTo(SchemaTableSpec.TableOrigin.GENERAL);

        verify(attributeToRelationalConverter, times(2))
                .fill(any(AttributeConversionInput.class), eq(result));


    }

}
