//import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.*;
//import com.example.ERD_generator.application.dto.classifier.Action;
//import com.example.ERD_generator.common.type.AttributeType;
//import com.example.ERD_generator.common.type.Cardinality;
//import com.example.ERD_generator.common.type.Participation;
//import com.example.ERD_generator.parser.ParserExecutor;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Test;
//import com.example.ERD_generator.parser.SimpleLexer;
//import com.example.ERD_generator.parser.erdParser.QueryRepository;
//import com.example.ERD_generator.parser.erdParser.SingleLineParser;
//
//import java.text.ParseException;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//class SingleLineParserIntegrationTest {
//
//    private QueryRepository repository;
//    private ParserExecutor parserExecutor;
//
//    @BeforeEach
//    void setUp() {
//        // 각 테스트마다 독립된 저장소를 사용합니다.
//        repository = new QueryRepository();
//    }
//
//    @Test
//    @DisplayName("엔티티 파싱 성공 테스트")
//    void parseEntity_Success() throws ParseException {
//        // given
//        String input = "Entity User";
//        parserExecutor = new ParserExecutor(new SingleLineParser(repository, new SimpleLexer()));
//
//        // when
//        ParsedDTO result = parserExecutor.parse(input, Action.ADD, 1);
//
//        // then
//        assertTrue(result instanceof ParsedEntityDTO);
//        ParsedEntityDTO entity = (ParsedEntityDTO) result;
//        assertEquals("User", entity.getName());
//        assertEquals(1, entity.getLineNum());
//    }
//
//    @Test
//    @DisplayName("속성 파싱 성공 테스트 (부모 엔티티 연결 확인)")
//    void parseAttribute_Success() throws ParseException {
//        // given: 먼저 부모 엔티티를 저장소에 넣어야 합니다.
//        ParsedEntityDTO parent = new ParsedEntityDTO.Builder().name("User").lineNum(1).build();
//        repository.save(parent);
//
//        String input = "id INT PK";
//        SimpleLexer lexer = new SimpleLexer(input);
//        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, 2);
//
//        // when
//        ParsedDTO result = parser.parse();
//
//        // then
//        assertTrue(result instanceof ParsedAttributeDTO);
//        ParsedAttributeDTO attr = (ParsedAttributeDTO) result;
//        assertEquals("id", attr.getName());
//        assertEquals(AttributeType.INT, attr.getType());
//        assertEquals(1, attr.getEntityLineNum()); // 부모의 라인 번호가 정확히 매핑되었는지 확인
//    }
//
//    @Test
//    @DisplayName("에러 테스트: 부모 엔티티 없이 속성 추가 시도")
//    void parseAttribute_Fail_NoParent() throws ParseException {
//        // given: 저장소가 비어있는 상태
//        String input = "age INT";
//        SimpleLexer lexer = new SimpleLexer(input);
//        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, 1);
//
//        // when & then
//        ParseException exception = assertThrows(ParseException.class, parser::parse);
//        assertTrue(exception.getMessage().contains("속성이 들어갈 엔티티를 찾을 수 없음"));
//    }
//
//    @Test
//    @DisplayName("관계 파싱 성공 테스트 (N:1 관계)")
//    void parseRelationship_Success() throws ParseException {
//        // given: 관계에 참여할 엔티티들 선행 등록
//        repository.save(new ParsedEntityDTO.Builder().name("Member").lineNum(1).build());
//        repository.save(new ParsedEntityDTO.Builder().name("Team").lineNum(2).build());
//
//        String input = "Relation Join [Member Many PARTIAL] -> [Team One TOTAL]";
//        SimpleLexer lexer = new SimpleLexer(input);
//        lexer.next(); // "Relation" 키워드 소모
//        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, 3);
//
//        // when
//        ParsedDTO result = parser.parse();
//
//        // then
//        assertTrue(result instanceof ParsedRelationshipDTO);
//        ParsedRelationshipDTO rel = (ParsedRelationshipDTO) result;
//        assertEquals("Join", rel.getName());
//
//        // 참여자 검증 (dominant: Member)
//        ParsedParticipantDTO memberPart = rel.getDominants().get(0);
//        assertEquals(Cardinality.MANY, memberPart.getCardi());
//        assertEquals(Participation.PARTIAL, memberPart.getParticipation());
//
//        // 참여자 검증 (subordinate: Team)
//        assertEquals(Cardinality.ONE, rel.getSubordinate().getCardi());
//        assertEquals(Participation.TOTAL, rel.getSubordinate().getParticipation());
//    }
//
//    @Test
//    @DisplayName("에러 테스트: 존재하지 않는 데이터 타입 입력")
//    void parseAttribute_Fail_InvalidType() throws ParseException {
//        // given
//        repository.save(new ParsedEntityDTO.Builder().name("User").lineNum(1).build());
//        String input = "name UNKNOWN_TYPE";
//        SimpleLexer lexer = new SimpleLexer(input);
//        SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, 2);
//
//        // when & then
//        ParseException exception = assertThrows(ParseException.class, parser::parse);
//        assertTrue(exception.getMessage().contains("잘못된 데이터 타입"));
//    }
//}