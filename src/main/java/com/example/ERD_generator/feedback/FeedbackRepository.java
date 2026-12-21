package com.example.ERD_generator.feedback;

import com.example.ERD_generator.feedback.domain.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 의견 Aggregate 저장소.
 */
public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
}
