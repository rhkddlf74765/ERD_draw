package com.example.ERD_generator;

import com.example.ERD_generator.Command.CommandService;
import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Repository.SchemaElementRepository;
import com.example.ERD_generator.application.dto.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.classifier.Action;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.example.ERD_generator.parser.Parser;
import com.example.ERD_generator.relationalModel.RelationalRepository;

import java.util.List;
import java.util.UUID;

@SpringBootTest
class ERDToRelationalIntegrationTest {

    @Autowired private Parser parser;
    @Autowired private CommandService schemaService;
    @Autowired private SchemaManager schemaManager;
    @Autowired private RelationalRepository relationalRepository;
    @Autowired private SchemaElementRepository erdRepository; // 상태 확인용

    @Test
    @DisplayName("ERD 생성부터 관계형 모델 변환까지 통합 테스트")
    void testFullFlow() {
        // 1. 하드코딩된 사용자 입력 쿼리 리스트 (예시 30개 중 일부)
        List<String> userQueries = List.of(
                "CREATE ENTITY User",
                "ADD ATTRIBUTE name TO User TYPE STRING",
                "CREATE ENTITY Post",
                "ADD ATTRIBUTE title TO Post TYPE STRING",
                "CREATE RELATIONSHIP Written BY User AND Post M:N"
                // ... 총 30개의 쿼리가 들어온다고 가정
        );

        System.out.println("=== 통합 테스트 시작 ===");

        for (String query : userQueries) {
            // Step 1: Parser 실행
            ParsedDTO parsed = parser.parse(query);

            // Step 2: SchemaService 실행 및 생성된 객체 ID 확보
            // (Service에서 처리 후 생성된 Element를 반환한다고 가정)
            SchemaElement element = schemaService.execute(parsed);

            // Step 3 & 4: SchemaManager를 통해 DTO 변환(AttributeTransfer 적용) 및 Transformer 실행
            // Manager 내부에서 Converter와 Transformer가 연쇄 호출됩니다.
            processByManager(element, parsed.getAction());
        }

        // Step 5: 최종 상태 출력 (테이블 형식)
        printFinalStatus();
    }

    private void processByManager(SchemaElement element, Action action) {
        if (element instanceof EntityType) {
            schemaManager.handleEntityStep(element.getId(), action);
        } else if (element instanceof Attribute) {
            // 실제 환경에서는 parsedDTO에서 entityId를 가져와야 합니다.
            UUID parentEntityId = findParentId(element.getId());
            schemaManager.handleAttributeStep(parentEntityId, element.getId(), action);
        } else if (element instanceof RelationshipType) {
            // Relationship 처리 로직 호출
            // schemaManager.handleRelationshipStep(element.getId(), action);
        }
    }

    private void printFinalStatus() {
        System.out.println("\n[ERD Engine State]");
        System.out.println("--------------------------------------------------");
        System.out.printf("| %-15s | %-15s | %-10s |\n", "Type", "Name", "ID");
        System.out.println("--------------------------------------------------");
        erdRepository.().forEach(e ->
                System.out.printf("| %-15s | %-15s | %-10s |\n", e.getClass().getSimpleName(), e.getName(), e.getId().toString().substring(0,8))
        );

        System.out.println("\n[Relational Model State]");
        System.out.println("--------------------------------------------------");
        System.out.printf("| %-15s | %-15s | %-10s |\n", "Table Name", "Column Name", "Type");
        System.out.println("--------------------------------------------------");
        relationalRepository.findAllTables().forEach(table -> {
            table.getColumns().forEach(col ->
                    System.out.printf("| %-15s | %-15s | %-10s |\n", table.getName(), col.getName(), col.getType())
            );
        });
        System.out.println("--------------------------------------------------");
    }
}