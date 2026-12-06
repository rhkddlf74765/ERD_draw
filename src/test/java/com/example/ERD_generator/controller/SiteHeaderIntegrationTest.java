package com.example.ERD_generator.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * 실제 보안 필터 체인과 Thymeleaf 렌더링을 거쳐, 화면마다 같은 상단 메뉴가 붙고 화면에 맞는 버튼만 보이는지 검증한다.
 */
@DisplayName("상단 메뉴")
class SiteHeaderIntegrationTest extends AbstractIntegrationTest {

    private static final String GITHUB_URL = "https://github.com/rhkddlf74765/ERD_draw";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/docs", "/login", "/signup", "/workspace/select"})
    @DisplayName("모든 화면에 홈, Docs, GitHub 링크가 있다")
    void everyPageHasHomeDocsAndGithub(String path) throws Exception {
        // when
        String header = headerOf(path);

        // then
        assertThat(header)
                .contains("class=\"landing-brand\" href=\"/\"")
                .contains("href=\"/docs\"")
                .contains("href=\"" + GITHUB_URL + "\"");
    }

    @Nested
    @DisplayName("Workspaces 링크")
    class WorkspacesLink {

        @ParameterizedTest
        @ValueSource(strings = {"/", "/docs"})
        @DisplayName("첫 화면과 문서에는 Workspaces 링크가 있다")
        void publicPagesHaveWorkspaces(String path) throws Exception {
            // when
            String header = headerOf(path);

            // then
            assertThat(header).contains(">Workspaces</a>");
        }

        @ParameterizedTest
        @ValueSource(strings = {"/login", "/signup", "/workspace/select"})
        @DisplayName("로그인, 회원가입, 작업 공간 선택 화면에는 Workspaces 링크가 없다")
        void entryPagesHaveNoWorkspaces(String path) throws Exception {
            // when
            String header = headerOf(path);

            // then
            assertThat(header).doesNotContain("Workspaces");
        }
    }

    @Nested
    @DisplayName("오른쪽 버튼")
    class RightActions {

        @Test
        @DisplayName("로그인 화면에는 돌아갈 경로를 넘기는 Sign up만 있다")
        void loginPageHasSignUp() throws Exception {
            // when
            String header = headerOf("/login?returnTo=/docs");

            // then
            assertThat(header)
                    .contains("href=\"/signup?returnTo=/docs\"")
                    .doesNotContain(">Log in</a>")
                    .doesNotContain("Log out");
        }

        @Test
        @DisplayName("회원가입 화면에는 Log in만 있다")
        void signupPageHasLogIn() throws Exception {
            // when
            String header = headerOf("/signup");

            // then
            assertThat(header)
                    .contains(">Log in</a>")
                    .doesNotContain(">Sign up</a>")
                    .doesNotContain("Log out");
        }

        @Test
        @DisplayName("작업 공간 선택 화면에는 이름을 넣기 전까지 숨긴 Log out이 있다")
        void workspaceSelectHasHiddenAccount() throws Exception {
            // when
            String header = headerOf("/workspace/select");

            // then
            assertThat(header)
                    .contains("id=\"landing-account\" data-session=\"pending\"")
                    .contains("id=\"landing-logout-btn\"")
                    .doesNotContain(">Log in</a>")
                    .doesNotContain(">Sign up</a>");
        }
    }

    @Test
    @DisplayName("문서 화면에서는 Docs 링크를 지금 화면으로 표시한다")
    void docsLinkIsCurrentOnDocs() throws Exception {
        // when
        String header = headerOf("/docs");

        // then
        assertThat(header).contains("href=\"/docs\" aria-current=\"page\"");
    }

    /**
     * 화면을 요청해 상단 메뉴(header.site-header) 부분만 잘라 낸다.
     *
     * @param path 요청할 화면 경로
     * @return 상단 메뉴 HTML
     * @throws Exception 요청 처리에 실패한 경우
     * @throws IllegalStateException 화면에 상단 메뉴가 없는 경우
     */
    private String headerOf(String path) throws Exception {
        String page = mockMvc.perform(get(path)).andReturn().getResponse().getContentAsString();
        int start = page.indexOf("<header class=\"site-header\"");
        if (start < 0) {
            throw new IllegalStateException(path + " 화면에 상단 메뉴가 없다");
        }
        return page.substring(start, page.indexOf("</header>", start));
    }
}
