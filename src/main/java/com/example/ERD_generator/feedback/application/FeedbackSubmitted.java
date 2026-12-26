package com.example.ERD_generator.feedback.application;

/**
 * 의견을 저장했다는 이벤트. 커밋 뒤 운영자에게 알리는 데 쓴다.
 * 엔티티 대신 번호만 담는다. 이벤트는 다른 스레드에서 처리되므로, 처리하는 쪽이 자기 트랜잭션에서 다시 읽는다.
 *
 * @param feedbackId 저장한 의견의 번호
 */
public record FeedbackSubmitted(Long feedbackId) {
}
