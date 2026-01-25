package com.example.ERD_generator;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.applicationLayer.SchemaApplicationService;
import com.example.ERD_generator.applicationLayer.SchemaManager;
import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Repository.SchemaElementRepository;
import com.example.ERD_generator.application.dto.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.parser.SimpleLexer;
import com.example.ERD_generator.parser.erdParser.QueryRepository;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.relationalModel.Column;
import com.example.ERD_generator.relationalModel.RelationalRepository;
import com.example.ERD_generator.relationalModel.Table;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@SpringBootTest
class ERDToRelationalIntegrationTest {

    // 1. 스프링 컨테이너가 관리하는 싱글톤 빈들 주입
    @Autowired private SchemaApplicationService schemaApplicationService;
    @Autowired private SchemaManager schemaManager;
    @Autowired private RelationalRepository relationalRepository;
    @Autowired private SchemaElementRepository erdRepository;
    private final QueryRepository queryRepository = new QueryRepository(); // Parser 생성 시 전달할 빈

    @Test
    @DisplayName("30개 사용자 쿼리 전체 파이프라인 통합 테스트")
    void testFullExecutionFlow() throws Exception {
        // [Step 1] 하드코딩된 사용자 입력 쿼리 리스트 (실제 30개를 채워서 테스트)
        List<String> userQueries;

        List<String> query1 = List.of(
                "Entity entity1",
                "attr1 INT PK",
                "attr2 Varchar",
                "attr3 Float NOT NULL",
                "Entity entity2",
                "attrr4 INT PK",
                "Entity entity3",
                "attr5 INT PK NOT NULL",
                "Entity entity4",
                "attr5 Float",
                "Relation Work1 [entity1 One Partial] -> [entity2 One Partial]",
                "Relation work2 [entity2 Many Total] -> [entity3 One Total]"
                // ... 나머지 쿼리들 추가
        );
        List<String> query2 = List.of(
                // 1) 기본 Entity/Attribute/Constraint 테스트 (1~30)

                "Entity User",
                "id BIGINT PK",
                "username VARCHAR UNIQUE NOT NULL",
                "created_at TIMESTAMP",

                "Entity Profile",
                "bio VARCHAR",
                "nickname VARCHAR",

                "Entity Post",
                "post_id BIGINT PK",
                "title VARCHAR NOT NULL",
                "content VARCHAR",

                "Entity Account",
                "account_id BIGINT PK",
                "email VARCHAR UNIQUE",
                "password VARCHAR NOT NULL",

                "Entity Setting",
                "setting_id BIGINT PK",
                "is_active BOOLEAN DEFAULT true",

                "Entity Log",
                "log_id BIGINT PK",
                "created_at TIMESTAMP NOT NULL",

                "Entity Event",
                "event_id BIGINT PK",
                "event_date DATE NOT NULL",

                "Entity Metrics",
                "metric_id BIGINT PK",
                "value DOUBLE",

                "Entity Sensor",
                "sensor_id BIGINT PK",
                "temp FLOAT",

                "Entity Schedule",
                "schedule_id BIGINT PK",
                "start_time TIME",

// 2) 복합 제약조건/다중 속성 테스트 (31~45)

                "Entity Member",
                "code VARCHAR PK UNIQUE NOT NULL",

                "Entity Product",
                "p_id INT PK",
                "price DOUBLE NOT NULL DEFAULT 0",
                "name VARCHAR NOT NULL",

                "Entity Device",
                "device_id BIGINT PK",
                "serial VARCHAR UNIQUE NOT NULL",

                "Entity Token",
                "token_id BIGINT PK",
                "val VARCHAR NOT NULL DEFAULT 'none'",

                "Entity Archive",
                "recorded_at DATETIME PK",
                "path VARCHAR NOT NULL",

// 3) Binary 관계 (1:1, 1:N, N:1 등) 테스트 (46~70)
// ※ 규칙: 좌측(dominant)은 반드시 PK 보유 + 참여 엔티티는 사전 정의되어야 함

                "Relation Has [User One Partial] -> [Profile One Total]",
                "Relation Owns [User One Partial] -> [Post Many Partial]",
                "Relation HasAccount [User One Partial] -> [Account One Total]",
                "Relation Applies [Account One Partial] -> [Setting Many Partial]",
                "Relation Produces [Device One Total] -> [Log Many Total]",
                "Relation HasMetrics [Sensor One Total] -> [Metrics Many Partial]",
                "Relation HasSchedule [User One Partial] -> [Schedule Many Partial]",
                "Relation Archives [User One Partial] -> [Archive Many Partial]",
                "Relation Issues [Account One Total] -> [Token Many Total]",
                "Relation Buys [Member One Partial] -> [Product Many Partial]",

// 4) 추가 엔티티 정의 후 관계 테스트 (71~105)

                "Entity Team",
                "t_id INT PK",

                "Entity Player",
                "p_id INT PK",

                "Relation Play [Team One Total] -> [Player Many Total]",

                "Entity Customer",
                "c_id INT PK",

                "Entity Order",
                "o_id INT PK",

                "Relation Request [Customer One Partial] -> [Order Many Total]",

                "Entity Student",
                "s_id INT PK",

                "Entity Class",
                "class_id INT PK",

                "Relation Attend [Student Many Partial] -> [Class Many Partial]",

// 5) N-ARY 관계 테스트 (106~140)
// ※ 규칙: 좌측(+)로 연결된 dominants 모두 PK 보유 필요

                "Entity E1",
                "e1_id INT PK",
                "Entity E2",
                "e2_id INT PK",
                "Entity E3",
                "e3_id INT PK",
                "Relation NARY1 [E1 Many Total] + [E2 Many Total] -> [E3 Many Total]",

                "Entity Supplier",
                "supplier_id INT PK",
                "Entity Part",
                "part_id INT PK",
                "Entity Project",
                "project_id INT PK",
                "Relation Supply [Supplier One Total] + [Part Many Total] -> [Project Many Total]",

// 6) 1:1 관계 추가 테스트 (141~155)

                "Entity Room",
                "r_id INT PK",

                "Entity Key",
                "k_id INT PK",

                "Relation Match [Room One Total] -> [Key One Total]",

                "Entity Country",
                "code VARCHAR PK",

                "Entity Capital",
                "id INT PK",

                "Relation IsCapital [Country One Total] -> [Capital One Total]"
        );

        userQueries = query2;
        System.out.println(">>> 통합 테스트 시퀀스 시작");

        for (int i = 0; i < userQueries.size(); i++) {
            String query = userQueries.get(i);
            int currentLine = i;

            // [Step 2] Parser/Lexer 수동 생성 (상태값 주입을 위해 @Component 사용 안 함)
            // String input을 직접 생성자에 넣어 'String bean' 에러 방지
            SimpleLexer lexer = new SimpleLexer(query);

            // @Autowired로 받은 repository와 수동 생성한 lexer를 조합
            SingleLineParser parser = new SingleLineParser(queryRepository, lexer, Action.ADD, currentLine);
            ParsedDTO parsed = null;
            try {
                parsed = parser.parse();
            } catch (Exception e) {
                System.out.println("error line = " + currentLine+" and query = " + query);
            }

            // [Step 3] ERD Engine 실행 및 결과 도메인 객체 획득
            schemaManager.executeInternalLogic(parsed);

            // [Step 4] SchemaManager를 통한 관계형 모델 변환 프로세스 진행
            // Manager 내부에서 Attribute일 경우 AttributeTransfer로 자동 래핑함

        }

        // [Step 5] 최종 결과 리포트 출력
        printFinalStatusReport();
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

//        System.out.println("\n[2. Relational Model 물리 상태]");
//        System.out.println("------------------------------------------------------------");
//        System.out.printf("| %-18s | %-18s | %-12s | %-15s |\n", "Type", "Name", "ID", "pointing");
//        System.out.println("------------------------------------------------------------");
//        relationalRepository.getTables().forEach(table -> {
//            System.out.printf("| Table  %s | %-12s \n",
//                    table.getTableName(), table.getId().toString().substring(0,8));
//
//            table.getColumns().forEach(col -> {
//                    System.out.printf("| %-18s | %-18s | %-12s| %-15s|\n",
//                            col.getClass().getSimpleName(), col.getName(), col.getId().toString().substring(0,8), col.getType());
//                    for (Constraint c : col.getConstraints()) {
//                        if (c.getType()== ConstraintType.FOREIGN_KEY){
//                            Table refTable = relationalRepository.getTable(UUID.fromString(c.getValue().get(0)));
//                            Column refColumn = refTable.getColumn(UUID.fromString(c.getValue().get(1)));
//                            System.out.printf("                  | %-15s | %-15s | pointing table = %s, column = %s \n",
//                                    c.getClass().getSimpleName(), c.getType(), refTable.getTableName(), refColumn.getName());
//                        }
//                        else
//                            System.out.printf("                  | %-15s | %-15s |\n",
//                                c.getClass().getSimpleName(), c.getType());
//                    }
//            }
//            );
//            System.out.println("");
//        });
//        System.out.println("------------------------------------------------------------");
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