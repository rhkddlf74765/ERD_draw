package com.example.ERD_generator.parser;

import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedEntityDTO;
import com.example.ERD_generator.applicationLayer.QueryLineResolver;

import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.security.SecurityUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.text.ParseException;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class SingleLineParserTest {

    private SingleLineParser parser;
    private QueryLineResolver  resolver;
    private Lexer lexer;

    @BeforeEach
    void setUp() {
        lexer = new SimpleLexer(); // 실제 로직 흐름을 보기 위해 실제 객체 사용
        parser = new SingleLineParser(lexer);
    }

    @Test
    @DisplayName("엔티티 파싱, 저장")
    void parseEntityTest() throws ParseException {
        String input = "Entity User";
        // when
        ParsedDTO result = parser.parse(input, 1);

        // then
        assertTrue(result instanceof ParsedEntityDTO);
        assertEquals("User", ((ParsedEntityDTO) result).getName());
    }

    @Test
    @DisplayName("속성 선언 시 부모 엔티티를 찾지 못하면 예외가 발생한다")
    void parseAttributeWithoutParentTest() {
        // given
        String input = "id INT PK";

        // when & then
        assertThrows(ParseException.class, () -> parser.parse(input, 1));
    }
}
