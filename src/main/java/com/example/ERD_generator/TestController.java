package com.example.ERD_generator;

import application.dto.AttributeDTO;
import application.dto.CommandDTO;
import application.dto.EntityDTO;
import application.dto.RelationshipDTO;
import application.dto.classifier.Action;
import org.springframework.web.bind.annotation.*;
import parser.SimpleLexer;
import parser.erdParser.QueryRepository;
import parser.erdParser.SingleLineParser;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class TestController {
    // 모든 테스트 상태를 유지하기 위한 공유 저장소
    private static final QueryRepository repository = new QueryRepository();
    private static int lineCounter = 0;


    @PostMapping("/test-input")
    public Map<String, Object> receiveAndParse(@RequestBody Map<String, Object> input) {
        String content = (String) input.get("content");
        int lineNum = (Integer) input.get("lineNum");

        Map<String, Object> response = new HashMap<>();
        try {
            SimpleLexer lexer = new SimpleLexer(content);
            SingleLineParser parser = new SingleLineParser(repository, lexer, Action.ADD, lineNum);
            CommandDTO result = parser.parse();

            // AttributeDTO 등도 repository에 반영되도록 로직이 구성되어 있어야 함

            response.put("message", result.getClass().getSimpleName() + " 처리됨");

            // 오른쪽 화면에 표시할 전체 저장소 데이터 가공
            List<Map<String, String>> entityList = new ArrayList<>();
            // 예시: repository에서 모든 엔티티를 가져와 toString()을 리스트로 만듦
            // 실제 repository의 findAll() 같은 메서드가 있다고 가정
            repository.getAll().forEach(e -> {
                Map<String, String> info = new HashMap<>();
                info.put("lineNum",  String.valueOf(e.getLineNum()));
                info.put("details", e.toString());
                entityList.add(info);
            });

            response.put("allEntities", entityList);
            return response;

        } catch (Exception e) {
            response.put("message", e.getMessage());
            throw new RuntimeException(e.getMessage()); // 400/500 에러 트리거
        }
    }
}
