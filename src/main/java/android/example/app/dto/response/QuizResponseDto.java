package android.example.app.dto.response;

import android.example.app.domain.quiz.Quiz;
import android.example.app.domain.quiz.QuizQuestion;
import android.example.app.domain.item.VocaItem;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Getter
public class QuizResponseDto {
    private final Long id;
    private final String title;
    private final String quizType;
    private final String quizTypeDescription;
    private final Long vocaBookId;
    private final List<QuizQuestionResponseDto> questions;
    private final LocalDateTime createdAt;

    // choiceItemMap: 보기로 쓰일 VocaItem들을 id로 조회할 수 있는 맵 (서비스에서 일괄 로딩)
    public QuizResponseDto(Quiz quiz, List<QuizQuestion> questions, Map<Long, VocaItem> choiceItemMap) {
        this.id = quiz.getId();
        this.title = quiz.getTitle();
        this.quizType = quiz.getQuizType().name();
        this.quizTypeDescription = quiz.getQuizType().getDescription();
        this.vocaBookId = quiz.getVocaBook() == null ? null : quiz.getVocaBook().getId();
        this.questions = questions.stream()
                .map(q -> new QuizQuestionResponseDto(q, choiceItemMap, quiz.getQuizType()))
                .toList();
        this.createdAt = quiz.getCreatedAt();
    }
}
