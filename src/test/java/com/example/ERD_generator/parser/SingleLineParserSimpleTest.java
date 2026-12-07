package com.example.ERD_generator.parser;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedAttributeDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedEntityDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedRelationshipDTO;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.parser.error.DslSyntaxException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.text.ParseException;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@UnitTest
@DisplayName("DSL 한 줄 파싱")
public class SingleLineParserSimpleTest {

    private SingleLineParser parser;

    @BeforeEach
    void setUp() {
        // 실제 Lexer를 주입하여 통합 테스트 형태로 진행
        parser = new SingleLineParser(new SimpleLexer());
    }

    @Test
    @DisplayName("Entity 선언문 파싱 테스트")
    void parseEntityTest() throws ParseException {
        String input = "Entity Member";
        ParsedDTO result = parser.parse(new ParserRequest(input, 1));

        assertTrue(result instanceof ParsedEntityDTO);
        ParsedEntityDTO entity = (ParsedEntityDTO) result;
        assertEquals("Member", entity.getName());
        assertEquals(1, entity.getLineNumber());
    }

    @Test
    @DisplayName("제약조건이 포함된 Attribute 파싱 테스트")
    void parseAttributeTest() throws ParseException {
        String input = "age INT PK NOT NULL DEFAULT 18";
        ParsedDTO result = parser.parse(new ParserRequest(input, 5));

        assertTrue(result instanceof ParsedAttributeDTO);
        ParsedAttributeDTO attr = (ParsedAttributeDTO) result;

        assertEquals("age", attr.getName());
        assertEquals(5, attr.getLineNumber());
        assertEquals(3, attr.getConstraints().size()); // PK, NOT NULL, DEFAULT
    }

    @Test
    @DisplayName("복합 속성(Composite Attribute) 파싱 테스트")
    void parseCompositeAttributeTest() throws ParseException {
        String input = "Address.city VARCHAR";
        ParsedDTO result = parser.parse(new ParserRequest(input, 10));

        ParsedAttributeDTO attr = (ParsedAttributeDTO) result;
        assertEquals("Address", attr.getName());
        assertEquals("city", attr.getChildName());

        input = "COMPOSITE hello";
        result = parser.parse(new ParserRequest(input, 10000));
        attr = (ParsedAttributeDTO) result;
        assertEquals("hello", attr.getName());
        assertNull(attr.getChildName());
    }

    @Test
    @DisplayName("Relationship 파싱 테스트 (LHS -- RHS)")
    void parseRelationshipTest() throws ParseException {
        String input = "Relation Order [Member MANY TOTAL] -- [Product MANY PARTIAL]";
        ParsedDTO result = parser.parse(new ParserRequest(input, 3));

        assertTrue(result instanceof ParsedRelationshipDTO);
        ParsedRelationshipDTO rel = (ParsedRelationshipDTO) result;

        assertEquals("Order", rel.getName());
        assertEquals(2, rel.getParticipantDTOS().size());
        assertEquals(Cardinality.MANY, rel.getParticipantDTOS().get(0).getCardi());
        assertEquals("Product", rel.getParticipantDTOS().get(1).getEntityName());
    }

    @Test
    @DisplayName("잘못된 데이터 타입 입력 시 예외 발생")
    void parseInvalidTypeTest() {
        String input = "name INVALID_TYPE PK";
        assertThrows(ParseException.class, () -> parser.parse(new ParserRequest(input, 1)));
    }

    /**
     * 줄이 문법의 중간에서 끝난 입력이다.
     * 파싱 오류(ParseException)가 아닌 다른 예외가 나면 400이 아니라 500으로 응답되므로, 예외 종류까지 확인한다.
     */
    @Nested
    @DisplayName("입력이 중간에 끝난 줄")
    class IncompleteLine {

        @Test
        @DisplayName("속성 이름만 입력하면 데이터 타입이 없다는 파싱 오류가 난다")
        void attributeNameOnly() {
            // given
            ParserRequest request = new ParserRequest("name", 1);

            // when
            ParseException e = assertThrows(ParseException.class, () -> parser.parse(request));

            // then
            assertTrue(e.getMessage().contains("Data type is missing"), e.getMessage());
        }

        @Test
        @DisplayName("복합 속성의 하위 이름 뒤에 타입이 없으면 데이터 타입이 없다는 파싱 오류가 난다")
        void compositeChildWithoutType() {
            // given
            ParserRequest request = new ParserRequest("Address.city", 1);

            // when
            ParseException e = assertThrows(ParseException.class, () -> parser.parse(request));

            // then
            assertTrue(e.getMessage().contains("Data type is missing for attribute 'Address.city'"), e.getMessage());
        }

