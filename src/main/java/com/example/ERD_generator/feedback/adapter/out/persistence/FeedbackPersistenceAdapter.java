package com.example.ERD_generator.feedback.adapter.out.persistence;

import com.example.ERD_generator.feedback.application.port.out.FeedbackStore;
import com.example.ERD_generator.feedback.domain.Feedback;
import com.example.ERD_generator.feedback.domain.FeedbackSnapshot;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 의견을 JPA로 저장하고 읽는 어댑터. 의견과 행 사이는 {@link FeedbackSnapshot}으로만 옮긴다.
 */
@Component
@RequiredArgsConstructor
class FeedbackPersistenceAdapter implements FeedbackStore {

    private final FeedbackJpaRepository repository;

    /**
     * 새 의견을 행으로 저장한다.
     *
     * @param feedback 아직 저장하지 않은 의견
     * @return DB가 정한 의견 번호
     * @throws IllegalArgumentException 이미 번호가 있는 의견인 경우
     */
    @Override
    public Long save(Feedback feedback) {
        FeedbackSnapshot snapshot = feedback.snapshot();
        if (snapshot.id() != null) {
            throw new IllegalArgumentException("Feedback is already saved: " + snapshot.id());
        }
        return repository.save(FeedbackJpaEntity.newRow(snapshot)).getId();
    }

    /**
     * 번호로 행을 읽어 의견으로 되살린다.
     *
     * @param feedbackId 의견 번호
     * @return 의견. 없으면 빈 값
     */
    @Override
    public Optional<Feedback> findById(Long feedbackId) {
        return repository.findById(feedbackId).map(row -> Feedback.restore(row.toSnapshot()));
    }

    /**
     * 의견의 알린 시각을 UPDATE 한 번으로 기록한다. 행을 읽어 고치지 않으므로 변경 감지에 기대지 않는다.
     *
     * @param feedback 알린 시각을 표시한 의견
     * @throws IllegalArgumentException 번호가 없거나 알린 시각이 없는 의견인 경우
     */
    @Override
    @Transactional
    public void recordNotified(Feedback feedback) {
        FeedbackSnapshot snapshot = feedback.snapshot();
        if (snapshot.id() == null || snapshot.notifiedAt() == null) {
            throw new IllegalArgumentException("Only a saved and notified feedback can be recorded");
        }
        repository.markNotified(snapshot.id(), snapshot.notifiedAt());
    }
}
