package android.example.app.controller;

import android.example.app.domain.account.Account;
import android.example.app.domain.account.AccountRole;
import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import android.example.app.domain.study.StudyRecord;
import android.example.app.dto.request.StudyReviewRequestDto;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.StudyRecordRepository;
import android.example.app.repository.VocaItemRepository;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser
class StudyRecordControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    AccountRepository accountRepository;

    @Autowired
    VocaItemRepository vocaItemRepository;

    @Autowired
    StudyRecordRepository studyRecordRepository;

    Account account;
    VocaItem vocaItem;

    @BeforeEach
    void setUp() {
        account = accountRepository.save(Account.builder()
                .email("learner@test.com").password("pw1234").name("학습자").role(AccountRole.STUDENT).build());
        vocaItem = vocaItemRepository.save(VocaItem.builder()
                .word("resilient").meaning("회복력 있는").partOfSpeech(PartOfSpeech.ADJECTIVE).build());
    }

    private String reviewBody(Long accountId, Long vocaItemId, boolean correct) throws Exception {
        return objectMapper.writeValueAsString(StudyReviewRequestDto.builder()
                .accountId(accountId).vocaItemId(vocaItemId).correct(correct).build());
    }

    @Test
    void 처음_학습하는_단어는_기록이_새로_생긴다() throws Exception {
        mockMvc.perform(post("/api/study/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewBody(account.getId(), vocaItem.getId(), true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(account.getId()))
                .andExpect(jsonPath("$.vocaItemId").value(vocaItem.getId()))
                .andExpect(jsonPath("$.srsStage").value(1))
                .andExpect(jsonPath("$.correctCount").value(1))
                .andExpect(jsonPath("$.wrongCount").value(0));
    }

    @Test
    void 정답을_반복하면_srsStage가_올라간다() throws Exception {
        reviewOnce(true);
        reviewOnce(true);

        mockMvc.perform(post("/api/study/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewBody(account.getId(), vocaItem.getId(), true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.srsStage").value(3))
                .andExpect(jsonPath("$.correctCount").value(3));
    }

    @Test
    void 오답이면_srsStage가_0으로_초기화된다() throws Exception {
        reviewOnce(true);
        reviewOnce(true);

        mockMvc.perform(post("/api/study/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewBody(account.getId(), vocaItem.getId(), false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.srsStage").value(0))
                .andExpect(jsonPath("$.correctCount").value(2))
                .andExpect(jsonPath("$.wrongCount").value(1));
    }

    @Test
    void 존재하지_않는_계정이면_404() throws Exception {
        mockMvc.perform(post("/api/study/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewBody(999999L, vocaItem.getId(), true)))
                .andExpect(status().isNotFound());
    }

    @Test
    void 존재하지_않는_단어면_404() throws Exception {
        mockMvc.perform(post("/api/study/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewBody(account.getId(), 999999L, true)))
                .andExpect(status().isNotFound());
    }

    @Test
    void 복습_예정_단어만_조회된다() throws Exception {
        VocaItem dueItem = vocaItemRepository.save(VocaItem.builder()
                .word("overdue").meaning("기한이 지난").partOfSpeech(PartOfSpeech.ADJECTIVE).build());
        StudyRecord dueRecord = studyRecordRepository.save(
                StudyRecord.builder().account(account).vocaItem(dueItem).build());
        ReflectionTestUtils.setField(dueRecord, "nextReviewAt", LocalDateTime.now().minusDays(1));

        VocaItem notDueItem = vocaItemRepository.save(VocaItem.builder()
                .word("future").meaning("미래의").partOfSpeech(PartOfSpeech.ADJECTIVE).build());
        studyRecordRepository.save(StudyRecord.builder().account(account).vocaItem(notDueItem).build());

        mockMvc.perform(get("/api/study/reviews/due").param("accountId", String.valueOf(account.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].vocaItemId").value(dueItem.getId()));
    }

    @Test
    void 학습_통계가_집계된다() throws Exception {
        // vocaItem: 정답 2회 → stage 2
        reviewOnce(true);
        reviewOnce(true);

        // 두 번째 단어: 오답 1회 → stage 0
        VocaItem wrongItem = vocaItemRepository.save(VocaItem.builder()
                .word("tricky").meaning("까다로운").partOfSpeech(PartOfSpeech.ADJECTIVE).build());
        mockMvc.perform(post("/api/study/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewBody(account.getId(), wrongItem.getId(), false)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/study/stats").param("accountId", String.valueOf(account.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(account.getId()))
                .andExpect(jsonPath("$.totalStudiedWords").value(2))
                .andExpect(jsonPath("$.totalCorrectCount").value(2))
                .andExpect(jsonPath("$.totalWrongCount").value(1))
                // 0~4단계가 모두 내려오고, 0단계 1개 / 2단계 1개
                .andExpect(jsonPath("$.stageDistribution.length()").value(5))
                .andExpect(jsonPath("$.stageDistribution[0].count").value(1))
                .andExpect(jsonPath("$.stageDistribution[2].count").value(1))
                .andExpect(jsonPath("$.quizAttemptCount").value(0))
                .andExpect(jsonPath("$.quizAccuracy").value(0.0));
    }

    @Test
    void 통계_조회시_존재하지_않는_계정이면_404() throws Exception {
        mockMvc.perform(get("/api/study/stats").param("accountId", "999999"))
                .andExpect(status().isNotFound());
    }

    private void reviewOnce(boolean correct) throws Exception {
        mockMvc.perform(post("/api/study/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewBody(account.getId(), vocaItem.getId(), correct)))
                .andExpect(status().isOk());
    }
}
