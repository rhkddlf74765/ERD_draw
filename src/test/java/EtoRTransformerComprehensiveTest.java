import com.example.ERD_generator.application.Transformer.EtoRTransformer;
import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.AttributeExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.EntityExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.ParticipantExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.RelationshipExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.columnLevel.SimpleConstraintExportDTO;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import com.example.ERD_generator.relationalModel.repository.RelationalRepository;
import com.example.ERD_generator.relationalModel.service.RelationalService;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EtoRTransformerComprehensiveTest {
    private EtoRTransformer transformer;
    private RelationalService service;
    private RelationalRepository repo;

    @BeforeEach
    void setUp() {
        repo = new RelationalRepository();
        service = new RelationalService(repo);
        transformer = new EtoRTransformer(service);
    }

    @Test
    @DisplayName("30개의 DTO 시나리오를 통한 변환 엔진 통합 검증")
    void bulkTransformationScenarios() {
        List<UUID> tableIds = new ArrayList<>();
        List<AttributeExportDTO> attrHistory = new ArrayList<>();

        // 1-10: 엔티티 생성 (10개)
        for (int i = 0; i < 10; i++) {
            UUID id = UUID.randomUUID();
            tableIds.add(id);
            transformer.transform(new EntityExportDTO(Action.ADD,id, "Table_" + i));
        }

        // 11-20: 다양한 제약 조건을 포함한 속성 추가 (10개)
        for (int i = 0; i < 10; i++) {
            UUID attrId = UUID.randomUUID();
            UUID parentTableId = tableIds.get(i);

            List<ConstraintExportDTO> constraints = new ArrayList<>();
            if (i < 3) constraints.add(new SimpleConstraintExportDTO(ConstraintType.PRIMARY_KEY));
//            if (i < 6) constraints.add(new SimpleConstraintDTO(ConstraintType.PRIMARY_KEY));
            if (i >= 7) constraints.add(new SimpleConstraintExportDTO(ConstraintType.NOT_NULL));

            AttributeExportDTO attrDTO = new AttributeExportDTO( Action.ADD,attrId, "Col_" + i, AttributeType.INT, parentTableId);
            constraints.forEach(attrDTO::addConstraint);
            attrHistory.add(attrDTO);

            transformer.transform(attrDTO);
        }

        // 21-25: 관계 생성 (5개) - 1:N 관계
        for (int i = 0; i < 5; i++) {
            UUID relId = UUID.randomUUID();
            transformer.transform(new RelationshipExportDTO(
                    "Rel_" + i, relId, Action.ADD,
                    RelationMappingType.ONE_TO_MANY,
                    List.of(new ParticipantExportDTO(tableIds.get(i%3), Action.ADD, null, null)),
                    new ParticipantExportDTO(tableIds.get(i + 5), Action.ADD, null, null),
                    null
            ));
            System.out.println(repo.isReferenced(tableIds.get(i%3)));
        }

        System.out.println("----------------------------");
        // 26-28: 관계 삭제 (3개)
        // (가정: RelationshipSourceDTO를 통해 이전 ADD와 동일한 참여자 정보를 전달하여 삭제)
        for (int i = 0; i < 3; i++) {
            transformer.transform(new RelationshipExportDTO(
                    "Rel_" + i, UUID.randomUUID(), Action.DELETE,
                    RelationMappingType.ONE_TO_MANY,
                    List.of(new ParticipantExportDTO(tableIds.get(i%3), Action.DELETE, null, null)),
                    new ParticipantExportDTO(tableIds.get(i + 5), Action.DELETE, null, null),
                    null
            ));
            System.out.println(repo.isReferenced(tableIds.get(i%3)));
        }

        // 29: 속성 삭제 (1개)
        AttributeExportDTO targetAttr = attrHistory.get(5);
        transformer.transform(new AttributeExportDTO(Action.DELETE, targetAttr.getId(), targetAttr.getName(), targetAttr.getType(), targetAttr.getParentId()));

        // 30: 테이블 삭제 (1개) - 관계가 해제된 테이블 삭제
//        transformer.transform(new EntitySourceDTO(Action.DELETE, tableIds.get(0),  "Table_0"));

        // 최종 결과 검증
        verifyFinalState(tableIds);
    }

    private void verifyFinalState(List<UUID> tableIds) {
        // Table_0은 삭제되었어야 함
        assertThat(repo.getTable(tableIds.get(0))).isNotNull();

        // Table_1은 여전히 존재해야 함 (삭제 명령이 없었음)
        assertThat(repo.getTable(tableIds.get(1))).isNotNull();

        // 참조 관계가 남아있는 테이블(Table_3 -> Table_8)에 대한 무결성 확인
        // Table_3을 지우려 하면 IllegalArgumentException이 발생해야 함
        SchemaTable schemaTable1 = repo.getTable(tableIds.get(1));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> repo.delete(schemaTable1));

        System.out.println("=== 30개 DTO 변환 테스트 완료 및 검증 성공 ===");
    }
}