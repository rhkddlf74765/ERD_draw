import ERDEngine.Domain.Attribute;
import ERDEngine.Domain.AttributeType;
import ERDEngine.Domain.EntityType;
import ERDEngine.Domain.Constraints.Constraint;
import ERDEngine.Domain.Constraints.ConstraintType;
import ERDEngine.Domain.Relationship.RelationshipParticipant;
import ERDEngine.Domain.Relationship.RelationshipType;
import ERDEngine.Repository.SchemaElementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ERDEngine.Service.SchemaService;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

class SchemaServiceTest {

    private SchemaElementRepository repo;
    private SchemaService service;

    @BeforeEach
    void setUp() {
        // 매 테스트 시작 전 독립적인 환경을 구축합니다.
        repo = new SchemaElementRepository();
        service = new SchemaService(repo);
    }

    @Test
    @DisplayName("엔티티를 생성하면 레포지토리에 저장되어야 한다")
    void createEntityTest() {
        // When
        EntityType user = service.createEntity("User");

        // Then
        assertNotNull(user.getId());
        assertEquals("User", service.getEntity(user.getId()).getName());
    }

    @Test
    @DisplayName("이미 존재하는 이름으로 엔티티를 생성하면 예외가 발생한다")
    void createDuplicateEntityFail() {
        // Given
        service.createEntity("User");

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            service.createEntity("User");
        });
    }

    @Test
    @DisplayName("관계에 사용 중인 엔티티를 삭제하려고 하면 IllegalStateException이 발생해야 한다")
    void deleteEntityInRelationshipFail() {
        // Given: 엔티티와 관계 생성 및 연결
        EntityType user = service.createEntity("User");
        RelationshipType follows = service.createRelationship("Follows");

        RelationshipParticipant participant = new RelationshipParticipant(null, user, null);
        repo.addParticipant(follows, participant); // 관계에 유저 참여

        // When & Then: 관계가 있는 엔티티 삭제 시도
        assertThrows(IllegalStateException.class, () -> {
            service.deleteEntity(user.getId());
        });
    }

    @Test
    @DisplayName("속성에 제약 조건을 추가하는 기능이 정상 작동한다")
    void addConstraintToAttributeTest() {
        // Given
        EntityType user = service.createEntity("User");
        Attribute email = new Attribute("email", AttributeType.VARCHAR, new ArrayList<>());
        service.addAttributeToEntity(user.getId(), email);

        // When
        Constraint notNull = new Constraint(ConstraintType.NOT_NULL);
        service.addConstraint(user.getId(), "email", notNull);

        // Then
        assertTrue(service.getEntity(user.getId())
                .getAttribute("email")
                .hasConstraint(ConstraintType.NOT_NULL));
    }
}