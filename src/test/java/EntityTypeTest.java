import ERDEngine.Domain.Attribute;
import ERDEngine.Domain.AttributeType;
import ERDEngine.Domain.EntityType;
import ERDEngine.Domain.Constraints.Constraint;
import ERDEngine.Domain.Constraints.ConstraintType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class EntityTypeTest {
    @Test
    @DisplayName("엔티티에 속성을 정상적으로 추가할 수 있다")
    void addAttributeSuccess() {
        EntityType user = new EntityType("User");
        Attribute age = new Attribute("age", AttributeType.INT, new ArrayList<>());

        user.addAttribute(age);

        assertEquals(1, user.getAttributes().size());
        assertEquals("age", user.getAttribute("age").getName());
    }

    @Test
    @DisplayName("중복된 이름의 속성을 추가하면 예외가 발생한다")
    void addDuplicateAttributeFail() {
        EntityType user = new EntityType("User");
        user.addAttribute(new Attribute("name", AttributeType.VARCHAR, new ArrayList<>()));

        assertThrows(IllegalArgumentException.class, () -> {
            user.addAttribute(new Attribute("name", AttributeType.VARCHAR, new ArrayList<>()));
        });
    }

    @Test
    @DisplayName("이미 PK가 존재하는데 또 PK를 추가하면 예외가 발생한다")
    void duplicatePrimaryKeyFail() {
        EntityType user = new EntityType("User");
        List<Constraint> constraints = List.of(new Constraint(ConstraintType.PRIMARY_KEY));

        user.addAttribute(new Attribute("id", AttributeType.BIGINT, constraints));

        assertThrows(IllegalArgumentException.class, () -> {
            user.addAttribute(new Attribute("uuid", AttributeType.VARCHAR, constraints));
        });
    }
}
