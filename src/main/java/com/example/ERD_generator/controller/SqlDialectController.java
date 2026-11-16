package com.example.ERD_generator.controller;

import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sql/dialects")
public class SqlDialectController {

    @GetMapping
    public ResponseEntity<List<String>> supportedDialects() {
        return ResponseEntity.ok(
                Arrays.stream(SqlDialect.values())
                        .map(Enum::name)
                        .toList()
        );
    }
}
