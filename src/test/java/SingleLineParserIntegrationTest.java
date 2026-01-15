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
        // 각 테스트마다 독립된 저장소를 사용합니다.
        repository = new QueryRepository();
    }

    @Test
    @DisplayName("엔티티 파싱 성공 테스트")
    void parseEntity_Success() throws ParseException {
        // given
        String input = "Entity User";
        SimpleLexer lexer = new SimpleLexer(input);
        lexer.next(); // "Entity" 키워드 소모 (파서 내부 로직과 일치)
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, 1);

        // when
        CommandDTO result = parser.parse();

        // then
        assertTrue(result instanceof EntityDTO);
        EntityDTO entity = (EntityDTO) result;
        assertEquals("User", entity.getName());
        assertEquals(1, entity.getLineNum());
    }

    @Test
    @DisplayName("속성 파싱 성공 테스트 (부모 엔티티 연결 확인)")
    void parseAttribute_Success() throws ParseException {
        // given: 먼저 부모 엔티티를 저장소에 넣어야 합니다.
        EntityDTO parent = new EntityDTO.Builder().name("User").lineNum(1).build();
        repository.save(parent);

        String input = "id INT PK";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, 2);

        // when
        CommandDTO result = parser.parse();

        // then
        assertTrue(result instanceof AttributeDTO);
        AttributeDTO attr = (AttributeDTO) result;
        assertEquals("id", attr.getName());
        assertEquals(AttributeType.INT, attr.getType());
        assertEquals(1, attr.getEntityLineNum()); // 부모의 라인 번호가 정확히 매핑되었는지 확인
    }

    @Test
    @DisplayName("에러 테스트: 부모 엔티티 없이 속성 추가 시도")
    void parseAttribute_Fail_NoParent() throws ParseException {
        // given: 저장소가 비어있는 상태
        String input = "age INT";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, 1);

        // when & then
        ParseException exception = assertThrows(ParseException.class, parser::parse);
        assertTrue(exception.getMessage().contains("속성이 들어갈 엔티티를 찾을 수 없음"));
    }

    @Test
    @DisplayName("관계 파싱 성공 테스트 (N:1 관계)")
    void parseRelationship_Success() throws ParseException {
        // given: 관계에 참여할 엔티티들 선행 등록
        repository.save(new EntityDTO.Builder().name("Member").lineNum(1).build());
        repository.save(new EntityDTO.Builder().name("Team").lineNum(2).build());

        String input = "Relation Join [Member Many PARTIAL] -> [Team One TOTAL]";
        SimpleLexer lexer = new SimpleLexer(input);
        lexer.next(); // "Relation" 키워드 소모
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, 3);

        // when
        CommandDTO result = parser.parse();

        // then
        assertTrue(result instanceof RelationshipDTO);
        RelationshipDTO rel = (RelationshipDTO) result;
        assertEquals("Join", rel.getName());

        // 참여자 검증 (Dominator: Member)
        ParticipantDTO memberPart = rel.getDominators().get(0);
        assertEquals(Cardinality.MANY, memberPart.getCardi());
        assertEquals(Participation.PARTIAL, memberPart.getParticipation());

        // 참여자 검증 (Dominant: Team)
        assertEquals(Cardinality.ONE, rel.getDominant().getCardi());
        assertEquals(Participation.TOTAL, rel.getDominant().getParticipation());
    }

    @Test
    @DisplayName("에러 테스트: 존재하지 않는 데이터 타입 입력")
    void parseAttribute_Fail_InvalidType() throws ParseException {
        // given
        repository.save(new EntityDTO.Builder().name("User").lineNum(1).build());
        String input = "name UNKNOWN_TYPE";
        SimpleLexer lexer = new SimpleLexer(input);
        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, 2);

        // when & then
        ParseException exception = assertThrows(ParseException.class, parser::parse);
        assertTrue(exception.getMessage().contains("잘못된 데이터 타입"));
    }
}