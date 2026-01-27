package com.example.ERD_generator;

import com.example.ERD_generator.ERDEngine.Repository.SchemaElementRepository;
import com.example.ERD_generator.application.dto.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.UserRequestDTO;
import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.application.dto.classifier.DisplayMode;
import com.example.ERD_generator.application.dto.classifier.ExecutionPolicy;
import com.example.ERD_generator.applicationLayer.QueryLineResolver;
import com.example.ERD_generator.applicationLayer.SchemaApplicationService;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.controller.TestController;
import com.example.ERD_generator.parser.Lexer;
import com.example.ERD_generator.parser.Parser;
import com.example.ERD_generator.parser.ParserExecutor;
import com.example.ERD_generator.parser.SimpleLexer;
import com.example.ERD_generator.parser.erdParser.QueryRepository;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.relationalModel.Column;
import com.example.ERD_generator.relationalModel.RelationalRepository;
import com.example.ERD_generator.relationalModel.Table;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;

import org.springframework.stereotype.Component;

import java.text.ParseException;
import java.util.*;

@Component
public class InteractiveERDTest implements CommandLineRunner {

    @Autowired private SchemaApplicationService schemaApplicationService;
    private ParserExecutor parserExecutor = new ParserExecutor();
    @Autowired private SchemaElementRepository schemaElementRepository;
    @Autowired private TestController testController;
    @Autowired private RelationalRepository relationalRepository;
    private final QueryRepository queryRepository = new QueryRepository();
    @Autowired private QueryLineResolver queryLineResolver;

    @Override
    public void run(String... args) {
        List<String> hardCodedQueries = List.of(
                "Entity User",
                "id BIGINT PK",
                "username VARCHAR UNIQUE NOT NULL",
                "created_at TIMESTAMP",

                "Entity Profile",
                "bio VARCHAR",
                "nickname VARCHAR",

                "Entity Post",
                "post_id BIGINT",
                "title VARCHAR NOT NULL",
                "content VARCHAR",

                "Entity Account",
                "account_id BIGINT",
                "email VARCHAR UNIQUE",
                "password VARCHAR NOT NULL",

                "Entity Setting",
                "setting_id BIGINT",
                "is_active BOOLEAN DEFAULT true",

                "Entity Log",
                "log_id BIGINT PK",
                "created_at TIMESTAMP NOT NULL",

                "Entity Event",
                "event_id BIGINT PK",
                "event_date DATE NOT NULL"
        );

        preparation(hardCodedQueries);

        Scanner scanner = new Scanner(System.in);
        System.out.println("\n====================================================");
        System.out.println("   ERD Generator 대화형 테스트 모드 가동");
        System.out.println("   (종료하려면 'exit' 또는 'quit'을 입력하세요)");
        System.out.println("====================================================\n");

        while (true) {
            int currentLineNum = queryLineResolver.size();
            System.out.print(currentLineNum + " > ");
            String input = scanner.nextLine(); // trim()을 제거하여 원본 유지

            if (input.equalsIgnoreCase("exit")) break;
            if (input.isBlank()) continue;

            String s = input.trim();

            int idx = s.indexOf(' ');

            int n = Integer.parseInt(s.substring(0, idx)); // 1
            input = s.substring(idx + 1);            // "Entity A"

            Action action = Action.ADD;

            int toRemovedLine = 0;
            if (n == 2) {
                toRemovedLine = Integer.parseInt(s.substring(idx + 1));
                action = Action.DELETE;
            }
            // 1️⃣ Lexer에게 명확한 끝을 알리기 위해 공백이나 개행 문자를 보정할 수 있습니다.
            // 현재 SimpleLexer는 내부적으로 EOF 토큰을 생성하므로,
            // 입력 문자열 뒤에 공백 하나를 추가하는 것이 토큰 분리에 안전합니다.
            String sanitizedInput = input + " ";


            try {
                List<UUID> list = queryLineResolver.getLineToIdMap();
                for (int i = 0; i < queryLineResolver.size(); i++){
                    System.out.print(i + ": "+schemaElementRepository.getById(list.get(i)).getName()+", ");
                }
                UserRequestDTO dto;
                if (action == Action.DELETE){
                    dto = new UserRequestDTO(null, DisplayMode.DUAL_MODEL, ExecutionPolicy.IMMEDIATE, action, toRemovedLine);
                }
                else {
                    Parser parser = new SingleLineParser(queryRepository, new SimpleLexer());
                    ParsedDTO parsedDTO = parser.parse(sanitizedInput, currentLineNum);
                    dto = new UserRequestDTO(parsedDTO, DisplayMode.DUAL_MODEL, ExecutionPolicy.IMMEDIATE, action, currentLineNum);
                }

                // 4️⃣ Service 호출
                testController.execute(dto);

                // 5️⃣ 결과 출력
                printRelationalState();

            } catch (ParseException e) {
                // Lexer나 Parser에서 던지는 구체적인 에러 메시지 출력
                System.err.println("[Parsing Error] " + e.getMessage());
            } catch (Exception e) {
                System.err.println("[Execution Error] " + e.getMessage());
            }
        }
    }

    private void preparation(List<String> userQueries){
        for (int i = 0; i < userQueries.size(); i++) {
            String query = userQueries.get(i);
            int currentLine = i;

            // @Autowired로 받은 repository와 수동 생성한 lexer를 조합
            SingleLineParser parser = new SingleLineParser(queryRepository, new SimpleLexer());
            parserExecutor = new ParserExecutor(parser);
            ParsedDTO parsed = null;
            try {
                parsed = parser.parse(query, currentLine);
            } catch (Exception e) {
                System.out.println("error line = " + currentLine+" and query = " + query);
            }

            UserRequestDTO dto = new UserRequestDTO(parsed, DisplayMode.DUAL_MODEL, ExecutionPolicy.IMMEDIATE, Action.ADD, currentLine);
            schemaApplicationService.processRequest(dto);
            printRelationalState();
        }
    }
    private void printRelationalState() {
        System.out.println("\n[2. Relational Model 물리 상태 상세 보고]");
        System.out.println("==========================================================================================");
        System.out.printf("%-20s | %-36s | %-15s\n", "구성 요소", "ID (UUID)", "상세 정보");
        System.out.println("==========================================================================================");

        List<Table> list = relationalRepository.getTables();
        list.sort(Comparator.comparing(Table::getTableName));
        list.forEach(table -> {
            // 1. 테이블 출력 (최상위)
            System.out.printf("TABLE: [%s] | %-36s |\n",
                    table.getTableName(), table.getId().toString().substring(0,4));

            table.getColumns().forEach(col -> {
                // 2. 컬럼 출력 (한 번 들여쓰기)
                System.out.printf("  └── COL: %-10s | %-7s | TYPE: %-10s\n",
                        col.getName(), col.getId().toString().substring(0,4), col.getType());

                // 3. 제약조건 출력 (두 번 들여쓰기)
                col.getConstraints().forEach(c -> {
                    if (c.getType() == ConstraintType.FOREIGN_KEY) {
                        // FK인 경우 참조 테이블/컬럼 정보 추출
                        Table refTable = relationalRepository.getTable(UUID.fromString(c.getValue().get(0)));
                        Column refColumn = refTable.getColumn(UUID.fromString(c.getValue().get(1)));

                        System.out.printf("      ├── [CONSTR] %-12s | VAL: %-15s | ➔ REF: %s.%s\n",
                                c.getType(), "FOREIGN_KEY_REF", refTable.getTableName(), refColumn.getName());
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
}
