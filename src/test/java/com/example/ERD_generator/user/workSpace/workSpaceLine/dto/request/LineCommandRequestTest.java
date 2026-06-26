package com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LineCommandRequestTest {

    @Test
    @DisplayName("record exposes line command request values")
    void record_exposesValues() {
        LineCommandRequest request = new LineCommandRequest("line-1", 2, "entity User", 1);

        assertThat(request.lineId()).isEqualTo("line-1");
        assertThat(request.lineNumber()).isEqualTo(2);
        assertThat(request.content()).isEqualTo("entity User");
        assertThat(request.indent()).isEqualTo(1);
    }
}
