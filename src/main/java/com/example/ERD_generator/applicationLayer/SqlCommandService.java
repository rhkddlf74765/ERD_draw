package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.application.dto.responseDTO.SqlResponse;
import com.example.ERD_generator.diagram.application.service.RelationalDiagramService;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SqlCommandService {

    private final SchemaTableRepository schemaTableRepository;
    private final WorkSpaceRepository workSpaceRepository;
    private final RelationalDiagramService relationalDiagramService;
    private final WorkSpaceLineQueryService workSpaceLineQueryService;

    @Transactional(readOnly = true)
    public SqlResponse getSql(Long workspaceId) {
//        List<SchemaTable> tables = schemaTableRepository.findAllByWorkspaceId(workspaceId).stream()
//                .sorted(Comparator.comparing(SchemaTable::getTableName))
//                .toList();
//
//        if (tables.isEmpty()) {
//            throw new IllegalArgumentException("relational model not found");
//        }
//
//        initializeTablesForSql(tables);
//        SqlDialectType sqlDialectType = workSpaceRepository.findById(workspaceId)
//                .map(workSpace -> workSpace.getSqlDialect() == null ? SqlDialectType.MYSQL : workSpace.getSqlDialect())
//                .orElse(SqlDialectType.MYSQL);
//        String sqlContent = buildSqlContent(tables, sqlDialectType);
//        DiagramData relationalDiagram = relationalDiagramService.readStoredDiagram(workspaceId);
//
//        return DiagramCommandResponse.sql(
//                "sql generated",
//                relationalDiagram,
//                sqlContent,
//                LineCommandSync.full(
//                        workSpaceLineQueryService.getLineStates(workspaceId),
//                        workSpaceLineQueryService.getLineMappings(workspaceId)
//                )
//        );
        return null;
    }


}
