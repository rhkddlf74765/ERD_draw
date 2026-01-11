import application.dto.*;
import application.dto.classifier.Action;
import application.dto.constraintDTO.DefaultConstraintDTO;
import application.dto.constraintDTO.FlagConstraintDTO;
import common.type.AttributeType;
import common.type.Cardinality;
import common.type.Participation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import parser.SimpleLexer;
import parser.erdParser.QueryRepository;
import parser.erdParser.SingleLineParser;

import java.text.ParseException;

import static org.junit.jupiter.api.Assertions.*;

class SingleLineParserIntegrationTest {

    private QueryRepository repository;

    @BeforeEach
    void setUp() {
        // 매 테스트마다 독립된 저장소 환경 제공
        repository = new QueryRepository();
    }

    @Test
    @DisplayName("성공: 엔티티 생성 후 속성 추가 (통합 흐름)")
    void testEntityAndAttributeSuccess() throws ParseException {
        // 1. Entity 생성 및 저장소 반영
        String entityInput = "Entity Member";
        SimpleLexer lexer1 = new SimpleLexer(entityInput);
        SingleLineParser parser1 = new SingleLineParser(repository, lexer1, Action.ADD, "L1");
        EntityDTO entityDto = (EntityDTO) parser1.parse();
        repository.save(entityDto); // 저장소에 Member가 저장됨

        // 2. 해당 엔티티에 대한 속성 파싱
        String attrInput = "email Varchar PK NOT NULL";
        SimpleLexer lexer2 = new SimpleLexer(attrInput);
        SingleLineParser parser2 = new SingleLineParser(repository, lexer2, Action.ADD, "L2");

        CommandDTO result = parser2.parse();

        // 검증
        assertTrue(result instanceof AttributeDTO);
        AttributeDTO attr = (AttributeDTO) result;
        assertEquals("email", attr.getName());
        assertEquals(AttributeType.VARCHAR, attr.getType());
        assertEquals(2, attr.getConstraints().size());
    }

    @Test
    @DisplayName("실패: 엔티티가 없는 상태에서 속성 파싱 (메시지 검증)")
    void testAttributeWithoutEntityFail() throws ParseException {
        // Given: repository가 비어있음
        String input = "id INT PK";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, "L1");

        // When & Then: SingleLineParser.java 89라인 로직 검증
        ParseException exception = assertThrows(ParseException.class, () -> {
            parser.parse();
        });

        assertEquals("속성을 정의하기 전에 엔티티가 먼저 생성되어야 함", exception.getMessage());
    }

    @Test
    @DisplayName("성공: 다항 관계(N-Ary) 파싱 및 엔티티 존재 여부 확인")
    void testNAryRelationshipSuccess() throws ParseException {
        // Given: 관계에 참여할 엔티티들 미리 준비
        repository.save(new EntityDTO.Builder().name("Student").action(Action.ADD).id("L1").build());
        repository.save(new EntityDTO.Builder().name("Teacher").action(Action.ADD).id("L2").build());
        repository.save(new EntityDTO.Builder().name("Class").action(Action.ADD).id("L3").build());

        // Student + Teacher -> Class 관계
        String input = "Relation Tutoring [Student Many PARTIAL] + [Teacher One TOTAL] -> [Class Many TOTAL]";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, "L4");

        // When
        RelationshipDTO result = (RelationshipDTO) parser.parse();

        // Then
        assertEquals("Tutoring", result.getName());
        assertEquals(2, result.getDominators().size()); // Student, Teacher
        assertEquals("Class", result.getDominant().getEntityName());
        assertEquals(Cardinality.MANY, result.getDominant().getCardi());
        assertEquals(Participation.TOTAL, result.getDominant().getParticipation());
    }

    @Test
    @DisplayName("실패: 잘못된 데이터 타입 선언 시 예외 발생")
    void testInvalidDataTypeFail() throws ParseException {
        // Given: 엔티티는 존재함
        repository.save(new EntityDTO.Builder().name("User").action(Action.ADD).id("L1").build());

        // "UNKNOWN"은 AttributeType에 없는 타입
        String input = "age UNKNOWN";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, "L2");

        // When & Then
        ParseException exception = assertThrows(ParseException.class, parser::parse);
        assertTrue(exception.getMessage().contains("잘못된 데이터 타입"));
    }

    @Test
    @DisplayName("성공: DEFAULT 제약조건의 숫자 값 파싱")
    void testDefaultConstraintWithNumber() throws ParseException {
        repository.save(new EntityDTO.Builder().name("Product").action(Action.ADD).id("L1").build());

        String input = "price INT DEFAULT 1000";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, "L2");

        AttributeDTO result = (AttributeDTO) parser.parse();

        DefaultConstraintDTO defConstraint = (DefaultConstraintDTO) result.getConstraints().get(0);
        assertEquals("1000", defConstraint.getValue());
    }
}