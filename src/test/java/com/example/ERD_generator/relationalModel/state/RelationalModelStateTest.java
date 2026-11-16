package com.example.ERD_generator.relationalModel.state;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RelationalModelStateTest {

    @Test
    void shouldMarkSchemaModelVersionChangedWhenSchemaElementsAreChanged() {
        SchemaModelState state = new SchemaModelState(1L);

        state.markChanged();
        state.markChanged();

        assertThat(state.getWorkspaceId()).isEqualTo(1L);
        assertThat(state.getSchemaVersion()).isEqualTo(2L);
    }

    @Test
    void shouldRememberWhichSchemaVersionCreatedCurrentRelationalModel() {
        RelationalModelState state = new RelationalModelState(1L);

        assertThat(state.isMappedFrom(3L)).isFalse();

        state.markRegeneratedFrom(3L);

        assertThat(state.isMappedFrom(3L)).isTrue();
        assertThat(state.getMappedSchemaVersion()).isEqualTo(3L);
        assertThat(state.getRelationalModelVersion()).isEqualTo(1L);
    }

    @Test
    void shouldIncreaseRelationalModelVersionEveryTimeModelIsRegenerated() {
        RelationalModelState state = new RelationalModelState(1L);

        state.markRegeneratedFrom(1L);
        state.markRegeneratedFrom(2L);

        assertThat(state.getMappedSchemaVersion()).isEqualTo(2L);
        assertThat(state.getRelationalModelVersion()).isEqualTo(2L);
    }
}
