package com.example.ERD_generator;

import com.example.ERD_generator.application.Transformer.RtoSTransformer;
import com.example.ERD_generator.application.dto.requestDTO.UserRequestDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.DisplayMode;
import com.example.ERD_generator.application.dto.requestDTO.classifier.ExecutionPolicy;
import com.example.ERD_generator.ERDEngine.Repository.SchemaElementRepository;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.applicationLayer.SchemaManager;
import com.example.ERD_generator.applicationLayer.SqlApplicationService;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.controller.SchemaCommandController;
import com.example.ERD_generator.parser.ParserExecutor;
import com.example.ERD_generator.parser.SimpleLexer;
import com.example.ERD_generator.parser.erdParser.QueryRepository;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.RelationalRepository;
import com.example.ERD_generator.sqlService.MysqlDialect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@SpringBootTest
class ERDToRelationalIntegrationTest {

    // 1. 스프링 컨테이너가 관리하는 싱글톤 빈들 주입
    private ParserExecutor parserExecutor;
    @Autowired private SchemaManager schemaManager;
    @Autowired private RelationalRepository relationalRepository;
    @Autowired private SchemaElementRepository erdRepository;
    private final QueryRepository queryRepository = new QueryRepository(); // Parser 생성 시 전달할 빈
    @Autowired private SqlApplicationService sqlApplicationService;
    @Autowired private SchemaCommandController controller;

    @Test
    @DisplayName("30개 사용자 쿼리 전체 파이프라인 통합 테스트")
    void testFullExecutionFlow() throws Exception {

        String filePath = "src/test/java/MyQuery2.txt";

        List<String> userQueries = Files.readAllLines(Path.of(filePath)).stream()
                        .map(String::trim)
                        .filter(line -> !line.isEmpty())
                        .filter(line -> !line.startsWith("//"))
                        .collect(Collectors.toList());

        System.out.println(">>> 통합 테스트 시퀀스 시작");

        long start = System.nanoTime();

        for (int i = 0; i < userQueries.size(); i++) {


            String query = userQueries.get(i);
            int currentLine = i;

            UserRequestDTO userRequestDTO = new UserRequestDTO(DisplayMode.DUAL_MODEL, ExecutionPolicy.IMMEDIATE, query);

            // @Autowired로 받은 repository와 수동 생성한 lexer를 조합
            SingleLineParser parser = new SingleLineParser(queryRepository, new SimpleLexer());
            parserExecutor = new ParserExecutor(parser);
            ParsedDTO parsed = null;
            try {
                parsed = parser.parse(query, currentLine);
            } catch (Exception e) {
                System.out.println("error line = " + currentLine+" and query = " + query);
            }

            controller.saveLine("11", currentLine, userRequestDTO);

        }
        long end = System.nanoTime();
        // 3. 측정 종료 및 결과 출력 (1,000,000으로 나누어 ms로 변환)
        System.out.printf("순수 로직 실행 시간: %.2f ms\n", (end - start) / 1_000_000.0);
        // [Step 5] 최종 결과 리포트 출력
        printFinalStatusReport();
//        writFinalStatusReport("src/test/java/com/example/ERD_generator/QueryOutput.txt");

        RtoSTransformer rtoSTransformer = new RtoSTransformer(new MysqlDialect());
        String result = rtoSTransformer.transform(relationalRepository);
        System.out.println(result);
    }
    /**
     * ERD Engine과 Relational Model의 최종 상태를 테이블 형식으로 출력
     */
    private void printFinalStatusReport() {
        System.out.println("\n[1. ERD Engine 도메인 상태]");
        System.out.println("------------------------------------------------------------");
        System.out.printf("| %-15s | %-15s | %-15s | %-15s |\n", "Type", "Name", "ID (Short)", "pointing");
        System.out.println("------------------------------------------------------------");
        erdRepository.getAllEntities().forEach(e ->{
                    System.out.printf("| %-15s | %-15s | %-15s |\n",
                            e.getClass().getSimpleName(), e.getName(), e.getId().toString().substring(0,8)
                    );
                    e.getAttributes().forEach(a -> {
                        System.out.printf("| %-15s | %-15s | %-15s | %-15s |\n",
                                a.getClass().getSimpleName(), a.getName(), a.getType(), erdRepository.getParentIdForAttribute(a.getId()).toString().substring(0,8)
                        );
                        a.getConstraints().forEach(c -> {
                            System.out.printf("                  | %-15s | %-15s |\n",
                                    c.getClass().getSimpleName(), c.getType()
                            );
                        });
                    });
        });
        System.out.println("\n[2. Relational Model 물리 상태 상세 보고]");
        System.out.println("==========================================================================================");
        System.out.printf("%-20s | %-36s | %-15s\n", "구성 요소", "ID (UUID)", "상세 정보");
        System.out.println("==========================================================================================");

        List<SchemaTable> list = relationalRepository.getTables();
        list.sort(Comparator.comparing(SchemaTable::getTableName));
        list.forEach(table -> {
            // 1. 테이블 출력 (최상위)
            System.out.printf("TABLE: [%s] | %-36s |\n",
                    table.getTableName(), table.getId().toString().substring(0,4));

            table.getSchemaColumns().forEach(col -> {
                // 2. 컬럼 출력 (한 번 들여쓰기)
                System.out.printf("  └── COL: %-10s | %-7s | TYPE: %-10s\n",
                        col.getName(), col.getId().toString().substring(0,4), col.getType());

                // 3. 제약조건 출력 (두 번 들여쓰기)
                col.getConstraints().forEach(c -> {
                    if (c.getType() == ConstraintType.FOREIGN_KEY) {
                        // FK인 경우 참조 테이블/컬럼 정보 추출
                        SchemaTable refSchemaTable = relationalRepository.getTable(UUID.fromString(c.getValue().get(0)));
                        SchemaColumn refSchemaColumn = refSchemaTable.getColumn(UUID.fromString(c.getValue().get(1)));

                        System.out.printf("      ├── [CONSTR] %-12s | VAL: %-15s | ➔ REF: %s.%s\n",
                                c.getType(), "FOREIGN_KEY_REF", refSchemaTable.getTableName(), refSchemaColumn.getName());
                    } else {
                        // 일반 제약조건인 경우 (값 포함)
                        String values = (c.getValue() != null && !c.getValue().isEmpty())
                                ? String.join(", ", c.getValue()) : "N/A";
                        System.out.printf("      ├── [CONSTR] %-12s | VAL: %-15s |\n",
                                c.getType(), values);
                    }
                });
            });
            System.out.println("------------------------------------------------------------------------------------------");
        });
    }

