package com.example.ERD_generator.controller;

import com.example.ERD_generator.applicationLayer.SqlApplicationService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sql")
public class SqlController {

    private final SqlApplicationService sqlApplicationService;

    public SqlController(SqlApplicationService sqlApplicationService) {
        this.sqlApplicationService = sqlApplicationService;
    }

//    @PostMapping("/convert")
//    public void getSql(@RequestBody SqlDialectType sqlDialectType){
//        sqlApplicationService.convertToSql(sqlDialectType);
//    }
}
