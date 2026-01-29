package com.example.ERD_generator.parser;

import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;

import java.text.ParseException;

public interface Parser {
    ParsedDTO parse(String input, int lineNum) throws ParseException;
}
