package com.example.ERD_generator.log;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.support.UnitTest;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Controller;
import org.springframework.util.ClassUtils;

@UnitTest
@DisplayName("실패 시 본문을 남기는 API 목록")
class LogBodyOnFailureTargetsTest {

    /** 본문을 남기기로 정한 메서드. 바꾸면 docs/LOG_SCHEMA.md의 대상 목록도 함께 고친다 */
    private static final Set<String> EXPECTED = Set.of(
            "WorkspaceSchemaCommandController#upsertLine",
            "WorkspaceSchemaCommandController#deleteLine",
            "WorkSpaceController#create",
            "WorkSpaceController#update",
            "ErDiagramController#moveNode",
            "ErDiagramController#saveErdCanvasViewport",
            "RelationalDiagramController#moveNode",
            "RelationalDiagramController#changeNodeStyle",
            "RelationalDiagramController#changeRelationalCanvasViewport",
            "ErdDiagramStyleController#changeTypeStyle",
            "ErdDiagramStyleController#createFavoriteStyle"
    );

    @Test
    @DisplayName("본문을 남기는 메서드는 정해 둔 11개뿐이다")
    void onlyAgreedMethodsAreAnnotated() {
        // given
        Set<String> annotated = annotatedControllerMethods();

        // when & then
        assertThat(annotated).containsExactlyInAnyOrderElementsOf(EXPECTED);
    }

    @Test
    @DisplayName("비밀번호, 이메일, 자유 서술을 받는 가입, 로그인, 의견 보내기는 본문을 남기지 않는다")
    void sensitiveEndpointsAreNotAnnotated() {
        // given
        Set<String> annotated = annotatedControllerMethods();

        // when & then
        assertThat(annotated).doesNotContain(
                "AuthController#signup",
                "AuthController#handleLogin",
                "FeedbackController#submit");
    }

    /**
     * 애플리케이션의 모든 컨트롤러에서 {@link LogBodyOnFailure}가 붙은 메서드를 찾는다.
     *
     * @return {@code 클래스 이름#메서드 이름} 목록
     */
    private Set<String> annotatedControllerMethods() {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Controller.class));
        return scanner.findCandidateComponents("com.example.ERD_generator").stream()
                .map(BeanDefinition::getBeanClassName)
                .map(name -> ClassUtils.resolveClassName(name, getClass().getClassLoader()))
                .flatMap(type -> Arrays.stream(type.getDeclaredMethods()))
                .filter(method -> method.isAnnotationPresent(LogBodyOnFailure.class))
                .map(this::nameOf)
                .collect(Collectors.toSet());
    }

    /**
     * 메서드를 {@code 클래스 이름#메서드 이름}으로 나타낸다.
     *
     * @param method 메서드
     * @return 클래스와 메서드 이름
     */
    private String nameOf(Method method) {
        return method.getDeclaringClass().getSimpleName() + "#" + method.getName();
    }
}
