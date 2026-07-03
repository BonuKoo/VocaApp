package android.example.app.controller;

import android.example.app.domain.account.Account;
import android.example.app.domain.account.AccountRole;
import android.example.app.domain.book.BookType;
import android.example.app.domain.book.VocaBook;
import android.example.app.domain.bookitem.VocaBookItem;
import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import android.example.app.domain.quiz.QuizQuestion;
import android.example.app.domain.quiz.QuizType;
import android.example.app.domain.wrongnote.WrongAnswerNote;
import android.example.app.dto.request.QuizAttemptRequestDto;
import android.example.app.dto.request.QuizCreateRequestDto;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.QuizQuestionRepository;
import android.example.app.repository.StudyRecordRepository;
import android.example.app.repository.VocaBookItemRepository;
import android.example.app.repository.VocaBookRepository;
import android.example.app.repository.VocaItemRepository;
import android.example.app.repository.WrongAnswerNoteRepository;
import com.jayway.jsonpath.JsonPath;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser
class QuizControllerTest {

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

    @Autowired
    QuizQuestionRepository quizQuestionRepository;

    @Autowired
    WrongAnswerNoteRepository wrongAnswerNoteRepository;

    @Autowired
    StudyRecordRepository studyRecordRepository;

    Account account;
    VocaBook vocaBook;
    List<VocaItem> items;

    @BeforeEach
    void setUp() {
        account = accountRepository.save(Account.builder()
                .email("quiz-taker@test.com").password("pw1234").name("응시자").role(AccountRole.STUDENT).build());
        vocaBook = vocaBookRepository.save(VocaBook.builder()
                .title("퀴즈용 단어장").bookType(BookType.CUSTOM).creator(account).build());

        items = new ArrayList<>();
        String[][] wordData = {
                {"alpha", "첫째"}, {"bravo", "둘째"}, {"charlie", "셋째"}, {"delta", "넷째"}, {"echo", "다섯째"}
        };
        for (String[] data : wordData) {
            VocaItem item = vocaItemRepository.save(VocaItem.builder()
                    .word(data[0]).meaning(data[1]).partOfSpeech(PartOfSpeech.NOUN).build());
            vocaBookItemRepository.save(VocaBookItem.builder().vocaBook(vocaBook).vocaItem(item).build());
            items.add(item);
        }
    }

