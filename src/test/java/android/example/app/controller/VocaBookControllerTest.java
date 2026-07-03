package android.example.app.controller;

import android.example.app.domain.account.Account;
import android.example.app.domain.account.AccountRole;
import android.example.app.domain.book.BookType;
import android.example.app.domain.book.VocaBook;
import android.example.app.domain.bookitem.VocaBookItem;
import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import android.example.app.dto.request.VocaBookCreateRequestDto;
import android.example.app.dto.request.VocaBookUpdateRequestDto;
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
class VocaBookControllerTest {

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

    Account creator;

    @BeforeEach
    void setUp() {
        creator = accountRepository.save(Account.builder()
                .email("teacher@test.com")
                .password("pw")
                .name("선생님")
                .role(AccountRole.TEACHER)
                .build());
    }

    @Test
    void 단어장_생성_성공() throws Exception {
        VocaBookCreateRequestDto requestDto = VocaBookCreateRequestDto.builder()
                .title("토익 필수 단어")
                .bookType(BookType.CUSTOM)
                .creatorId(creator.getId())
                .build();

        mockMvc.perform(post("/api/voca-books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("토익 필수 단어"))
                .andExpect(jsonPath("$.bookType").value("CUSTOM"))
                .andExpect(jsonPath("$.creatorId").value(creator.getId()));
    }

    @Test
    void DEFAULT_단어장은_일반_사용자가_생성하면_403() throws Exception {
        VocaBookCreateRequestDto requestDto = VocaBookCreateRequestDto.builder()
                .title("기본 제공 단어장")
                .bookType(BookType.DEFAULT)
                .creatorId(creator.getId())
                .build();

        mockMvc.perform(post("/api/voca-books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void DEFAULT_단어장은_TEACHER가_생성할_수_있다() throws Exception {
        VocaBookCreateRequestDto requestDto = VocaBookCreateRequestDto.builder()
                .title("기본 제공 단어장")
                .bookType(BookType.DEFAULT)
                .creatorId(creator.getId())
                .build();

        mockMvc.perform(post("/api/voca-books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookType").value("DEFAULT"));
    }

    @Test
    void 단어장_생성시_생성자_없으면_404() throws Exception {
        VocaBookCreateRequestDto requestDto = VocaBookCreateRequestDto.builder()
                .title("제목")
                .bookType(BookType.CUSTOM)
                .creatorId(999999L)
                .build();

        mockMvc.perform(post("/api/voca-books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isNotFound());
    }

    @Test
    void 단어장_수정_성공() throws Exception {
        VocaBook vocaBook = vocaBookRepository.save(VocaBook.builder()
                .title("수정 전 제목")
                .bookType(BookType.CUSTOM)
                .creator(creator)
                .build());

        VocaBookUpdateRequestDto requestDto = VocaBookUpdateRequestDto.builder()
                .title("수정 후 제목")
                .build();

        mockMvc.perform(put("/api/voca-books/{id}", vocaBook.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("수정 후 제목"));
    }

    @Test
    void 단어장_삭제_성공() throws Exception {
        VocaBook vocaBook = vocaBookRepository.save(VocaBook.builder()
                .title("삭제될 단어장")
                .bookType(BookType.CUSTOM)
                .creator(creator)
                .build());

        mockMvc.perform(delete("/api/voca-books/{id}", vocaBook.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/voca-books/{id}", vocaBook.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void 단어가_등록된_단어장_삭제시_409() throws Exception {
        VocaBook vocaBook = vocaBookRepository.save(VocaBook.builder()
                .title("사용중 단어장")
                .bookType(BookType.CUSTOM)
                .creator(creator)
                .build());
        VocaItem vocaItem = vocaItemRepository.save(VocaItem.builder()
                .word("apple")
                .meaning("사과")
                .partOfSpeech(PartOfSpeech.NOUN)
                .build());
        vocaBookItemRepository.save(VocaBookItem.builder()
                .vocaBook(vocaBook)
                .vocaItem(vocaItem)
                .build());

        mockMvc.perform(delete("/api/voca-books/{id}", vocaBook.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void 단어장_검색_페이징() throws Exception {
        vocaBookRepository.save(VocaBook.builder().title("A").bookType(BookType.DEFAULT).creator(creator).build());
        vocaBookRepository.save(VocaBook.builder().title("B").bookType(BookType.CUSTOM).creator(creator).build());

        mockMvc.perform(get("/api/voca-books")
                        .param("bookType", "CUSTOM")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("B"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }
}
