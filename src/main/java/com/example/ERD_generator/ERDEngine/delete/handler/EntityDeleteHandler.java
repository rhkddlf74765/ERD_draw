package com.example.ERD_generator.ERDEngine.delete.handler;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * EntityType 삭제 책임을 담당하는 handler다.
 */
public class EntityDeleteHandler implements SchemaElementDeleteHandler<EntityType> {

    private final RelationshipRepository relationshipRepository;
    private final EntityTypeRepository entityTypeRepository;

    @Override
    /**
     * Entity가 참여 중인 Relationship을 먼저 삭제한 뒤 Entity를 삭제한다.
     */
    public void delete(EntityType element) {
        List<RelationshipType> relationships = relationshipRepository.findAllByEntityId(element.getId());
        if (!relationships.isEmpty()) {
            relationshipRepository.deleteAll(relationships);
        }

        entityTypeRepository.delete(element);
    }
}
