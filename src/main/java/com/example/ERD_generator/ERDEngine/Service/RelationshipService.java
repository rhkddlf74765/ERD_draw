package com.example.ERD_generator.ERDEngine.Service;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Repository.RelationshipRepository;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class RelationshipService {

    private final RelationshipRepository relationshipRepository;

    public RelationshipService(RelationshipRepository relationshipRepository) {
        this.relationshipRepository = relationshipRepository;
    }

    @Transactional
    public RelationshipType createRelationship(String relname, List<RelationshipParticipant> participants) {

        // get UserId
        Long userId = SecurityUtil.getCurrentUserId();

        // 부모 객체 생성
        RelationshipType relationship = new RelationshipType(relname, userId);

        // 관계에 참여자 주입
        relationship.setParticipants(participants);

        // 참여자의 role type 및 관계의 mapping type 결정
        relationship.updateMappingType();

        return relationshipRepository.save(relationship);
    }

    // 관계를 삭제하면 연쇄적으로 참여자들도 삭제
    @Transactional
    public void deleteRelationship(Long relId){

        // get UserId
        Long userId = SecurityUtil.getCurrentUserId();

        // get RelationshipType By relationship Id from DB
        RelationshipType relationship = relationshipRepository.findByIdAndUserId(relId, userId)
                .orElseThrow(() -> new IllegalArgumentException("해당 관계를 찾을 수 없거나 삭제 권한이 없습니다."));

        // 관계를 지우면 관련된 모든 participant들도 삭제된다.
        relationshipRepository.delete(relationship);
    }

    // 상위 계층에서 entity를 삭제할 때 호출되어 관련된 모든 관계 및 참여자 데이터 삭제
    @Transactional
    public void deleteRelationshipByEntity(Long entityId){
        List<Long> relatedIds = relationshipRepository.findIdsByEntityId(entityId);
        if (!relatedIds.isEmpty()) {
            relationshipRepository.deleteAllByIdInBatch(relatedIds);
        }
    }

    public void addAttributeToRelationship(RelationshipType rel, Attribute attr) {

    }
}
