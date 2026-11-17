package com.example.ERD_generator.ERDEngine.update;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedAttributeDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedEntityDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedParticipantDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedRelationshipDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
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

//@Transactional
//class SchemaElementUpdaterIntegrationTest extends AbstractIntegrationTest {
//
//    private static final Long WORKSPACE_ID = 103L;
//
//    @Autowired
//    private SchemaElementUpdater updater;
//
//    @Autowired
//    private EntityTypeRepository entityTypeRepository;
//
//    @Autowired
//    private RelationshipRepository relationshipRepository;
//
//    @Autowired
//    private AttributeRepository attributeRepository;
//
//    private MockedStatic<SecurityUtil> security;
//
//    @BeforeEach
//    void setUp() {
//        security = mockStatic(SecurityUtil.class);
//        security.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(WORKSPACE_ID);
//    }
//
//    @AfterEach
//    void tearDown() {
//        security.close();
//    }
//
//    @Test
//    @DisplayName("같은 타입의 Entity update는 기존 ID를 유지하며 in-place로 수정한다")
//    void updateEntityInPlace() {
//        EntityType user = entityTypeRepository.save(new EntityType("User", WORKSPACE_ID));
//        ParsedEntityDTO dto = ParsedEntityDTO.builder()
//                .entryType(EntryType.ENTITY)
//                .name("Member")
//                .build();
//
//        SchemaUpdateResult result = updater.update(new UpdateSchemaCommand.UpdateEntityCommand(user.getId(), dto));
//
//        EntityType updated = entityTypeRepository.findById(user.getId()).orElseThrow();
//        assertThat(result.createdElementId()).isEqualTo(user.getId());
//        assertThat(result.removedElementIds()).isEmpty();
//        assertThat(updated.getName()).isEqualTo("Member");
//    }
//
//    @Test
//    @DisplayName("같은 타입의 Relationship update는 기존 ID를 유지하며 참여자를 갱신한다")
//    void updateRelationshipInPlace() {
//        EntityType user = entityTypeRepository.save(new EntityType("User", WORKSPACE_ID));
//        EntityType product = entityTypeRepository.save(new EntityType("Product", WORKSPACE_ID));
//        EntityType order = entityTypeRepository.save(new EntityType("Order", WORKSPACE_ID));
//        RelationshipType relationship = new RelationshipType("OldRel", WORKSPACE_ID);
//        relationship.setParticipants(List.of(
//                new RelationshipParticipant(Cardinality.ONE, user, Participation.TOTAL),
//                new RelationshipParticipant(Cardinality.MANY, product, Participation.PARTIAL)
//        ));
//        relationshipRepository.saveAndFlush(relationship);
//
//        ParsedRelationshipDTO dto = ParsedRelationshipDTO.builder()
//                .entryType(EntryType.RELATIONSHIP)
//                .name("NewRel")
//                .participantDTOS(List.of(
//                        participant("User", Cardinality.ONE, Participation.TOTAL),
//                        participant("Order", Cardinality.MANY, Participation.PARTIAL)
//                ))
//                .build();
//
//        SchemaUpdateResult result = updater.update(
//                new UpdateSchemaCommand.UpdateRelationshipCommand(relationship.getId(), dto)
//        );
//
//        RelationshipType updated = relationshipRepository.findById(relationship.getId()).orElseThrow();
//        assertThat(result.createdElementId()).isEqualTo(relationship.getId());
//        assertThat(result.removedElementIds()).isEmpty();
//        assertThat(updated.getName()).isEqualTo("NewRel");
//        assertThat(updated.getParticipants())
//                .extracting(participant -> participant.getEntity().getName())
//                .containsExactlyInAnyOrder("User", "Order");
//    }
//
//    @Test
//    @DisplayName("같은 EntryType이어도 AttributeKind가 다르면 Attribute update에 실패한다")
//    void updateAttributeRejectsKindMismatch() {
//        EntityType user = new EntityType("User", WORKSPACE_ID);
//        SingleAttribute email = new SingleAttribute("email", WORKSPACE_ID, AttributeType.VARCHAR);
//        user.addAttribute(email);
//        entityTypeRepository.saveAndFlush(user);
//
//        ParsedAttributeDTO dto = ParsedAttributeDTO.builder()
//                .entryType(EntryType.ATTRIBUTE)
//                .name("email")
//                .attributeKind(AttributeKind.MULTIVALUED)
//                .attributeType(AttributeType.VARCHAR)
//                .constraints(List.of())
//                .build();
//
//        org.assertj.core.api.Assertions.assertThatThrownBy(() -> updater.update(
//                        new UpdateSchemaCommand.UpdateAttributeCommand(email.getId(), dto, user.getId())
//                ))
//                .isInstanceOf(IllegalArgumentException.class)
//                .hasMessageContaining("kind mismatch");
//    }
//
//    @Test
//    @DisplayName("command 타입이 기존 element 타입과 다르면 replace로 처리한다")
//    void updateTypeMismatchUsesReplace() {
//        EntityType oldEntity = entityTypeRepository.save(new EntityType("OldEntity", WORKSPACE_ID));
//        EntityType owner = entityTypeRepository.save(new EntityType("Owner", WORKSPACE_ID));
//        ParsedAttributeDTO dto = ParsedAttributeDTO.builder()
//                .entryType(EntryType.ATTRIBUTE)
//                .name("newAttr")
//                .attributeKind(AttributeKind.SINGLEVALUED)
//                .attributeType(AttributeType.INT)
//                .constraints(List.of())
//                .build();
//
//        SchemaUpdateResult result = updater.update(
//                new UpdateSchemaCommand.UpdateAttributeCommand(oldEntity.getId(), dto, owner.getId())
//        );
//
//        Attribute created = attributeRepository.findById(result.createdElementId()).orElseThrow();
//        EntityType reloadedOwner = entityTypeRepository.findByIdAndWorkspaceIdwithAttrs(owner.getId(), WORKSPACE_ID)
//                .orElseThrow();
//        assertThat(result.removedElementIds()).contains(oldEntity.getId());
//        assertThat(result.createdElementId()).isNotEqualTo(oldEntity.getId());
//        assertThat(entityTypeRepository.findById(oldEntity.getId())).isEmpty();
//        assertThat(created.getName()).isEqualTo("newAttr");
//        assertThat(reloadedOwner.getAttributeByName("newAttr")).isNotNull();
//    }
//
//    private ParsedParticipantDTO participant(String entityName, Cardinality cardinality, Participation participation) {
//        return ParsedParticipantDTO.builder()
//                .entityName(entityName)
//                .cardi(cardinality)
//                .participation(participation)
//                .build();
//    }
//}
