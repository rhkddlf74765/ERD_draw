package com.example.ERD_generator.controller.docs;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * 문서 사이트의 페이지 목록. 선언 순서가 곧 사이드바 순서다.
 * 사이드바, 브레드크럼, 이전/다음 링크가 모두 이 목록 하나에서 나오므로, 페이지를 더하거나 순서를 바꿀 때는 여기만 고친다.
 */
public enum DocsPage {

    INTRODUCTION(Group.GET_STARTED, "Introduction", "/docs", "2026-12-06"),
    QUICK_START(Group.GET_STARTED, "Quick start", "/docs/guide", "2026-12-06"),
    SYNTAX(Group.REFERENCE, "DSL syntax", "/docs/syntax", "2026-12-06"),
    EDITOR(Group.USING_THE_EDITOR, "Editor overview", "/docs/editor", "2026-12-06"),
    WORKSPACES(Group.USING_THE_EDITOR, "Workspaces", "/docs/workspaces", "2026-12-06"),
    WRITING_LINES(Group.USING_THE_EDITOR, "Writing lines", "/docs/writing-lines", "2026-12-06"),
    ER_DIAGRAM(Group.USING_THE_EDITOR, "ER diagram", "/docs/er-diagram", "2026-12-06"),
    RELATIONAL_MODEL(Group.USING_THE_EDITOR, "Relational model", "/docs/relational-model", "2026-12-06"),
    SQL(Group.USING_THE_EDITOR, "SQL", "/docs/sql", "2026-12-06"),
    MAPPING(Group.CONCEPTS, "ER to tables: mapping rules", "/docs/mapping", "2026-12-06"),
    COMMON_ERRORS(Group.HELP, "Common errors", "/docs/common-errors", "2026-12-06"),
    FAQ(Group.HELP, "FAQ", "/docs/faq", "2026-12-06"),
    FEEDBACK(Group.HELP, "Send feedback", "/feedback", "2026-12-06");

    /**
     * 사이드바에서 페이지를 묶는 그룹. 선언 순서가 사이드바 순서다.
     */
    public enum Group {
        GET_STARTED("Get started"),
        REFERENCE("Reference"),
        USING_THE_EDITOR("Using the editor"),
        CONCEPTS("Concepts"),
        HELP("Help");

        private final String label;

        /**
         * 화면에 보일 그룹 이름을 정한다.
         *
         * @param label 사이드바 제목과 브레드크럼에 쓰는 이름
         */
        Group(String label) {
            this.label = label;
        }

        /**
         * 이 그룹에 속한 페이지를 사이드바 순서대로 돌려준다.
         *
         * @return 그룹의 페이지 목록
         */
        public List<DocsPage> pages() {
            return Arrays.stream(DocsPage.values())
                    .filter(page -> page.group == this)
                    .toList();
        }

        /**
         * 화면에 보일 그룹 이름을 돌려준다.
         *
         * @return 사이드바 제목과 브레드크럼에 쓰는 이름
         */
        public String label() {
            return label;
        }
    }

    private static final String SOURCE_URL =
            "https://github.com/rhkddlf74765/ERD_draw/edit/main/src/main/resources/templates/docs/";

    private final Group group;
    private final String title;
    private final String path;
    private final String updated;

    /**
     * 페이지의 그룹, 제목, 주소, 마지막 수정일을 정한다.
     *
     * @param group   사이드바 그룹
     * @param title   사이드바와 h1에 쓰는 제목
     * @param path    페이지 주소
     * @param updated 하단에 보일 마지막 수정일 (yyyy-MM-dd). 본문을 고치면 함께 바꾼다
     */
    DocsPage(Group group, String title, String path, String updated) {
        this.group = group;
        this.title = title;
        this.path = path;
        this.updated = updated;
    }

    /**
     * 주소에 해당하는 페이지를 찾는다.
     *
     * @param path 요청 주소 (예: "/docs/syntax")
     * @return 페이지. 목록에 없는 주소면 빈 값
     */
    public static Optional<DocsPage> ofPath(String path) {
        return Arrays.stream(values())
                .filter(page -> page.path.equals(path))
                .findFirst();
    }

    /**
     * 이전/다음 링크를 따라 차례로 읽는 페이지 목록을 돌려준다.
     * Send feedback은 읽을거리가 아니라 양식이라서 사이드바에만 두고 이 목록에서는 뺀다.
     *
     * @return 사이드바 순서대로 놓은 문서 페이지
     */
    public static List<DocsPage> readingOrder() {
        return Arrays.stream(values())
                .filter(DocsPage::isDocument)
                .toList();
    }

    /**
     * 이 페이지가 읽을거리인지 알려 준다.
     * 읽을거리만 이전/다음, 페이지 의견 위젯, 수정일·GitHub 편집 링크를 둔다. Send feedback은 양식이라 사이드바와 제목만 함께 쓴다.
     *
     * @return Send feedback이 아니면 true
     */
    public boolean isDocument() {
        return this != FEEDBACK;
    }

    /**
     * 읽는 순서에서 바로 앞 페이지를 돌려준다.
     *
     * @return 앞 페이지. 첫 페이지이거나 문서 페이지가 아니면 빈 값
     */
    public Optional<DocsPage> previous() {
        return neighbor(-1);
    }

    /**
     * 읽는 순서에서 바로 다음 페이지를 돌려준다.
     *
     * @return 다음 페이지. 마지막 페이지이거나 문서 페이지가 아니면 빈 값
     */
    public Optional<DocsPage> next() {
        return neighbor(1);
    }

    /**
     * 읽는 순서에서 이 페이지로부터 offset만큼 떨어진 페이지를 찾는다.
     *
     * @param offset 앞이면 -1, 뒤면 1
     * @return 그 자리의 페이지. 목록 밖이거나 이 페이지가 목록에 없으면 빈 값
     */
    private Optional<DocsPage> neighbor(int offset) {
        List<DocsPage> order = readingOrder();
        int index = order.indexOf(this);
        if (index < 0) {
            return Optional.empty();
        }
        int target = index + offset;
        if (target < 0 || target >= order.size()) {
            return Optional.empty();
        }
        return Optional.of(order.get(target));
    }

    /**
     * 본문 조각 템플릿의 이름을 돌려준다. templates/docs/&lt;이름&gt;.html에 있다.
     * /docs 자체는 Introduction이므로 "introduction", 나머지는 주소의 마지막 부분이다 (/feedback이면 "feedback").
     *
     * @return 본문 조각 템플릿 이름 (예: "syntax")
     */
    public String contentName() {
        if (this == INTRODUCTION) {
            return "introduction";
        }
        return path.substring(path.lastIndexOf('/') + 1);
    }

    /**
     * 이 페이지 본문을 GitHub에서 고치는 주소를 돌려준다. 하단 "Edit this page on GitHub" 링크에 쓴다.
     *
     * @return 본문 조각 템플릿의 GitHub 편집 주소
     */
    public String sourceUrl() {
        return SOURCE_URL + contentName() + ".html";
    }

    /**
     * 하단에 보일 마지막 수정일을 돌려준다.
     *
     * @return yyyy-MM-dd 형식의 날짜
     */
    public String updated() {
        return updated;
    }

    /**
     * 사이드바 그룹을 돌려준다.
     *
     * @return 그룹
     */
    public Group group() {
        return group;
    }

    /**
     * 사이드바와 h1에 쓰는 제목을 돌려준다.
     *
     * @return 제목
     */
    public String title() {
        return title;
    }

    /**
     * 페이지 주소를 돌려준다.
     *
     * @return 주소 (예: "/docs/syntax")
     */
    public String path() {
        return path;
    }
}
