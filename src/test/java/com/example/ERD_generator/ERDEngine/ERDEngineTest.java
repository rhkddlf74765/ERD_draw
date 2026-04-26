package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.AbstractintegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.*;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.applicationLayer.QueryLineResolver;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mockStatic;

@SpringBootTest
@Transactional
public class ERDEngineTest extends AbstractintegrationTest {

    @Autowired private ErdEngine erdEngine;
    @Autowired private SchemaElementRepository schemaElementRepository;
    @Autowired
    private QueryLineResolver queryLineResolver;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockedStatic<SecurityUtil> mockedSecurity;
    private final Long TEST_USER_ID = 1000L;

    @BeforeEach
    void setUp() {
        mockedSecurity = mockStatic(SecurityUtil.class);
        mockedSecurity.when(SecurityUtil::getCurrentUserId).thenReturn(TEST_USER_ID);

//        jdbcTemplate.execute("SET search_path TO test_schema");
        // 테스트용 테이블 초기화
        jdbcTemplate.execute("DROP TABLE IF EXISTS query_line_mapping");
        jdbcTemplate.execute("CREATE TABLE query_line_mapping (" +
                "id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
                "workspace_id BIGINT NOT NULL, " +
                "line_number INT NOT NULL, " +
                "element_id BIGINT NOT NULL, " +
                "element_type VARCHAR(255) NOT NULL, " +
                // INITIALLY DEFERRED: 기본적으로 커밋 시점에 검사하도록 설정
                "CONSTRAINT uk_workspace_line UNIQUE (workspace_id, line_number) " +
                "DEFERRABLE INITIALLY DEFERRED" +
                ")");
    }

    @AfterEach
    void tearDown() {
        if (mockedSecurity != null) {
            mockedSecurity.close();
        }
    }

    @Test
    @DisplayName("엔티티 생성(addEntity) 흐름 테스트")
    void addEntityFlowTest() {
        // Given: 'User' 엔티티 DTO (Line 1)
        ParsedEntityDTO entityDto = ParsedEntityDTO.builder()
                .name("User")
                .lineNumber(1)
                .entryType(EntryType.ENTITY)
                .build();

        // When
        SchemaElement result = erdEngine.add(entityDto);

        // Then
        assertThat(result).isInstanceOf(EntityType.class);
        assertThat(result.getName()).isEqualTo("User");
        // QueryLineResolver에 매핑 정보가 저장되었는지 확인
        assertThat(queryLineResolver.resolve(1)).isEqualTo(result.getId());
    }

    @Test
    @DisplayName("EntityType 이름 중복 테스트")
    void entityNameDuplicateTest() {
        ParsedEntityDTO e1Dto = ParsedEntityDTO.builder()
                .name("e1")
                .lineNumber(1)
                .entryType(EntryType.ENTITY)
                .build();
        ParsedEntityDTO e2Dto = ParsedEntityDTO.builder()
                .name("e2")
                .lineNumber(2)
                .entryType(EntryType.ENTITY)
                .build();
        ParsedEntityDTO e3Dto = ParsedEntityDTO.builder()
                .name("e2")
                .lineNumber(3)
                .entryType(EntryType.ENTITY)
                .build();

        SchemaElement e1 = erdEngine.add(e1Dto);
        SchemaElement e2 = erdEngine.add(e2Dto);

        assertThrows(IllegalArgumentException.class, () -> erdEngine.add(e3Dto));


        ParsedEntityDTO e4Dto = ParsedEntityDTO.builder()
                .name("e1")
                .lineNumber(3)
                .entryType(EntryType.ENTITY)
                .build();

        assertThrows(IllegalArgumentException.class, () -> erdEngine.update(e4Dto,2));
    }