        @Test
        @DisplayName("DEFAULT 뒤에 값이 없으면 기본값이 없다는 파싱 오류가 난다")
        void defaultWithoutValue() {
            // given
            ParserRequest request = new ParserRequest("zone TIMEZONE DEFAULT", 1);

            // when
            ParseException e = assertThrows(ParseException.class, () -> parser.parse(request));

            // then
            assertTrue(e.getMessage().contains("Default value is missing"), e.getMessage());
        }
    }

    @Test
    @DisplayName("COMPOSITE 이름 뒤에 단어가 더 있으면 파싱 오류가 난다")
    void compositeWithExtraWordIsRejected() {
        // given
        ParserRequest request = new ParserRequest("COMPOSITE Address extra", 1);

        // when
        ParseException e = assertThrows(ParseException.class, () -> parser.parse(request));

        // then
        assertTrue(e.getMessage().contains("'extra': a COMPOSITE line must end after the name"), e.getMessage());
    }

    @Nested
    @DisplayName("관계 참여 엔티티 연결")
    class RelationshipConnection {

        @Test
        @DisplayName("참여 엔티티를 --로 세 개 이어 쓰면 입력 순서대로 3항 관계로 파싱한다")
        void ternaryWithConnections() throws ParseException {
            // given
            ParserRequest request = new ParserRequest(
                    "Relation Teach [Student MANY TOTAL] -- [Course MANY PARTIAL] -- [Professor ONE PARTIAL]", 1);

            // when
            ParsedRelationshipDTO rel = (ParsedRelationshipDTO) parser.parse(request);

            // then
            assertEquals(java.util.List.of("Student", "Course", "Professor"),
                    rel.getParticipantDTOS().stream().map(p -> p.getEntityName()).toList());
        }

        @Test
        @DisplayName("참여 엔티티를 --로 네 개 이어 쓰면 4항 관계로 파싱한다")
        void quaternaryWithConnections() throws ParseException {
            // given
            ParserRequest request = new ParserRequest(
                    "Relation R [A MANY TOTAL] -- [B MANY TOTAL] -- [C ONE PARTIAL] -- [D MANY PARTIAL]", 1);

            // when
            ParsedRelationshipDTO rel = (ParsedRelationshipDTO) parser.parse(request);

            // then
            assertEquals(4, rel.getParticipantDTOS().size());
        }

        @Test
        @DisplayName("같은 엔티티가 여러 번 참여해도 각각의 참여로 파싱한다")
        void repeatedEntity() throws ParseException {
            // given
            ParserRequest request = new ParserRequest(
                    "Relation Prereq [Course MANY PARTIAL] -- [Course MANY PARTIAL]", 1);

            // when
            ParsedRelationshipDTO rel = (ParsedRelationshipDTO) parser.parse(request);

            // then
            assertEquals(2, rel.getParticipantDTOS().size());
        }

        @Test
        @DisplayName("참여 엔티티를 +로 이으면 예약 기호라는 파싱 오류가 난다")
        void plusIsReserved() {
            // given
            ParserRequest request = new ParserRequest(
                    "Relation Supply [A MANY TOTAL] + [B MANY TOTAL] -- [C MANY TOTAL]", 1);

            // when
            ParseException e = assertThrows(ParseException.class, () -> parser.parse(request));

            // then
            assertTrue(e.getMessage().contains("can only be joined with '--'"), e.getMessage());
        }

        @Test
        @DisplayName("마지막 참여 엔티티 뒤에 +를 써도 예약 기호라는 파싱 오류가 난다")
        void trailingPlusIsReserved() {
            // given
            ParserRequest request = new ParserRequest(
                    "Relation R [A ONE TOTAL] -- [B MANY PARTIAL] + [C ONE TOTAL]", 1);

            // when
            ParseException e = assertThrows(ParseException.class, () -> parser.parse(request));

            // then
            assertTrue(e.getMessage().contains("can only be joined with '--'"), e.getMessage());
        }

        @Test
        @DisplayName("참여 엔티티가 하나뿐이면 파싱 오류가 난다")
        void singleParticipantIsRejected() {
            // given
            ParserRequest request = new ParserRequest("Relation R [A ONE TOTAL]", 1);

            // when & then
            assertThrows(ParseException.class, () -> parser.parse(request));
        }
    }

