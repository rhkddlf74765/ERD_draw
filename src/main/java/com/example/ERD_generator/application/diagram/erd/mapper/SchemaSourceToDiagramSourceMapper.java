package com.example.ERD_generator.application.diagram.erd.mapper;

import com.example.ERD_generator.application.converter.BaseConverter;
import com.example.ERD_generator.application.schema.source.AttributeSource;
import com.example.ERD_generator.application.schema.source.AttributeSourceType;
import com.example.ERD_generator.application.schema.source.EntityTypeSource;
import com.example.ERD_generator.application.schema.source.RelationshipSource;
import com.example.ERD_generator.application.schema.source.SchemaElementSource;
import com.example.ERD_generator.application.schema.source.SchemaElementSourceType;
import com.example.ERD_generator.diagram.DiagramShape;
import com.example.ERD_generator.diagram.domain.DiagramEdgeSource;
import com.example.ERD_generator.diagram.domain.DiagramElementSource;
import com.example.ERD_generator.diagram.domain.DiagramNodeType;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 공용 SchemaElementSource를 다이어그램 생성용 DiagramElementSource로 변환하는 mapper이다.
 * <p>
 * SchemaElement를 source로 만드는 책임과 diagram 표현으로 바꾸는 책임을 분리해,
 * source projection을 다이어그램 외 다른 기능에서도 독립적으로 재사용할 수 있게 하기 위해 존재한다.
 */
@Component
public class SchemaSourceToDiagramSourceMapper implements BaseConverter<SchemaElementSource, DiagramElementSource> {

    /**
     * source의 실제 타입에 맞는 diagram source를 생성한다.
     */
    @Override
    public DiagramElementSource convert(SchemaElementSource source) {
        return switch (source) {
            case EntityTypeSource entity -> mapEntity(entity);
            case RelationshipSource relationship -> mapRelationship(relationship);
            case AttributeSource attribute -> mapAttribute(attribute);
        };
    }

    private DiagramElementSource mapEntity(EntityTypeSource source) {
        return new DiagramElementSource(
                DiagramNodeIds.entity(source.id()),
                source.name(),
                DiagramNodeType.ENTITY,
                DiagramShape.ROUNDED_RECTANGLE,
                false,
                false,
                List.of()
        );
    }

    private DiagramElementSource mapRelationship(RelationshipSource source) {
        List<DiagramEdgeSource> edges = source.participants().stream()
                .map(participant -> new DiagramEdgeSource(
                        DiagramNodeIds.relationship(source.id()),
                        DiagramNodeIds.entity(participant.entityId()),
                        null,
                        null,
                        participant.cardinality().name(),
                        participant.participation().name()
                ))
                .toList();

        return new DiagramElementSource(
                DiagramNodeIds.relationship(source.id()),
                source.name(),
                DiagramNodeType.RELATIONSHIP,
                DiagramShape.DIAMOND,
                false,
                false,
                edges
        );
    }

    private DiagramElementSource mapAttribute(AttributeSource source) {
        return new DiagramElementSource(
                DiagramNodeIds.attribute(source.id()),
                source.name(),
                toNodeType(source.attributeType()),
                DiagramShape.ELLIPSE,
                source.attributeType() == AttributeSourceType.MULTIVALUED,
                source.attributeType() == AttributeSourceType.COMPOSITE,
                List.of(new DiagramEdgeSource(
                        DiagramNodeIds.from(source.ownerType(), source.ownerId()),
                        DiagramNodeIds.attribute(source.id()),
                        null,
                        null,
                        null,
                        source.ownerType() == SchemaElementSourceType.ATTRIBUTE ? "ATTRIBUTE_CHILD" : "ATTRIBUTE_OWNER"
                ))
        );
    }

    private DiagramNodeType toNodeType(AttributeSourceType attributeType) {
        return switch (attributeType) {
            case COMPOSITE -> DiagramNodeType.COMPOSITE_ATTRIBUTE;
            case MULTIVALUED -> DiagramNodeType.MULTIVALUED_ATTRIBUTE;
            case SINGLE -> DiagramNodeType.SINGLE_ATTRIBUTE;
        };
    }
}
