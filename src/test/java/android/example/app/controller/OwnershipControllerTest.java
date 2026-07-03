package android.example.app.controller;

import android.example.app.domain.account.Account;
import android.example.app.domain.account.AccountRole;
import android.example.app.domain.book.BookType;
import android.example.app.domain.book.VocaBook;
import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import android.example.app.domain.wrongnote.WrongAnswerNote;
import android.example.app.dto.request.AccountUpdateRequestDto;
import android.example.app.dto.request.LoginRequestDto;
import android.example.app.dto.request.StudyReviewRequestDto;
import android.example.app.dto.request.VocaBookUpdateRequestDto;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.VocaBookRepository;
import android.example.app.repository.VocaItemRepository;
import android.example.app.repository.WrongAnswerNoteRepository;
import com.jayway.jsonpath.JsonPath;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 리소스 소유권 검증. @WithMockUser 대신 실제 JWT를 발급받아 필터 체인을 그대로 태운다.
 * (토큰 subject의 계정 id로 소유권을 판정하므로 실제 토큰이 필요하다)
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OwnershipControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    AccountRepository accountRepository;

    @Autowired
    VocaBookRepository vocaBookRepository;

    @Autowired
    VocaItemRepository vocaItemRepository;

    @Autowired
    WrongAnswerNoteRepository wrongAnswerNoteRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    Account userA;
    Account userB;
    Account admin;
    String tokenA;
    String tokenAdmin;

    @BeforeEach
    void setUp() throws Exception {
        userA = saveAccount("owner-a@test.com", AccountRole.STUDENT);
        userB = saveAccount("owner-b@test.com", AccountRole.STUDENT);
        admin = saveAccount("owner-admin@test.com", AccountRole.ADMIN);
        tokenA = login("owner-a@test.com");
        tokenAdmin = login("owner-admin@test.com");
    }

    private Account saveAccount(String email, AccountRole role) {
        return accountRepository.save(Account.builder()
                .email(email).password(passwordEncoder.encode("pw1234")).name("소유권테스트").role(role).build());
    }

    private String login(String email) throws Exception {
        String body = objectMapper.writeValueAsString(LoginRequestDto.builder()
                .email(email).password("pw1234").build());
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    @Test
    void 다른_계정_정보를_수정하면_403() throws Exception {
        String body = objectMapper.writeValueAsString(AccountUpdateRequestDto.builder().name("해킹").build());
        mockMvc.perform(put("/api/accounts/{id}", userB.getId())
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void 다른_계정을_삭제하면_403() throws Exception {
        mockMvc.perform(delete("/api/accounts/{id}", userB.getId())
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 다른_계정의_학습통계를_조회하면_403() throws Exception {
        mockMvc.perform(get("/api/study/stats")
                        .param("accountId", String.valueOf(userB.getId()))
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 다른_계정_이름으로_학습기록을_남기면_403() throws Exception {
        String body = objectMapper.writeValueAsString(StudyReviewRequestDto.builder()
                .accountId(userB.getId()).vocaItemId(1L).correct(true).build());
        mockMvc.perform(post("/api/study/reviews")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void 다른_계정의_오답노트를_조회하면_403() throws Exception {
        mockMvc.perform(get("/api/wrong-notes")
                        .param("accountId", String.valueOf(userB.getId()))
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 다른_계정의_오답노트를_삭제하면_403() throws Exception {
        VocaItem item = vocaItemRepository.save(VocaItem.builder()
                .word("ownership-word").meaning("소유권").partOfSpeech(PartOfSpeech.NOUN).build());
        WrongAnswerNote note = wrongAnswerNoteRepository.save(WrongAnswerNote.builder()
                .account(userB).vocaItem(item).build());

        mockMvc.perform(delete("/api/wrong-notes/{id}", note.getId())
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 다른_계정의_퀴즈_응시이력을_조회하면_403() throws Exception {
        mockMvc.perform(get("/api/quiz-attempts")
                        .param("accountId", String.valueOf(userB.getId()))
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 남이_만든_단어장을_수정하거나_삭제하면_403() throws Exception {
        VocaBook book = vocaBookRepository.save(VocaBook.builder()
                .title("B의 단어장").bookType(BookType.CUSTOM).creator(userB).build());
        String body = objectMapper.writeValueAsString(VocaBookUpdateRequestDto.builder().title("탈취").build());

        mockMvc.perform(put("/api/voca-books/{id}", book.getId())
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/voca-books/{id}", book.getId())
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 본인_리소스는_정상_접근된다() throws Exception {
        mockMvc.perform(get("/api/study/stats")
                        .param("accountId", String.valueOf(userA.getId()))
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk());

        String body = objectMapper.writeValueAsString(AccountUpdateRequestDto.builder().name("본인수정").build());
        mockMvc.perform(put("/api/accounts/{id}", userA.getId())
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("본인수정"));
    }

    @Test
    void ADMIN은_다른_계정_리소스에_접근할_수_있다() throws Exception {
        mockMvc.perform(get("/api/study/stats")
                        .param("accountId", String.valueOf(userB.getId()))
                        .header("Authorization", bearer(tokenAdmin)))
                .andExpect(status().isOk());
    }
}
