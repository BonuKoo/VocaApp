package android.example.app.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Swagger(OpenAPI) 문서가 인증 없이 노출되는지 확인한다. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OpenApiDocsTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void OpenAPI_문서는_인증_없이_조회된다() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Voca App API"))
                // 주요 엔드포인트가 문서에 포함됐는지 표본 확인
                .andExpect(jsonPath("$.paths['/api/auth/login']").exists())
                .andExpect(jsonPath("$.paths['/api/quizzes']").exists());
    }
}
