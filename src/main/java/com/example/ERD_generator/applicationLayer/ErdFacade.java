package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.ErdEngine;
import com.example.ERD_generator.ERDEngine.command.DeleteSchemaCommand;
import com.example.ERD_generator.ERDEngine.command.SchemaCommandFactory;
import com.example.ERD_generator.ERDEngine.result.SchemaCreateResult;
import com.example.ERD_generator.ERDEngine.result.SchemaDeleteResult;
import com.example.ERD_generator.ERDEngine.result.SchemaUpdateResult;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.parser.ParserRequest;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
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
    private final WorkSpaceLineQueryService workSpaceLineQueryService;

    SchemaCreateResult add(UpsertLineRequest request, WorkSpaceLine line) throws ParseException {
        ParsedDTO parsedDTO = parse(request);
        return erdEngine.create(SchemaCommandFactory.create(parsedDTO, resolveOwnerElementId(parsedDTO, line)));
    }

    SchemaUpdateResult update(UpsertLineRequest request, WorkSpaceLine line) throws ParseException {
        if (line.getSchemaElement() == null) {
            throw new IllegalArgumentException("line does not reference a schema element: " + line.getLineId());
        }

        ParsedDTO parsedDTO = parse(request);
        return erdEngine.update(SchemaCommandFactory.update(
                line.getSchemaElement().getId(),
                parsedDTO,
                resolveOwnerElementId(parsedDTO, line)
        ));
    }

    SchemaElement getEntry(Long elementId) {
        return erdEngine.getEntry(elementId);
    }

    Set<Long> collectAffectedElementIds(Long rootElementId) {
        return erdEngine.collectAffectedElementIds(rootElementId);
    }

    SchemaDeleteResult deleteByElementId(Long elementId) {
        return erdEngine.delete(new DeleteSchemaCommand(elementId));
    }

    private ParsedDTO parse(UpsertLineRequest request) throws ParseException {
        return parser.parse(new ParserRequest(request.content(), request.lineNumber()));
    }

    private Long resolveOwnerElementId(ParsedDTO parsedDTO, WorkSpaceLine line) {
        if (parsedDTO.getEntryType() != EntryType.ATTRIBUTE) {
            return null;
        }

        WorkSpaceLine ownerLine = workSpaceLineQueryService.findParentCandidateBefore(line);
        if (ownerLine.getSchemaElement() == null) {
            throw new IllegalArgumentException("Attribute owner line does not reference a schema element");
        }

        return ownerLine.getSchemaElement().getId();
    }
}