    private void writFinalStatusReport(String filePath){
        try (PrintWriter writer = new PrintWriter(new FileWriter(filePath))) {
            // [1. ERD Engine 도메인 상태]
//            writer.println("\n[1. ERD Engine 도메인 상태]");
//            writer.println("------------------------------------------------------------");
//            writer.printf("| %-15s | %-15s | %-15s | %-15s |\n", "Type", "Name", "ID (Short)", "pointing");
//            writer.println("------------------------------------------------------------");
//
//            erdRepository.getAllEntities().forEach(e -> {
//                writer.printf("| %-15s | %-15s | %-15s |\n",
//                        e.getClass().getSimpleName(), e.getName(), e.getId().toString().substring(0, 8)
//                );
//                e.getAttributes().forEach(a -> {
//                    writer.printf("| %-15s | %-15s | %-15s | %-15s |\n",
//                            a.getClass().getSimpleName(), a.getName(), a.getType(),
//                            erdRepository.getParentIdForAttribute(a.getId()).toString().substring(0, 8)
//                    );
//                    a.getConstraints().forEach(c -> {
//                        writer.printf("                  | %-15s | %-15s |\n",
//                                c.getClass().getSimpleName(), c.getType()
//                        );
//                    });
//                });
//            });

            // [2. Relational Model 물리 상태 상세 보고]
            writer.println("\n[2. Relational Model 물리 상태 상세 보고]");
            writer.println("==========================================================================================");
            writer.printf("%-20s | %-36s | %-15s\n", "구성 요소", "ID (UUID)", "상세 정보");
            writer.println("==========================================================================================");

            List<SchemaTable> list = relationalRepository.getTables();
            list.sort(Comparator.comparing(SchemaTable::getTableName));
            list.forEach(table -> {
                // 1. 테이블 출력
                writer.printf("TABLE: [%s] | %-36s |\n",
                        table.getTableName(), table.getId().toString().substring(0, 4));

                table.getSchemaColumns().forEach(col -> {
                    // 2. 컬럼 출력
                    writer.printf("  └── COL: %-10s | %-7s | TYPE: %-10s\n",
                            col.getName(), col.getId().toString().substring(0, 4), col.getType());

                    // 3. 제약조건 출력
                    col.getConstraints().forEach(c -> {
                        if (c.getType() == ConstraintType.FOREIGN_KEY) {
                            SchemaTable refSchemaTable = relationalRepository.getTable(UUID.fromString(c.getValue().get(0)));
                            SchemaColumn refSchemaColumn = refSchemaTable.getColumn(UUID.fromString(c.getValue().get(1)));

                            writer.printf("      ├── [CONSTR] %-12s | VAL: %-15s | ➔ REF: %s.%s\n",
                                    c.getType(), "FOREIGN_KEY_REF", refSchemaTable.getTableName(), refSchemaColumn.getName());
                        } else {
                            String values = (c.getValue() != null && !c.getValue().isEmpty())
                                    ? String.join(", ", c.getValue()) : "N/A";
                            writer.printf("      ├── [CONSTR] %-12s | VAL: %-15s |\n",
                                    c.getType(), values);
                        }
                    });
                });
                writer.println("------------------------------------------------------------------------------------------");
            });

            System.out.println("리포트가 성공적으로 저장되었습니다: " + filePath);

        } catch (IOException e) {
            System.err.println("파일 출력 중 오류 발생: " + e.getMessage());
        }
    }
}