    private String createQuizAndGetResponse(int questionCount) throws Exception {
        String body = objectMapper.writeValueAsString(QuizCreateRequestDto.builder()
                .vocaBookId(vocaBook.getId()).questionCount(questionCount).build());
        return mockMvc.perform(post("/api/quizzes")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void 퀴즈_생성_성공() throws Exception {
        String body = objectMapper.writeValueAsString(QuizCreateRequestDto.builder()
                .vocaBookId(vocaBook.getId()).questionCount(3).build());

        mockMvc.perform(post("/api/quizzes")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("퀴즈용 단어장 퀴즈"))
                .andExpect(jsonPath("$.quizType").value("MEANING_CHOICE"))
                .andExpect(jsonPath("$.vocaBookId").value(vocaBook.getId()))
                .andExpect(jsonPath("$.questions.length()").value(3))
                .andExpect(jsonPath("$.questions[0].choices.length()").value(4))
                // 정답 정보(vocaItemId)는 문제 응답에 노출되지 않아야 한다
                .andExpect(jsonPath("$.questions[0].vocaItemId").doesNotExist());
    }

    @Test
    void 요청_문제수가_단어수보다_많으면_단어수만큼만_출제() throws Exception {
        String response = createQuizAndGetResponse(50);
        int questionCount = JsonPath.read(response, "$.questions.length()");
        assertThat(questionCount).isEqualTo(5);
    }

    @Test
    void 단어가_4개_미만이면_400() throws Exception {
        VocaBook smallBook = vocaBookRepository.save(VocaBook.builder()
                .title("작은 단어장").bookType(BookType.CUSTOM).creator(account).build());
        vocaBookItemRepository.save(VocaBookItem.builder().vocaBook(smallBook).vocaItem(items.get(0)).build());

        String body = objectMapper.writeValueAsString(QuizCreateRequestDto.builder()
                .vocaBookId(smallBook.getId()).questionCount(1).build());

        mockMvc.perform(post("/api/quizzes")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 퀴즈_조회시_동일한_문제와_보기가_유지된다() throws Exception {
        String created = createQuizAndGetResponse(3);
        Integer quizId = JsonPath.read(created, "$.id");
        List<Integer> createdQuestionIds = JsonPath.read(created, "$.questions[*].id");

        String fetched = mockMvc.perform(get("/api/quizzes/{quizId}", quizId))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Integer> fetchedQuestionIds = JsonPath.read(fetched, "$.questions[*].id");

        assertThat(fetchedQuestionIds).isEqualTo(createdQuestionIds);
    }

    @Test
    void 전부_정답이면_만점이고_오답노트는_비어있다() throws Exception {
        String created = createQuizAndGetResponse(3);
        Integer quizId = JsonPath.read(created, "$.id");

        List<QuizQuestion> questions = quizQuestionRepository.findAllByQuizIdWithVocaItem(quizId.longValue());
        List<QuizAttemptRequestDto.AnswerDto> answers = questions.stream()
                .map(q -> QuizAttemptRequestDto.AnswerDto.builder()
                        .quizQuestionId(q.getId())
                        .selectedVocaItemId(q.getVocaItem().getId())
                        .build())
                .toList();
        String body = objectMapper.writeValueAsString(QuizAttemptRequestDto.builder()
                .accountId(account.getId()).answers(answers).build());

        mockMvc.perform(post("/api/quizzes/{quizId}/attempts", quizId)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(3))
                .andExpect(jsonPath("$.totalCount").value(3))
                .andExpect(jsonPath("$.results[*].correct").value(org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is(true))));

        assertThat(wrongAnswerNoteRepository
                .findAllByAccount_IdOrderByLastWrongAtDesc(account.getId(), org.springframework.data.domain.Pageable.unpaged())
                .getTotalElements()).isZero();
    }

    @Test
    void 오답은_오답노트와_학습기록에_반영된다() throws Exception {
        String created = createQuizAndGetResponse(3);
        Integer quizId = JsonPath.read(created, "$.id");

        List<QuizQuestion> questions = quizQuestionRepository.findAllByQuizIdWithVocaItem(quizId.longValue());
        // 첫 문제만 오답(정답이 아닌 보기 선택), 나머지는 정답 제출
        List<QuizAttemptRequestDto.AnswerDto> answers = new ArrayList<>();
        QuizQuestion first = questions.get(0);
        Long wrongChoice = first.getChoiceIds().stream()
                .filter(id -> !id.equals(first.getVocaItem().getId()))
                .findFirst().orElseThrow();
        answers.add(QuizAttemptRequestDto.AnswerDto.builder()
                .quizQuestionId(first.getId()).selectedVocaItemId(wrongChoice).build());
        for (int i = 1; i < questions.size(); i++) {
            QuizQuestion q = questions.get(i);
            answers.add(QuizAttemptRequestDto.AnswerDto.builder()
                    .quizQuestionId(q.getId()).selectedVocaItemId(q.getVocaItem().getId()).build());
        }
        String body = objectMapper.writeValueAsString(QuizAttemptRequestDto.builder()
                .accountId(account.getId()).answers(answers).build());

        mockMvc.perform(post("/api/quizzes/{quizId}/attempts", quizId)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(2))
                .andExpect(jsonPath("$.totalCount").value(3));

        // 오답노트에 틀린 단어가 기록됐는지
        var notes = wrongAnswerNoteRepository
                .findAllByAccount_IdOrderByLastWrongAtDesc(account.getId(), org.springframework.data.domain.Pageable.unpaged());
        assertThat(notes.getTotalElements()).isEqualTo(1);
        assertThat(notes.getContent().get(0).getVocaItem().getId()).isEqualTo(first.getVocaItem().getId());

        // SRS 학습기록: 오답 단어는 stage 0, 정답 단어는 stage 1
        var wrongRecord = studyRecordRepository
                .findByAccount_IdAndVocaItem_Id(account.getId(), first.getVocaItem().getId()).orElseThrow();
        assertThat(wrongRecord.getSrsStage()).isZero();
        assertThat(wrongRecord.getWrongCount()).isEqualTo(1);

        var correctRecord = studyRecordRepository
                .findByAccount_IdAndVocaItem_Id(account.getId(), questions.get(1).getVocaItem().getId()).orElseThrow();
        assertThat(correctRecord.getSrsStage()).isEqualTo(1);
    }

    @Test
    void 일부_문제만_답하면_400() throws Exception {
        String created = createQuizAndGetResponse(3);
        Integer quizId = JsonPath.read(created, "$.id");

        List<QuizQuestion> questions = quizQuestionRepository.findAllByQuizIdWithVocaItem(quizId.longValue());
        QuizQuestion first = questions.get(0);
        String body = objectMapper.writeValueAsString(QuizAttemptRequestDto.builder()
                .accountId(account.getId())
                .answers(List.of(QuizAttemptRequestDto.AnswerDto.builder()
                        .quizQuestionId(first.getId())
                        .selectedVocaItemId(first.getVocaItem().getId())
                        .build()))
                .build());

        mockMvc.perform(post("/api/quizzes/{quizId}/attempts", quizId)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 보기에_없는_선택지를_제출하면_400() throws Exception {
        String created = createQuizAndGetResponse(3);
        Integer quizId = JsonPath.read(created, "$.id");

        List<QuizQuestion> questions = quizQuestionRepository.findAllByQuizIdWithVocaItem(quizId.longValue());
        List<QuizAttemptRequestDto.AnswerDto> answers = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestion q = questions.get(i);
            // 첫 문제에 보기에 존재할 수 없는 id를 제출
            Long selected = (i == 0) ? 999999L : q.getVocaItem().getId();
            answers.add(QuizAttemptRequestDto.AnswerDto.builder()
                    .quizQuestionId(q.getId()).selectedVocaItemId(selected).build());
        }
        String body = objectMapper.writeValueAsString(QuizAttemptRequestDto.builder()
                .accountId(account.getId()).answers(answers).build());

        mockMvc.perform(post("/api/quizzes/{quizId}/attempts", quizId)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void WORD_CHOICE_퀴즈는_뜻을_보여주고_단어를_노출하지_않는다() throws Exception {
        String body = objectMapper.writeValueAsString(QuizCreateRequestDto.builder()
                .vocaBookId(vocaBook.getId()).questionCount(3).quizType(QuizType.WORD_CHOICE).build());

        mockMvc.perform(post("/api/quizzes")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quizType").value("WORD_CHOICE"))
                .andExpect(jsonPath("$.questions[0].questionText").exists())
                .andExpect(jsonPath("$.questions[0].choices[0].text").exists())
                // 정답 단어가 문제에 노출되면 보기와 대조해 정답을 알 수 있으므로 노출 금지
                .andExpect(jsonPath("$.questions[0].word").doesNotExist())
                .andExpect(jsonPath("$.questions[0].choices[0].meaning").doesNotExist());
    }

    @Test
    void 오답노트_기반_퀴즈_생성() throws Exception {
        wrongAnswerNoteRepository.save(WrongAnswerNote.builder()
                .account(account).vocaItem(items.get(0)).build());
        wrongAnswerNoteRepository.save(WrongAnswerNote.builder()
                .account(account).vocaItem(items.get(1)).build());

        String body = objectMapper.writeValueAsString(QuizCreateRequestDto.builder()
                .fromWrongNotes(true).accountId(account.getId()).questionCount(10).build());

        mockMvc.perform(post("/api/quizzes")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("오답노트 퀴즈"))
                // 오답노트 단어 수만큼만 출제되고, 보기는 전체 단어 풀에서 4개가 구성된다
                .andExpect(jsonPath("$.questions.length()").value(2))
                .andExpect(jsonPath("$.questions[0].choices.length()").value(4));
    }

    @Test
    void 오답노트_퀴즈는_accountId가_없으면_400() throws Exception {
        String body = objectMapper.writeValueAsString(QuizCreateRequestDto.builder()
                .fromWrongNotes(true).questionCount(5).build());

        mockMvc.perform(post("/api/quizzes")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 오답노트가_비어있으면_400() throws Exception {
        String body = objectMapper.writeValueAsString(QuizCreateRequestDto.builder()
                .fromWrongNotes(true).accountId(account.getId()).questionCount(5).build());

        mockMvc.perform(post("/api/quizzes")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 퀴즈_응시_이력이_조회된다() throws Exception {
        String created = createQuizAndGetResponse(3);
        Integer quizId = JsonPath.read(created, "$.id");
        submitAllCorrect(quizId.longValue());

        mockMvc.perform(get("/api/quizzes/{quizId}/attempts", quizId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].score").value(3))
                .andExpect(jsonPath("$.content[0].quizId").value(quizId));

        mockMvc.perform(get("/api/quiz-attempts").param("accountId", String.valueOf(account.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].accountId").value(account.getId()));
    }

    @Test
    void 퀴즈_삭제시_응시기록까지_함께_삭제된다() throws Exception {
        String created = createQuizAndGetResponse(3);
        Integer quizId = JsonPath.read(created, "$.id");
        submitAllCorrect(quizId.longValue());

        mockMvc.perform(delete("/api/quizzes/{quizId}", quizId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/quizzes/{quizId}", quizId))
                .andExpect(status().isNotFound());
    }

    private void submitAllCorrect(Long quizId) throws Exception {
        List<QuizQuestion> questions = quizQuestionRepository.findAllByQuizIdWithVocaItem(quizId);
        List<QuizAttemptRequestDto.AnswerDto> answers = questions.stream()
                .map(q -> QuizAttemptRequestDto.AnswerDto.builder()
                        .quizQuestionId(q.getId())
                        .selectedVocaItemId(q.getVocaItem().getId())
                        .build())
                .toList();
        String body = objectMapper.writeValueAsString(QuizAttemptRequestDto.builder()
                .accountId(account.getId()).answers(answers).build());
        mockMvc.perform(post("/api/quizzes/{quizId}/attempts", quizId)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void 존재하지_않는_퀴즈에_응시하면_404() throws Exception {
        String body = objectMapper.writeValueAsString(QuizAttemptRequestDto.builder()
                .accountId(account.getId())
                .answers(List.of(QuizAttemptRequestDto.AnswerDto.builder()
                        .quizQuestionId(1L).selectedVocaItemId(1L).build()))
                .build());

        mockMvc.perform(post("/api/quizzes/{quizId}/attempts", 999999L)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
    }
}
