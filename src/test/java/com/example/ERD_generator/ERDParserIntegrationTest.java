//package com.example.ERD_generator;
//
//import application.dto.AttributeDTO;
//import application.dto.ParsedDTO.CommandDTO;
//import application.dto.EntityDTO;
//import application.dto.RelationshipDTO;
//import application.dto.classifier.Action;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.MethodOrderer;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.TestMethodOrder;
//import org.springframework.boot.test.context.SpringBootTest;
//import parser.SimpleLexer;
//import parser.erdParser.QueryRepository;
//import parser.erdParser.SingleLineParser;
//
//import java.util.List;
//
//
//@SpringBootTest
//@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
//public class ERDParserIntegrationTest {
//
//    private static final QueryRepository repository = new QueryRepository();
//
//    // 테스트용 쿼리 셋 (총 20개)
//    private final String[] queries = {
//            "id INT",                                          // 1. [에러] 엔티티 없이 속성 추가
//            "Entity User",                                     // 2. [성공] 엔티티 생성
//            "  id INT PK",                                     // 3. [성공] 속성 추가 (Indent 1)
//            "  name varchar NOT NULL",                          // 4. [성공] 속성 추가
//            "Entity User",                                     // 5. [에러] 중복 엔티티 이름
//            "Entity Post",                                     // 6. [성공] 두 번째 엔티티 생성
//            "  title varchar",                                  // 7. [성공] Post 속성 추가
//            "  time Time",                                  // 8. [성공] Post 속성 추가
//            "Relation Write [User One Total] -> [Post Many Partial]",  // 9. [성공] 관계 생성
//            "  writer_info STRING",                            // 10. [에러] 관계 선언 후 들여쓰기 속성 (Context 단절)
//            "Entity Category",                                 // 11. [성공] 세 번째 엔티티
//            "  name varchar UNIQUE",                            // 12. [성공] 속성 추가
//            "category_id INT",                                 // 13. [에러] 들여쓰기 없이 속성 추가 (Indent 0)
//            "Relation Categorize [Post Many Total] -> [Category One Total]",// 14. [성공] 관계 생성
//            "Entity Comment",                                  // 15. [성공] 네 번째 엔티티
//            "  body timestamp",                                     // 16. [성공] 속성 추가
//            "Relation Belong [Comment One Partial] -> [User One Partial]",     // 17. [성공] 관계 생성
//            "  invalid_logic",                                 // 18. [에러] 존재하지 않는 문법
//            "Entity Tag",                                      // 19. [성공] 다섯 번째 엔티티
//            "  tag_name Varchar"                                // 20. [성공] 속성 추가
//    };
//
//    // 들여쓰기 상태값 (쿼리와 매칭)
//    private final int[] indents = {0, 0, 1, 1, 0, 0, 1, 1, 0, 1, 0, 1, 0, 0, 0, 1, 0, 1, 0, 1};
//
//    @Test
//    @DisplayName("20개 시나리오 통합 파싱 테스트")
//    void fullParsingScenarioTest() {
//        System.out.println("\n========== ERD DSL 파싱 테스트 시작 ==========");
//
//        for (int i = 0; i < queries.length; i++) {
//            String query = queries[i];
//            int indent = indents[i];
//            String lineId = "test_line_" + (i + 1);
//
//            System.out.print("[" + (i + 1) + "] 입력: " + (indent > 0 ? "  " : "") + query);
//
//            try {
//                SimpleLexer lexer = new SimpleLexer(query);
//                // 기존에 구현한 들여쓰기 체크 로직 포함 파싱
//                SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, lineId);
//
//                // 실제 서비스 로직과 동일하게 indent 전달 (필요 시 파서 생성자 수정)
//                CommandDTO result = parser.parse();
//
//                repository.save(result);
//
//                System.out.println(" -> ✅ 성공 (" + result.getClass().getSimpleName() + ")");
//            } catch (Exception e) {
//                System.out.println(" -> ❌ 기대된 에러: " + e.getMessage());
//            }
//        }
//
//        printFinalRepositoryStatus();
//    }
//
//    private void printFinalRepositoryStatus() {
//        System.out.println("\n============================================");
//        System.out.println("       📦 최종 Repository 저장 상태        ");
//        System.out.println("============================================");
//
//        List<EntityDTO> entities = repository.getAll().stream()
//                                        .filter(dto -> dto instanceof EntityDTO)
//                                        .map(dto -> (EntityDTO)dto)
//                                        .toList();
//        if (entities.isEmpty()) {
//            System.out.println("저장된 엔티티가 없습니다.");
//            return;
//        }
//
//        for (EntityDTO entity : entities) {
//            System.out.println("\n[Entity: " + entity.getName() + " (ID: " + entity.getId() + ")]");
//
//            // 해당 엔티티를 부모로 가진 속성들 필터링 출력
//            repository.getAll().stream()
//                    .filter(dto -> dto instanceof AttributeDTO)
//                    .map(dto -> (AttributeDTO) dto)
//                    .filter(attr -> attr.getEntityId().equals(entity.getId()))
//                    .forEach(attr -> System.out.println("   ㄴ 🔹 Attribute: " + attr.toString()));
//        }
//
//        System.out.println("\n[Relations]");
//        repository.getAll().stream()
//                .filter(dto -> dto instanceof RelationshipDTO)
//                .forEach(rel -> System.out.println("   🔗 " + rel.toString()));
//
//        System.out.println("============================================\n");
//    }
//}