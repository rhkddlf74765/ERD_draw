package parser;

import application.dto.ParsedDTO.CommandDTO;

import java.text.ParseException;

public interface Parser {
    public CommandDTO parse() throws ParseException;
}
