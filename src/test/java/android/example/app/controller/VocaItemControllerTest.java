package android.example.app.controller;

import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import android.example.app.dto.request.VocaItemCreateRequestDto;
import android.example.app.dto.request.VocaItemUpdateRequestDto;
import android.example.app.repository.VocaBookItemRepository;
import android.example.app.repository.VocaBookRepository;
import android.example.app.repository.VocaItemRepository;
import android.example.app.domain.account.Account;
import android.example.app.domain.account.AccountRole;
import android.example.app.domain.book.BookType;
import android.example.app.domain.book.VocaBook;
import android.example.app.domain.bookitem.VocaBookItem;
import android.example.app.repository.AccountRepository;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser
class VocaItemControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    VocaItemRepository vocaItemRepository;

    @Autowired
    AccountRepository accountRepository;

    @Autowired
    VocaBookRepository vocaBookRepository;

    @Autowired
    VocaBookItemRepository vocaBookItemRepository;

    @Test
    void 단어_생성_성공() throws Exception {
        VocaItemCreateRequestDto requestDto = VocaItemCreateRequestDto.builder()
                .word("apple")
                .meaning("사과")
                .partOfSpeech(PartOfSpeech.NOUN)
                .build();

        mockMvc.perform(post("/api/voca-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.word").value("apple"))
                .andExpect(jsonPath("$.meaning").value("사과"))
                .andExpect(jsonPath("$.partOfSpeech").value("NOUN"));
    }

    @Test
    void 같은_단어_재생성시_기존_단어_반환() throws Exception {
        VocaItem existing = vocaItemRepository.save(VocaItem.builder()
                .word("apple")
                .meaning("사과")
                .partOfSpeech(PartOfSpeech.NOUN)
                .build());

        VocaItemCreateRequestDto requestDto = VocaItemCreateRequestDto.builder()
                .word("apple")
                .meaning("다른뜻")
                .partOfSpeech(PartOfSpeech.VERB)
                .build();

        mockMvc.perform(post("/api/voca-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(existing.getId()))
                .andExpect(jsonPath("$.meaning").value("사과"));
    }

    @Test
    void 단어_조회_없으면_404() throws Exception {
        mockMvc.perform(get("/api/voca-items/{id}", 999999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void 단어_수정_성공() throws Exception {
        VocaItem vocaItem = vocaItemRepository.save(VocaItem.builder()
                .word("apple")
                .meaning("사과")
                .partOfSpeech(PartOfSpeech.NOUN)
                .build());

        VocaItemUpdateRequestDto requestDto = VocaItemUpdateRequestDto.builder()
                .meaning("사과(과일)")
                .build();

        mockMvc.perform(put("/api/voca-items/{id}", vocaItem.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meaning").value("사과(과일)"));
    }

    @Test
    void 단어_삭제_성공() throws Exception {
        VocaItem vocaItem = vocaItemRepository.save(VocaItem.builder()
                .word("apple")
                .meaning("사과")
                .partOfSpeech(PartOfSpeech.NOUN)
                .build());

        mockMvc.perform(delete("/api/voca-items/{id}", vocaItem.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/voca-items/{id}", vocaItem.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void 단어장에_사용중인_단어_삭제시_409() throws Exception {
        Account creator = accountRepository.save(Account.builder()
                .email("teacher2@test.com").password("pw").name("T").role(AccountRole.TEACHER).build());
        VocaBook vocaBook = vocaBookRepository.save(VocaBook.builder()
                .title("책").bookType(BookType.CUSTOM).creator(creator).build());
        VocaItem vocaItem = vocaItemRepository.save(VocaItem.builder()
                .word("apple").meaning("사과").partOfSpeech(PartOfSpeech.NOUN).build());
        vocaBookItemRepository.save(VocaBookItem.builder().vocaBook(vocaBook).vocaItem(vocaItem).build());

        mockMvc.perform(delete("/api/voca-items/{id}", vocaItem.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void 단어_검색_키워드_품사() throws Exception {
        vocaItemRepository.save(VocaItem.builder().word("apple").meaning("사과").partOfSpeech(PartOfSpeech.NOUN).build());
        vocaItemRepository.save(VocaItem.builder().word("run").meaning("달리다").partOfSpeech(PartOfSpeech.VERB).build());

        mockMvc.perform(get("/api/voca-items")
                        .param("keyword", "app")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].word").value("apple"));
    }
}
