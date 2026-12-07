package com.example.ERD_generator.controller.docs;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

/**
 * 문서 사이트 화면을 돌려준다.
 * 처음 온 사람이 가입 전에 읽어 볼 수 있도록 로그인 없이 연다. 정적인 설명만 담고 사용자 데이터는 넣지 않는다.
 * 어떤 페이지가 있는지는 {@link DocsPage}가 정하고, 모든 문서 페이지가 같은 틀(docs 템플릿)을 쓴다.
 * 틀이 templates/docs/&lt;이름&gt;.html의 content 조각을 본문으로 끼운다.
 */
@Controller
@Hidden
public class DocsController {

    private static final String VIEW = "docs";

    /**
     * 문서의 첫 페이지(Introduction)를 돌려준다.
     *
     * @param model 페이지 정보를 넘길 모델
     * @return 뷰 이름
     */
    @GetMapping("/docs")
    public String introduction(Model model) {
        return render(DocsPage.INTRODUCTION, model);
    }

    /**
     * 주소에 해당하는 문서 페이지를 돌려준다.
     *
     * @param slug  /docs/ 뒤의 이름 (예: "syntax")
     * @param model 페이지 정보를 넘길 모델
     * @return 뷰 이름
     * @throws ResponseStatusException 목록에 없는 페이지인 경우 (404)
     */
    @GetMapping("/docs/{slug}")
    public String page(@PathVariable String slug, Model model) {
        DocsPage page = DocsPage.ofPath("/docs/" + slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return render(page, model);
    }

    /**
     * 페이지 정보를 모델에 넣고 문서 틀 뷰 이름을 돌려준다.
     *
     * @param page  보여 줄 페이지
     * @param model 페이지 정보를 넘길 모델
     * @return 뷰 이름
     */
    private String render(DocsPage page, Model model) {
        model.addAttribute("page", page);
        model.addAttribute("groups", DocsPage.Group.values());
        return VIEW;
    }

    /**
     * 의견 보내기 화면을 돌려준다. 다른 문서 페이지처럼 사이드바를 두지만, 이전/다음과 페이지 의견 위젯은 없다.
     * 가입 전 사용자도 문제를 알릴 수 있도록 로그인 없이 연다.
     *
     * @param model 페이지 정보를 넘길 모델
     * @return 뷰 이름
     */
    @GetMapping("/feedback")
    public String feedback(Model model) {
        return render(DocsPage.FEEDBACK, model);
    }
}
