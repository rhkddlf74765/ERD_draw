package com.example.ERD_generator.user.workSpace.workSpaceLine.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LineBindingTest {

    @Test
    @DisplayName("empty creates unbound binding")
    void empty_createsUnboundBinding() {
        LineBinding binding = LineBinding.empty();

        assertThat(binding.getSchemaElement()).isNull();
        assertThat(binding.isBound()).isFalse();
        assertThat(binding.isUnbound()).isTrue();
    }

    @Test
    @DisplayName("bind creates bound binding")
    void bind_createsBoundBinding() {
        EntityType entityType = new EntityType("User", 1L);

        LineBinding binding = LineBinding.bind(entityType);

        assertThat(binding.getSchemaElement()).isSameAs(entityType);
        assertThat(binding.isBound()).isTrue();
        assertThat(binding.isUnbound()).isFalse();
    }

    @Test
    @DisplayName("bind rejects null schema element")
    void bind_rejectsNullSchemaElement() {
        assertThatThrownBy(() -> LineBinding.bind(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
