package com.example.ERD_generator.ERDEngine.Domain.Relationship;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.support.TestWorkspaces;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 관계를 DB에서 다시 읽었을 때 참여자 순서가 입력 순서와 같은지 검증한다.
 * 1:1 관계의 주인 결정과 N항 관계의 PK 결정이 참여자 순서에 기대기 때문이다.
 */
@Transactional
@DisplayName("관계 참여자 순서 (DB 연동)")
class RelationshipParticipantOrderIntegrationTest extends AbstractIntegrationTest {


    @Autowired
    private EntityTypeRepository entityTypeRepository;

    @Autowired
    private RelationshipRepository relationshipRepository;

    @Autowired
    private EntityManager em;

    @Test
    @DisplayName("관계를 다시 읽어도 참여자가 입력한 순서로 나온다")
    void participantsKeepInputOrder() {
        // given
        Long workspaceId = TestWorkspaces.create(em);
        EntityType student = entityTypeRepository.save(new EntityType("Student", workspaceId));
        EntityType course = entityTypeRepository.save(new EntityType("Course", workspaceId));
        EntityType professor = entityTypeRepository.save(new EntityType("Professor", workspaceId));

        RelationshipType teach = new RelationshipType("Teach", workspaceId);
        teach.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.MANY, course, Participation.PARTIAL),
                new RelationshipParticipant(Cardinality.ONE, professor, Participation.PARTIAL),
                new RelationshipParticipant(Cardinality.MANY, student, Participation.TOTAL)
        ));
        Long teachId = relationshipRepository.saveAndFlush(teach).getId();
        em.clear();

        // when
        RelationshipType reloaded = relationshipRepository.findById(teachId).orElseThrow();

        // then
        assertThat(reloaded.getParticipants())
                .extracting(participant -> participant.getEntity().getName())
                .containsExactly("Course", "Professor", "Student");
    }
}
