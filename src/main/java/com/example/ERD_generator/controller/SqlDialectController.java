package com.example.ERD_generator.controller;

import com.example.ERD_generator.sql.domain.dialect.SqlDialectGeneratorResolver;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sql/dialects")
@RequiredArgsConstructor
public class SqlDialectController {

    private final SqlDialectGeneratorResolver sqlDialectGeneratorResolver;

    /**
     * 사용자가 고를 수 있는 SQL 방언 목록을 돌려준다.
     * 생성기가 구현된 방언만 담으며, 화면은 이 목록에서만 고른다(방언 목록의 기준은 백엔드 하나).
     *
     * @return 지원하는 방언 이름
     */
    @GetMapping
    public ResponseEntity<List<String>> supportedDialects() {
        return ResponseEntity.ok(
                sqlDialectGeneratorResolver.supportedDialects().stream()
                        .map(Enum::name)
                        .toList()
        );
    }
}
