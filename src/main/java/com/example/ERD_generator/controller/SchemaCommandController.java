package com.example.ERD_generator.controller;

import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.UserRequestDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.DisplayMode;
import com.example.ERD_generator.application.dto.requestDTO.classifier.ExecutionPolicy;
import com.example.ERD_generator.parser.ParserExecutor;
import com.example.ERD_generator.parser.SimpleLexer;
import com.example.ERD_generator.parser.erdParser.QueryRepository;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import org.springframework.web.bind.annotation.*;

import java.text.ParseException;

//@RestController
//@RequestMapping("/api/users/{userId}")
//public class SchemaCommandController {
//
//    private ParserExecutor parserExecutor;
//    private SchemaManager schemaManager;
//    // for test. it will be deleted later
//    private QueryRepository queryRepository;
//
//    public SchemaCommandController(ParserExecutor parserExecutor, SchemaManager schemaManager, QueryRepository queryRepository) {
//        this.parserExecutor = parserExecutor;
//        this.schemaManager = schemaManager;
//        this.queryRepository = queryRepository;
//    }
//
//    /*
//        없으면 추가, 있으면 업데이트를 PUT으로 동일하게 처리
//     */
//    @PostMapping("/lines/{lineNumber}")
//    public void saveLine(
//            @PathVariable String userId,
//            @PathVariable int lineNumber,
//            @RequestBody UserRequestDTO request) throws ParseException {
//        if (userId == null || userId.isBlank()){
//            throw new IllegalArgumentException("userId is blank");
//        }
//
//        if (request.getContent() == null || request.getContent().isBlank()){
//            throw new IllegalArgumentException("content is blank");
//        }
//
//        parserExecutor.setParser(new SingleLineParser(queryRepository, new SimpleLexer()));
//        ParsedDTO parsedDTO = parserExecutor.execute(request.getContent(), lineNumber);
//        schemaManager.handleSchemaCreation(parsedDTO, lineNumber);
//    }
//
//    @PatchMapping("/lines/{lineNumber}")
//    public void updateLine(
//            @PathVariable String userId,
//            @PathVariable int lineNumber,
//            @RequestBody UserRequestDTO request
//    ) throws ParseException {
//        if (userId == null || userId.isBlank()){
//            throw new IllegalArgumentException("userId is blank");
//        }
//
//        if (request.getContent() == null || request.getContent().isBlank()){
//            throw new IllegalArgumentException("content is blank");
//        }
//
//        parserExecutor.setParser(new SingleLineParser(new QueryRepository(), new SimpleLexer()));
//        ParsedDTO parsedDTO = parserExecutor.execute(request.getContent(), lineNumber);
//        schemaManager.handleSchemaUpdate(parsedDTO, lineNumber);
//    }
//
//
//    @DeleteMapping("/lines/{lineNumber}")
//    public void deleteLine(
//            @PathVariable String userId,
//            @PathVariable int lineNumber,
//            @RequestParam DisplayMode displayMode,
//            @RequestParam ExecutionPolicy executionPolicy)
//    {
//        if (userId == null || userId.isBlank()){
//            throw new IllegalArgumentException("userId is blank");
//        }
//
//        schemaManager.handleSchemaDeletion(lineNumber);
//
//    }
//
////    @PostMapping("/draw")
////    public ResponseEntity<Response> drawAll(@PathVariable String userId, @RequestBody DrawDto dto) {
////        // 전체 렌더링 로직
////        return ResponseEntity.ok(result);
////    }
//
//}
