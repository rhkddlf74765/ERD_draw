import application.dto.AttributeDTO;
import application.dto.CommandDTO;
import application.dto.EntityDTO;
import application.dto.RelationshipDTO;
import application.dto.classifier.Action;
import application.dto.constraintDTO.DefaultConstraintDTO;
import application.dto.constraintDTO.FlagConstraintDTO;
import common.type.AttributeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import parser.SimpleLexer;
import parser.erdParser.QueryRepository;
import parser.erdParser.SingleLineParser;

import java.text.ParseException;

import static org.junit.jupiter.api.Assertions.*;

public class SingleLineParserTest {
    private QueryRepository repository;

    @BeforeEach
    void setUp() {
        repository = new QueryRepository();
    }

    @Test
    @DisplayName("성공: Entity 생성 파싱")
    void testParseEntitySuccess() throws ParseException {
        // given
        String input = "Entity User";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, "line1");

        // when
        CommandDTO result = parser.parse();

        // then
        assertTrue(result instanceof EntityDTO);
        assertEquals("User", ((EntityDTO) result).getName());
        assertEquals(Action.ADD, result.getAction());
    }

    @Test
    @DisplayName("실패: 중복된 Entity 이름 (Semantic Error)")
    void testParseEntityDuplicateFail() throws ParseException {
        // given: 이미 User 엔티티가 저장소에 있음
        repository.save(new EntityDTO.Builder().name("User").action(Action.ADD).id("line0").build());

        String input = "Entity User";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, "line1");

        // when & then
        assertThrows(ParseException.class, parser::parse, "이미 존재하는 엔티티 이름: User");
    }

    @Test
    @DisplayName("성공: 속성(Attribute) 및 제약조건 파싱")
    void testParseAttributeWithConstraints() throws ParseException {
        // given: 속성을 정의하려면 먼저 엔티티가 존재해야 함 (Semantic)
        repository.save(new EntityDTO.Builder().name("User").action(Action.ADD).id("line0").build());

        String input = "age INT PK NOT NULL DEFAULT 18";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, "line1");

        // when
        CommandDTO result = parser.parse();

        // then
        assertTrue(result instanceof AttributeDTO);
        AttributeDTO attr = (AttributeDTO) result;
        assertEquals("age", attr.getName());
        assertEquals(AttributeType.INT, attr.getType());

        // 제약조건 검증 (PK, NOT NULL, DEFAULT)
        assertEquals(3, attr.getConstraints().size());
        assertTrue(attr.getConstraints().get(0) instanceof FlagConstraintDTO); // PK
        assertTrue(attr.getConstraints().get(2) instanceof DefaultConstraintDTO); // DEFAULT
        assertEquals("18", ((DefaultConstraintDTO)attr.getConstraints().get(2)).getValue());
    }

    @Test
    @DisplayName("실패: 잘못된 문법 순서 - 타입이 먼저 옴 (Syntax Error)")
    void testParseAttributeWrongOrderFail() throws ParseException {
        repository.save(new EntityDTO.Builder().name("User").action(Action.ADD).id("line0").build());

        // given: "INT age" (정상: "age INT")
        String input = "INT age";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, "line1");

        // when & then: "INT"는 IDENTIFIER가 아니므로 consume에서 예외 발생
        assertThrows(IllegalArgumentException.class, parser::parse);
    }

    @Test
    @DisplayName("성공: 관계(Relationship) 파싱 (N-Ary 포함)")
    void testParseRelationshipSuccess() throws ParseException {
        // given: 참여할 엔티티들 미리 생성
        repository.save(new EntityDTO.Builder().name("User").action(Action.ADD).id("L1").build());
        repository.save(new EntityDTO.Builder().name("Order").action(Action.ADD).id("L2").build());
        repository.save(new EntityDTO.Builder().name("Product").action(Action.ADD).id("L3").build());

        // [User Many TOTAL] + [Order One PARTIAL] -> [Product Many TOTAL]
        String input = "Relation Buy [User Many TOTAL] + [Order One PARTIAL] -> [Product Many TOTAL]";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, "line4");

        // when
        CommandDTO result = parser.parse();

        // then
        assertTrue(result instanceof RelationshipDTO);
        RelationshipDTO rel = (RelationshipDTO) result;
        assertEquals("Buy", rel.getName());
        assertEquals(2, rel.getDominators().size()); // User, Order
        assertNotNull(rel.getDominant()); // Product
    }

    @Test
    @DisplayName("실패: 존재하지 않는 엔티티와 관계 형성 (Semantic Error)")
    void testParseRelationshipNonExistentEntityFail() throws ParseException {
        // given: 저장소가 비어있음
        String input = "Relation Buy [User One TOTAL] -> [Store One TOTAL]";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, "line1");

        // when & then
        ParseException exception = assertThrows(ParseException.class, parser::parse);
        assertTrue(exception.getMessage().contains("존재하지 않는 엔티티입니다"));
    }
}
