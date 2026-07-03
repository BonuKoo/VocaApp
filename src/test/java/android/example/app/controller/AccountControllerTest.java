package android.example.app.controller;

import android.example.app.domain.account.Account;
import android.example.app.domain.account.AccountRole;
import android.example.app.domain.book.BookType;
import android.example.app.domain.book.VocaBook;
import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import android.example.app.domain.study.StudyRecord;
import android.example.app.dto.request.AccountCreateRequestDto;
import android.example.app.dto.request.AccountUpdateRequestDto;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.StudyRecordRepository;
import android.example.app.repository.VocaBookRepository;
import android.example.app.repository.VocaItemRepository;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser
class AccountControllerTest {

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
    StudyRecordRepository studyRecordRepository;

    @Autowired
    org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Test
    void 계정_등록_성공() throws Exception {
        AccountCreateRequestDto requestDto = AccountCreateRequestDto.builder()
                .email("student1@test.com")
                .password("pw1234")
                .name("홍길동")
                .role(AccountRole.STUDENT)
                .build();

        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.email").value("student1@test.com"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.roleDescription").value("학생"));
    }

    @Test
    void 계정_등록_이메일_중복시_409() throws Exception {
        AccountCreateRequestDto requestDto = AccountCreateRequestDto.builder()
                .email("dup@test.com")
                .password("pw1234")
                .name("중복테스트")
                .role(AccountRole.STUDENT)
                .build();
        String body = objectMapper.writeValueAsString(requestDto);

        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void 계정_등록_이메일_형식오류시_400() throws Exception {
        AccountCreateRequestDto requestDto = AccountCreateRequestDto.builder()
                .email("invalid-email")
                .password("pw1234")
                .name("테스트")
                .role(AccountRole.STUDENT)
                .build();

        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 계정_조회_존재하지_않으면_404() throws Exception {
        mockMvc.perform(get("/api/accounts/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("존재하지 않는 계정입니다. id=999999"));
    }

    private Account saveAccount(String email) {
        return accountRepository.save(Account.builder()
                .email(email).password("pw1234").name("테스트").role(AccountRole.STUDENT).build());
    }

    @Test
    void 계정_이름_수정_성공() throws Exception {
        Account account = saveAccount("update-me@test.com");
        String body = objectMapper.writeValueAsString(AccountUpdateRequestDto.builder()
                .name("새이름").build());

        mockMvc.perform(put("/api/accounts/{id}", account.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("새이름"))
                .andExpect(jsonPath("$.email").value("update-me@test.com"));
    }

    @Test
    void 빈_필드는_수정되지_않는다() throws Exception {
        Account account = saveAccount("keep-name@test.com");
        String body = objectMapper.writeValueAsString(AccountUpdateRequestDto.builder()
                .password("newPassword").build());

        mockMvc.perform(put("/api/accounts/{id}", account.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("테스트"));

        // 비밀번호는 BCrypt로 해싱되어 저장된다
        assertThat(passwordEncoder.matches("newPassword",
                accountRepository.findById(account.getId()).orElseThrow().getPassword())).isTrue();
    }

    @Test
    void 계정_삭제시_학습기록도_함께_삭제된다() throws Exception {
        Account account = saveAccount("delete-me@test.com");
        VocaItem item = vocaItemRepository.save(VocaItem.builder()
                .word("ephemeral").meaning("순간적인").partOfSpeech(PartOfSpeech.ADJECTIVE).build());
        studyRecordRepository.save(StudyRecord.builder().account(account).vocaItem(item).build());

        mockMvc.perform(delete("/api/accounts/{id}", account.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/accounts/{id}", account.getId()))
                .andExpect(status().isNotFound());
        assertThat(studyRecordRepository.findByAccount_IdAndVocaItem_Id(account.getId(), item.getId()))
                .isEmpty();
    }

    @Test
    void 단어장을_생성한_계정은_삭제시_409() throws Exception {
        Account account = saveAccount("book-owner@test.com");
        vocaBookRepository.save(VocaBook.builder()
                .title("내 단어장").bookType(BookType.CUSTOM).creator(account).build());

        mockMvc.perform(delete("/api/accounts/{id}", account.getId()))
                .andExpect(status().isConflict());
    }
}
