package com.example.ERD_generator.auth;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("다른 출처 요청 차단")
class CrossSiteRequestFilterTest {

    private final CrossSiteRequestFilter filter = new CrossSiteRequestFilter(new SecurityErrorHandler());

    @Test
    @DisplayName("다른 사이트에서 보낸 POST는 403으로 차단한다")
    void blocksCrossSitePost() throws Exception {
        // given
        MockHttpServletRequest request = request("POST", "cross-site");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        // when
        filter.doFilter(request, response, chain);

        // then
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    @DisplayName("같은 사이트의 다른 서브도메인에서 보낸 POST는 403으로 차단한다")
    void blocksSameSiteSubdomainPost() throws Exception {
        // given
        MockHttpServletRequest request = request("POST", "same-site");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        // when
        filter.doFilter(request, response, chain);

        // then
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    @DisplayName("같은 출처에서 보낸 POST는 통과시킨다")
    void allowsSameOriginPost() throws Exception {
        // given
        MockHttpServletRequest request = request("POST", "same-origin");
        MockFilterChain chain = new MockFilterChain();

        // when
        filter.doFilter(request, new MockHttpServletResponse(), chain);

        // then
        assertThat(chain.getRequest()).isSameAs(request);
    }

    @Test
    @DisplayName("다른 사이트에서 온 GET은 데이터를 바꾸지 않으므로 통과시킨다")
    void allowsCrossSiteGet() throws Exception {
        // given
        MockHttpServletRequest request = request("GET", "cross-site");
        MockFilterChain chain = new MockFilterChain();

        // when
        filter.doFilter(request, new MockHttpServletResponse(), chain);

        // then
        assertThat(chain.getRequest()).isSameAs(request);
    }

    @Test
    @DisplayName("Sec-Fetch-Site 헤더가 없는 요청은 통과시킨다")
    void allowsRequestWithoutFetchSiteHeader() throws Exception {
        // given
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/logout");
        MockFilterChain chain = new MockFilterChain();

        // when
        filter.doFilter(request, new MockHttpServletResponse(), chain);

        // then
        assertThat(chain.getRequest()).isSameAs(request);
    }

    /**
     * Sec-Fetch-Site 헤더가 붙은 테스트 요청을 만든다.
     *
     * @param method    HTTP 메서드
     * @param fetchSite Sec-Fetch-Site 값
     * @return 테스트 요청
     */
    private MockHttpServletRequest request(String method, String fetchSite) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, "/api/auth/logout");
        request.addHeader("Sec-Fetch-Site", fetchSite);
        return request;
    }
}
