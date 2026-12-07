package com.example.ERD_generator.controller.docs;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("문서 페이지 목록")
class DocsPageTest {

    @Nested
    @DisplayName("읽는 순서")
    class ReadingOrder {

        @Test
        @DisplayName("이전/다음은 사이드바 순서를 따른다")
        void followsSidebarOrder() {
            // given
            DocsPage syntax = DocsPage.SYNTAX;

            // when & then
            assertThat(syntax.previous()).contains(DocsPage.QUICK_START);
            assertThat(syntax.next()).contains(DocsPage.EDITOR);
        }

        @Test
        @DisplayName("다른 그룹의 페이지로도 이어진다")
        void crossesGroups() {
            // given
            DocsPage sql = DocsPage.SQL;

            // when & then
            assertThat(sql.next()).contains(DocsPage.MAPPING);
        }

        @Test
        @DisplayName("첫 페이지에는 이전 페이지가 없다")
        void firstHasNoPrevious() {
            // when & then
            assertThat(DocsPage.INTRODUCTION.previous()).isEmpty();
        }

        @Test
        @DisplayName("Send feedback은 읽는 순서에서 빠져 FAQ가 마지막 페이지다")
        void feedbackIsNotInReadingOrder() {
            // when & then
            assertThat(DocsPage.readingOrder()).doesNotContain(DocsPage.FEEDBACK);
            assertThat(DocsPage.FAQ.next()).isEmpty();
        }

        @Test
        @DisplayName("Send feedback에는 이전/다음이 없다")
        void feedbackHasNoNeighbors() {
            // when & then
            assertThat(DocsPage.FEEDBACK.previous()).isEmpty();
            assertThat(DocsPage.FEEDBACK.next()).isEmpty();
        }
    }

    @Nested
    @DisplayName("주소")
    class Path {

        @Test
        @DisplayName("주소로 페이지를 찾는다")
        void findsByPath() {
            // when & then
            assertThat(DocsPage.ofPath("/docs/er-diagram")).contains(DocsPage.ER_DIAGRAM);
        }

        @Test
        @DisplayName("목록에 없는 주소면 찾지 못한다")
        void unknownPathIsEmpty() {
            // when & then
            assertThat(DocsPage.ofPath("/docs/unknown")).isEmpty();
        }

        @Test
        @DisplayName("/docs의 본문 조각은 introduction이고 나머지는 주소의 마지막 부분이다")
        void contentNameFollowsPath() {
            // when & then
            assertThat(DocsPage.INTRODUCTION.contentName()).isEqualTo("introduction");
            assertThat(DocsPage.QUICK_START.contentName()).isEqualTo("guide");
            assertThat(DocsPage.RELATIONAL_MODEL.contentName()).isEqualTo("relational-model");
        }

        @Test
        @DisplayName("문서 밖 주소인 Send feedback도 주소의 마지막 부분을 본문 조각 이름으로 쓴다")
        void feedbackContentNameFollowsPath() {
            // when & then
            assertThat(DocsPage.FEEDBACK.contentName()).isEqualTo("feedback");
        }
    }

    @Nested
    @DisplayName("사이드바")
    class Sidebar {

        @Test
        @DisplayName("그룹에는 그 그룹의 페이지만 사이드바 순서대로 들어간다")
        void groupHoldsItsPagesInOrder() {
            // when & then
            assertThat(DocsPage.Group.HELP.pages())
                    .containsExactly(DocsPage.COMMON_ERRORS, DocsPage.FAQ, DocsPage.FEEDBACK);
        }

        @Test
        @DisplayName("모든 페이지가 어느 한 그룹에 들어간다")
        void everyPageIsInAGroup() {
            // when
            long count = java.util.Arrays.stream(DocsPage.Group.values())
                    .mapToLong(group -> group.pages().size())
                    .sum();

            // then
            assertThat(count).isEqualTo(DocsPage.values().length);
        }
    }
}
