package com.example.ERD_generator.ERDEngine.delete;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.support.TestWorkspaces;
import jakarta.persistence.EntityManager;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;

@Transactional
@DisplayName("스키마 요소 삭제 (DB 연동)")
class SchemaElementDeleterIntegrationTest extends AbstractIntegrationTest {

    private Long workspaceId;

    @Autowired
    private SchemaElementDeleter deleter;

    @Autowired
    private EntityTypeRepository entityTypeRepository;

    @Autowired
    private RelationshipRepository relationshipRepository;

    @Autowired
    private AttributeRepository attributeRepository;

    @Autowired
    private EntityManager em;

    private MockedStatic<SecurityUtil> security;

    @BeforeEach
    void setUp() {
        workspaceId = TestWorkspaces.create(em);
        security = mockStatic(SecurityUtil.class);
        security.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspaceId);
    }

    @AfterEach
    void tearDown() {
        security.close();
    }

    @Test
    @DisplayName("정렬된 삭제 대상 id 목록을 전달하면 해당 SchemaElement들을 순서대로 삭제한다")
    void deleteAllInOrder() {
        EntityType user = new EntityType("User", workspaceId);
        user.addAttribute(new SingleAttribute("email", workspaceId, AttributeType.VARCHAR));
        EntityType product = new EntityType("Product", workspaceId);
        entityTypeRepository.save(user);
        entityTypeRepository.save(product);

        RelationshipType relationship = new RelationshipType("Orders", workspaceId);
        relationship.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.ONE, user, Participation.TOTAL),
                new RelationshipParticipant(Cardinality.MANY, product, Participation.PARTIAL)
        ));
        relationshipRepository.saveAndFlush(relationship);

        Long userId = user.getId();
        Long relationshipId = relationship.getId();
        Long attrId = user.getAttributes().get(0).getId();

        deleter.deleteAllInOrder(List.of(relationshipId, attrId, userId), workspaceId);

        assertThat(entityTypeRepository.findById(userId)).isEmpty();
        assertThat(relationshipRepository.findById(relationshipId)).isEmpty();
        assertThat(attributeRepository.findById(attrId)).isEmpty();
        assertThat(entityTypeRepository.findById(product.getId())).isPresent();
    }

    @Test
    @DisplayName("Attribute 삭제 시 owner에서 분리된다")
    void deleteAttribute() {
        EntityType user = new EntityType("User", workspaceId);
        SingleAttribute email = new SingleAttribute("email", workspaceId, AttributeType.VARCHAR);
        user.addAttribute(email);
        entityTypeRepository.saveAndFlush(user);

        Long attrId = email.getId();

        deleter.delete(attrId, workspaceId);

        EntityType reloaded = entityTypeRepository.findByIdAndWorkspaceIdwithAttrs(user.getId(), workspaceId)
                .orElseThrow();
        assertThat(attributeRepository.findById(attrId)).isEmpty();
        assertThat(reloaded.getAttributes()).isEmpty();
    }
}
