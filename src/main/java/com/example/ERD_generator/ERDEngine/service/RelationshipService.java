package com.example.ERD_generator.ERDEngine.service;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RelationshipService {

    private final RelationshipRepository relationshipRepository;

    public RelationshipService(RelationshipRepository relationshipRepository) {
        this.relationshipRepository = relationshipRepository;
    }

    /**
     * RelationshipType 객체를 생성하여 DB에 저장한다.
     * @param relname
     * @param participants
     * @return 생성된 {@link RelationshipType} 객체
     */
    @Transactional
    public RelationshipType createRelationship(String relname, List<RelationshipParticipant> participants) {

        // get UserId
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        if (relationshipRepository.findbyNameAndWorkspaceId(relname, workspaceId) != null) {
            throw new IllegalArgumentException("relationship name duplicated");
        }

        // 부모 객체 생성
        RelationshipType relationship = new RelationshipType(relname, workspaceId);

        // 관계에 참여자 주입
        relationship.setParticipants(participants);

        // 참여자의 role type 및 관계의 mapping type 결정
        relationship.updateMappingType();

        return relationshipRepository.save(relationship);
    }

    /**
     * RelationshipType 객체를 삭제한다. 관계에 참여하는 참여자들도 cascading에 따라 연쇄적으로 삭제된다.
     * @param relId 삭제하고자 하는 RelationshipType ID
     *
     */
    @Transactional
    public void deleteRelationship(Long relId){

        // get UserId
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        // get RelationshipType By relationship Id from DB
        RelationshipType relationship = relationshipRepository.findByIdAndWorkspaceId(relId, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("해당 관계를 찾을 수 없거나 삭제 권한이 없습니다."));

        // 관계를 지우면 관련된 모든 participant들도 삭제된다.
        relationshipRepository.delete(relationship);

        // 상위 계층에서 update 할 때 유니크 충돌이 발생하는 것을 방지하기 위해 관계 삭제가 바로 반영되도록 한다.
        relationshipRepository.flush();
    }

    /**
     * entity가 participant로 존재하는 모든 관계 삭제
     * @param entityId 참여자로 속한 EntityId
     */
    @Transactional
    public void deleteRelationshipByEntity(Long entityId){
        List<RelationshipType> relations = relationshipRepository.findAllByEntityId(entityId);
        if (!relations.isEmpty()) {
            relationshipRepository.deleteAll(relations);
        }
    }
}
