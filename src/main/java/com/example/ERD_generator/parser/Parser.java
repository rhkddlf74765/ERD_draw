package com.example.ERD_generator.parser;

import com.example.ERD_generator.application.dto.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.classifier.Action;

import java.text.ParseException;

public interface Parser {
    ParsedDTO parse(String input, Action action, int lineNum) throws ParseException;
}
