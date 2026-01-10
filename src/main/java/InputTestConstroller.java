import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class InputTestConstroller {

    @PostMapping("/save")
    public Map<String, Object> receiveData(@RequestBody Map<String, List<String>> payload) {
        List<String> data = payload.get("data");
        // 3. 사용자의 입력을 Spring 터미널에 출력
        System.out.println("================================");
        System.out.println("📩 수신된 데이터 목록:");
        if (data != null) {
            data.forEach(item -> System.out.println("- " + item));
            System.out.println("총 개수: " + data.size());
        }
        System.out.println("================================");

        // 브라우저로 응답 전송
        return Map.of(
                "status", "success",
                "message", (data != null ? data.size() : 0) + "개의 데이터를 확인했습니다."
        );
    }
}
