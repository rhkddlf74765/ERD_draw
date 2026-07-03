package com.example.ERD_generator.parser;

public record ParserRequest(
        String input,
        int lineNum
) {
    public ParserRequest {
        validateLineNum(lineNum);
    }

    private void validateLineNum(int lineNum) {
        if (lineNum < 0)
            throw new IllegalArgumentException("Line number cannot be negative");
    }

    public boolean isBlank() {
        return input.isBlank();
    }


}
