package android.example.app.dto.response;

import android.example.app.domain.quiz.QuizAttempt;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
public class QuizAttemptResultDto {
    private final Long attemptId;
    private final Long quizId;
    private final Long accountId;
    private final int score;
    private final int totalCount;
    private final LocalDateTime completedAt;
    private final List<QuestionResultDto> results;

    public QuizAttemptResultDto(QuizAttempt attempt, List<QuestionResultDto> results) {
        this.attemptId = attempt.getId();
        this.quizId = attempt.getQuiz().getId();
        this.accountId = attempt.getAccount().getId();
        this.score = attempt.getScore();
        this.totalCount = attempt.getTotalCount();
        this.completedAt = attempt.getCompletedAt();
        this.results = results;
    }

    @Getter
    public static class QuestionResultDto {
        private final Long quizQuestionId;
        private final String word;
        private final boolean correct;
        private final Long correctVocaItemId;
        private final String correctMeaning;
        private final Long selectedVocaItemId;

        public QuestionResultDto(Long quizQuestionId, String word, boolean correct,
                                 Long correctVocaItemId, String correctMeaning, Long selectedVocaItemId) {
            this.quizQuestionId = quizQuestionId;
            this.word = word;
            this.correct = correct;
            this.correctVocaItemId = correctVocaItemId;
            this.correctMeaning = correctMeaning;
            this.selectedVocaItemId = selectedVocaItemId;
        }
    }
}
