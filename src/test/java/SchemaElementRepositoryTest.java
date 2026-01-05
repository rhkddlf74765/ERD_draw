import domain.Schema.Domain.EntityType;
import domain.Schema.Domain.Relationship.RelationshipParticipant;
import domain.Schema.Domain.Relationship.RelationshipType;
import domain.Schema.Repository.SchemaElementRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SchemaElementRepositoryTest {
    private final SchemaElementRepository repository = new SchemaElementRepository();

    @Test
    @DisplayName("엔티티를 저장하고 ID 또는 이름으로 찾을 수 있다")
    void saveAndFindEntity() {
        EntityType entity = new EntityType("Project");
        String id = entity.getId();

        repository.addEntity(entity);

        assertEquals(entity, repository.getEntityById(id));
        assertEquals(entity, repository.getEntityByName("Project"));
    }

    @Test
    @DisplayName("참여자를 추가하면 관계와 엔티티 양쪽에 정보가 등록되어야 한다")
    void addParticipantSyncTest() {
        // Given
        EntityType user = new EntityType("User");
        RelationshipType follows = new RelationshipType("Follows");
        RelationshipParticipant participant = new RelationshipParticipant(
                null, user, null // Cardinality 등은 편의상 null 처리
        );

        // When
        repository.addParticipant(follows, participant);

        // Then
        // 1. 관계 객체에 참여자가 들어갔는지 확인
        assertTrue(follows.getParticipants().contains(participant));
        // 2. 엔티티 객체에 역방향 메타데이터(관계)가 기록되었는지 확인
        assertTrue(user.getRelationships().contains(follows));
    }
}
