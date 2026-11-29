package com.example.ERD_generator.auth;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import jakarta.servlet.Filter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * 앱이 맡는 보안 헤더와 맡지 않는 보안 헤더를 실제 보안 필터 체인으로 검증한다.
 * HSTS는 TLS를 처리하는 nginx가 붙이고(deploy/nginx), 앱 내용에 따라 정해지는 CSP는 앱이 붙인다.
 */
@DisplayName("보안 헤더 책임")
class SecurityHeadersIntegrationTest extends AbstractIntegrationTest {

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
    @DisplayName("HTTPS 요청에도 앱은 HSTS를 붙이지 않는다")
    void appDoesNotSendHsts() throws Exception {
        // when
        MockHttpServletResponse response = mockMvc.perform(get("/login").secure(true)).andReturn().getResponse();

        // then
        assertThat(response.getHeader("Strict-Transport-Security")).isNull();
    }

    @Test
    @DisplayName("앱은 CSP를 계속 붙인다")
    void appKeepsContentSecurityPolicy() throws Exception {
        // when
        MockHttpServletResponse response = mockMvc.perform(get("/login").secure(true)).andReturn().getResponse();

        // then
        assertThat(response.getHeader("Content-Security-Policy")).isEqualTo(ContentSecurityPolicy.headerValue());
    }
}