    @Test
    @DisplayName("Attribute 이름 중복 테스트")
    void AttributeNameDuplicateTest() {
        // 1. 속성이 추가될 부모 엔티티 먼저 생성 (Line 1)
        ParsedEntityDTO parentDto1 = ParsedEntityDTO.builder()
                .name("parent1")
                .lineNumber(1)
                .entryType(EntryType.ENTITY)
                .build();
        SchemaElement parent1 = erdEngine.add(parentDto1);

        // 2. 첫 번째 속성 추가 (정상)
        ParsedAttributeDTO attrDto1 = ParsedAttributeDTO.builder()
                .name("email")
                .attributeType(AttributeType.VARCHAR)
                .attributeKind(AttributeKind.SINGLEVALUED)
                .entryType(EntryType.ATTRIBUTE)
                .constraints(Collections.emptyList())
                .lineNumber(2).build();

        ParsedAttributeDTO attrDto2 = ParsedAttributeDTO.builder()
                .name("email")
                .attributeType(AttributeType.VARCHAR)
                .attributeKind(AttributeKind.SINGLEVALUED)
                .entryType(EntryType.ATTRIBUTE)
                .constraints(Collections.emptyList())
                .lineNumber(3).build();


        erdEngine.add(attrDto1);
        assertThrows(IllegalArgumentException.class, () -> erdEngine.add(attrDto2));

        // 3. 동일한 부모 내에 동일한 이름의 속성 추가 시도 (예외 발생 예상)
        ParsedAttributeDTO attrDto3 = ParsedAttributeDTO.builder()
                .name("a3")
                .attributeType(AttributeType.VARCHAR)
                .attributeKind(AttributeKind.SINGLEVALUED)
                .entryType(EntryType.ATTRIBUTE)
                .constraints(Collections.emptyList())
                .lineNumber(4).build();

        SchemaElement a3 = erdEngine.add(attrDto3);

        assertEquals(parent1, erdEngine.getParentForAttribute(a3.getId()));

        ParsedEntityDTO parentDto2 = ParsedEntityDTO.builder()
                .name("parent2")
                .lineNumber(4)
                .entryType(EntryType.ENTITY)
                .build();

        SchemaElement parent2 = erdEngine.add(parentDto2);


        // 4. 기존 속성(Line 3에 새로 추가하려는 속성)의 이름을
        // 이미 존재하는 다른 속성의 이름("age")으로 업데이트 시도 (예외 발생 예상)
        ParsedAttributeDTO attrDto4 = ParsedAttributeDTO.builder()
                .name("a4")
                .attributeType(AttributeType.VARCHAR)
                .attributeKind(AttributeKind.SINGLEVALUED)
                .entryType(EntryType.ATTRIBUTE)
                .constraints(Collections.emptyList())
                .lineNumber(5).build();

        ParsedAttributeDTO attrDto5 = ParsedAttributeDTO.builder()
                .name("a5")
                .attributeType(AttributeType.VARCHAR)
                .attributeKind(AttributeKind.SINGLEVALUED)
                .entryType(EntryType.ATTRIBUTE)
                .constraints(Collections.emptyList())
                .lineNumber(6).build();

        SchemaElement a4 = erdEngine.add(attrDto4);
        SchemaElement a5 = erdEngine.add(attrDto5);

        assertEquals(parent2, erdEngine.getParentForAttribute(a4.getId()));
        assertEquals(parent2, erdEngine.getParentForAttribute(a5.getId()));
    }

