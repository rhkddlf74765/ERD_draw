package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.ERDEngine.Repository.SchemaElementRepository;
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
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

@SpringBootTest
public class ERDEngineTest {

    @Autowired private ErdEngine erdEngine;
    @Autowired private SchemaElementRepository schemaElementRepository;
    @Autowired
    private QueryLineResolver queryLineResolver;

    private MockedStatic<SecurityUtil> mockedSecurity;
    private final Long TEST_USER_ID = 1000L;

    @BeforeEach
    void setUp() {
        mockedSecurity = mockStatic(SecurityUtil.class);
        mockedSecurity.when(SecurityUtil::getCurrentUserId).thenReturn(TEST_USER_ID);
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
        assertThat(queryLineResolver.resolve(3)).isEqualTo(rel.getId());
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
