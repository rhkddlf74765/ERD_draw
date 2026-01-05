import domain.Schema.Domain.AttributeType;
import domain.Schema.Domain.EntityType;
import domain.Schema.Domain.Relationship.RelationshipType;
import domain.Schema.Domain.SchemaElement;
import domain.Schema.Factory.SchemaElementFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class UtilityTest {
    @Test
    @DisplayName("문자열을 통해 AttributeType을 매칭할 수 있다")
    void attributeTypeMatching() {
        assertEquals(AttributeType.INT, AttributeType.fromString("int"));
        assertEquals(AttributeType.VARCHAR, AttributeType.fromString("VARCHAR"));

        assertThrows(IllegalArgumentException.class, () -> {
            AttributeType.fromString("GHOST_TYPE");
        });
    }

    @Test
    @DisplayName("팩토리를 통해 엔티티와 관계를 생성할 수 있다")
    void factoryTest() {
        SchemaElement entity = SchemaElementFactory.createSchemaElement("ENTITY", "User");
        SchemaElement relation = SchemaElementFactory.createSchemaElement("RELATIONSHIP", "WorksAt");

        assertTrue(entity instanceof EntityType);
        assertTrue(relation instanceof RelationshipType);
        assertEquals("User", entity.getName());
    }
}
