package com.example.ERD_generator;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.ErdEngine;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.application.Transformer.erd2rel.EtoRTransformer;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingResult;
import com.example.ERD_generator.application.Transformer.rel2Sql.RtoSTransformer;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.*;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.parser.SimpleLexer;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertNotNull;

@SpringBootTest
@Transactional
class DslToSqlIntegrationTest extends AbstractintegrationTest {

    @Autowired
    private SingleLineParser parser;

    @Autowired
    private ErdEngine erdEngine;

    @Autowired
    private EtoRTransformer etoRTransformer;

    @Autowired
    private RtoSTransformer rtoSTransformer;

    @Autowired
    private SqlDialectFactory sqlDialectFactory;

    @Autowired
    private SchemaElementRepository schemaElementRepository;

    @Autowired
    private EntityManager em;

    private MockedStatic<SecurityUtil> mockedSecurityUtil;
    private final Long mockedUserId = 100L;

    @BeforeEach
    void setUp() {
        mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtil.close();
    }

    @Test
    @DisplayName("사용자 입력 -> ERD -> Relational -> SQL 전체 파이프라인 통합 테스트")
    void fullPipelineTest() throws ParseException {
        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);

        String[] inputs = {
                "Entity User",
                "id INT PK",
                "name VARCHAR NOT NULL",
                "Entity Post",
                "post_id INT PK",
                "title VARCHAR",
                "Relation Write [User ONE TOTAL] -- [Post MANY PARTIAL]"
        };

        List<SchemaElement> createdElements = new ArrayList<>();
        for (int i = 0; i < inputs.length; i++) {
            ParsedDTO dto = parser.parse(inputs[i], i + 1);
            SchemaElement element = erdEngine.add(dto);
            if (!(element instanceof Attribute)) {
                createdElements.add(element);
            }
        }

        List<RelationalMappingResult> mappingResults = new ArrayList<>();
        for (SchemaElement element : createdElements) {
            mappingResults.add(etoRTransformer.transform(element));
        }

        em.flush();
        em.clear();

        Map<String, SchemaTable> tablesByName = new LinkedHashMap<>();
        for (RelationalMappingResult result : mappingResults) {
            for (SchemaTable table : result.getCreatedTables()) {
                tablesByName.put(table.getTableName(), table);
            }
        }

        assertThat(tablesByName).containsKeys("User", "Post");

        SqlDialect dialect = sqlDialectFactory.get(SqlDialectType.MYSQL);

        String userSql = rtoSTransformer.transformToSql(
                new SqlGenerationContext(tablesByName.get("User"), dialect)
        );
        String postSql = rtoSTransformer.transformToSql(
                new SqlGenerationContext(tablesByName.get("Post"), dialect)
        );

        assertThat(userSql)
                .contains("CREATE TABLE `User`")
                .contains("`id` INT")
                .contains("`name` VARCHAR(255) NOT NULL")
                .contains("CONSTRAINT `PK_User` PRIMARY KEY (`id`)");

        assertThat(postSql)
                .contains("CREATE TABLE `Post`")
                .contains("`post_id` INT")
                .contains("`title` VARCHAR(255)")
                .contains("`User.id` INT")
                .contains("CONSTRAINT `PK_Post` PRIMARY KEY (`post_id`)")
                .contains("ALTER TABLE `Post` ADD CONSTRAINT `FK_Post_User`")
                .contains("FOREIGN KEY (`User.id`) REFERENCES `User` (`id`)");
    }
}