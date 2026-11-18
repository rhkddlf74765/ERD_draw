package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("라인 매핑 서비스 기본 구현")
class DefaultLineMappingServiceTest {

    private final DefaultLineMappingService service = new DefaultLineMappingService();

    @Test
    @DisplayName("createBinding is unsupported placeholder")
    void createBinding_isUnsupportedPlaceholder() {
        LineMappingCommand command = new LineMappingCommand(1L, "entity User", 0, null);

        assertThatThrownBy(() -> service.createBinding(command))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("updateBinding is unsupported placeholder")
    void updateBinding_isUnsupportedPlaceholder() {
        LineMappingCommand command = new LineMappingCommand(1L, "entity User", 0, 10L);

        assertThatThrownBy(() -> service.updateBinding(command))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("deleteBinding accepts schema element id")
    void deleteBinding_acceptsSchemaElementId() {
        assertThatCode(() -> service.deleteBinding(10L))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("deleteBinding rejects null schema element id")
    void deleteBinding_rejectsNullSchemaElementId() {
        assertThatThrownBy(() -> service.deleteBinding(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
