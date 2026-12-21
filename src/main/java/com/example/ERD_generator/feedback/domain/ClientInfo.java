package com.example.ERD_generator.feedback.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * 의견을 보낸 환경 정보(브라우저와 앱 버전). 사용자가 쓴 값이 아니라 화면이 자동으로 붙이는 값이다.
 * 사용자가 고칠 수 없는 값이라 거부하지 않고 상한까지만 남긴다.
 * 값이 없는 상태도 이 객체가 표현하므로 의견은 null을 다루지 않는다.
 */
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ClientInfo {

    static final int MAX_USER_AGENT_LENGTH = 512;
    static final int MAX_APP_VERSION_LENGTH = 50;

    @Column(name = "user_agent", length = MAX_USER_AGENT_LENGTH)
    private String userAgent;

    @Column(name = "app_version", length = MAX_APP_VERSION_LENGTH)
    private String appVersion;

    /**
     * 정리를 마친 값으로 만든다. 외부에서는 {@link #of}로만 만든다.
     *
     * @param userAgent  정리한 브라우저 정보. 없으면 null
     * @param appVersion 정리한 앱 버전. 없으면 null
     */
    private ClientInfo(String userAgent, String appVersion) {
        this.userAgent = userAgent;
        this.appVersion = appVersion;
    }

    /**
     * 화면이 붙인 환경 정보를 받는다. 앞뒤 공백을 지우고, 비었으면 없는 값으로 보고, 상한을 넘으면 자른다.
     *
     * @param userAgent  브라우저와 운영체제. 없으면 null
     * @param appVersion 앱 버전. 아직 화면이 알 방법이 없어 보통 null
     * @return 환경 정보
     */
    public static ClientInfo of(String userAgent, String appVersion) {
        return new ClientInfo(
                truncated(userAgent, MAX_USER_AGENT_LENGTH),
                truncated(appVersion, MAX_APP_VERSION_LENGTH)
        );
    }

    /**
     * DB에서 읽은 환경 정보를 받는다. JPA는 두 컬럼이 모두 NULL이면 이 객체 대신 null을 넣으므로,
     * 그때는 값이 없는 상태로 바꾼다. 한 컬럼짜리 값처럼 변환기를 쓸 수 없어 읽은 뒤에 맞춘다.
     *
     * @param loaded JPA가 채운 값. 두 컬럼이 모두 NULL이었으면 null
     * @return 환경 정보, 또는 값이 없는 상태
     */
    static ClientInfo loaded(ClientInfo loaded) {
        if (loaded == null) {
            return new ClientInfo(null, null);
        }
        return loaded;
    }

    /**
     * 브라우저 정보를 돌려주고, 없으면 대신 쓸 값을 돌려준다.
     *
     * @param fallback 없을 때 쓸 값
     * @return 브라우저 정보 또는 대신 쓸 값
     */
    public String userAgentOr(String fallback) {
        if (userAgent == null) {
            return fallback;
        }
        return userAgent;
    }

    /**
     * 앱 버전을 돌려주고, 없으면 대신 쓸 값을 돌려준다.
     *
     * @param fallback 없을 때 쓸 값
     * @return 앱 버전 또는 대신 쓸 값
     */
    public String appVersionOr(String fallback) {
        if (appVersion == null) {
            return fallback;
        }
        return appVersion;
    }

    /**
     * 앞뒤 공백을 지우고 상한까지만 남긴다. 비었으면 null이다.
     *
     * @param raw 화면이 보낸 값. 없으면 null
     * @param max 최대 글자 수
     * @return 정리한 값, 또는 null
     */
    private static String truncated(String raw, int max) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.strip();
        if (value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }
}
