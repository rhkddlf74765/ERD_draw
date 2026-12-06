package com.example.ERD_generator.exception;

import com.example.ERD_generator.exception.GlobalExceptionHandler.SimpleMessageResponse;
import com.example.ERD_generator.parser.error.DslSyntaxErrors;
import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.text.ParseException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("전역 예외 처리")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("없는 경로를 요청하면 404로 응답한다")
    void respondsNotFoundForMissingResource() throws Exception {
        // given
        NoResourceFoundException exception = new NoResourceFoundException(HttpMethod.GET, "v3/api-docs");

        // when
        ResponseEntity<SimpleMessageResponse> response = handler.handleUnexpectedException(exception);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("허용되지 않은 HTTP 메서드로 요청하면 405로 응답한다")
    void respondsMethodNotAllowedForUnsupportedMethod() {
        // given
        HttpRequestMethodNotSupportedException exception =
                new HttpRequestMethodNotSupportedException("POST", List.of("GET"));

        // when
        ResponseEntity<SimpleMessageResponse> response = handler.handleUnexpectedException(exception);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
    }

    @Test
    @DisplayName("요청 본문을 읽을 수 없으면 400으로 응답하고 내부 파싱 메시지는 돌려주지 않는다")
    void respondsBadRequestForUnreadableBody() {
        // given
        HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
                "JSON parse error: Cannot deserialize value of type `java.lang.Long`",
                new MockHttpInputMessage(new byte[0])
        );

        // when
        ResponseEntity<SimpleMessageResponse> response = handler.handleUnreadableRequest(exception);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).isEqualTo("Malformed request body");
    }

    @Test
    @DisplayName("구현되지 않은 SQL 방언이면 400과 D001, 어떤 방언인지 담은 메시지로 응답한다")
    void unsupportedSqlDialectRespondsBadRequest() {
        // given
        UnsupportedSqlDialectException exception =
                new UnsupportedSqlDialectException(com.example.ERD_generator.sql.domain.dialect.SqlDialect.MYSQL);

        // when
        ResponseEntity<ErrorResponse> response = handler.handleBusinessException(exception);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getCode()).isEqualTo("D001");
        assertThat(response.getBody().getMessage()).isEqualTo("Unsupported SQL dialect: MYSQL");
    }

    @Test
    @DisplayName("관계에 참여하는 엔티티에 PK가 없으면 400과 R001, 엔티티 이름과 고치는 방법을 담은 메시지로 응답한다")
    void missingPrimaryKeyRespondsBadRequest() {
        // given
        MissingPrimaryKeyException exception = new MissingPrimaryKeyException("Student");

        // when
        ResponseEntity<ErrorResponse> response = handler.handleBusinessException(exception);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getCode()).isEqualTo("R001");
        assertThat(response.getBody().getMessage())
                .isEqualTo("Entity 'Student' has no primary key, so its relationship cannot be turned into tables. Add PK to one of its attributes.");
    }

    @Test
    @DisplayName("예상하지 못한 예외는 500으로 응답하고 예외 메시지를 돌려주지 않는다")
    void respondsInternalServerErrorWithoutLeakingMessage() {
        // given
        IllegalStateException exception =
                new IllegalStateException("could not execute statement: insert into erd.users ...");

        // when
        ResponseEntity<SimpleMessageResponse> response = handler.handleUnexpectedException(exception);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().message()).isEqualTo("Internal server error");
    }

    @Test
    @DisplayName("비즈니스 예외는 에러 코드에 정해진 상태 코드로 응답한다")
    void respondsWithStatusOfBusinessErrorCode() {
        // given
        EntryNotFoundException exception = new EntryNotFoundException(ErrorCode.SCHEMA_NOT_FOUND);

        // when
        ResponseEntity<ErrorResponse> response = handler.handleBusinessException(exception);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("중복 이름 오류는 409로 응답하고 상세 메시지를 돌려준다")
    void respondsConflictForDuplicateName() {
        // given
        BusinessException exception = new BusinessException(
                "EntityType with name Customer already exists", ErrorCode.DUPLICATE_ENTITYTYPE_NAME);

        // when
        ResponseEntity<ErrorResponse> response = handler.handleBusinessException(exception);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getMessage()).isEqualTo("EntityType with name Customer already exists");
    }

    @Nested
    @DisplayName("DSL 문법 오류")
    @ExtendWith(OutputCaptureExtension.class)
    class SyntaxError {

        @Test
        @DisplayName("문법 오류는 메시지를 그대로 담아 400으로 응답한다")
        void respondsBadRequestWithMessage() {
            // given
            ParseException exception = DslSyntaxErrors.missingCardinality("B").withLineNumber(3);

            // when
            ResponseEntity<SimpleMessageResponse> response = handler.handleSyntaxError(exception);

            // then
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(response.getBody().message())
                    .isEqualTo("[Line 3] Cardinality (ONE or MANY) is missing for participant 'B'");
        }

        @Test
        @DisplayName("오류 ID가 있는 문법 오류는 셀 수 있는 형식으로 ID를 로그에 남긴다")
        void logsErrorId(CapturedOutput output) {
            // given
            ParseException exception = DslSyntaxErrors.missingCardinality("B").withLineNumber(3);

            // when
            handler.handleSyntaxError(exception);

            // then
            assertThat(output.getOut()).contains("DslSyntaxError id=REL-06 | ");
        }

        @Test
        @DisplayName("아직 오류 ID가 없는 파싱 오류는 UNCLASSIFIED로 로그에 남긴다")
        void logsUnclassifiedWithoutErrorId(CapturedOutput output) {
            // given
            ParseException exception = new ParseException("[Line 1] Invalid token type IDENTIFIER", 0);

            // when
            handler.handleSyntaxError(exception);

            // then
            assertThat(output.getOut()).contains("DslSyntaxError id=UNCLASSIFIED | ");
        }
    }
}
