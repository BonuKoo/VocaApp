package android.example.app.dto.response;

import android.example.app.domain.quiz.QuizAttempt;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class QuizAttemptSummaryResponseDto {
    private final Long attemptId;
    private final Long quizId;
    private final String quizTitle;
    private final Long accountId;
    private final int score;
    private final int totalCount;
    private final LocalDateTime completedAt;

    public QuizAttemptSummaryResponseDto(QuizAttempt attempt) {
        this.attemptId = attempt.getId();
        this.quizId = attempt.getQuiz().getId();
        this.quizTitle = attempt.getQuiz().getTitle();
        this.accountId = attempt.getAccount().getId();
        this.score = attempt.getScore();
        this.totalCount = attempt.getTotalCount();
        this.completedAt = attempt.getCompletedAt();
    }
}
