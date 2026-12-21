package com.example.ERD_generator.feedback.application.port.out;

import com.example.ERD_generator.feedback.domain.Feedback;
import java.util.Optional;

/**
 * 의견을 저장하고 읽는 출력 포트. 저장 방식(JPA 등)은 어댑터가 정한다.
 * 의견은 받은 뒤 내용이 바뀌지 않으므로, 바뀌는 값인 알린 시각만 따로 기록한다.
 */
public interface FeedbackStore {

    /**
     * 새 의견을 저장한다.
     *
     * @param feedback 아직 저장하지 않은 의견
     * @return 저장소가 정한 의견 번호
     */
    Long save(Feedback feedback);

    /**
     * 번호로 의견을 읽는다.
     *
     * @param feedbackId 의견 번호
     * @return 의견. 없으면 빈 값
     */
    Optional<Feedback> findById(Long feedbackId);

    /**
     * 의견을 알린 시각을 기록한다. 이미 기록된 의견이면 처음 시각을 유지한다.
     * 동시에 두 번 기록해도 먼저 기록한 시각이 남는다.
     *
     * @param feedback 알린 시각을 표시한 의견
     */
    void recordNotified(Feedback feedback);
}
