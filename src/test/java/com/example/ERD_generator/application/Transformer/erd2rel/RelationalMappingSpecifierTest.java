package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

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

@ExtendWith(MockitoExtension.class)
@UnitTest
@DisplayName("스키마 요소별 관계형 변환기 선택")
class RelationalMappingSpecifierTest {

    @Mock
    private EntityTypeToRelationalConverter entityTypeToRelationalConverter;

    @Mock
    private RelationshipTypeToRelationalConverter relationshipTypeToRelationalConverter;

    @InjectMocks
    private RelationalMappingSpecifier specifier;

    @Test
    @DisplayName("EntityType conversion delegates to EntityTypeToRelationalConverter")
    void convertEntityType() {
        Long workspaceId = 1L;
        EntityType entityType = new EntityType("User", workspaceId);
        MappingRequest<SchemaElement> request = new MappingRequest<>(entityType, workspaceId);

        RelationalMappingBlueprint result = specifier.convert(request);

        assertThat(result.getWorkspaceId()).isEqualTo(workspaceId);
        verify(entityTypeToRelationalConverter, times(1)).fill(any(), eq(result));
    }

    @Test
    @DisplayName("RelationshipType conversion delegates to RelationshipTypeToRelationalConverter")
    void convertRelationshipType() {
        Long workspaceId = 2L;
        RelationshipType relationshipType = new RelationshipType("User_Role", workspaceId);
        MappingRequest<SchemaElement> request = new MappingRequest<>(relationshipType, workspaceId);

        RelationalMappingBlueprint result = specifier.convert(request);

        assertThat(result.getWorkspaceId()).isEqualTo(workspaceId);
        verify(relationshipTypeToRelationalConverter, times(1)).fill(any(), eq(result));
    }
}
