package android.example.app.controller;

import android.example.app.domain.account.Account;
import android.example.app.domain.account.AccountRole;
import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import android.example.app.domain.wrongnote.WrongAnswerNote;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.VocaItemRepository;
import android.example.app.repository.WrongAnswerNoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser
class WrongAnswerNoteControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    AccountRepository accountRepository;

    @Autowired
    VocaItemRepository vocaItemRepository;

    @Autowired
    WrongAnswerNoteRepository wrongAnswerNoteRepository;

    Account account;
    VocaItem vocaItem;
    WrongAnswerNote note;

    @BeforeEach
    void setUp() {
        account = accountRepository.save(Account.builder()
                .email("note-owner@test.com").password("pw1234").name("오답학생").role(AccountRole.STUDENT).build());
        vocaItem = vocaItemRepository.save(VocaItem.builder()
                .word("tricky").meaning("까다로운").partOfSpeech(PartOfSpeech.ADJECTIVE).build());
        note = wrongAnswerNoteRepository.save(WrongAnswerNote.builder()
                .account(account).vocaItem(vocaItem).build());
    }

    @Test
    void 오답노트_목록_조회() throws Exception {
        mockMvc.perform(get("/api/wrong-notes").param("accountId", String.valueOf(account.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].word").value("tricky"))
                .andExpect(jsonPath("$.content[0].wrongCount").value(1));
    }

    @Test
    void 존재하지_않는_계정이면_404() throws Exception {
        mockMvc.perform(get("/api/wrong-notes").param("accountId", "999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void 오답노트_해결시_삭제된다() throws Exception {
        mockMvc.perform(delete("/api/wrong-notes/{noteId}", note.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/wrong-notes").param("accountId", String.valueOf(account.getId())))
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void 존재하지_않는_오답노트를_삭제하면_404() throws Exception {
        mockMvc.perform(delete("/api/wrong-notes/{noteId}", 999999L))
                .andExpect(status().isNotFound());
    }
}
