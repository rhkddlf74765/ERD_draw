package com.example.ERD_generator.support;

import org.junit.jupiter.api.Tag;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 통합 테스트 클래스에 붙여 JUnit 태그 {@code integration}을 부여한다.
 * Spring 컨텍스트를 띄우거나 DB(Testcontainers PostgreSQL, 내장 H2)를 쓰는 테스트가 대상이다.
 * {@link Inherited}이므로 {@link AbstractIntegrationTest}에 붙이면 이를 상속한 테스트에도 적용된다.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Tag("integration")
public @interface IntegrationTest {
}
