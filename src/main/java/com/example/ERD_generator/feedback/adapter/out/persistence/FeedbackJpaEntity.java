package com.example.ERD_generator.feedback.adapter.out.persistence;

import com.example.ERD_generator.feedback.domain.FeedbackSnapshot;
import com.example.ERD_generator.feedback.domain.FeedbackType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * feedback 테이블의 한 행. 컬럼을 그대로 담을 뿐 규칙은 없다. 규칙은 도메인의 의견이 지킨다.
 * 컬럼 길이는 V4 마이그레이션과 같게 적어 둔다(ddl-auto=validate가 비교한다).
 */
@Entity
@Getter(AccessLevel.PACKAGE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "feedback")
class FeedbackJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FeedbackType type;

    @Column(length = 5000)
    private String message;

    @Column(name = "contact_email", length = 254)
    private String contactEmail;

    @Column(name = "page_url", nullable = false, length = 2048)
    private String pageUrl;

    @Column(name = "user_agent", length = 512)
    private String userAgent;

    @Column(name = "app_version", length = 50)
    private String appVersion;

    /** 보낸 회원 번호. 회원 Aggregate를 번호로만 가리킨다 */
    @Column(name = "user_id")
    private Long userId;

    private Boolean helpful;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "notified_at")
    private Instant notifiedAt;

    /**
     * 새로 저장할 의견의 상태로 행을 만든다. 번호는 DB가 정한다.
     *
     * @param snapshot 저장 전 의견의 상태
     */
    private FeedbackJpaEntity(FeedbackSnapshot snapshot) {
        this.type = snapshot.type();
        this.message = snapshot.message();
        this.contactEmail = snapshot.contactEmail();
        this.pageUrl = snapshot.pageUrl();
        this.userAgent = snapshot.userAgent();
        this.appVersion = snapshot.appVersion();
        this.userId = snapshot.userId();
        this.helpful = snapshot.helpful();
        this.createdAt = snapshot.createdAt();
        this.notifiedAt = snapshot.notifiedAt();
    }

    /**
     * 새 의견의 상태로 저장할 행을 만든다.
     *
     * @param snapshot 저장 전 의견의 상태
     * @return 저장할 행
     */
    static FeedbackJpaEntity newRow(FeedbackSnapshot snapshot) {
        return new FeedbackJpaEntity(snapshot);
    }

    /**
     * 행을 의견의 상태로 옮긴다.
     *
     * @return 의견을 되살릴 상태
     */
    FeedbackSnapshot toSnapshot() {
        return new FeedbackSnapshot(
                id, type, message, contactEmail, pageUrl, userAgent, appVersion, userId, helpful, createdAt,
                notifiedAt);
    }
}
