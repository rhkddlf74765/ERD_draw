package com.example.ERD_generator.feedback.domain;

import java.util.Objects;

/**
 * 의견을 보낸 사람. 로그인한 회원이면 회원 번호를, 아니면 비회원 상태를 나타낸다.
 * 의견을 받은 운영자가 보낸 회원을 찾아 그 회원의 작업 공간에서 문제를 재현할 수 있게 하기 위해 남긴다.
 * 회원은 다른 Aggregate이므로 객체가 아니라 번호로만 가리킨다.
 */
public final class FeedbackSender {

    /** 로그인하지 않고 보낸 의견 */
    private static final FeedbackSender GUEST = new FeedbackSender(null);

    /** 회원 번호. 비회원이면 null이며 이 클래스 밖으로 null을 내보내지 않는다 */
    private final Long userId;

    /**
     * 회원 번호로 보낸 사람을 만든다.
     *
     * @param userId 회원 번호. 비회원이면 null
     */
    private FeedbackSender(Long userId) {
        this.userId = userId;
    }

    /**
     * 요청한 사람으로 보낸 사람을 만든다.
     *
     * @param userId 로그인한 회원의 번호. 로그인하지 않았으면 null
     * @return 회원, 또는 비회원
     */
    public static FeedbackSender from(Long userId) {
        if (userId == null) {
            return GUEST;
        }
        return new FeedbackSender(userId);
    }

    /**
     * 저장된 회원 번호로 보낸 사람을 되살린다. {@link Feedback#restore}만 부른다.
     * 회원이 탈퇴하면 DB가 번호를 지우므로(ON DELETE SET NULL) 비회원으로 되살아난다.
     *
     * @param stored 저장된 회원 번호. 비회원이거나 탈퇴했으면 null
     * @return 회원, 또는 비회원
     */
    static FeedbackSender restore(Long stored) {
        return from(stored);
    }

    /**
     * 회원 번호를 돌려주고, 비회원이면 대신할 값을 돌려준다.
     *
     * @param fallback 비회원일 때 쓸 값
     * @return 회원 번호, 또는 대신할 값
     */
    public Long userIdOr(Long fallback) {
        if (userId == null) {
            return fallback;
        }
        return userId;
    }

    /**
     * 운영자가 읽을 보낸 사람 표시를 만든다.
     *
     * @return "회원 #번호" 또는 "비회원"
     */
    String describe() {
        if (userId == null) {
            return "비회원";
        }
        return "회원 #" + userId;
    }

    /**
     * 같은 회원(또는 둘 다 비회원)이면 같다고 본다.
     *
     * @param other 비교할 객체
     * @return 같은 회원이면 true
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof FeedbackSender that)) {
            return false;
        }
        return Objects.equals(userId, that.userId);
    }

    /**
     * 회원 번호로 해시를 만든다.
     *
     * @return 해시 값
     */
    @Override
    public int hashCode() {
        return Objects.hashCode(userId);
    }
}
