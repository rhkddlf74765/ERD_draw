package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.application.Transformer.rel2Sql.RtoSTransformer;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectFactory;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerationContext;
import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.application.dto.responseDTO.LineCommandSync;
import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
import com.example.ERD_generator.diagram.RelationalDiagramService;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SqlCommandService {

    private final SchemaTableRepository schemaTableRepository;
    private final RtoSTransformer rtoSTransformer;
    private final SqlDialectFactory sqlDialectFactory;
    private final WorkSpaceRepository workSpaceRepository;
    private final RelationalDiagramService relationalDiagramService;
    private final WorkSpaceLineQueryService workSpaceLineQueryService;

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

        return DiagramCommandResponse.sql(
                "sql generated",
                relationalDiagram,
                sqlContent,
                LineCommandSync.full(
                        workSpaceLineQueryService.getLineStates(workspaceId),
                        workSpaceLineQueryService.getLineMappings(workspaceId)
                )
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
}
