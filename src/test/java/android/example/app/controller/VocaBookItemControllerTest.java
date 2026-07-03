package android.example.app.controller;

import android.example.app.domain.account.Account;
import android.example.app.domain.account.AccountRole;
import android.example.app.domain.book.BookType;
import android.example.app.domain.book.VocaBook;
import android.example.app.domain.bookitem.VocaBookItem;
import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import android.example.app.dto.request.VocaBookItemCreateRequestDto;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.VocaBookItemRepository;
import android.example.app.repository.VocaBookRepository;
import android.example.app.repository.VocaItemRepository;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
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
class VocaBookItemControllerTest {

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
    VocaBookItemRepository vocaBookItemRepository;

    VocaBook vocaBook;
    VocaItem vocaItem;

    @BeforeEach
    void setUp() {
        Account creator = accountRepository.save(Account.builder()
                .email("owner@test.com").password("pw").name("owner").role(AccountRole.TEACHER).build());
        vocaBook = vocaBookRepository.save(VocaBook.builder()
                .title("단어장").bookType(BookType.CUSTOM).creator(creator).build());
        vocaItem = vocaItemRepository.save(VocaItem.builder()
                .word("apple").meaning("사과").partOfSpeech(PartOfSpeech.NOUN).build());
    }

    @Test
    void 단어장에_단어_추가_성공() throws Exception {
        VocaBookItemCreateRequestDto requestDto = VocaBookItemCreateRequestDto.builder()
                .vocaItemId(vocaItem.getId())
                .build();

        mockMvc.perform(post("/api/voca-books/{vocaBookId}/items", vocaBook.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vocaBookId").value(vocaBook.getId()))
                .andExpect(jsonPath("$.vocaItem.word").value("apple"));
    }

    @Test
    void 이미_등록된_단어_추가시_409() throws Exception {
        vocaBookItemRepository.save(VocaBookItem.builder().vocaBook(vocaBook).vocaItem(vocaItem).build());

        VocaBookItemCreateRequestDto requestDto = VocaBookItemCreateRequestDto.builder()
                .vocaItemId(vocaItem.getId())
                .build();

        mockMvc.perform(post("/api/voca-books/{vocaBookId}/items", vocaBook.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isConflict());
    }

    @Test
    void 존재하지_않는_단어장에_추가시_404() throws Exception {
        VocaBookItemCreateRequestDto requestDto = VocaBookItemCreateRequestDto.builder()
                .vocaItemId(vocaItem.getId())
                .build();

        mockMvc.perform(post("/api/voca-books/{vocaBookId}/items", 999999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isNotFound());
    }

    @Test
    void 단어장의_단어목록_조회() throws Exception {
        vocaBookItemRepository.save(VocaBookItem.builder().vocaBook(vocaBook).vocaItem(vocaItem).build());

        mockMvc.perform(get("/api/voca-books/{vocaBookId}/items", vocaBook.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].vocaItem.word").value("apple"));
    }

    @Test
    void 단어장에서_단어_제거_성공() throws Exception {
        VocaBookItem vocaBookItem = vocaBookItemRepository.save(
                VocaBookItem.builder().vocaBook(vocaBook).vocaItem(vocaItem).build());

        mockMvc.perform(delete("/api/voca-books/{vocaBookId}/items/{itemId}", vocaBook.getId(), vocaBookItem.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/voca-books/{vocaBookId}/items", vocaBook.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 다른_단어장_소속_매핑_제거시_404() throws Exception {
        Account creator2 = accountRepository.save(Account.builder()
                .email("owner2@test.com").password("pw").name("owner2").role(AccountRole.TEACHER).build());
        VocaBook otherBook = vocaBookRepository.save(VocaBook.builder()
                .title("다른책").bookType(BookType.CUSTOM).creator(creator2).build());
        VocaBookItem vocaBookItem = vocaBookItemRepository.save(
                VocaBookItem.builder().vocaBook(vocaBook).vocaItem(vocaItem).build());

        mockMvc.perform(delete("/api/voca-books/{vocaBookId}/items/{itemId}", otherBook.getId(), vocaBookItem.getId()))
                .andExpect(status().isNotFound());
    }
}
