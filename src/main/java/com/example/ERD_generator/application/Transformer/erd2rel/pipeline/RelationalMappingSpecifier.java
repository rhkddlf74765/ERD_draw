package com.example.ERD_generator.application.Transformer.erd2rel.pipeline;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.converter.EntityTypeToRelationalConverter;
import com.example.ERD_generator.application.Transformer.erd2rel.converter.RelationshipTypeToRelationalConverter;
import com.example.ERD_generator.application.Transformer.erd2rel.model.MappingRequest;
import com.example.ERD_generator.application.converter.BaseConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * relational model로의 매핑 명세 {@link RelationalMappingBlueprint} 객체를 만들어서 반환한다.
 */
@Component
@RequiredArgsConstructor
public class RelationalMappingSpecifier implements BaseConverter<MappingRequest<SchemaElement>, RelationalMappingBlueprint> {

    private final EntityTypeToRelationalConverter entityTypeToRelationalConverter;
    private final RelationshipTypeToRelationalConverter relationshipTypeToRelationalConverter;

    /**
     * {@link SchemaElement}를 Relational Model 매핑을 위한 객체로 변환하여 {@link RelationalMappingBlueprint}에 저장한다.
     * <p><주의 사항></p>
     * <li>단독 {@linkplain  "Attribute"}는 변환 불가능
     * @param request {@link SchemaElement}의 래퍼 레코드 {@link MappingRequest}로 내부에 UserId가 저장되어 있음
     * @return {@link RelationalMappingBlueprint} 객체
     */
    @Override
    public RelationalMappingBlueprint convert(MappingRequest<SchemaElement> request) {


        Long workspaceId = request.workspaceId();
        SchemaElement source = request.source();

        if (!workspaceId.equals(source.getWorkspaceId())) {
            throw new IllegalArgumentException("요청 유저와 스키마 소유자 불일치");
        }

        // 최상위 클래스에서 딱 한 번만 생성되고 하위 컨버터들에게 전달하여 내용을 채운다.
        RelationalMappingBlueprint blueprint = new RelationalMappingBlueprint(workspaceId);

        if (source instanceof EntityType e) {

            entityTypeToRelationalConverter.fill(new MappingRequest<>(e, workspaceId), blueprint);
        }
        else if (source instanceof RelationshipType r) {
            relationshipTypeToRelationalConverter.fill(new MappingRequest<>(r, workspaceId), blueprint);
        }
        else
            throw new IllegalArgumentException("Unsupported source type: " + source.getClass());
        return blueprint;
    }
}
