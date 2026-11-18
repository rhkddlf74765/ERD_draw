package com.example.ERD_generator.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.platform.commons.support.AnnotationSupport;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.util.ClassUtils;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CI는 JUnit 태그로 테스트를 골라 workflow별로 실행한다 (CI 정책 2.0.0).
 * 태그가 없는 테스트 클래스는 어느 workflow에서도 실행되지 않아 CI가 "통과"로 보이므로,
 * 모든 테스트 클래스에 태그가 있는지 이 테스트로 검사한다.
 */
@UnitTest
@DisplayName("테스트 태그 규칙")
class TestTagCoverageTest {

    private static final String BASE_PACKAGE = "com.example.ERD_generator";

    private static final List<String> TEST_METHOD_ANNOTATIONS = List.of(
            "org.junit.jupiter.api.Test",
            "org.junit.jupiter.api.RepeatedTest",
            "org.junit.jupiter.api.TestFactory",
            "org.junit.jupiter.api.TestTemplate",
            "org.junit.jupiter.params.ParameterizedTest"
    );

    @Test
    @DisplayName("모든 테스트 클래스에는 실행할 workflow를 정하는 태그가 있다")
    void everyTestClassHasTag() {
        // given
        List<Class<?>> testClasses = findTestClasses();

        // when
        List<String> untagged = testClasses.stream()
                .filter(testClass -> AnnotationSupport.findRepeatableAnnotations(testClass, Tag.class).isEmpty())
                .map(Class::getName)
                .toList();

        // then
        assertThat(testClasses).isNotEmpty();
        assertThat(untagged)
                .as("@UnitTest 또는 @IntegrationTest를 붙이거나 AbstractIntegrationTest를 상속해야 한다")
                .isEmpty();
    }

    /**
     * 기본 패키지 아래에서 테스트 메서드를 가진 최상위 클래스를 모두 찾는다.
     * 중첩 클래스(@Nested)는 바깥 클래스의 태그를 함께 적용받으므로 대상에서 뺀다.
     *
     * @return 테스트 메서드를 하나 이상 가진 클래스 목록
     */
    private List<Class<?>> findTestClasses() {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter((reader, factory) -> hasTestMethod(reader.getAnnotationMetadata()));

        Set<BeanDefinition> candidates = scanner.findCandidateComponents(BASE_PACKAGE);
        return candidates.stream()
                .<Class<?>>map(candidate -> ClassUtils.resolveClassName(
                        candidate.getBeanClassName(), getClass().getClassLoader()))
                .toList();
    }

    /**
     * 클래스에 JUnit 테스트 메서드가 하나라도 선언되어 있는지 확인한다.
     *
     * @param metadata 검사할 클래스의 애너테이션 메타데이터
     * @return 테스트 메서드 애너테이션이 붙은 메서드가 있으면 true
     */
    private boolean hasTestMethod(AnnotationMetadata metadata) {
        return TEST_METHOD_ANNOTATIONS.stream().anyMatch(metadata::hasAnnotatedMethods);
    }
}