    @Test
    @DisplayName("Relationship 이름 중복 테스트")
    void relationshipNameDuplicateTest() {
        // 1. 준비: 관계에 참여할 엔티티들이 먼저 존재해야 함 (Line 1, 2)
        erdEngine.add(ParsedEntityDTO.builder().name("Member").lineNumber(1).entryType(EntryType.ENTITY).build());
        erdEngine.add(ParsedEntityDTO.builder().name("Team").lineNumber(2).entryType(EntryType.ENTITY).build());

        // 2. 첫 번째 관계 추가 (정상)
        ParsedParticipantDTO p1 = new ParsedParticipantDTO("Member", Cardinality.MANY, Participation.TOTAL);
        ParsedParticipantDTO p2 = new ParsedParticipantDTO("Team", Cardinality.ONE, Participation.PARTIAL);

        ParsedRelationshipDTO relDto1 = ParsedRelationshipDTO.builder()
                .name("BelongsTo") // 관계 이름: BelongsTo
                .lineNumber(3)
                .entryType(EntryType.RELATIONSHIP)
                .participantDTOS(List.of(p1, p2))
                .build();
        erdEngine.add(relDto1);

        // 3. 동일한 이름("BelongsTo")으로 새로운 관계 추가 시도 (예외 발생 예상)
        ParsedRelationshipDTO relDto2 = ParsedRelationshipDTO.builder()
                .name("BelongsTo") // 중복 이름
                .lineNumber(4)
                .entryType(EntryType.RELATIONSHIP)
                .participantDTOS(List.of(p1, p2))
                .build();

        assertThrows(IllegalArgumentException.class, () -> erdEngine.add(relDto2));

        // 4. 다른 이름으로 추가 후, 기존의 중복된 이름으로 업데이트 시도 (예외 발생 예상)
        ParsedRelationshipDTO relDto3 = ParsedRelationshipDTO.builder()
                .name("WorksIn") // 새로운 이름
                .lineNumber(4)
                .entryType(EntryType.RELATIONSHIP)
                .participantDTOS(List.of(p1, p2))
                .build();
        erdEngine.add(relDto3);

        ParsedRelationshipDTO updateDto = ParsedRelationshipDTO.builder()
                .name("BelongsTo") // 이미 Line 3에서 사용 중인 이름
                .lineNumber(4)
                .entryType(EntryType.RELATIONSHIP)
                .participantDTOS(List.of(p1, p2))
                .build();

        // Line 4의 "WorksIn"을 "BelongsTo"로 변경하려 할 때 예외 발생 확인
        assertThrows(IllegalArgumentException.class, () -> erdEngine.update(updateDto, 4));
    }

    @Test
    @DisplayName("관계 생성(addRelationship) 및 자동 매핑 테스트")
    void addRelationshipFlowTest() {
        // 1. 사전 준비: 참여할 엔티티들 생성
        erdEngine.add(ParsedEntityDTO.builder()
                .name("Member")
                .lineNumber(0)
                .entryType(EntryType.ENTITY)
                .build()); // Line 0
        erdEngine.add(ParsedEntityDTO.builder()
                .name("Team")
                .lineNumber(1)
                .entryType(EntryType.ENTITY)
                .build());   // Line 1

        // 2. Given: Member(N) - Team(1) 관계 DTO (Line 2)
        ParsedParticipantDTO p1 = new ParsedParticipantDTO("Member", Cardinality.MANY, Participation.TOTAL);
        ParsedParticipantDTO p2 = new ParsedParticipantDTO("Team", Cardinality.ONE, Participation.PARTIAL);
        ParsedRelationshipDTO relDto = ParsedRelationshipDTO.builder()
                .name("Member")
                .lineNumber(2)
                .entryType(EntryType.RELATIONSHIP)
                .participantDTOS(List.of(p1, p2))
                .build();

        // 3. When
        SchemaElement result = erdEngine.add(relDto);

        // 4. Then
        assertThat(result).isInstanceOf(RelationshipType.class);
        RelationshipType rel = (RelationshipType) result;
        assertThat(rel.getMappingType()).isEqualTo(RelationMappingType.ONE_TO_MANY);
        assertThat(queryLineResolver.resolve(2)).isEqualTo(rel.getId());
    }

    @Test
    @DisplayName("속성 생성(addAttribute) 및 부모 주입 테스트")
    void addAttributeFlowTest() {
        // 1. 사전 준비: 부모 엔티티 생성
        SchemaElement user = erdEngine.add(ParsedEntityDTO.builder()
                .name("User")
                .lineNumber(0)
                .entryType(EntryType.ENTITY)
                .build()); // Line 1

        // 2. Given: User 엔티티에 속하는 'email' 속성 DTO (Line 2)
        // attributeLineResolver가 Line 2의 부모를 Line 1(User)로 찾는다고 가정
        ParsedAttributeDTO attrDto = ParsedAttributeDTO.builder()
                .name("email")
                .attributeType(AttributeType.VARCHAR)
                .attributeKind(AttributeKind.SINGLEVALUED)
                .entryType(EntryType.ATTRIBUTE)
                .constraints(Collections.emptyList())
                .lineNumber(2).build();

        // 3. When
        SchemaElement result = erdEngine.add(attrDto);

        // 4. Then
        assertThat(result).isInstanceOf(Attribute.class);
        assertThat(result.getName()).isEqualTo("email");

        // 부모 관계 확인
        SchemaElement parent = erdEngine.getParentForAttribute(result.getId());
        assertThat(parent.getId()).isEqualTo(user.getId());
    }

