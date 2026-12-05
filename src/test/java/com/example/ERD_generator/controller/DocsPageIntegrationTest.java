package com.example.ERD_generator.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * 실제 보안 필터 체인과 Thymeleaf 렌더링을 거쳐, 문법 문서 화면을 로그인 없이 열 수 있는지 검증한다.
 */
@DisplayName("문법 문서 화면")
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

    @Test
    @DisplayName("로그인하지 않아도 문법 문서 화면을 볼 수 있다")
    void opensWithoutLogin() throws Exception {
        // when
        MockHttpServletResponse response = mockMvc.perform(get("/docs")).andReturn().getResponse();

        // then
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("<h1>DSL syntax</h1>");
    }

    @Test
    @DisplayName("문법 문서의 로그인 링크는 로그인 뒤 문서 화면으로 돌아오게 한다")
    void loginLinkReturnsToDocs() throws Exception {
        // when
        String page = mockMvc.perform(get("/docs")).andReturn().getResponse().getContentAsString();

        // then
        assertThat(page).contains("href=\"/login?returnTo=/docs\"");
    }
}
