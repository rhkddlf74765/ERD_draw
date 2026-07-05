package com.example.ERD_generator.ERDEngine.delete;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import com.example.ERD_generator.AbstractintegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.ERDEngine.command.DeleteSchemaCommand;
import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.ERDEngine.result.SchemaDeleteResult;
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
class SchemaElementDeleterIntegrationTest extends AbstractintegrationTest {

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
    @DisplayName("Entity 삭제 시 속성과 참여 관계를 함께 삭제한다")
    void deleteEntityWithCascadeTargets() {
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

        SchemaDeleteResult result = deleter.delete(new DeleteSchemaCommand(userId));

        assertThat(result.deletedElementIds()).contains(userId, relationshipId, attrId);
        assertThat(entityTypeRepository.findById(userId)).isEmpty();
        assertThat(relationshipRepository.findById(relationshipId)).isEmpty();
        assertThat(attributeRepository.findById(attrId)).isEmpty();
    }

    @Test
    @DisplayName("Attribute 삭제 시 owner에서 분리된다")
    void deleteAttribute() {
        EntityType user = new EntityType("User", WORKSPACE_ID);
        SingleAttribute email = new SingleAttribute("email", WORKSPACE_ID, AttributeType.VARCHAR);
        user.addAttribute(email);
        entityTypeRepository.saveAndFlush(user);

        Long attrId = email.getId();

        SchemaDeleteResult result = deleter.delete(new DeleteSchemaCommand(attrId));

        EntityType reloaded = entityTypeRepository.findByIdAndWorkspaceIdwithAttrs(user.getId(), WORKSPACE_ID)
                .orElseThrow();
        assertThat(result.deletedElementIds()).contains(attrId);
        assertThat(attributeRepository.findById(attrId)).isEmpty();
        assertThat(reloaded.getAttributes()).isEmpty();
    }
}
