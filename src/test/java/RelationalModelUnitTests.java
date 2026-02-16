//import com.example.ERD_generator.relationalModel.domain.Column;
//import com.example.ERD_generator.relationalModel.repository.RelationalRepository;
//import com.example.ERD_generator.relationalModel.service.RelationalService;
//import com.example.ERD_generator.relationalModel.domain.Table;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Test;
//import com.example.ERD_generator.common.type.AttributeType;
//import com.example.ERD_generator.common.type.ConstraintType;
//import com.example.ERD_generator.ERDEngine.Domain.Constraints.FlagConstraint;
//import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
//
//import java.util.List;
//import java.util.UUID;
//
//import static org.assertj.core.api.Assertions.*;
//import static org.junit.jupiter.api.Assertions.assertThrows;
//
//class RelationalModelUnitTests {
//
//    private RelationalRepository repo;
//    private RelationalService service;
//
//    @BeforeEach
//    void setUp() {
//        repo = new RelationalRepository();
//        service = new RelationalService(repo);
//    }
//
//    @Test
//    @DisplayName("테이블 생성 및 컬럼/PK 추가 테스트")
//    void testCreateTableAndAddPK() {
//        // Given
//        UUID tableId = UUID.randomUUID();
//        service.createTable("User", tableId);
//
//        // When
//        Column pkCol = service.createColumn("user_id", AttributeType.INT, UUID.randomUUID());
//        service.addConstraintToColumn(new FlagConstraint(ConstraintType.PRIMARY_KEY), pkCol);
//        service.addColumnToTable(tableId, pkCol);
//
//        // Then
//        Table table = repo.getTable(tableId);
//        assertThat(table.getColumns()).hasSize(1);
//        assertThat(table.getPrimaryKeys()).containsExactly(pkCol.getId());
//    }
//
//    @Test
//    @DisplayName("1:N 관계 매핑 및 참조 무결성 검증 테스트")
//    void testRelationshipMappingAndIntegrity() {
//        // Given: User(PK)와 Post 테이블 생성
//        UUID userId = UUID.randomUUID();
//        UUID postId = UUID.randomUUID();
//        service.createTable("User", userId);
//        service.createTable("Post", postId);
//
//        Column pkCol = service.createColumn("id", AttributeType.INT,UUID.randomUUID());
//        service.addConstraintToColumn(new FlagConstraint(ConstraintType.PRIMARY_KEY), pkCol);
//        service.addColumnToTable(userId, pkCol);
//
//        // When: User -> Post (1:N) 관계 매핑
//        service.relationshipMapping(List.of(userId), postId, RelationMappingType.ONE_TO_MANY, true);
//
//        // Then: Post에 FK 생성 및 Repo에 참조 등록 확인
//        Table postTable = repo.getTable(postId);
//        boolean hasFK = postTable.getColumns().stream()
//                .anyMatch(c -> c.hasConstraint(ConstraintType.FOREIGN_KEY));
//
//        assertThat(hasFK).isTrue();
//        assertThat(repo.isReferenced(userId)).isTrue();
//
//        // Then: 참조 중인 User 테이블 삭제 시도 시 예외 발생 확인
//        assertThrows(IllegalArgumentException.class, () -> {
//            service.deleteTable(userId);
//        });
//    }
//
//    @Test
//    @DisplayName("관계 삭제(removeRelationship) 및 테이블 정리 테스트")
//    void testRemoveRelationship() {
//        // Given: 관계가 맺어진 상태
//        UUID userId = UUID.randomUUID();
//        UUID postId = UUID.randomUUID();
//        service.createTable("User", userId);
//        service.createTable("Post", postId);
//
//        Column pkCol = service.createColumn("id", AttributeType.INT,UUID.randomUUID());
//        service.addConstraintToColumn(new FlagConstraint(ConstraintType.PRIMARY_KEY), pkCol);
//        service.addColumnToTable(userId, pkCol);
//
//        service.relationshipMapping(List.of(userId), postId, RelationMappingType.ONE_TO_MANY, false);
//
//        // When: 관계 삭제 실행
//        service.removeRelationship(List.of(userId), postId, RelationMappingType.ONE_TO_MANY);
//
//        // Then: FK 컬럼이 제거되고 참조 맵이 비어있어야 함
//        Table postTable = repo.getTable(postId);
//        boolean hasFK = postTable.getColumns().stream()
//                .anyMatch(c -> c.hasConstraint(ConstraintType.FOREIGN_KEY));
//
//        assertThat(hasFK).isFalse();
//        assertThat(repo.isReferenced(userId)).isFalse();
//
//        // Then: 이제 User 테이블 삭제가 가능해야 함
//        service.deleteTable(userId);
//        assertThat(repo.getTable(userId)).isNull();
//    }
//}