package com.example.ERD_generator.ERDEngine.delete.handler;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * RelationshipType 삭제 책임을 담당하는 handler다.
 */
public class RelationshipDeleteHandler implements SchemaElementDeleteHandler<RelationshipType> {

    private final RelationshipRepository relationshipRepository;

    @Override
    /**
     * RelationshipRepository를 통해 RelationshipType을 삭제한다.
     */
    public void delete(RelationshipType element) {
        relationshipRepository.delete(element);
        relationshipRepository.flush();
    }
}