    @Test
    @DisplayName("엔티티 이름 수정(update) 테스트")
    void updateEntityTest() {
        // 1. Given: 최초 생성
        SchemaElement original = erdEngine.add(ParsedEntityDTO.builder()
                .name("OldName")
                .lineNumber(1)
                .entryType(EntryType.ENTITY)
                .build()
        );
        int line = 1; // 가상의 라인 번호 (resolver에 저장된 번호)

        // 2. When: 수정 DTO 전달
        ParsedEntityDTO updateDto = ParsedEntityDTO.builder()
                .name("NewName")
                .lineNumber(1)
                .entryType(EntryType.ENTITY)
                .build();
        erdEngine.update(updateDto, line);

        // 3. Then: 이름 변경 확인
        SchemaElement updated = erdEngine.getEntry(original.getId());
        assertThat(updated.getName()).isEqualTo("NewName");
    }

    @Test
    @DisplayName("관계 수정 시 기존 관계 삭제 및 재생성 테스트")
    void updateRelationshipTest() {
        // 1. Given: 엔티티 및 관계 생성
        erdEngine.add(ParsedEntityDTO.builder()
                .name("A")
                .lineNumber(0)
                .entryType(EntryType.ENTITY)
                .build());
        erdEngine.add(ParsedEntityDTO.builder()
                .name("B")
                .lineNumber(0)
                .entryType(EntryType.ENTITY)
                .build());

        ParsedRelationshipDTO oldRel = ParsedRelationshipDTO.builder()
                .name("Rel1")
                .lineNumber(3)
                .entryType(EntryType.RELATIONSHIP)
                .participantDTOS(List.of(
                        new ParsedParticipantDTO("A", Cardinality.ONE, Participation.PARTIAL),
                        new ParsedParticipantDTO("B", Cardinality.ONE, Participation.PARTIAL)))
                .build();

        SchemaElement firstRel = erdEngine.add(oldRel);
        int line = 3;

        // 2. When: 관계 내용 변경 (1:1 -> 1:N)
        ParsedRelationshipDTO newRelDto = ParsedRelationshipDTO.builder()
                        .name("Rel1_Updated")
                        .lineNumber(line)
                        .entryType(EntryType.RELATIONSHIP)
                        .participantDTOS(List.of(
                                        new ParsedParticipantDTO("A", Cardinality.MANY, Participation.PARTIAL),
                                        new ParsedParticipantDTO("B", Cardinality.ONE, Participation.PARTIAL)))
                        .build();
        erdEngine.update(newRelDto, line);

        // 3. Then: 기존 ID는 삭제되고 새로운 ID가 resolver에 매핑되어야 함
        Long newId = queryLineResolver.resolve(line);
        assertThat(newId).isNotEqualTo(firstRel.getId());
        assertThat(schemaElementRepository.findById(firstRel.getId())).isEmpty(); // 삭제 확인

        RelationshipType updatedRel = (RelationshipType) erdEngine.getEntry(newId);
        assertThat(updatedRel.getMappingType()).isEqualTo(RelationMappingType.ONE_TO_MANY);
    }

    @Test
    @DisplayName("엔티티 삭제(delete) 시 관련 매핑 제거 테스트")
    void deleteEntityTest() {
        // 1. Given
        SchemaElement element = erdEngine.add(ParsedEntityDTO.builder()
                .name("DeleteMe")
                .lineNumber(1)
                .entryType(EntryType.ENTITY)
                .build()
        );
        int line = 1;

        // 2. When
        erdEngine.delete(line);

        // 3. Then
        assertThat(schemaElementRepository.findById(element.getId())).isEmpty();
        // 삭제 후 resolver에서 해당 라인 조회 시 예외 혹은 null 확인 (구현 방식에 따라 다름)
        // 여기서는 resolver에서 데이터가 제거되었음을 기대
    }


}
