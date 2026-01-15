//import org.springframework.web.bind.annotation.*;
//
//import java.util.List;
//import java.util.Map;
//
//@RestController
//@RequestMapping("/api/erd")
//@CrossOrigin(origins = "*") // 프론트엔드 접속 허용
//public class ERDController {
//
//    private final QueryRepository repository = new QueryRepository();
//    private int lineCounter = 1;
//
//    @PostMapping("/parse")
//    public ResponseEntity<String> parseLine(@RequestBody Map<String, String> payload) {
//        String input = payload.get("content");
//        String lineId = "line" + (lineCounter++);
//
//        try {
//            // 1. 렉서 및 파서 생성
//            SimpleLexer lexer = new SimpleLexer(input);
//            SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, lineId);
//
//            // 2. 파싱 실행
//            CommandDTO result = parser.parse();
//
//            // 3. 결과 저장 (EntityDTO 등 타입에 따라 처리)
//            if (result instanceof EntityDTO) {
//                repository.save((EntityDTO) result);
//            }
//            // AttributeDTO 등은 현재 구조상 마지막 엔티티에 붙이는 로직 등이 필요할 수 있음
//
//            return ResponseEntity.ok("성공: " + result.getClass().getSimpleName() + " 처리됨");
//        } catch (ParseException e) {
//            // 에러 메시지를 프론트엔드로 전달
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("오류: " + e.getMessage());
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("시스템 오류 발생");
//        }
//    }
//}
