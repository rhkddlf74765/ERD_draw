package com.example.ERD_generator.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.example.ERD_generator.controller.docs.DocsPage;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * 실제 보안 필터 체인과 Thymeleaf 렌더링을 거쳐, 문서 사이트의 모든 페이지가 로그인 없이 열리고 공통 틀을 갖추는지 검증한다.
 */
@DisplayName("문서 사이트")
class DocsPageIntegrationTest extends AbstractIntegrationTest {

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

    @Nested
    @DisplayName("페이지 열기")
    class Open {

        @ParameterizedTest
        @EnumSource(DocsPage.class)
        @DisplayName("사이드바의 모든 페이지를 로그인 없이 연다")
        void everyPageOpensWithoutLogin(DocsPage page) throws Exception {
            // when
            MockHttpServletResponse response = mockMvc.perform(get(page.path())).andReturn().getResponse();

            // then
            assertThat(response.getStatus()).isEqualTo(200);
        }

        @ParameterizedTest
        @EnumSource(DocsPage.class)
        @DisplayName("페이지 소스에 개발용 주석을 내보내지 않는다")
        void pageSourceHasNoComments(DocsPage page) throws Exception {
            // when
            String html = render(page.path());

            // then
            assertThat(html).doesNotContain("<!--");
        }

        @Test
        @DisplayName("목록에 없는 문서 주소는 404다")
        void unknownPageIsNotFound() throws Exception {
            // when
            MockHttpServletResponse response = mockMvc.perform(get("/docs/unknown")).andReturn().getResponse();

            // then
            assertThat(response.getStatus()).isEqualTo(404);
        }
    }

    @Nested
    @DisplayName("공통 틀")
    class Layout {

        @Test
        @DisplayName("제목과 브레드크럼은 페이지 목록의 그룹과 제목을 따른다")
        void titleAndBreadcrumbFollowPage() throws Exception {
            // when
            String page = render("/docs/er-diagram");

            // then
            assertThat(page).contains("<h1>ER diagram</h1>")
                    .contains("<span>Using the editor</span>");
        }

        @Test
        @DisplayName("사이드바에서 지금 페이지를 강조한다")
        void sidebarMarksCurrentPage() throws Exception {
            // when
            String page = render("/docs/sql");

            // then
            assertThat(page).contains("href=\"/docs/sql\" aria-current=\"page\"")
                    .doesNotContain("href=\"/docs/faq\" aria-current=\"page\"");
        }

        @Test
        @DisplayName("이전/다음은 사이드바 순서의 앞뒤 페이지로 간다")
        void previousAndNextFollowSidebar() throws Exception {
            // when
            String page = render("/docs/syntax");

            // then
            assertThat(page).containsPattern("docs-page-prev\"\\s+href=\"/docs/guide\"")
                    .containsPattern("docs-page-next\"\\s+href=\"/docs/editor\"");
        }

        @Test
        @DisplayName("Report an issue는 지금 페이지를 담아 의견 보내기로 간다")
        void reportIssueGoesToFeedback() throws Exception {
            // when
            String page = render("/docs/faq");

            // then
            assertThat(page).contains("href=\"/feedback?type=docs&amp;page=/docs/faq\"");
        }

        @Test
        @DisplayName("문서의 로그인 링크는 로그인 뒤 같은 문서로 돌아오게 한다")
        void loginLinkReturnsToSamePage() throws Exception {
            // when
            String page = render("/docs/syntax");

            // then
            assertThat(page).contains("href=\"/login?returnTo=/docs/syntax\"");
        }
    }

    @Nested
    @DisplayName("사이드바 접기")
    class SidebarToggle {

        @Test
        @DisplayName("지금 페이지가 든 그룹만 펼친 채로 연다")
        void opensOnlyCurrentGroup() throws Exception {
            // when
            String page = render("/docs/sql");

            // then
            assertThat(page).containsPattern("docs-toc-section\" open=\"open\">\\s*<summary>Using the editor</summary>");
            assertThat(page.split("docs-toc-section\" open=", -1)).hasSize(2);
        }

        @Test
        @DisplayName("문법 페이지에서는 DSL syntax의 절 목록을 펼친 채로 연다")
        void syntaxPageOpensSectionList() throws Exception {
            // when
            String page = render("/docs/syntax");

            // then
            assertThat(page).containsPattern("<details class=\"docs-toc-group\" open=\"open\">\\s*<summary>\\s*<a href=\"/docs/syntax\"");
        }

        @Test
        @DisplayName("다른 페이지에서는 DSL syntax의 절 목록을 접어 둔다")
        void otherPageFoldsSectionList() throws Exception {
            // when
            String page = render("/docs/faq");

            // then
            assertThat(page).containsPattern("<details class=\"docs-toc-group\">\\s*<summary>\\s*<a href=\"/docs/syntax\"");
        }
    }

    @Nested
    @DisplayName("의견 보내기 화면")
    class Feedback {

        @Test
        @DisplayName("다른 문서처럼 사이드바를 두고 Help 그룹을 펼친다")
        void keepsSidebar() throws Exception {
            // when
            String page = render("/feedback");

            // then
            assertThat(page).containsPattern("docs-toc-section\" open=\"open\">\\s*<summary>Help</summary>")
                    .contains("href=\"/feedback\" aria-current=\"page\"");
        }

        @Test
        @DisplayName("이전/다음과 페이지 의견 위젯은 두지 않는다")
        void hasNoReadingParts() throws Exception {
            // when
            String page = render("/feedback");

            // then
            assertThat(page).doesNotContain("docs-page-footer")
                    .doesNotContain("data-page-feedback");
        }

        @Test
        @DisplayName("본문에 양식을 그리고 양식 스크립트를 쓴다")
        void rendersFormWithItsScript() throws Exception {
            // when
            String page = render("/feedback");

            // then
            assertThat(page).contains("id=\"feedback-form\"")
                    .contains("/dist/assets/feedback.js")
                    .doesNotContain("/dist/assets/docs.js");
        }
    }

    @Test
    @DisplayName("그림 파일이 있으면 자리표시 대신 그 그림을 그린다")
    void existingImageReplacesPlaceholder() throws Exception {
        // when
        String page = render("/docs/guide");

        // then
        assertThat(page).contains("data-image=\"quick-start-workspace-list.png\"")
                .contains("src=\"/docs/images/quick-start-workspace-list.png\"")
                .doesNotContain("docs-figure-placeholder");
    }

    /**
     * 화면을 요청해 HTML을 돌려준다.
     *
     * @param path 요청할 경로
     * @return 응답 HTML
     * @throws Exception 요청 처리에 실패한 경우
     */
    private String render(String path) throws Exception {
        return mockMvc.perform(get(path)).andReturn().getResponse().getContentAsString();
    }
}
