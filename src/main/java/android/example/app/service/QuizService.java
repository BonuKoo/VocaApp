package android.example.app.service;

import android.example.app.domain.account.Account;
import android.example.app.domain.book.VocaBook;
import android.example.app.domain.item.VocaItem;
import android.example.app.domain.quiz.Quiz;
import android.example.app.domain.quiz.QuizAttempt;
import android.example.app.domain.quiz.QuizQuestion;
import android.example.app.domain.quiz.QuizType;
import android.example.app.domain.wrongnote.WrongAnswerNote;
import android.example.app.dto.request.QuizAttemptRequestDto;
import android.example.app.dto.request.QuizCreateRequestDto;
import android.example.app.dto.request.StudyReviewRequestDto;
import android.example.app.dto.response.PageResponseDto;
import android.example.app.dto.response.QuizAttemptResultDto;
import android.example.app.dto.response.QuizAttemptSummaryResponseDto;
import android.example.app.dto.response.QuizResponseDto;
import android.example.app.dto.response.QuizSummaryResponseDto;
import android.example.app.exception.AccountNotFoundException;
import android.example.app.exception.InsufficientQuizItemsException;
import android.example.app.exception.InvalidQuizAnswerException;
import android.example.app.exception.InvalidQuizRequestException;
import android.example.app.exception.QuizNotFoundException;
import android.example.app.exception.VocaBookNotFoundException;
import android.example.app.repository.AccountRepository;
import android.example.app.repository.QuizAttemptRepository;
import android.example.app.repository.QuizQuestionRepository;
import android.example.app.repository.QuizRepository;
import android.example.app.repository.VocaBookItemRepository;
import android.example.app.repository.VocaBookRepository;
import android.example.app.repository.VocaItemRepository;
import android.example.app.repository.WrongAnswerNoteRepository;
import android.example.app.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuizService {

    // 4지선다: 정답 1개 + 오답 보기 3개
    private static final int CHOICE_COUNT = 4;

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final VocaBookRepository vocaBookRepository;
    private final VocaBookItemRepository vocaBookItemRepository;
    private final VocaItemRepository vocaItemRepository;
    private final AccountRepository accountRepository;
    private final WrongAnswerNoteRepository wrongAnswerNoteRepository;
    private final StudyRecordService studyRecordService;

    /**
     * 단어장(전체 단어 풀 또는 오답노트)에서 랜덤으로 문제를 뽑아 퀴즈를 생성한다.
     * 보기 구성은 생성 시점에 확정해 저장하므로 이후 재조회해도 동일한 문제가 유지된다.
     */
    @Transactional
    public QuizResponseDto createQuiz(QuizCreateRequestDto requestDto) {
        VocaBook vocaBook = null;
        List<VocaItem> answerPool;
        List<VocaItem> distractorPool;
        String defaultTitle;

        if (requestDto.isFromWrongNotes()) {
            if (requestDto.getAccountId() == null) {
                throw new InvalidQuizRequestException("오답노트 퀴즈를 만들려면 accountId가 필요합니다.");
            }
            SecurityUtil.verifyAccountAccess(requestDto.getAccountId());
            Account account = accountRepository.findById(requestDto.getAccountId())
                    .orElseThrow(() -> new AccountNotFoundException(requestDto.getAccountId()));
            // 출제는 오답노트 단어에서, 오답 보기는 전체 단어 풀에서 뽑는다.
            answerPool = wrongAnswerNoteRepository.findAllByAccount_Id(account.getId()).stream()
                    .map(WrongAnswerNote::getVocaItem)
                    .collect(Collectors.toCollection(ArrayList::new));
            distractorPool = new ArrayList<>(vocaItemRepository.findAll());
            defaultTitle = "오답노트 퀴즈";
            if (answerPool.isEmpty()) {
                throw new InsufficientQuizItemsException(1, 0);
            }
        } else if (requestDto.getVocaBookId() != null) {
            vocaBook = vocaBookRepository.findById(requestDto.getVocaBookId())
                    .orElseThrow(() -> new VocaBookNotFoundException(requestDto.getVocaBookId()));
            answerPool = vocaBookItemRepository.findAllByVocaBookIdWithVocaItem(vocaBook.getId()).stream()
                    .map(bi -> bi.getVocaItem())
                    .collect(Collectors.toCollection(ArrayList::new));
            distractorPool = answerPool;
            defaultTitle = vocaBook.getTitle() + " 퀴즈";
        } else {
            answerPool = new ArrayList<>(vocaItemRepository.findAll());
            distractorPool = answerPool;
            defaultTitle = "전체 단어 퀴즈";
        }

        if (distractorPool.size() < CHOICE_COUNT) {
            throw new InsufficientQuizItemsException(CHOICE_COUNT, distractorPool.size());
        }

        String title = (requestDto.getTitle() != null && !requestDto.getTitle().isBlank())
                ? requestDto.getTitle()
                : defaultTitle;

        Quiz quiz = quizRepository.save(Quiz.builder()
                .title(title)
                .quizType(requestDto.resolveQuizType())
                .vocaBook(vocaBook)
                .build());

        Collections.shuffle(answerPool);
        int questionCount = Math.min(requestDto.getQuestionCount(), answerPool.size());
        List<VocaItem> answerItems = answerPool.subList(0, questionCount);

        List<QuizQuestion> questions = new ArrayList<>();
        for (int i = 0; i < answerItems.size(); i++) {
            VocaItem answer = answerItems.get(i);
            questions.add(quizQuestionRepository.save(QuizQuestion.builder()
                    .quiz(quiz)
                    .vocaItem(answer)
                    .questionOrder(i + 1)
                    .choiceIds(buildChoiceIds(answer, distractorPool))
                    .build()));
        }

        return new QuizResponseDto(quiz, questions, loadChoiceItems(questions));
    }

    @Transactional(readOnly = true)
    public QuizResponseDto getQuiz(Long quizId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new QuizNotFoundException(quizId));
        List<QuizQuestion> questions = quizQuestionRepository.findAllByQuizIdWithVocaItem(quizId);
        return new QuizResponseDto(quiz, questions, loadChoiceItems(questions));
    }

    @Transactional(readOnly = true)
    public PageResponseDto<QuizSummaryResponseDto> searchQuizzes(Long vocaBookId, Pageable pageable) {
        Page<Quiz> page = quizRepository.search(vocaBookId, pageable);
        return new PageResponseDto<>(page, QuizSummaryResponseDto::new);
    }

    /** 특정 퀴즈의 응시 이력을 최신순으로 조회한다. */
    @Transactional(readOnly = true)
    public PageResponseDto<QuizAttemptSummaryResponseDto> getQuizAttempts(Long quizId, Pageable pageable) {
        if (!quizRepository.existsById(quizId)) {
            throw new QuizNotFoundException(quizId);
        }
        Page<QuizAttempt> page = quizAttemptRepository.findAllByQuiz_IdOrderByCompletedAtDesc(quizId, pageable);
        return new PageResponseDto<>(page, QuizAttemptSummaryResponseDto::new);
    }

    /** 계정의 전체 퀴즈 응시 이력을 최신순으로 조회한다. 본인(또는 ADMIN)만 가능. */
    @Transactional(readOnly = true)
    public PageResponseDto<QuizAttemptSummaryResponseDto> getAccountAttempts(Long accountId, Pageable pageable) {
        SecurityUtil.verifyAccountAccess(accountId);
        if (!accountRepository.existsById(accountId)) {
            throw new AccountNotFoundException(accountId);
        }
        Page<QuizAttempt> page = quizAttemptRepository.findAllByAccount_IdOrderByCompletedAtDesc(accountId, pageable);
        return new PageResponseDto<>(page, QuizAttemptSummaryResponseDto::new);
    }

    /** 퀴즈를 문제/응시 기록과 함께 삭제한다. */
    @Transactional
    public void deleteQuiz(Long quizId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new QuizNotFoundException(quizId));
        quizAttemptRepository.deleteAllByQuiz_Id(quizId);
        quizQuestionRepository.deleteAllByQuiz_Id(quizId);
        quizRepository.delete(quiz);
    }

    /**
     * 답안을 채점해 응시 기록을 남긴다.
     * 오답은 오답노트에 누적되고, 정답/오답 모두 SRS 학습 기록(StudyRecord)에 반영된다.
     */
    @Transactional
    public QuizAttemptResultDto submitAttempt(Long quizId, QuizAttemptRequestDto requestDto) {
        SecurityUtil.verifyAccountAccess(requestDto.getAccountId());
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new QuizNotFoundException(quizId));
        Account account = accountRepository.findById(requestDto.getAccountId())
                .orElseThrow(() -> new AccountNotFoundException(requestDto.getAccountId()));

        List<QuizQuestion> questions = quizQuestionRepository.findAllByQuizIdWithVocaItem(quizId);
        Map<Long, QuizQuestion> questionMap = questions.stream()
                .collect(Collectors.toMap(QuizQuestion::getId, Function.identity()));

        if (requestDto.getAnswers().size() != questions.size()) {
            throw new InvalidQuizAnswerException(
                    "모든 문제에 답해야 합니다. 문제 수=" + questions.size() + ", 제출된 답안 수=" + requestDto.getAnswers().size());
        }

        List<QuizAttemptResultDto.QuestionResultDto> results = new ArrayList<>();
        int score = 0;
        for (QuizAttemptRequestDto.AnswerDto answer : requestDto.getAnswers()) {
            QuizQuestion question = questionMap.remove(answer.getQuizQuestionId());
            if (question == null) {
                throw new InvalidQuizAnswerException(
                        "이 퀴즈의 문제가 아니거나 중복 제출된 답안입니다. quizQuestionId=" + answer.getQuizQuestionId());
            }
            if (!question.getChoiceIds().contains(answer.getSelectedVocaItemId())) {
                throw new InvalidQuizAnswerException(
                        "보기에 없는 선택지입니다. quizQuestionId=" + answer.getQuizQuestionId());
            }

            boolean correct = question.isCorrect(answer.getSelectedVocaItemId());
            if (correct) {
                score++;
            } else {
                recordWrongAnswer(account, question.getVocaItem());
            }
            studyRecordService.review(StudyReviewRequestDto.builder()
                    .accountId(account.getId())
                    .vocaItemId(question.getVocaItem().getId())
                    .correct(correct)
                    .build());

            results.add(new QuizAttemptResultDto.QuestionResultDto(
                    question.getId(),
                    question.getVocaItem().getWord(),
                    correct,
                    question.getVocaItem().getId(),
                    question.getVocaItem().getMeaning(),
                    answer.getSelectedVocaItemId()));
        }

        QuizAttempt attempt = quizAttemptRepository.save(QuizAttempt.builder()
                .quiz(quiz)
                .account(account)
                .score(score)
                .totalCount(questions.size())
                .build());

        return new QuizAttemptResultDto(attempt, results);
    }

    // 정답 1개 + 풀에서 뽑은 오답 3개를 섞어 보기 id 목록을 만든다.
    private List<Long> buildChoiceIds(VocaItem answer, List<VocaItem> pool) {
        List<VocaItem> distractors = new ArrayList<>(pool);
        distractors.removeIf(item -> item.getId().equals(answer.getId()));
        Collections.shuffle(distractors);

        List<Long> choiceIds = new ArrayList<>();
        choiceIds.add(answer.getId());
        distractors.stream().limit(CHOICE_COUNT - 1).forEach(item -> choiceIds.add(item.getId()));
        Collections.shuffle(choiceIds);
        return choiceIds;
    }

    // 문제들의 보기로 등장하는 모든 VocaItem을 한 번에 로딩한다 (문제별 개별 조회 방지)
    private Map<Long, VocaItem> loadChoiceItems(List<QuizQuestion> questions) {
        List<Long> allChoiceIds = questions.stream()
                .flatMap(q -> q.getChoiceIds().stream())
                .distinct()
                .toList();
        return vocaItemRepository.findAllById(allChoiceIds).stream()
                .collect(Collectors.toMap(VocaItem::getId, Function.identity()));
    }

    private void recordWrongAnswer(Account account, VocaItem vocaItem) {
        wrongAnswerNoteRepository.findByAccount_IdAndVocaItem_Id(account.getId(), vocaItem.getId())
                .ifPresentOrElse(
                        WrongAnswerNote::recordWrong,
                        () -> wrongAnswerNoteRepository.save(WrongAnswerNote.builder()
                                .account(account)
                                .vocaItem(vocaItem)
                                .build()));
    }
}