    @Nested
    @DisplayName("파싱 오류 메시지")
    class ErrorMessage {

        /**
         * 문법 오류 정리의 ID, 입력, 기대 메시지(줄 번호 포함)를 돌려준다. 줄 번호는 7로 고정한다.
         *
         * @return 오류 ID, 입력, 기대 메시지
         */
        static Stream<Arguments> errors() {
            return Stream.of(
                    Arguments.of("LEX-01", "Entity #User", "[Line 7] '#': this character is not allowed"),
                    Arguments.of("ENT-01", "Entity", "[Line 7] Entity name is missing"),
                    Arguments.of("ENT-02", "Entity A B", "[Line 7] 'B': an Entity line must end after the name"),
                    Arguments.of("ATT-01", "name", "[Line 7] Data type is missing for attribute 'name'"),
                    Arguments.of("ATT-02", "name INVALID_TYPE",
                            "[Line 7] 'INVALID_TYPE': read as the data type of attribute 'name', but it is not a supported data type"),
                    Arguments.of("ATT-06", "COMPOSITE Address extra",
                            "[Line 7] 'extra': a COMPOSITE line must end after the name"),
                    Arguments.of("CON-01", "name VARCHAR PK UNIQUEE", "[Line 7] 'UNIQUEE': not a supported constraint"),
                    Arguments.of("CON-01", "name VARCHAR NOT NUL", "[Line 7] 'NUL': not a supported constraint"),
                    Arguments.of("CON-02", "name VARCHAR NOT", "[Line 7] NULL is missing after NOT"),
                    Arguments.of("DEF-01", "a INT DEFAULT", "[Line 7] Default value is missing after DEFAULT"),
                    Arguments.of("REL-05", "Relation R [A ONE TOTAL] -- [B MANYY PARTIAL]",
                            "[Line 7] 'MANYY': cardinality must be ONE or MANY"),
                    Arguments.of("REL-06", "Relation R [A ONE TOTAL] -- [B PARTIAL]",
                            "[Line 7] Cardinality (ONE or MANY) is missing for participant 'B'"),
                    Arguments.of("REL-07", "Relation R [A ONE TOTAL] -- [B MANY PARTIALL]",
                            "[Line 7] 'PARTIALL': participation must be TOTAL or PARTIAL"),
                    Arguments.of("REL-08", "Relation R [A ONE TOTAL] -- [B MANY]",
                            "[Line 7] Participation (TOTAL or PARTIAL) is missing for participant 'B'"),
                    Arguments.of("REL-14", "Relation R [A ONE TOTAL] -- [B MANY PARTIAL] extra",
                            "[Line 7] 'extra': a Relation line must end with the ']' of the last participant"),
                    Arguments.of("REL-15", "Relation R [A ONE TOTAL] + [B MANY PARTIAL] -- [C ONE TOTAL]",
                            "[Line 7] '+': participants can only be joined with '--'")
            );
        }

        @ParameterizedTest(name = "{0}: {1}")
        @MethodSource("errors")
        @DisplayName("문법 오류마다 줄 번호, 문제 단어, 이유를 담은 메시지를 낸다")
        void reportsLineWordAndReason(String id, String input, String expected) {
            // given
            ParserRequest request = new ParserRequest(input, 7);

            // when
            ParseException e = assertThrows(ParseException.class, () -> parser.parse(request));

            // then
            assertEquals(expected, e.getMessage(), id);
        }

        @ParameterizedTest(name = "{0}: {1}")
        @MethodSource("errors")
        @DisplayName("줄 번호를 붙인 뒤에도 문법 오류 정리의 오류 ID를 담고 있다")
        void keepsErrorIdAfterLineNumber(String id, String input, String expected) {
            // given
            ParserRequest request = new ParserRequest(input, 7);

            // when
            DslSyntaxException e = assertThrows(DslSyntaxException.class, () -> parser.parse(request));

            // then
            assertEquals(id, e.getErrorId());
        }

        @Test
        @DisplayName("문구를 바꾸지 않은 오류에도 줄 번호가 붙는다")
        void unchangedMessagesAlsoGetLineNumber() {
            // given
            ParserRequest request = new ParserRequest("Relation", 3);

            // when
            ParseException e = assertThrows(ParseException.class, () -> parser.parse(request));

            // then
            assertTrue(e.getMessage().startsWith("[Line 3] "), e.getMessage());
        }
    }
}
