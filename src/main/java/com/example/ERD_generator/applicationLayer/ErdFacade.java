package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.ErdEngine;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.parser.ParserRequest;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import java.text.ParseException;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ErdFacade {

    private final SingleLineParser parser;
    private final ErdEngine erdEngine;

    SchemaElement add(UpsertLineRequest request, WorkSpaceLine line) throws ParseException {
        return erdEngine.add(parse(request), line);
    }

    SchemaElement update(UpsertLineRequest request, WorkSpaceLine line) throws ParseException {
        return erdEngine.update(parse(request), line);
    }

    Set<Long> collectAffectedElementIds(Long rootElementId) {
        return erdEngine.collectAffectedElementIds(rootElementId);
    }

    void deleteByElementId(Long elementId) {
        erdEngine.deleteByElementId(elementId);
    }

    private ParsedDTO parse(UpsertLineRequest request) throws ParseException {
        return parser.parse(new ParserRequest(request.content(), request.lineNumber()));
    }
}
