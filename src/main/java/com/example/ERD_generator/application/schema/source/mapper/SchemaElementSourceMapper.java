package com.example.ERD_generator.application.schema.source.mapper;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElementVisitor;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.reader.support.AttributeOwner;
import com.example.ERD_generator.ERDEngine.reader.support.AttributeOwnerResolver;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.application.schema.source.AttributeSource;
import com.example.ERD_generator.application.schema.source.AttributeSourceType;
import com.example.ERD_generator.application.schema.source.CardinalitySource;
import com.example.ERD_generator.application.schema.source.EntityTypeSource;
import com.example.ERD_generator.application.schema.source.ParticipationSource;
import com.example.ERD_generator.application.schema.source.RelationshipParticipantSource;
import com.example.ERD_generator.application.schema.source.RelationshipSource;
import com.example.ERD_generator.application.schema.source.SchemaElementSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * SchemaElement 엔티티를 공용 SchemaElementSource로 변환하는 mapper이다.
 * <p>
 * Visitor 패턴을 사용해 Entity/Relationship/Attribute별 정보 추출을 캡슐화하고,
 * 다른 기능들이 ERD 엔티티 구조에 직접 의존하지 않도록 하기 위해 존재한다.
 */
@Component
@RequiredArgsConstructor
public class SchemaElementSourceMapper implements SchemaElementConverter<SchemaElement, SchemaElementSource> {

    private final AttributeOwnerResolver attributeOwnerResolver;

    /**
     * SchemaElement의 실제 하위 타입에 맞는 source projection을 생성한다.
     */
    @Override
    public SchemaElementSource convert(SchemaElement source) {
        return source.accept(new SourceMappingVisitor(attributeOwnerResolver));
    }

    private record SourceMappingVisitor(
            AttributeOwnerResolver attributeOwnerResolver
    ) implements SchemaElementVisitor<SchemaElementSource> {

        @Override
        public SchemaElementSource visitEntity(EntityType entity) {
            return new EntityTypeSource(entity.getId(), entity.getName());
        }

        @Override
        public SchemaElementSource visitRelationship(RelationshipType relationship) {
            List<RelationshipParticipantSource> participants = relationship.getParticipants() == null
                    ? List.of()
                    : relationship.getParticipants().stream()
                            .filter(participant -> participant.getEntity() != null)
                            .map(participant -> new RelationshipParticipantSource(
                                    participant.getEntity().getId(),
                                    participant.getEntity().getName(),
                                    CardinalitySource.from(participant.getCardinality()),
                                    ParticipationSource.from(participant.getParticipation())
                            ))
                            .toList();

            return new RelationshipSource(relationship.getId(), relationship.getName(), participants);
        }

        @Override
        public SchemaElementSource visitAttribute(Attribute attribute) {
            AttributeOwner owner = attributeOwnerResolver.resolve(attribute);
            return new AttributeSource(
                    attribute.getId(),
                    attribute.getName(),
                    resolveAttributeType(attribute),
                    owner.id(),
                    owner.type(),
                    attribute.hasPrimaryKeyConstraint()
            );
        }

        private AttributeSourceType resolveAttributeType(Attribute attribute) {
            if (attribute instanceof CompositeAttribute) {
                return AttributeSourceType.COMPOSITE;
            }
            if (attribute instanceof MultiAttribute) {
                return AttributeSourceType.MULTIVALUED;
            }
            return AttributeSourceType.SINGLE;
        }
    }
}
