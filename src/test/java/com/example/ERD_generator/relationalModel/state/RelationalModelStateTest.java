package com.example.ERD_generator.relationalModel.state;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("스키마와 관계형 모델의 버전 상태")
class RelationalModelStateTest {

    @Test
    @DisplayName("스키마가 바뀔 때마다 스키마 버전이 1씩 오른다")
    void shouldMarkSchemaModelVersionChangedWhenSchemaElementsAreChanged() {
        SchemaModelState state = new SchemaModelState(1L);

        state.markChanged();
        state.markChanged();

        assertThat(state.getWorkspaceId()).isEqualTo(1L);
        assertThat(state.getSchemaVersion()).isEqualTo(2L);
    }

    @Test
    @DisplayName("관계형 모델을 다시 만들면 어떤 스키마 버전에서 만들었는지 기억한다")
    void shouldRememberWhichSchemaVersionCreatedCurrentRelationalModel() {
        RelationalModelState state = new RelationalModelState(1L);

        assertThat(state.isMappedFrom(3L)).isFalse();

        state.markRegeneratedFrom(3L);

        assertThat(state.isMappedFrom(3L)).isTrue();
        assertThat(state.getMappedSchemaVersion()).isEqualTo(3L);
        assertThat(state.getRelationalModelVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("관계형 모델을 다시 만들 때마다 모델 버전이 1씩 오른다")
    void shouldIncreaseRelationalModelVersionEveryTimeModelIsRegenerated() {
        RelationalModelState state = new RelationalModelState(1L);

        state.markRegeneratedFrom(1L);
        state.markRegeneratedFrom(2L);

        assertThat(state.getMappedSchemaVersion()).isEqualTo(2L);
        assertThat(state.getRelationalModelVersion()).isEqualTo(2L);
    }
}
