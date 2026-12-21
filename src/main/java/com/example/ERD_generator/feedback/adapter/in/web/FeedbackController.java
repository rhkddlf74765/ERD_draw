package com.example.ERD_generator.feedback.adapter.in.web;

import com.example.ERD_generator.feedback.application.port.in.SubmitFeedbackUseCase;
import com.example.ERD_generator.feedback.domain.FeedbackContent;
import com.example.ERD_generator.feedback.domain.FeedbackSender;
import com.example.ERD_generator.feedback.domain.FeedbackType;
import com.example.ERD_generator.user.UserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 문서 페이지 의견 위젯과 /feedback 양식이 보내는 의견을 받는다. 로그인하지 않아도 보낼 수 있다.
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Feedback", description = "Receives feedback from the docs pages and the feedback form.")
public class FeedbackController {

    private final SubmitFeedbackUseCase submitFeedback;

    /**
     * 의견을 받아 저장한다.
     * 응답에 의견 번호를 담지 않는다. 누구나 보낼 수 있어서 번호로 받은 의견 수를 알 수 있기 때문이다.
     *
     * 클라이언트 IP는 {@code getRemoteAddr}로 읽는다. 운영에서는 nginx가 넘긴 X-Forwarded-For를
     * 내장 Tomcat(server.forward-headers-strategy=native)이 내부 프록시에서 온 것만 믿고 반영한 값이다.
     *
     * 로그인한 회원이 보내면 회원 번호를 함께 남긴다. 토큰이 없거나 만료됐으면 비회원으로 받는다(보내기를 막지 않는다).
     *
     * @param request     의견 본문
     * @param userDetails 로그인한 회원. 로그인하지 않았으면 null
     * @param httpRequest 클라이언트 IP를 읽을 요청
     * @return 본문 없는 204
     * @throws IllegalArgumentException     종류를 알 수 없거나 의견 규칙을 어긴 경우 (400)
     * @throws com.example.ERD_generator.feedback.application.FeedbackRateLimitedException 같은 IP가 너무 많이 보낸 경우 (429)
     */
    @Operation(summary = "Send feedback")
    @PostMapping("/api/feedback")
    public ResponseEntity<Void> submit(
            @RequestBody FeedbackRequest request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest
    ) {
        Long userId = userDetails == null ? null : userDetails.getId();
        submitFeedback.submit(request.toContent(), FeedbackSender.from(userId), httpRequest.getRemoteAddr());
        return ResponseEntity.noContent().build();
    }

    /**
     * 의견 요청 본문. 화면의 {@code buildFeedbackPayload}가 만드는 형태와 같다.
     *
     * @param type       의견 종류 (bug, question, idea, docs, page)
     * @param message    사용자가 쓴 내용
     * @param email      답장 받을 이메일
     * @param pageUrl    의견을 보낸 화면의 주소
     * @param userAgent  브라우저와 운영체제
     * @param appVersion 앱 버전
     * @param helpful    문서 페이지 의견의 Yes/No
     */
    public record FeedbackRequest(
            String type,
            String message,
            String email,
            String pageUrl,
            String userAgent,
            String appVersion,
            Boolean helpful
    ) {

        /**
         * 요청 본문을 의견 내용으로 바꾼다.
         *
         * @return 의견 내용
         * @throws IllegalArgumentException 종류가 없거나 알 수 없는 경우
         */
        FeedbackContent toContent() {
            return new FeedbackContent(
                    FeedbackType.from(type), message, email, pageUrl, userAgent, appVersion, helpful);
        }
    }
}
