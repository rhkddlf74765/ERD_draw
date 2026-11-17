package com.example.ERD_generator.ERDEngine.create;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mockStatic;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.ERDEngine.command.CreateSchemaCommand;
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
//class SchemaElementCreatorIntegrationTest extends AbstractIntegrationTest {
//
//    private static final Long WORKSPACE_ID = 100L;
//
//    @Autowired
//    private SchemaElementCreator creator;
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
//    @DisplayName("Entity 생성 command를 처리한다")
//    void createEntity() {
//        ParsedEntityDTO dto = ParsedEntityDTO.builder()
//                .entryType(EntryType.ENTITY)
//                .name("User")
//                .build();
//
//        SchemaCreateResult result = creator.create(new CreateSchemaCommand.CreateEntityCommand(dto));
//
//        EntityType saved = entityTypeRepository.findById(result.createdElementId()).orElseThrow();
//        assertThat(saved.getName()).isEqualTo("User");
//        assertThat(saved.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
//    }
//
//    @Test
//    @DisplayName("같은 워크스페이스에서 Entity 이름이 중복되면 생성에 실패한다")
//    void createEntityRejectsDuplicateName() {
//        entityTypeRepository.save(new EntityType("User", WORKSPACE_ID));
//        ParsedEntityDTO dto = ParsedEntityDTO.builder()
//                .entryType(EntryType.ENTITY)
//                .name("User")
//                .build();
//
//        assertThatThrownBy(() -> creator.create(new CreateSchemaCommand.CreateEntityCommand(dto)))
//                .isInstanceOf(IllegalArgumentException.class)
//                .hasMessageContaining("already exists");
//    }
//
//    @Test
//    @DisplayName("Relationship 생성 command를 처리한다")
//    void createRelationship() {
//        entityTypeRepository.save(new EntityType("User", WORKSPACE_ID));
//        entityTypeRepository.save(new EntityType("Product", WORKSPACE_ID));
//
//        ParsedRelationshipDTO dto = ParsedRelationshipDTO.builder()
//                .entryType(EntryType.RELATIONSHIP)
//                .name("Orders")
//                .participantDTOS(List.of(
//                        participant("User", Cardinality.ONE, Participation.TOTAL),
//                        participant("Product", Cardinality.MANY, Participation.PARTIAL)
//                ))
//                .build();
//
//        SchemaCreateResult result = creator.create(new CreateSchemaCommand.CreateRelationshipCommand(dto));
//
//        RelationshipType saved = relationshipRepository.findById(result.createdElementId()).orElseThrow();
//        assertThat(saved.getName()).isEqualTo("Orders");
//        assertThat(saved.getParticipants()).hasSize(2);
//        assertThat(saved.getMappingType()).isEqualTo(RelationMappingType.ONE_TO_MANY);
//    }
//
//    @Test
//    @DisplayName("Relationship 참여자 Entity가 없으면 생성에 실패한다")
//    void createRelationshipRejectsUnknownParticipant() {
//        entityTypeRepository.save(new EntityType("User", WORKSPACE_ID));
//        ParsedRelationshipDTO dto = ParsedRelationshipDTO.builder()
//                .entryType(EntryType.RELATIONSHIP)
//                .name("Orders")
//                .participantDTOS(List.of(
//                        participant("User", Cardinality.ONE, Participation.TOTAL),
//                        participant("Missing", Cardinality.MANY, Participation.PARTIAL)
//                ))
//                .build();
//
//        assertThatThrownBy(() -> creator.create(new CreateSchemaCommand.CreateRelationshipCommand(dto)))
//                .isInstanceOf(IllegalArgumentException.class)
//                .hasMessageContaining("Missing");
//    }
//
//    @Test
//    @DisplayName("Attribute 생성 command는 ownerElementId가 필요하다")
//    void createAttributeRequiresOwner() {
//        ParsedAttributeDTO dto = ParsedAttributeDTO.builder()
//                .entryType(EntryType.ATTRIBUTE)
//                .name("email")
//                .attributeKind(AttributeKind.SINGLEVALUED)
//                .attributeType(AttributeType.VARCHAR)
//                .constraints(List.of())
//                .build();
//
//        assertThatThrownBy(() -> creator.create(new CreateSchemaCommand.CreateAttributeCommand(dto, null)))
//                .isInstanceOf(IllegalArgumentException.class)
//                .hasMessageContaining("ownerElementId");
//    }
//
//    @Test
//    @DisplayName("Attribute 생성 command를 처리하고 owner에 연결한다")
//    void createAttribute() {
//        EntityType owner = entityTypeRepository.save(new EntityType("User", WORKSPACE_ID));
//        ParsedAttributeDTO dto = ParsedAttributeDTO.builder()
//                .entryType(EntryType.ATTRIBUTE)
//                .name("email")
//                .attributeKind(AttributeKind.SINGLEVALUED)
//                .attributeType(AttributeType.VARCHAR)
//                .constraints(List.of())
//                .build();
//
//        SchemaCreateResult result = creator.create(new CreateSchemaCommand.CreateAttributeCommand(dto, owner.getId()));
//
//        Attribute saved = attributeRepository.findById(result.createdElementId()).orElseThrow();
//        EntityType reloadedOwner = entityTypeRepository.findByIdAndWorkspaceIdwithAttrs(owner.getId(), WORKSPACE_ID)
//                .orElseThrow();
//        assertThat(saved).isInstanceOf(SingleAttribute.class);
//        assertThat(saved.getName()).isEqualTo("email");
//        assertThat(reloadedOwner.getAttributeByName("email")).isNotNull();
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
