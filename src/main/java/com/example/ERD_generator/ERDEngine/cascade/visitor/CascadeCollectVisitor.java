package com.example.ERD_generator.ERDEngine.cascade.visitor;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElementVisitor;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import java.util.Set;

/**
 * SchemaElement 타입별로 cascade 탐색 대상을 수집하는 visitor다.
 * 실제 재귀 순회는 외부 collector에 위임해 방문 로직과 순회 제어를 분리한다.
 */
public class CascadeCollectVisitor implements SchemaElementVisitor<Void> {

    private final RelationshipRepository relationshipRepository;
    private final Set<Long> result;
    private final CascadeCollector collector;

    public CascadeCollectVisitor(
            RelationshipRepository relationshipRepository,
            Set<Long> result,
            CascadeCollector collector
    ) {
        this.relationshipRepository = relationshipRepository;
        this.result = result;
        this.collector = collector;
    }

    @Override
    /**
     * Entity 삭제 시 직접 소유한 Attribute와 참여 중인 Relationship을 cascade 대상으로 수집한다.
     */
    public Void visitEntity(EntityType entity) {
        entity.getAttributes().forEach(attribute -> collector.collect(attribute, result));
        relationshipRepository.findAllByEntityId(entity.getId())
                .forEach(relationship -> collector.collect(relationship, result));
        return null;
    }

    @Override
    /**
     * Relationship 삭제 시 직접 소유한 Attribute를 cascade 대상으로 수집한다.
     */
    public Void visitRelationship(RelationshipType relationship) {
        relationship.getAttributes().forEach(attribute -> collector.collect(attribute, result));
        return null;
    }

    @Override
    /**
     * Attribute 삭제 시 composite child Attribute를 cascade 대상으로 수집한다.
     */
    public Void visitAttribute(Attribute attribute) {
        attribute.getChildAttributes().forEach(child -> collector.collect(child, result));
        return null;
    }

    /**
     * visitor가 발견한 다음 탐색 대상을 재귀적으로 수집하기 위한 callback이다.
     */
    public interface CascadeCollector {
        void collect(SchemaElement element, Set<Long> result);
    }
}
