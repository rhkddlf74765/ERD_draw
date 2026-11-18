package com.example.ERD_generator.ERDEngine.delete;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import com.example.ERD_generator.support.AbstractIntegrationTest;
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

    private static final Long WORKSPACE_ID = 101L;

    @Autowired
    private SchemaElementDeleter deleter;

    @Autowired
    private EntityTypeRepository entityTypeRepository;

    @Autowired
    private RelationshipRepository relationshipRepository;

    @Autowired
    private AttributeRepository attributeRepository;

    private MockedStatic<SecurityUtil> security;

    @BeforeEach
    void setUp() {
        security = mockStatic(SecurityUtil.class);
        security.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(WORKSPACE_ID);
    }

    @AfterEach
    void tearDown() {
        security.close();
    }

    @Test
    @DisplayName("정렬된 삭제 대상 id 목록을 전달하면 해당 SchemaElement들을 순서대로 삭제한다")
    void deleteAllInOrder() {
        EntityType user = new EntityType("User", WORKSPACE_ID);
        user.addAttribute(new SingleAttribute("email", WORKSPACE_ID, AttributeType.VARCHAR));
        EntityType product = new EntityType("Product", WORKSPACE_ID);
        entityTypeRepository.save(user);
        entityTypeRepository.save(product);

        RelationshipType relationship = new RelationshipType("Orders", WORKSPACE_ID);
        relationship.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.ONE, user, Participation.TOTAL),
                new RelationshipParticipant(Cardinality.MANY, product, Participation.PARTIAL)
        ));
        relationshipRepository.saveAndFlush(relationship);

        Long userId = user.getId();
        Long relationshipId = relationship.getId();
        Long attrId = user.getAttributes().get(0).getId();

        deleter.deleteAllInOrder(List.of(relationshipId, attrId, userId));

        assertThat(entityTypeRepository.findById(userId)).isEmpty();
        assertThat(relationshipRepository.findById(relationshipId)).isEmpty();
        assertThat(attributeRepository.findById(attrId)).isEmpty();
        assertThat(entityTypeRepository.findById(product.getId())).isPresent();
    }

    @Test
    @DisplayName("Attribute 삭제 시 owner에서 분리된다")
    void deleteAttribute() {
        EntityType user = new EntityType("User", WORKSPACE_ID);
        SingleAttribute email = new SingleAttribute("email", WORKSPACE_ID, AttributeType.VARCHAR);
        user.addAttribute(email);
        entityTypeRepository.saveAndFlush(user);

        Long attrId = email.getId();

        deleter.delete(attrId);

        EntityType reloaded = entityTypeRepository.findByIdAndWorkspaceIdwithAttrs(user.getId(), WORKSPACE_ID)
                .orElseThrow();
        assertThat(attributeRepository.findById(attrId)).isEmpty();
        assertThat(reloaded.getAttributes()).isEmpty();
    }
}
