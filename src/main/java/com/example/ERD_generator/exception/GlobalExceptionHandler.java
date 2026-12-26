package com.example.ERD_generator.exception;

import com.example.ERD_generator.auth.AuthStoreUnavailableException;
import com.example.ERD_generator.feedback.application.FeedbackRateLimitedException;
import com.example.ERD_generator.parser.error.DslSyntaxException;
import java.text.ParseException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String INTERNAL_SERVER_ERROR_MESSAGE = "Internal server error";
    private static final String UNCLASSIFIED_SYNTAX_ERROR_ID = "UNCLASSIFIED";

    @ExceptionHandler(BusinessException.class)
    protected ResponseEntity<ErrorResponse> handleBusinessException(BusinessException e) {
        log.warn("BusinessException: {} | Detail: {}", e.getErrorCode().getMessage(), e.getDetail());

        ErrorCode errorCode = e.getErrorCode();
        ErrorResponse response = ErrorResponse.of(errorCode, e.getDetail());
        return new ResponseEntity<>(response, errorCode.getStatus());
    }

    /**
     * DSL 문법 오류를 400으로 응답하고, 어떤 오류가 자주 나는지 셀 수 있도록 오류 ID를 로그에 남긴다.
     * 로그 형식은 {@code DslSyntaxError id=REL-06 | 메시지}로 고정한다. 배포 후 {@code grep -o 'DslSyntaxError id=[A-Z0-9-]*'}로 센다.
     * 아직 {@link DslSyntaxException}으로 옮기지 않은 오류는 ID 대신 {@code UNCLASSIFIED}로 남긴다.
     *
     * @param e 파싱 오류
     * @return 400과 파싱 오류 메시지
     */
    @ExceptionHandler(ParseException.class)
    protected ResponseEntity<SimpleMessageResponse> handleSyntaxError(ParseException e) {
        log.warn("DslSyntaxError id={} | {}", syntaxErrorIdOf(e), e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new SimpleMessageResponse(e.getMessage()));
    }

    /**
     * 파싱 오류의 문법 오류 정리 ID를 돌려준다.
     *
     * @param e 파싱 오류
     * @return 오류 ID. 아직 ID가 없는 오류면 {@code UNCLASSIFIED}
     */
    private String syntaxErrorIdOf(ParseException e) {
        if (e instanceof DslSyntaxException syntaxException) {
            return syntaxException.getErrorId();
        }
        return UNCLASSIFIED_SYNTAX_ERROR_ID;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    protected ResponseEntity<SimpleMessageResponse> handleBadRequest(Exception e) {
        log.warn("BadRequest: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new SimpleMessageResponse(e.getMessage()));
    }

    /**
     * 인증 저장소(Redis) 장애를 503으로 응답한다.
     * 401로 응답하면 프론트가 로그아웃으로 처리해 쿠키를 버리므로, 일시적인 장애임을 상태 코드로 구분한다.
     * 장애 동안 요청마다 같은 원인이 반복되므로 스택 없이 원인 한 줄만 남긴다.
     *
     * @param e 저장소 접근 실패
     * @return 503과 고정된 메시지
     */
    @ExceptionHandler(AuthStoreUnavailableException.class)
    protected ResponseEntity<SimpleMessageResponse> handleAuthStoreUnavailable(AuthStoreUnavailableException e) {
        log.error("AuthStoreUnavailable: {}", String.valueOf(e.getCause()));
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new SimpleMessageResponse("Authentication service is temporarily unavailable"));
    }

    /**
     * 의견을 너무 자주 보낸 요청을 429로 응답하고, 다시 보낼 수 있을 때까지 남은 초를 Retry-After에 담는다.
     *
     * @param e 의견 보내기 횟수 초과
     * @return 429와 고정된 메시지
     */
    @ExceptionHandler(FeedbackRateLimitedException.class)
    protected ResponseEntity<SimpleMessageResponse> handleFeedbackRateLimited(FeedbackRateLimitedException e) {
        log.warn("FeedbackRateLimited");
        long retryAfterSeconds = Math.max(1, Math.ceilDiv(e.retryAfter().toMillis(), 1000));
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds))
                .body(new SimpleMessageResponse("Too many feedback requests. Please try again later"));
    }

    /**
     * 요청 본문이나 경로·쿼리 값을 읽을 수 없는 클라이언트 오류를 400으로 응답한다.
     * Spring이 상태 코드를 정해 두지 않은 예외라 직접 400으로 정한다.
     * 예외 메시지에는 내부 타입 이름 등이 들어 있어 고정된 문구만 돌려준다.
     *
     * @param e 본문 파싱 실패 또는 값의 타입 변환 실패
     * @return 400과 원인을 짧게 설명하는 메시지
     */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    protected ResponseEntity<SimpleMessageResponse> handleUnreadableRequest(Exception e) {
        log.warn("UnreadableRequest: {}", e.getMessage());
        String message = "Malformed request body";
        if (e instanceof MethodArgumentTypeMismatchException mismatch) {
            message = "Invalid value for parameter '" + mismatch.getName() + "'";
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new SimpleMessageResponse(message));
    }

    /**
     * 위 핸들러가 처리하지 않은 예외를 응답으로 바꾼다.
     * Spring이 상태 코드를 정해 둔 예외(없는 경로 404, 허용되지 않은 메서드 405, 지원하지 않는 형식 415 등)는
     * 클라이언트 오류이므로 그 상태 코드를 그대로 돌려주고 경고 로그 한 줄만 남긴다.
     * 그 밖의 예외는 서버 오류로 보고 500을 돌려준다. 이때 예외 메시지에 SQL 문장 같은 내부 정보가
     * 들어 있을 수 있으므로 응답에는 고정된 문구만 담고, 자세한 내용은 로그에만 남긴다.
     *
     * @param e 처리되지 않은 예외
     * @return Spring이 정한 상태 코드와 메시지, 또는 500과 고정된 메시지
     */
    @ExceptionHandler(Exception.class)
    protected ResponseEntity<SimpleMessageResponse> handleUnexpectedException(Exception e) {
        if (e instanceof org.springframework.web.ErrorResponse springErrorResponse) {
            return toClientErrorResponse(e, springErrorResponse);
        }

        log.error("UnexpectedException", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new SimpleMessageResponse(INTERNAL_SERVER_ERROR_MESSAGE));
    }

    /**
     * Spring이 상태 코드를 정해 둔 예외를 그 상태 코드의 응답으로 바꾼다.
     * 메시지는 Spring이 만든 설명(예: "No static resource v3/api-docs.")을 쓰고, 없으면 상태 코드 이름을 쓴다.
     *
     * @param e                   원래 예외 (로그용)
     * @param springErrorResponse 상태 코드와 설명을 가진 Spring 예외
     * @return 예외가 정한 상태 코드와 메시지
     */
    private ResponseEntity<SimpleMessageResponse> toClientErrorResponse(
            Exception e,
            org.springframework.web.ErrorResponse springErrorResponse
    ) {
        HttpStatusCode status = springErrorResponse.getStatusCode();
        String detail = springErrorResponse.getBody().getDetail();
        String message = (detail == null || detail.isBlank()) ? status.toString() : detail;

        log.warn("ClientError {}: {}", status.value(), e.getMessage());
        return ResponseEntity.status(status)
                .body(new SimpleMessageResponse(message));
    }

    public record SimpleMessageResponse(String message) {
    }
}
