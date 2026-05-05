package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.ErdEngine;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.application.Transformer.erd2rel.EtoRTransformer;
import com.example.ERD_generator.application.Transformer.rel2Sql.RtoSTransformer;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectFactory;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerationContext;
import com.example.ERD_generator.application.dto.requestDTO.LineCommandRequest;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.diagram.DiagramData;
import com.example.ERD_generator.relationalModel.service.RelationalCleanupService;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.user.WorkSpaceRepository;
import com.example.ERD_generator.user.WorkSpaceLine;
import com.example.ERD_generator.user.WorkSpaceLineService;
import com.example.ERD_generator.visualizer.ErdDiagramService;
import com.example.ERD_generator.visualizer.RelationalDiagramService;
import java.text.ParseException;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SchemaCommandService {

    private final SingleLineParser singleLineParser;
    private final ErdEngine erdEngine;
    private final ErdDiagramService erdDiagramService;
    private final RelationalDiagramService relationalDiagramService;
    private final WorkSpaceLineService workSpaceLineService;
    private final RelationshipRepository relationshipRepository;
    private final SchemaElementRepository schemaElementRepository;
    private final SchemaTableRepository schemaTableRepository;
    private final EtoRTransformer etoRTransformer;
    private final RelationalCleanupService relationalCleanupService;
    private final RtoSTransformer rtoSTransformer;
    private final SqlDialectFactory sqlDialectFactory;
    private final WorkSpaceRepository workSpaceRepository;

    @Transactional
    public DiagramCommandResponse createLine(Long workspaceId, LineCommandRequest request) throws ParseException {
        int lineNumber = requireLineNumber(request.lineNumber());
        String content = trim(request.content());

        // 전달받은 line number에 해당하는 데이터가 존재하는지 확인
        WorkSpaceLine existingLine = workSpaceLineService.findLine(workspaceId, lineNumber)
                .orElseThrow(() -> new IllegalArgumentException("line not found: " + lineNumber));

        /**
         * 전달받은 line number에 데이터가 존재하고 content가 동일하다면
         * 빈 라인을 생성하여 응답한다.
         */
        if (content.equals(trim(existingLine.getContent()))) {
            workSpaceLineService.insertEmptySlot(workspaceId, lineNumber + 1);
            return buildResponse("line slot inserted", workspaceId, List.of());
        }

        content = requireContent(content);
        ParsedDTO parsedDTO = parse(content, lineNumber);
        SchemaElement element;

        /**
         * 라인이 존재하지 않거나 내용물이 비어있다면 객체를 추가해준다.
         */
        boolean isBlankLine = existingLine.getSchemaElement() == null || existingLine.getElementType() == EntryType.EMPTY_SLOT;
        if (isBlankLine) {
            workSpaceLineService.saveLineContent(workspaceId, lineNumber, content, 0);
            element = erdEngine.add(parsedDTO);
            workSpaceLineService.insertEmptySlot(workspaceId, lineNumber + 1);
        } else {
            element = erdEngine.update(parsedDTO, lineNumber);
            workSpaceLineService.saveLineContent(workspaceId, lineNumber, content, existingLine.getIndent());
        }

        workSpaceLineService.attachSchemaElement(workspaceId, lineNumber, element, parsedDTO.getEntryType());
        return buildResponse(isBlankLine ? "line created and next line is inserted" : "line updated", workspaceId, List.of());
    }

    @Transactional
    public DiagramCommandResponse deleteLine(Long workspaceId, int lineNumber) {
        List<Integer> removedLineNumbers = deleteLineInternal(workspaceId, lineNumber);
        return buildResponse("line deleted", workspaceId, removedLineNumbers);
    }

    @Transactional
    public DiagramCommandResponse drawRelationalModel(Long workspaceId) {
        relationalCleanupService.clearWorkspaceRelationalModel(workspaceId);

        List<SchemaElement> rootElements = schemaElementRepository.findAllByWorkspaceId(workspaceId).stream()
                .filter(schemaElement -> schemaElement instanceof EntityType || schemaElement instanceof RelationshipType)
                .sorted(Comparator.comparingInt(schemaElement -> schemaElement instanceof EntityType ? 0 : 1))
                .toList();

        for (SchemaElement rootElement : rootElements) {
            etoRTransformer.transform(rootElement);
        }

        List<SchemaTable> tables = schemaTableRepository.findAllByWorkspaceId(workspaceId);
        DiagramData relationalDiagram = relationalDiagramService.buildAndStore(workspaceId, tables);

        return new DiagramCommandResponse(
                "relational model drawn",
                null,
                relationalDiagram,
                null,
                List.of(),
                List.of(),
                workSpaceLineService.getLineStates(workspaceId),
                workSpaceLineService.getSnapshots(workspaceId),
                List.of()
        );
    }

    @Transactional(readOnly = true)
    public DiagramCommandResponse getSql(Long workspaceId) {
        List<SchemaTable> tables = schemaTableRepository.findAllByWorkspaceId(workspaceId).stream()
                .sorted(Comparator.comparing(SchemaTable::getTableName))
                .toList();

        if (tables.isEmpty()) {
            throw new IllegalArgumentException("relational model not found");
        }

        initializeTablesForSql(tables);
        SqlDialectType sqlDialectType = workSpaceRepository.findById(workspaceId)
                .map(workSpace -> workSpace.getSqlDialect() == null ? SqlDialectType.MYSQL : workSpace.getSqlDialect())
                .orElse(SqlDialectType.MYSQL);
        String sqlContent = buildSqlContent(tables, sqlDialectType);
        DiagramData relationalDiagram = relationalDiagramService.readStoredDiagram(workspaceId);

        return new DiagramCommandResponse(
                "sql generated",
                null,
                relationalDiagram,
                sqlContent,
                List.of(),
                List.of(),
                workSpaceLineService.getLineStates(workspaceId),
                workSpaceLineService.getSnapshots(workspaceId),
                List.of()
        );
    }

    private List<Integer> deleteLineInternal(Long workspaceId, int lineNumber) {
        WorkSpaceLine line = workSpaceLineService.findLine(workspaceId, lineNumber)
                .orElseThrow(() -> new IllegalArgumentException("line not found: " + lineNumber));

        Set<Integer> removedLineNumbers = new HashSet<>();
        removedLineNumbers.add(lineNumber);

        if (line.getSchemaElement() != null && line.getElementType() != EntryType.EMPTY_SLOT) {
            Long rootElementId = line.getSchemaElement().getId();
            Set<Long> affectedElementIds = collectAffectedElementIds(line.getSchemaElement());
            List<Integer> affectedLineNumbers = workSpaceLineService.findLineNumbersByElementIds(workspaceId, affectedElementIds);
            workSpaceLineService.clearBindingsForLineNumbers(workspaceId, affectedLineNumbers);
            erdEngine.deleteByElementId(rootElementId);
            workSpaceLineService.deleteLinesAndShift(workspaceId, affectedLineNumbers);
            removedLineNumbers.addAll(affectedLineNumbers);
        } else {
            workSpaceLineService.deleteLineAndShift(workspaceId, lineNumber);
        }

        return removedLineNumbers.stream().sorted().toList();
    }

    private Set<Long> collectAffectedElementIds(SchemaElement schemaElement) {
        Set<Long> affectedIds = new HashSet<>();
        collectAffectedElementIds(schemaElement, affectedIds);
        return affectedIds;
    }

    private void collectAffectedElementIds(SchemaElement schemaElement, Set<Long> affectedIds) {
        if (schemaElement == null || schemaElement.getId() == null || !affectedIds.add(schemaElement.getId())) {
            return;
        }

        if (schemaElement instanceof EntityType entityType) {
            entityType.getAttributes().forEach(attribute -> collectAffectedElementIds(attribute, affectedIds));
            relationshipRepository.findAllByEntityId(entityType.getId())
                    .forEach(relationship -> collectAffectedElementIds(relationship, affectedIds));
            return;
        }

        if (schemaElement instanceof RelationshipType relationshipType) {
            relationshipType.getAttributes().forEach(attribute -> collectAffectedElementIds(attribute, affectedIds));
            return;
        }

        if (schemaElement instanceof Attribute attribute) {
            attribute.getChildAttributes().forEach(child -> collectAffectedElementIds(child, affectedIds));
        }
    }

    private ParsedDTO parse(String content, int lineNumber) throws ParseException {
        return singleLineParser.parse(content.trim(), lineNumber);
    }

    /**
     * 전달받은 content에 대해서 검사
     * @param content
     * @return
     */
    private String requireContent(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("content is blank");
        }
        return content.trim();
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private DiagramCommandResponse buildResponse(String message, Long workspaceId, List<Integer> removedLineNumbers) {
        DiagramData diagramData = erdDiagramService.buildAndStore(workspaceId);
        return new DiagramCommandResponse(
                message,
                diagramData,
                null,
                null,
                List.of(),
                List.of(),
                workSpaceLineService.getLineStates(workspaceId),
                workSpaceLineService.getSnapshots(workspaceId),
                removedLineNumbers
        );
    }

    private String buildSqlContent(List<SchemaTable> tables, SqlDialectType sqlDialectType) {
        return tables.stream()
                .map(table -> rtoSTransformer.transformToSql(
                        new SqlGenerationContext(table, sqlDialectFactory.get(sqlDialectType))
                ))
                .collect(java.util.stream.Collectors.joining(System.lineSeparator() + System.lineSeparator()));
    }

    private void initializeTablesForSql(List<SchemaTable> tables) {
        for (SchemaTable table : tables) {
            Hibernate.initialize(table.getColumns());
            table.getColumns().forEach(column -> Hibernate.initialize(column.getConstraints()));

            Hibernate.initialize(table.getPrimaryKeyGroup());
            if (table.getPrimaryKeyGroup() != null) {
                Hibernate.initialize(table.getPrimaryKeyGroup().getMembers());
                table.getPrimaryKeyGroup().getMembers().forEach(member -> Hibernate.initialize(member.getColumn()));
            }

            Hibernate.initialize(table.getCompositeColumnGroups());
            table.getCompositeColumnGroups().forEach(group -> {
                Hibernate.initialize(group.getMembers());
                group.getMembers().forEach(member -> Hibernate.initialize(member.getColumn()));
            });

            Hibernate.initialize(table.getForeignKeyColumnGroups());
            table.getForeignKeyColumnGroups().forEach(group -> {
                Hibernate.initialize(group.getReferencedTable());
                Hibernate.initialize(group.getMembers());
                group.getMembers().forEach(member -> {
                    Hibernate.initialize(member.getLocalColumn());
                    Hibernate.initialize(member.getReferencedColumn());
                });
            });
        }
    }

    /**
     * 전달받은 line number에 대해서 검사
     * @param lineNumber
     * @return
     */
    private int requireLineNumber(Integer lineNumber) {
        if (lineNumber == null || lineNumber < 0) {
            throw new IllegalArgumentException("line number is invalid");
        }
        return lineNumber;
    }
}
