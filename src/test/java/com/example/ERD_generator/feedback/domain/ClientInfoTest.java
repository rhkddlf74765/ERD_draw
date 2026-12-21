package com.example.ERD_generator.feedback.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("의견을 보낸 환경 정보")
class ClientInfoTest {

    @Test
    @DisplayName("브라우저 정보가 512자를 넘으면 512자까지만 남긴다")
    void truncatesLongUserAgent() {
        // when
        ClientInfo clientInfo = ClientInfo.of("u".repeat(600), null);

        // then
        assertThat(clientInfo.userAgentOr("-")).hasSize(ClientInfo.MAX_USER_AGENT_LENGTH);
    }

    @Test
    @DisplayName("앱 버전이 50자를 넘으면 50자까지만 남긴다")
    void truncatesLongAppVersion() {
        // when
        ClientInfo clientInfo = ClientInfo.of(null, "v".repeat(60));

        // then
        assertThat(clientInfo.appVersionOr("-")).hasSize(ClientInfo.MAX_APP_VERSION_LENGTH);
    }

    @Test
    @DisplayName("비어 있는 값은 없는 값으로 남긴다")
    void treatsBlankAsAbsent() {
        // when
        ClientInfo clientInfo = ClientInfo.of("  ", "");

        // then
        assertThat(clientInfo.userAgentOr("(없음)")).isEqualTo("(없음)");
        assertThat(clientInfo.appVersionOr("(없음)")).isEqualTo("(없음)");
    }
}
