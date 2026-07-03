package android.example.app.service;

import android.example.app.domain.account.Account;
import android.example.app.domain.item.VocaItem;
import android.example.app.domain.study.StudyRecord;
import android.example.app.dto.request.StudyReviewRequestDto;
import android.example.app.dto.response.PageResponseDto;
import android.example.app.dto.response.StudyRecordResponseDto;
import android.example.app.dto.response.StudyStatsResponseDto;
import android.example.app.exception.AccountNotFoundException;
import android.example.app.exception.VocaItemNotFoundException;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.QuizAttemptRepository;
import android.example.app.repository.StudyRecordRepository;
import android.example.app.repository.VocaItemRepository;
import android.example.app.repository.WrongAnswerNoteRepository;
import android.example.app.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class StudyRecordService {

    private final AccountRepository accountRepository;
    private final VocaItemRepository vocaItemRepository;
    private final StudyRecordRepository studyRecordRepository;
    private final WrongAnswerNoteRepository wrongAnswerNoteRepository;
    private final QuizAttemptRepository quizAttemptRepository;

    /** 학습 결과를 반영한다. 처음 학습하는 단어면 기록을 새로 만들고, 아니면 SRS 단계를 갱신한다. */
    @Transactional
    public StudyRecordResponseDto review(StudyReviewRequestDto requestDto) {
        SecurityUtil.verifyAccountAccess(requestDto.getAccountId());
        Account account = accountRepository.findById(requestDto.getAccountId())
                .orElseThrow(() -> new AccountNotFoundException(requestDto.getAccountId()));
        VocaItem vocaItem = vocaItemRepository.findById(requestDto.getVocaItemId())
                .orElseThrow(() -> new VocaItemNotFoundException(requestDto.getVocaItemId()));

        StudyRecord studyRecord = studyRecordRepository
                .findByAccount_IdAndVocaItem_Id(account.getId(), vocaItem.getId())
                .orElseGet(() -> studyRecordRepository.save(
                        StudyRecord.builder().account(account).vocaItem(vocaItem).build()));

        studyRecord.applyReview(requestDto.getCorrect());
        return new StudyRecordResponseDto(studyRecord);
    }

    /** 복습 시점(nextReviewAt)이 지난 단어 목록을 오래된 순으로 반환한다. */
    @Transactional(readOnly = true)
    public PageResponseDto<StudyRecordResponseDto> getDueRecords(Long accountId, Pageable pageable) {
        SecurityUtil.verifyAccountAccess(accountId);
        if (!accountRepository.existsById(accountId)) {
            throw new AccountNotFoundException(accountId);
        }
        Page<StudyRecord> page = studyRecordRepository
                .findAllByAccount_IdAndNextReviewAtLessThanEqualOrderByNextReviewAtAsc(
                        accountId, LocalDateTime.now(), pageable);
        return new PageResponseDto<>(page, StudyRecordResponseDto::new);
    }

    /** 계정의 학습 현황(SRS 분포, 정답률, 복습 예정, 오답노트, 퀴즈 이력)을 집계한다. */
    @Transactional(readOnly = true)
    public StudyStatsResponseDto getStats(Long accountId) {
        SecurityUtil.verifyAccountAccess(accountId);
        if (!accountRepository.existsById(accountId)) {
            throw new AccountNotFoundException(accountId);
        }

        Map<Integer, Long> stageCounts = studyRecordRepository.countByStage(accountId).stream()
                .collect(Collectors.toMap(
                        StudyRecordRepository.StageCount::getSrsStage,
                        StudyRecordRepository.StageCount::getRecordCount));
        List<StudyStatsResponseDto.StageCountDto> stageDistribution = IntStream
                .rangeClosed(0, StudyRecord.maxStage())
                .mapToObj(stage -> new StudyStatsResponseDto.StageCountDto(
                        stage, stageCounts.getOrDefault(stage, 0L)))
                .toList();

        StudyRecordRepository.StudyTotals studyTotals = studyRecordRepository.sumCountsByAccountId(accountId);
        QuizAttemptRepository.AttemptTotals attemptTotals = quizAttemptRepository.sumScoreAndTotalByAccountId(accountId);
        long quizTotalScore = attemptTotals.getScoreTotal() != null ? attemptTotals.getScoreTotal() : 0L;
        long quizTotalQuestions = attemptTotals.getQuestionTotal() != null ? attemptTotals.getQuestionTotal() : 0L;

        return StudyStatsResponseDto.builder()
                .accountId(accountId)
                .totalStudiedWords(studyRecordRepository.countByAccount_Id(accountId))
                .totalCorrectCount(studyTotals.getCorrectTotal() != null ? studyTotals.getCorrectTotal() : 0L)
                .totalWrongCount(studyTotals.getWrongTotal() != null ? studyTotals.getWrongTotal() : 0L)
                .dueCount(studyRecordRepository.countByAccount_IdAndNextReviewAtLessThanEqual(
                        accountId, LocalDateTime.now()))
                .stageDistribution(stageDistribution)
                .wrongNoteCount(wrongAnswerNoteRepository.countByAccount_Id(accountId))
                .quizAttemptCount(quizAttemptRepository.countByAccount_Id(accountId))
                .quizTotalScore(quizTotalScore)
                .quizTotalQuestions(quizTotalQuestions)
                .quizAccuracy(quizTotalQuestions > 0 ? (double) quizTotalScore / quizTotalQuestions : 0.0)
                .build();
    }
}
