package com.example.ERD_generator.log;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 이 컨트롤러 메서드로 들어온 요청이 실패(4xx, 5xx)하면 {@link RequestLogFilter}가 결과 줄에 실제 주소와 요청 본문을 함께 남긴다.
 * 실패한 입력을 그대로 다시 넣어 오류를 재현하기 위해서다. 붙이지 않은 메서드는 본문을 남기지 않는다.
 *
 * 필터는 {@code /api/workspaces} 아래 쓰기 요청(POST, PUT, PATCH, DELETE)의 본문만 담아 두므로, 그 밖의 경로에 붙이면 효과가 없다.
 * 비밀번호, 연락처, 자유 서술처럼 로그에 남으면 안 되는 값을 받는 메서드에는 붙이지 않는다.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogBodyOnFailure {
}
