package com.example.ERD_generator.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.example.ERD_generator.auth.JwtProvider;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * 서버가 "선택된 작업 공간"을 저장하지 않고, 요청마다 주소의 작업 공간 id로만 동작하는지 검증한다.
 * 탭마다 다른 작업 공간을 열어 편집하는 상황과, 예전 선택 값이 DB에 남은 작업 공간을 지우는 상황(V5)을 다룬다.
 */
@DisplayName("탭마다 다른 작업 공간")
class WorkspacePerTabIntegrationTest extends AbstractIntegrationTest {

    private static final String CSRF_TOKEN = "test-csrf-token";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    private Long userId;

    /**
     * 작업 공간이 없는 회원을 만든다.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
        userId = createUser();
    }

    /**
     * 작업 공간이 없는 회원을 저장하고 id를 돌려준다. 이메일은 매번 달라 테스트끼리 겹치지 않는다.
     *
     * @return 저장된 회원 id
     */
    private Long createUser() {
        User user = User.builder()
                .email("per-tab-" + UUID.randomUUID() + "@example.com")
                .password("password")
                .name("per-tab")
                .role(Role.USER)
                .build();
        return userRepository.save(user).getId();
    }

    /**
     * 회원의 로그인 쿠키와 CSRF 토큰을 붙인 요청을 만든다.
     *
     * @param request 보낼 요청
     * @param ownerId 로그인한 회원 id
     * @return 인증 정보를 붙인 요청
     */
    private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request, Long ownerId) {
        return request
                .cookie(
                        new Cookie("XSRF-TOKEN", CSRF_TOKEN),
                        new Cookie("AUTH_TOKEN", jwtProvider.createAccessToken(ownerId, Role.USER)))
                .header("X-XSRF-TOKEN", CSRF_TOKEN)
                .contentType(MediaType.APPLICATION_JSON);
    }

    /**
     * 작업 공간 생성 API로 작업 공간을 만들고 id를 돌려준다. 화면에서 만드는 것과 같은 경로다.
     *
     * @param ownerId 로그인한 회원 id
     * @param name 작업 공간 이름
     * @return 만든 작업 공간 id
     * @throws Exception 요청에 실패한 경우
     */
    private Long createWorkspace(Long ownerId, String name) throws Exception {
        MockHttpServletResponse response = mockMvc.perform(as(post("/api/workspaces"), ownerId)
                        .content("{\"name\":\"" + name + "\"}"))
                .andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(200);
        return objectMapper.readTree(response.getContentAsString()).get("id").asLong();
    }

    /**
     * 작업 공간의 첫 줄에 DSL을 입력한다.
     *
     * @param workspaceId 입력할 작업 공간 id
     * @param content 입력할 DSL 한 줄
     * @return 응답 상태 코드
     * @throws Exception 요청에 실패한 경우
     */
    private int writeFirstLine(Long workspaceId, String content) throws Exception {
        return mockMvc.perform(as(post("/api/workspaces/" + workspaceId + "/lines"), userId)
                        .content("{\"lineNumber\":1,\"content\":\"" + content + "\"}"))
                .andReturn().getResponse().getStatus();
    }

    /**
     * 편집기가 여는 것과 같은 API로 작업 공간에서 내용이 있는 줄을 순서대로 읽는다.
     * 빈 줄은 서버가 다음 입력 자리로 남겨 두는 것이라 뺀다.
     *
     * @param workspaceId 읽을 작업 공간 id
     * @return 내용이 있는 줄 목록
     * @throws Exception 요청에 실패한 경우
     */
    private List<String> linesOf(Long workspaceId) throws Exception {
        MockHttpServletResponse response = mockMvc.perform(
                        as(get("/api/workspaces/" + workspaceId + "/editor-state"), userId))
                .andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(200);
        List<String> contents = new ArrayList<>();
        for (JsonNode line : objectMapper.readTree(response.getContentAsString()).get("lines")) {
            String content = line.get("content").asText();
            if (!content.isBlank()) {
                contents.add(content);
            }
        }
        return contents;
    }

    @Nested
    @DisplayName("두 작업 공간을 번갈아 편집하면")
    class AlternateEditing {

        @Test
        @DisplayName("각 작업 공간에는 자기에게 보낸 줄만 남는다")
        void eachWorkspaceKeepsOwnLines() throws Exception {
            // given
            Long first = createWorkspace(userId, "first tab");
            Long second = createWorkspace(userId, "second tab");

            // when
            int firstStatus = writeFirstLine(first, "Entity Student");
            int secondStatus = writeFirstLine(second, "Entity Course");
            int againStatus = writeFirstLine(first, "Entity Professor");

            // then
            assertThat(List.of(firstStatus, secondStatus, againStatus)).containsOnly(200);
            assertThat(linesOf(first)).containsExactly("Entity Professor");
            assertThat(linesOf(second)).containsExactly("Entity Course");
        }

        @Test
        @DisplayName("작업 공간을 열고 편집해도 회원의 선택 값이 바뀌지 않는다")
        void editingDoesNotTrackSelection() throws Exception {
            // given
            Long workspaceId = createWorkspace(userId, "only tab");

            // when
            writeFirstLine(workspaceId, "Entity Student");
            linesOf(workspaceId);

            // then
            Long selected = jdbcTemplate.queryForObject(
                    "select selected_workspace_id from users where id = ?", Long.class, userId);
            Boolean workspaceSelected = jdbcTemplate.queryForObject(
                    "select selected from workspaces where id = ?", Boolean.class, workspaceId);
            assertThat(selected).isNull();
            assertThat(workspaceSelected).isFalse();
        }
    }

    @Nested
    @DisplayName("작업 공간을 지울 때")
    class Delete {

        @Test
        @DisplayName("예전에 선택해 둔 작업 공간도 지울 수 있고 회원의 선택 값은 비워진다")
        void deletesPreviouslySelectedWorkspace() throws Exception {
            // given
            Long workspaceId = createWorkspace(userId, "selected before");
            jdbcTemplate.update("update users set selected_workspace_id = ? where id = ?", workspaceId, userId);

            // when
            int status = mockMvc.perform(as(delete("/api/workspaces/" + workspaceId), userId))
                    .andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(204);
            Integer remaining = jdbcTemplate.queryForObject(
                    "select count(*) from workspaces where id = ?", Integer.class, workspaceId);
            Long selected = jdbcTemplate.queryForObject(
                    "select selected_workspace_id from users where id = ?", Long.class, userId);
            assertThat(remaining).isZero();
            assertThat(selected).isNull();
        }
    }

    @Nested
    @DisplayName("주소의 작업 공간을 열 때")
    class Open {

        @Test
        @DisplayName("다른 회원의 작업 공간은 열 수 없다")
        void cannotOpenOtherUsersWorkspace() throws Exception {
            // given
            Long otherUserId = createUser();
            Long othersWorkspace = createWorkspace(otherUserId, "someone else");

            // when
            int status = mockMvc.perform(as(get("/api/workspaces/" + othersWorkspace + "/editor-state"), userId))
                    .andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(400);
        }

        @Test
        @DisplayName("작업 공간 선택 API는 더 이상 없다")
        void selectApiIsGone() throws Exception {
            // given
            Long workspaceId = createWorkspace(userId, "no select");

            // when
            int status = mockMvc.perform(as(post("/api/workspaces/" + workspaceId + "/select"), userId))
                    .andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(404);
        }
    }
}
