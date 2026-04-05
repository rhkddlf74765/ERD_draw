package com.example.ERD_generator;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.ErdEngine;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.application.Transformer.erd2rel.EtoRTransformer;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingResult;
import com.example.ERD_generator.application.Transformer.rel2Sql.RtoSTransformer;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.MysqlDialect;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialect;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerationContext;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlScript;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.parser.SimpleLexer;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.security.SecurityUtil;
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
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertNotNull;

@SpringBootTest
@Transactional
public class DslToSqlIntegrationTest extends AbstractintegrationTest{

    @Autowired private SingleLineParser parser;
    @Autowired private ErdEngine erdEngine;
    @Autowired private EtoRTransformer etoRTransformer;
    @Autowired private SchemaElementRepository schemaElementRepository;
    private SqlDialect sqlDialect = new MysqlDialect();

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
    void fullPipelineTest() throws ParseException {
        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);
        // 1. 사용자 시나리오 입력 (Entity -> Attribute -> Relation)
        String[] inputs = {
                "Entity User",
                "id INT PK",
                "name VARCHAR NOT NULL",
                "Entity Post",
                "post_id INT PK",
                "title VARCHAR",
                "Relation Write [User ONE TOTAL] -- [Post MANY PARTIAL]"
        };

        // 2. 파싱 및 ER Engine 객체 생성
        List<SchemaElement> createdElements = new ArrayList<>();
        for (int i = 0; i < inputs.length; i++) {
            ParsedDTO dto = parser.parse(inputs[i], i + 1);
            SchemaElement element = erdEngine.add(dto);
            if (!(element instanceof Attribute))
                createdElements.add(element);
        }


        // 3. ERD -> Relational Model 변환
        // EtoRTransformer는 개별 SchemaElement를 받아 처리함
        List<RelationalMappingResult> mappingResults = new ArrayList<>();
        for (SchemaElement element : createdElements) {
            System.out.println(element);
            mappingResults.add(etoRTransformer.transform(element));
        }

        // 4. Relational Model -> SQL 변환 (RtoSTransformer)
        RtoSTransformer sqlTransformer = new RtoSTransformer();

        // 예시: User 테이블에 대한 SQL 생성 검증 (Context 구성 로직 필요)
        // 실제 구현에서는 mappingResults 내부의 SchemaTable들을 수집하여 처리합니다.
        for (RelationalMappingResult result : mappingResults) {
            for (SchemaTable table : result.getCreatedTables()) {
                 // result로부터 Table 정보를 추출하여 SqlGenerationContext 생성 (가상 코드)
                 SqlGenerationContext context = new SqlGenerationContext(table, sqlDialect);
                 SqlScript script = sqlTransformer.transform(context);

//                 assertNotNull(script.getRawSql());
//                 System.out.println(script.getRawSql());
                System.out.println(script.assemble(sqlDialect));
            }
        }
    }
}
