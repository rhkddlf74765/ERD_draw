package com.example.ERD_generator.user.workSpace.workSpaceLine.domain;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * ScriptLine이 어떤 SchemaElement와 연결되었는지 표현한다.
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LineBinding {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schema_element_id")
    private SchemaElement schemaElement;

    private LineBinding(SchemaElement schemaElement) {
        this.schemaElement = schemaElement;
    }

    public static LineBinding empty() {
        return new LineBinding(null);
    }

    public static LineBinding bind(SchemaElement schemaElement) {

        if (schemaElement == null) {
            throw new IllegalArgumentException("schemaElement is null");
        }

        return new LineBinding(schemaElement);
    }

    public boolean isBound() {
        return schemaElement != null;
    }

    public boolean isUnbound() {
        return !isBound();
    }
}
