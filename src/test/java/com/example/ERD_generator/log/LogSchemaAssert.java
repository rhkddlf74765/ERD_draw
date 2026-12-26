package com.example.ERD_generator.log;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;

/**
 * 출력된 로그가 docs/LOG_SCHEMA.md에 정한 형식을 따르는지 검사한다.
 * 점으로 이어진 필드 이름(예: {@code http.request.method})은 JSON에서 중첩 객체로 나오므로 경로로 찾는다.
 */
final class LogSchemaAssert {

    static final String ACCESS_LOG_MESSAGE = "Request completed";

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String[] COMMON_TEXT_FIELDS = {
            "@timestamp", "log.level", "log.logger", "message", "ecs.version"
    };
    private static final String[] BODY_FIELDS = {
            "url.path", "http.request.body.content", "http.request.body.truncated"
    };
    private static final String TRACE_ID_FORMAT = "[0-9a-f]{16}";

    /**
     * 유틸리티 클래스라 인스턴스를 만들지 않는다.
     */
    private LogSchemaAssert() {
    }

    /**
     * 출력 전체를 줄마다 JSON으로 읽고, 모든 줄에 공통 필드가 있는지 확인한다.
     * 한 줄이라도 JSON 객체가 아니거나 공통 필드가 빠지면 실패한다.
     *
     * @param output 캡처한 표준 출력과 표준 오류
     * @return 줄마다 읽은 로그 이벤트
     */
    static List<JsonNode> parseAll(String output) {
        List<JsonNode> events = new ArrayList<>();
        for (String line : output.split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            JsonNode event = parse(line);
            for (String field : COMMON_TEXT_FIELDS) {
                assertThat(at(event, field).isTextual())
                        .as("공통 필드 %s가 문자열로 있어야 한다: %s", field, line)
                        .isTrue();
            }
            events.add(event);
        }
        return events;
    }

    /**
     * 한 줄을 JSON 객체로 읽는다.
     *
     * @param line 로그 한 줄
     * @return 읽은 JSON 객체
     */
    private static JsonNode parse(String line) {
        try {
            JsonNode event = MAPPER.readTree(line);
            if (event == null || !event.isObject()) {
                fail("로그 줄이 JSON 객체가 아니다: %s", line);
            }
            return event;
        } catch (JsonProcessingException exception) {
            return fail("로그 줄이 JSON이 아니다: %s", line);
        }
    }

    /**
     * 점으로 이어진 필드 이름으로 중첩된 값을 찾는다. {@code @timestamp}처럼 점이 없는 이름은 그대로 찾는다.
     *
     * @param event 로그 이벤트
     * @param field 필드 이름 (예: {@code trace.id})
     * @return 찾은 값. 없으면 missing 노드
     */
    static JsonNode at(JsonNode event, String field) {
        return event.at("/" + field.replace('.', '/'));
    }

    /**
     * 한 요청의 접근 로그만 고른다. 요청은 응답 헤더로 받은 traceId로 구분한다.
     *
     * @param events  로그 이벤트 전체
     * @param traceId 응답 헤더의 traceId
     * @return 그 요청의 접근 로그
     */
    static List<JsonNode> accessLogsOf(List<JsonNode> events, String traceId) {
        return events.stream()
                .filter(LogSchemaAssert::isAccessLog)
                .filter(event -> traceId.equals(at(event, "trace.id").asText()))
                .toList();
    }

    /**
     * 접근 로그인지 확인한다. 접근 로그는 고정된 메시지와 필터 로거로 구분한다.
     *
     * @param event 로그 이벤트
     * @return 접근 로그이면 true
     */
    static boolean isAccessLog(JsonNode event) {
        return ACCESS_LOG_MESSAGE.equals(at(event, "message").asText())
                && RequestLogFilter.class.getName().equals(at(event, "log.logger").asText());
    }

    /**
     * 접근 로그의 필수 필드가 정한 타입과 값으로 있는지 확인한다. 레벨은 상태 코드에서 정해진다.
     *
     * @param event  접근 로그
     * @param method 기대하는 HTTP 메서드
     * @param status 기대하는 응답 상태 코드
     */
    static void assertAccessLog(JsonNode event, String method, int status) {
        assertThat(at(event, "trace.id").asText()).matches(TRACE_ID_FORMAT);
        assertThat(at(event, "http.request.method").asText()).isEqualTo(method);
        assertThat(at(event, "http.route").isTextual()).isTrue();
        assertThat(at(event, "http.route").asText()).isNotBlank();
        assertThat(at(event, "http.response.status_code").isInt()).isTrue();
        assertThat(at(event, "http.response.status_code").asInt()).isEqualTo(status);
        assertThat(at(event, "event.duration").isIntegralNumber()).isTrue();
        assertThat(at(event, "event.duration").asLong()).isNotNegative();
        assertThat(at(event, "log.level").asText()).isEqualTo(levelOf(status));
    }

    /**
     * 상태 코드에 맞는 로그 레벨을 돌려준다. 스키마 문서의 레벨 규칙과 같다.
     *
     * @param status 응답 상태 코드
     * @return 로그 레벨 이름
     */
    private static String levelOf(int status) {
        if (status >= 500) {
            return "ERROR";
        }
        if (status >= 400) {
            return "WARN";
        }
        return "INFO";
    }

    /**
     * 본문 필드 셋이 모두 없는지 확인한다.
     *
     * @param event 접근 로그
     */
    static void assertNoBody(JsonNode event) {
        for (String field : BODY_FIELDS) {
            assertThat(at(event, field).isMissingNode())
                    .as("본문 필드 %s가 없어야 한다", field)
                    .isTrue();
        }
    }

    /**
     * 본문 필드 셋이 모두 정한 타입으로 있고, 주소와 본문이 기대한 값인지 확인한다.
     *
     * @param event 접근 로그
     * @param path  기대하는 요청 주소 (쿼리 제외)
     * @param body  기대하는 본문
     */
    static void assertBody(JsonNode event, String path, String body) {
        assertThat(at(event, "url.path").asText()).isEqualTo(path);
        assertThat(at(event, "http.request.body.content").isTextual()).isTrue();
        assertThat(at(event, "http.request.body.content").asText()).isEqualTo(body);
        assertThat(at(event, "http.request.body.truncated").isBoolean()).isTrue();
        assertThat(at(event, "http.request.body.truncated").asBoolean()).isFalse();
    }
}
