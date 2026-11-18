package com.example.ERD_generator.user.workSpace.workSpaceLine.domain;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("라인과 스키마 요소의 바인딩")
class LineBindingTest {

    @Test
    @DisplayName("empty creates unbound binding")
    void empty_createsUnboundBinding() {
        LineBinding binding = LineBinding.empty();

        assertThat(binding.getSchemaElementId()).isNull();
        assertThat(binding.getElementType()).isEqualTo(EntryType.EMPTY_SLOT);
        assertThat(binding.isBound()).isFalse();
        assertThat(binding.isUnbound()).isTrue();
    }

    @Test
    @DisplayName("bind creates bound binding")
    void bind_createsBoundBinding() {
        LineBinding binding = LineBinding.bind(1L, EntryType.ENTITY);

        assertThat(binding.getSchemaElementId()).isEqualTo(1L);
        assertThat(binding.getElementType()).isEqualTo(EntryType.ENTITY);
        assertThat(binding.isBound()).isTrue();
        assertThat(binding.isUnbound()).isFalse();
    }

    @Test
    @DisplayName("bind rejects invalid schema element id or type")
    void bind_rejectsInvalidBindingInfo() {
        assertThatThrownBy(() -> LineBinding.bind(null, EntryType.ENTITY))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LineBinding.bind(1L, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LineBinding.bind(1L, EntryType.EMPTY_SLOT))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
