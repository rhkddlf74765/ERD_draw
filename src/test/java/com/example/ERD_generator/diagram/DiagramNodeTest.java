package com.example.ERD_generator.diagram;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import com.example.ERD_generator.diagram.domain.DiagramNode;
import com.example.ERD_generator.diagram.domain.DiagramNodeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DiagramNodeTest {

    @Test
    @DisplayName("constructor defaults nodeType and shape")
    void constructor_defaultsTypeAndShape() {
        DiagramNode node = new DiagramNode("n1", "Entity A", null, null, false, false, null, null, null, null, null);

        assertThat(node.getNodeType()).isEqualTo(DiagramNodeType.ENTITY);
        assertThat(node.getShape()).isEqualTo(DiagramShape.ROUNDED_RECTANGLE);
        assertThat(node.getAttributes()).isEmpty();
    }

    @Test
    @DisplayName("attributes are defensively copied")
    void attributes_areDefensivelyCopied() {
        List<String> attributes = new ArrayList<>();
        attributes.add("id");

        DiagramNode node = new DiagramNode("n1", "Entity A", DiagramNodeType.ENTITY, DiagramShape.ROUNDED_RECTANGLE, false, false, 1.0, 2.0, 3.0, 4.0, attributes);
        attributes.clear();
        node.setAttributes(List.of("name"));

        assertThat(node.getAttributes()).containsExactly("name");
    }
}
