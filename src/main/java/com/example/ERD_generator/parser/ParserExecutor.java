package com.example.ERD_generator.parser;

import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import org.springframework.stereotype.Component;

import java.text.ParseException;

@Component
public class ParserExecutor {
    private Parser parser;

    public ParserExecutor() {}

    public ParserExecutor(Parser parser) {
        this.parser = parser;
    }

    public ParsedDTO execute(String input, int lineNum) throws ParseException {
        ParsedDTO parsedDTO = parser.parse(input, lineNum);
        return parsedDTO;
    }

    public void setParser(Parser parser) {
        this.parser = parser;
    }
}
