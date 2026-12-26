package com.example.ERD_generator.feedback.adapter.out.persistence;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * feedback 테이블의 Spring Data 저장소. {@link FeedbackPersistenceAdapter}만 쓴다.
 * 테스트가 행 수를 셀 수 있도록 public으로 둔다.
 */
public interface FeedbackJpaRepository extends JpaRepository<FeedbackJpaEntity, Long> {

    /**
     * 아직 알린 시각이 없는 행에만 알린 시각을 쓴다. 이미 있으면 바꾸지 않는다.
     *
     * @param feedbackId 의견 번호
     * @param notifiedAt 알린 시각
     * @return 바뀐 행 수(0 또는 1)
     */
    @Modifying
    @Query("update FeedbackJpaEntity f set f.notifiedAt = :notifiedAt where f.id = :id and f.notifiedAt is null")
    int markNotified(@Param("id") Long feedbackId, @Param("notifiedAt") Instant notifiedAt);
}
