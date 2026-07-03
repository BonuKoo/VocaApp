package android.example.app.dto.response;

import android.example.app.domain.quiz.Quiz;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class QuizSummaryResponseDto {
    private final Long id;
    private final String title;
    private final String quizType;
    private final Long vocaBookId;
    private final LocalDateTime createdAt;

    public QuizSummaryResponseDto(Quiz quiz) {
        this.id = quiz.getId();
        this.title = quiz.getTitle();
        this.quizType = quiz.getQuizType().name();
        this.vocaBookId = quiz.getVocaBook() == null ? null : quiz.getVocaBook().getId();
        this.createdAt = quiz.getCreatedAt();
    }
}
