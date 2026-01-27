//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Test;
//import com.example.ERD_generator.parser.SimpleLexer;
//
//import java.text.ParseException;
//import java.util.Arrays;
//import java.util.List;
//
//public class SimpleLexerTest {
//
//    private List<String> input = Arrays.asList(
//            // 1. 엔티티 기본 선언
//            "Entity Student",
//
//            // 2. 단일 속성 (기본 타입)
//            "name STRING",
//
//            // 3. PK와 NOT NULL 제약 조건
//            "id INT PK NOT NULL",
//
//            // 4. UNIQUE와 DEFAULT 제약 조건
//            "nickname STRING UNIQUE DEFAULT anonymous",
//
//            // 5. 복합 제약 조건 (한 번에 여러 개 주입)
//            "email STRING PK UNIQUE NOT NULL",
//
//            // 6. 숫자가 포함된 DEFAULT 값
//            "point INT DEFAULT 1000",
//
//            // 7. Binary Relationship (1:N, 필수 참여)
//            "Relation Enroll [Student One TOTAL] -> [Course Many PARTIAL]",
//
//            // 8. Binary Relationship (1:1 관계)
//            "Relation Manage [Professor One PARTIAL] -> [Department One TOTAL]",
//
//            // 9. N-ARY Relationship (3개의 엔티티가 더하기로 연결)
//            "Relation Order [Customer One TOTAL] + [Product Many PARTIAL] -> [Store Many TOTAL]",
//
//            // 10. 복합 문법 혼합 (속성과 관계 키워드가 섞인 상황 시뮬레이션)
//            "Relation Supply [Vendor One TOTAL] + [Part Many TOTAL] -> [Project Many PARTIAL]"
//    );
//
//
//    @Test
//    @DisplayName("기본 엔티티 정의 구문 토큰화 테스트")
//    void testBasicEntityParsing() throws ParseException{
//
//        System.out.println("--------------------------------");
//        for (int i = 0; i < input.size(); i++) {
//            SimpleLexer lexer = new SimpleLexer(input.get(i));
//            System.out.println(lexer);
//            System.out.println("------------------------------");
//        }
//
//    }
//}
