package com.example.ERD_generator.parser;

import com.example.ERD_generator.AbstractintegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedAttributeDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedEntityDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedRelationshipDTO;
import com.example.ERD_generator.applicationLayer.LineMappingDAO;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.text.ParseException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
public class SingleLineParserIntegrationTest extends AbstractintegrationTest {


    private SingleLineParser parser;

    @BeforeEach
    void setUp() {
        // 실제 로직 흐름을 보기 위해 실객체 Lexer 주입
        parser = new SingleLineParser(new SimpleLexer());
    }

    @Test
    @DisplayName("10가지 다양한 입력값에 대한 파싱 결과 통합 검증")
    void parseMultipleInputsTest() throws ParseException {
        // 1. Entity 선언
        assertEntity(parser.parse("Entity User", 1), "User", 1);
        assertEntity(parser.parse("Entity Product", 2), "Product", 2);

        // 2. 기본 Attribute (Primary Key)
        assertAttribute(parser.parse("id BIGINT PK", 3), "id", null, AttributeKind.SINGLEVALUED, 3);

        // 3. 제약조건이 있는 Attribute (NOT NULL, UNIQUE)
        assertAttribute(parser.parse("email VARCHAR UNIQUE NOT NULL", 4), "email", null, AttributeKind.SINGLEVALUED, 4);

        // 4. Default 값이 있는 Attribute
        assertAttribute(parser.parse("status VARCHAR DEFAULT 'ACTIVE'", 5), "status", null, AttributeKind.SINGLEVALUED, 5);

        // 5. 다중값 속성 (Multivalued Attribute)
        assertAttribute(parser.parse("tags VARCHAR[]", 6), "tags", null, AttributeKind.MULTIVALUED, 6);

        // 6. 복합 속성 (Composite Attribute)
        assertAttribute(parser.parse("Address.city VARCHAR", 7), "Address", "city", AttributeKind.COMPOSITE, 7);

        // 7. 1:N 관계 (Relationship)
        assertRelationship(parser.parse("Relation Write [User ONE TOTAL] -- [Post MANY PARTIAL]", 8), "Write", 2, 8);

        // 8. N:M 관계 (Relationship)
        assertRelationship(parser.parse("Relation Buy [User MANY PARTIAL] -- [Product MANY PARTIAL]", 9), "Buy", 2, 9);

        // 9. N-Ary 관계 (3개 이상의 엔티티 참여)
        assertRelationship(parser.parse("Relation Supply [Supplier MANY TOTAL] + [Part MANY TOTAL] -- [Project MANY TOTAL]", 10), "Supply", 3, 10);

        // 10. 불리언 타입 및 기본값
        assertAttribute(parser.parse("is_deleted BOOLEAN DEFAULT TRUE", 11), "is_deleted", null, AttributeKind.SINGLEVALUED, 11);
    }

    // --- 검증용 헬퍼 메서드 ---

    private void assertEntity(ParsedDTO dto, String expectedName, int expectedLine) {
        assertTrue(dto instanceof ParsedEntityDTO);
        ParsedEntityDTO entity = (ParsedEntityDTO) dto;
        assertEquals(expectedName, entity.getName());
        assertEquals(expectedLine, entity.getLineNumber());
    }

    private void assertAttribute(ParsedDTO dto, String expectedName, String expectedChild, AttributeKind expectedKind, int expectedLine) {
        assertTrue(dto instanceof ParsedAttributeDTO);
        ParsedAttributeDTO attr = (ParsedAttributeDTO) dto;
        assertEquals(expectedName, attr.getName());
        assertEquals(expectedChild, attr.getChildName());
        assertEquals(expectedKind, attr.getAttributeKind(), dto::toString);
        assertEquals(expectedLine, attr.getLineNumber());
    }

    private void assertRelationship(ParsedDTO dto, String expectedName, int expectedParticipantCount, int expectedLine) {
        assertTrue(dto instanceof ParsedRelationshipDTO);
        ParsedRelationshipDTO rel = (ParsedRelationshipDTO) dto;
        assertEquals(expectedName, rel.getName());
        assertEquals(expectedParticipantCount, rel.getParticipantDTOS().size());
        assertEquals(expectedLine, rel.getLineNumber());
    }
}
