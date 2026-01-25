package com.example.ERD_generator.parser;

import com.example.ERD_generator.application.dto.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.classifier.Action;

public class ParserExecutor {
    private final Parser parser;

    public ParserExecutor(Parser parser) {
        this.parser = parser;
    }

    public void execute(String input, Action action, int lineNum){
        ParsedDTO parsedDTO = parser.parse(input, action, lineNum);
    }
}
