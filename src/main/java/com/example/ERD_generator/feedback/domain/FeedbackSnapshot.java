package com.example.ERD_generator.feedback.domain;

import java.time.Instant;

/**
 * 저장소와 의견 사이에서 옮기는 의견의 상태. 값이 없는 항목은 null이다.
 * 의견({@link Feedback#snapshot})이 만들고, 저장소 어댑터가 읽어 컬럼에 옮긴다.
 * 되살릴 때는 {@link Feedback#restore}에 넘긴다. 값이 11개라 매개변수 대신 묶는다.
 *
 * @param id           의견 번호. 저장 전이면 null
 * @param type         의견 종류
 * @param message      내용
 * @param contactEmail 답장 이메일
 * @param pageUrl      의견을 보낸 화면 주소
 * @param userAgent    브라우저 정보
 * @param appVersion   앱 버전
 * @param userId       보낸 회원 번호. 비회원이면 null
 * @param helpful      문서 페이지 의견의 Yes/No
 * @param createdAt    받은 시각
 * @param notifiedAt   운영자에게 알린 시각
 */
public record FeedbackSnapshot(
        Long id,
        FeedbackType type,
        String message,
        String contactEmail,
        String pageUrl,
        String userAgent,
        String appVersion,
        Long userId,
        Boolean helpful,
        Instant createdAt,
        Instant notifiedAt
) {
}
