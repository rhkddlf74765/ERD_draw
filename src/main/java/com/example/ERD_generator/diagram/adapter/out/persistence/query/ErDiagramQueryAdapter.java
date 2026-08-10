package com.example.ERD_generator.diagram.adapter.out.persistence.query;

import com.example.ERD_generator.diagram.adapter.out.persistence.entity.DiagramPersistenceType;
import com.example.ERD_generator.diagram.adapter.out.persistence.mapper.ErDiagramPersistenceMapper;
import com.example.ERD_generator.diagram.adapter.out.persistence.store.GraphStore;
import com.example.ERD_generator.diagram.application.port.out.ErDiagramQueryPort;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class ErDiagramQueryAdapter implements ErDiagramQueryPort {

    private final ObjectMapper objectMapper;
    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final ErDiagramPersistenceMapper mapper;

    public ErDiagramQueryAdapter(
            NamedParameterJdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper,
            ErDiagramPersistenceMapper mapper
    ) {
        this.jdbcTemplate =
                Objects.requireNonNull(jdbcTemplate);

        this.objectMapper =
                Objects.requireNonNull(objectMapper);

        this.mapper =
                Objects.requireNonNull(mapper);
    }

    @Override
    public Optional<DiagramView> findByWorkspaceId(
            Long workspaceId
    ) {
        Objects.requireNonNull(workspaceId);

        String sql = """
                SELECT document::text
                FROM workspace_diagram
                WHERE workspace_id = :workspaceId
                  AND diagram_type = :diagramType
                """;

        MapSqlParameterSource params =
                new MapSqlParameterSource()
                        .addValue(
                                "workspaceId",
                                workspaceId
                        )
                        .addValue(
                                "diagramType",
                                DiagramPersistenceType.ERD.name()
                        );

        List<String> documents =
                jdbcTemplate.query(
                        sql,
                        params,
                        (rs, rowNum) ->
                                rs.getString("document")
                );

        if (documents.isEmpty()) {
            return Optional.empty();
        }

        JsonNode document =
                parseDocument(
                        documents.getFirst()
                );

        return Optional.of(
                mapper.toView(document)
        );
    }

    private JsonNode parseDocument(
            String json
    ) {
        try {
            return objectMapper.readTree(
                    json
            );
        }
        catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Failed to parse ER diagram document.",
                    e
            );
        }
    }
}
