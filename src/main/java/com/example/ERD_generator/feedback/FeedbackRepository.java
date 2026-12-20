package com.example.ERD_generator.feedback;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 의견 Aggregate 저장소.
 */
public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
}
