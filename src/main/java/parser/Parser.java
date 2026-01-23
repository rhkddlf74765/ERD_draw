package parser;

import application.dto.ParsedDTO.CommandDTO;

import java.text.ParseException;

public interface Parser {
    CommandDTO parse() throws ParseException;
}
