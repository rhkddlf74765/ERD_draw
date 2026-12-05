package com.example.ERD_generator.auth;

import java.nio.charset.StandardCharsets;
import org.springframework.web.util.UriUtils;

/**
 * 로그인 뒤 돌아갈 경로. 같은 사이트 안의 화면 경로만 담는다.
 *
 * <p>로그인 화면은 {@code returnTo}로 받은 값을 그대로 redirect에 쓰므로, 임의 주소를 받으면
 * 로그인 뒤 다른 사이트로 보내는 open redirect가 된다. 그래서 아래 조건을 모두 만족할 때만 받고,
 * 아니면 기본 경로({@value #DEFAULT_PATH})를 쓴다.</p>
 * <ul>
 *   <li>{@code /}로 시작한다. {@code //}나 {@code /\}로 시작하면 브라우저가 다른 사이트 주소로 해석하므로 받지 않는다.</li>
 *   <li>역슬래시, 제어 문자(줄바꿈 등), 중괄호가 없다. 중괄호는 Spring이 redirect 주소를 URI 템플릿으로 해석해 실패할 수 있다.</li>
 *   <li>로그인·회원가입 화면이나 API가 아니다. 로그인 뒤 다시 로그인 화면이나 JSON 응답으로 가지 않게 하기 위해서다.</li>
 * </ul>
 * 어떤 화면인지는 알지 않는다. 화면 주소는 로그인 화면으로 보내는 쪽(화면 JS, 보안 처리기)이 정한다.
 * 생성자를 숨겨 검증하지 않은 값으로 만들 수 없게 한다.
 */
public final class ReturnPath {

    /** 돌아갈 곳이 없거나 받을 수 없는 값일 때 쓰는 경로 */
    public static final String DEFAULT_PATH = "/workspace/select";

    private static final int MAX_LENGTH = 2048;
    private static final String[] BLOCKED_PREFIXES = {"/login", "/signup", "/api/"};

    private final String value;

    /**
     * 검증을 통과한 경로로 만든다. {@link #of(String)}로만 만든다.
     *
     * @param value 검증을 통과한 경로(쿼리 포함)
     */
    private ReturnPath(String value) {
        this.value = value;
    }

    /**
     * 받은 값을 검증해 돌아갈 경로를 만든다. 받을 수 없는 값이면 기본 경로를 쓴다.
     *
     * @param raw 요청에 담긴 {@code returnTo} 값. 없으면 null
     * @return 같은 사이트 경로면 그 값, 아니면 기본 경로
     */
    public static ReturnPath of(String raw) {
        if (isSafe(raw)) {
            return new ReturnPath(raw);
        }
        return new ReturnPath(DEFAULT_PATH);
    }

    /**
     * 돌아갈 경로를 돌려준다.
     *
     * @return 쿼리를 포함한 경로
     */
    public String value() {
        return value;
    }

    /**
     * 기본 경로인지 확인한다. 기본 경로는 주소에 붙이지 않아도 같은 결과이므로, 주소를 짧게 유지할 때 쓴다.
     *
     * @return 기본 경로이면 true
     */
    public boolean isDefault() {
        return DEFAULT_PATH.equals(value);
    }

    /**
     * 이 경로를 쿼리 파라미터 값으로 넣을 수 있게 인코딩한다.
     *
     * @return {@code &}, {@code =} 등을 인코딩한 값
     */
    public String encoded() {
        return UriUtils.encodeQueryParam(value, StandardCharsets.UTF_8);
    }

    /**
     * 돌아갈 경로로 받아도 되는 값인지 확인한다.
     *
     * @param raw 요청에 담긴 값
     * @return 같은 사이트의 화면 경로이면 true
     */
    private static boolean isSafe(String raw) {
        if (raw == null || raw.isEmpty() || raw.length() > MAX_LENGTH) {
            return false;
        }
        if (raw.charAt(0) != '/' || raw.startsWith("//")) {
            return false;
        }
        if (raw.chars().anyMatch(ReturnPath::isForbiddenChar)) {
            return false;
        }
        for (String prefix : BLOCKED_PREFIXES) {
            if (raw.startsWith(prefix)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 경로에 있으면 안 되는 문자인지 확인한다.
     *
     * @param c 문자
     * @return 역슬래시, 제어 문자, 중괄호이면 true
     */
    private static boolean isForbiddenChar(int c) {
        return c == '\\' || c == '{' || c == '}' || Character.isISOControl(c);
    }
}
