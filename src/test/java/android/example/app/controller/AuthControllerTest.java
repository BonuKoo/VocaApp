package android.example.app.controller;

import android.example.app.domain.account.AccountRole;
import android.example.app.dto.request.AccountCreateRequestDto;
import android.example.app.dto.request.LoginRequestDto;
import com.jayway.jsonpath.JsonPath;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 실제 JWT 발급/검증 흐름을 검증하기 위해 @WithMockUser 없이 필터 체인을 그대로 태운다. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @BeforeEach
    void setUp() throws Exception {
        String body = objectMapper.writeValueAsString(AccountCreateRequestDto.builder()
                .email("login-user@test.com").password("secret1234").name("로그인유저").role(AccountRole.STUDENT).build());
        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    private String loginBody(String email, String password) throws Exception {
        return objectMapper.writeValueAsString(LoginRequestDto.builder()
                .email(email).password(password).build());
    }

    @Test
    void 로그인_성공시_토큰이_발급된다() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("login-user@test.com", "secret1234")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.email").value("login-user@test.com"))
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void 비밀번호가_틀리면_401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("login-user@test.com", "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 존재하지_않는_이메일이면_401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("nobody@test.com", "secret1234")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 토큰_없이_보호된_API에_접근하면_401() throws Exception {
        mockMvc.perform(get("/api/voca-items"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 발급받은_토큰으로_보호된_API에_접근할_수_있다() throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("login-user@test.com", "secret1234")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(response, "$.token");

        mockMvc.perform(get("/api/voca-items")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void 위조된_토큰이면_401() throws Exception {
        mockMvc.perform(get("/api/voca-items")
                        .header("Authorization", "Bearer invalid.token.value"))
                .andExpect(status().isUnauthorized());
    }

    private String loginAndGetResponse() throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("login-user@test.com", "secret1234")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private String refreshBody(String refreshToken) throws Exception {
        return objectMapper.writeValueAsString(
                android.example.app.dto.request.RefreshTokenRequestDto.builder()
                        .refreshToken(refreshToken).build());
    }

    @Test
    void 로그인_응답에_리프레시_토큰이_포함된다() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("login-user@test.com", "secret1234")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());
    }

    @Test
    void 리프레시_토큰으로_새_액세스_토큰을_발급받는다() throws Exception {
        String login = loginAndGetResponse();
        String refreshToken = JsonPath.read(login, "$.refreshToken");

        String refreshed = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody(refreshToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        // 새 액세스 토큰으로 보호된 API 접근 가능
        String newAccessToken = JsonPath.read(refreshed, "$.token");
        mockMvc.perform(get("/api/voca-items")
                        .header("Authorization", "Bearer " + newAccessToken))
                .andExpect(status().isOk());
    }

    @Test
    void 사용한_리프레시_토큰은_재사용할_수_없다() throws Exception {
        String login = loginAndGetResponse();
        String refreshToken = JsonPath.read(login, "$.refreshToken");

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody(refreshToken)))
                .andExpect(status().isOk());

        // 회전(rotation)으로 폐기된 토큰 재사용 시도
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody(refreshToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 로그아웃하면_리프레시_토큰이_폐기된다() throws Exception {
        String login = loginAndGetResponse();
        String refreshToken = JsonPath.read(login, "$.refreshToken");

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody(refreshToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody(refreshToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 위조된_리프레시_토큰이면_401() throws Exception {
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody("forged-refresh-token-value")))
                .andExpect(status().isUnauthorized());
    }
}
