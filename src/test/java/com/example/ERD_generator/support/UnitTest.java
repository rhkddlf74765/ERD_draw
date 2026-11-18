package com.example.ERD_generator.support;

import org.junit.jupiter.api.Tag;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 단위 테스트 클래스에 붙여 JUnit 태그 {@code unit}을 부여한다.
 * Spring 컨텍스트나 DB 없이 실행되는 테스트가 대상이며, CI는 이 태그로 단위 테스트만 골라 실행한다.
 * {@link Inherited}이므로 하위 클래스에도 같은 태그가 적용된다.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Tag("unit")
public @interface UnitTest {
}
