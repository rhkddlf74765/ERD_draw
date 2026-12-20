package com.example.ERD_generator.feedback;

/**
 * 화면이 보낸 의견 내용. 컨트롤러가 요청 본문을 이 형태로 바꿔 {@link Feedback#submit}에 넘긴다.
 * 값이 8개라 매개변수로 나열하지 않고 묶는다. 검증은 {@link Feedback#submit}이 한다.
 *
 * @param type         의견 종류
 * @param message      사용자가 쓴 내용
 * @param contactEmail 답장 받을 이메일
 * @param pageUrl      의견을 보낸 화면(또는 의견 대상 문서)의 주소
 * @param userAgent    브라우저와 운영체제
 * @param appVersion   앱 버전. 아직 화면이 알 방법이 없어 보통 null
 * @param dsl          첨부한 작업 공간의 DSL 줄
 * @param helpful      문서 페이지 의견일 때 Yes면 true, No면 false
 */
public record FeedbackContent(
        FeedbackType type,
        String message,
        String contactEmail,
        String pageUrl,
        String userAgent,
        String appVersion,
        String dsl,
        Boolean helpful
) {
}
