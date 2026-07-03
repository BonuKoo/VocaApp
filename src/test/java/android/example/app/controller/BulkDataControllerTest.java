package android.example.app.controller;

import android.example.app.dto.request.BulkDataCreateRequestDto;
import android.example.app.dto.request.LoginRequestDto;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.VocaBookItemRepository;
import android.example.app.repository.VocaBookRepository;
import android.example.app.repository.VocaItemRepository;
import com.jayway.jsonpath.JsonPath;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "ADMIN") // 벌크 더미 생성은 ADMIN 전용
class BulkDataControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    AccountRepository accountRepository;

    @Autowired
    VocaItemRepository vocaItemRepository;

    @Autowired
    VocaBookRepository vocaBookRepository;

    @Autowired
    VocaBookItemRepository vocaBookItemRepository;

    private String bulkBody(Integer accounts, Integer items, Integer books, Integer itemsPerBook) throws Exception {
        return objectMapper.writeValueAsString(BulkDataCreateRequestDto.builder()
                .accountCount(accounts).vocaItemCount(items).vocaBookCount(books).itemsPerBook(itemsPerBook).build());
    }

    @Test
    void 벌크_생성_성공() throws Exception {
        long accountsBefore = accountRepository.count();
        long itemsBefore = vocaItemRepository.count();
        long booksBefore = vocaBookRepository.count();
        long linksBefore = vocaBookItemRepository.count();

        mockMvc.perform(post("/api/dev/bulk-data")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bulkBody(3, 20, 2, 5)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdAccounts").value(3))
                .andExpect(jsonPath("$.createdVocaItems").value(20))
                .andExpect(jsonPath("$.createdVocaBooks").value(2))
                .andExpect(jsonPath("$.createdBookItems").value(10))
                .andExpect(jsonPath("$.sampleAccountEmail").isNotEmpty())
                .andExpect(jsonPath("$.accountPassword").value("bulk1234"));

        assertThat(accountRepository.count()).isEqualTo(accountsBefore + 3);
        assertThat(vocaItemRepository.count()).isEqualTo(itemsBefore + 20);
        assertThat(vocaBookRepository.count()).isEqualTo(booksBefore + 2);
        assertThat(vocaBookItemRepository.count()).isEqualTo(linksBefore + 10);
    }

    @Test
    void 요청_단어수보다_itemsPerBook이_크면_단어수만큼만_연결() throws Exception {
        mockMvc.perform(post("/api/dev/bulk-data")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bulkBody(1, 3, 1, 50)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdBookItems").value(3));
    }

    @Test
    void 생성된_벌크_계정으로_로그인할_수_있다() throws Exception {
        String response = mockMvc.perform(post("/api/dev/bulk-data")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bulkBody(1, 0, 0, 0)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String email = JsonPath.read(response, "$.sampleAccountEmail");

        String loginBody = objectMapper.writeValueAsString(LoginRequestDto.builder()
                .email(email).password("bulk1234").build());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void 계정이_전혀_없는데_단어장만_요청하면_400() throws Exception {
        mockMvc.perform(post("/api/dev/bulk-data")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bulkBody(0, 0, 2, 5)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void ADMIN이_아니면_403() throws Exception {
        mockMvc.perform(post("/api/dev/bulk-data")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bulkBody(1, 0, 0, 0)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 허용_상한을_넘기면_400() throws Exception {
        mockMvc.perform(post("/api/dev/bulk-data")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bulkBody(99999, 0, 0, 0)))
                .andExpect(status().isBadRequest());
    }
}
