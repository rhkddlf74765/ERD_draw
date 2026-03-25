package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.Transformer.erd2rel.converter.EntityTypeToRelationalConverter;
import com.example.ERD_generator.application.Transformer.erd2rel.converter.RelationshipTypeToRelationalConverter;
import com.example.ERD_generator.application.Transformer.erd2rel.model.MappingRequest;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationalMappingSpecifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class RelationalMappingSpecifierTest {

    @Mock
    private EntityTypeToRelationalConverter entityTypeToRelationalConverter;

    @Mock
    private RelationshipTypeToRelationalConverter relationshipTypeToRelationalConverter;

    @InjectMocks
    private RelationalMappingSpecifier specifier;

    @Test
    @DisplayName("EntityType 변환 시 EntityTypeToRelationalConverter 호출 테스트")
    void convertEntityType() {
        Long userId = 1L;
        EntityType entityType = new EntityType("User", userId);
        MappingRequest<SchemaElement> request = new MappingRequest<>(entityType, userId);

        RelationalMappingBlueprint result = specifier.convert(request);

        assertThat(result.getUserId()).isEqualTo(userId);
        verify(entityTypeToRelationalConverter, times(1)).fill(any(), eq(result));
    }

    @Test
    @DisplayName("RelationshipType 변환 시 RelationshipTypeToRelationalConverter 호출 테스트")
    void convertRelationshipType() {
        Long userId = 2L;
        RelationshipType relationshipType = new RelationshipType("User_Role", userId);
        MappingRequest<com.example.ERD_generator.ERDEngine.Domain.SchemaElement> request = new MappingRequest<>(relationshipType, userId);

        RelationalMappingBlueprint result = specifier.convert(request);

        assertThat(result.getUserId()).isEqualTo(userId);
        verify(relationshipTypeToRelationalConverter, times(1)).fill(any(), eq(result));
    }
}