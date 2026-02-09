//package com.example.ERD_generator.applicationLayer;
//
//import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
//import com.example.ERD_generator.application.dto.requestDTO.UserRequestDTO;
//import com.example.ERD_generator.application.dto.requestDTO.classifier.ExecutionPolicy;
//import com.example.ERD_generator.application.dto.responseDTO.SqlResponseDTO;
//import com.example.ERD_generator.parser.ParserExecutor;
//import com.example.ERD_generator.sqlService.SqlDialect;
//import com.example.ERD_generator.sqlService.SqlDialectFactory;
//import com.example.ERD_generator.sqlService.SqlDialectType;
//import org.springframework.stereotype.Component;
//
//import java.text.ParseException;
//
//@Component
//public class SchemaApplicationService {
//    private final SchemaManager schemaManager;
//    private final ParserExecutor parserExecutor;
//
//    public SchemaApplicationService(SchemaManager schemaManager, ParserExecutor parserExecutor) {
//        this.schemaManager = schemaManager;
//        this.parserExecutor = parserExecutor;
//    }
//
//    public void processRequest(UserRequestDTO userRequestDTO, int lineNum) {
//        if (userRequestDTO.getExecutionPolicy() == ExecutionPolicy.DEFERRED){
//            schemaManager.addToQueue(userRequestDTO.getParsedDTO());
//            return;
//        }
//
//        schemaManager.executeInternalLogic(userRequestDTO.getParsedDTO(), userRequestDTO.getAction(), userRequestDTO.getLineNumber());
////        visualizer.visualize(userRequestDTO.getDisplayMode());
//    }
//
//    public void upsertLine(ParsedDTO parsedDTO, int lineNum) {
//
//    }
//
//    public void updateLine(ParsedDTO parsedDTO, int lineNum) {
//
//    }
//
//    public void deleteLine(int lineNum){
//
//    }
//
//    private ParsedDTO parseRequestContent(UserRequestDTO userRequestDTO, int lineNum) throws ParseException {
//        return parserExecutor.execute(userRequestDTO.getContent(), lineNum);
//    }
//
//}
