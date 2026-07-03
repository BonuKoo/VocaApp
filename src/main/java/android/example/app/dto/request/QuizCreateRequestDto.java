package android.example.app.dto.request;

import android.example.app.domain.quiz.QuizType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class QuizCreateRequestDto {

    // null이면 전체 단어 풀에서 출제
    private Long vocaBookId;

    private String title;

    @NotNull
    @Min(1)
    @Max(50)
    private Integer questionCount;

    // null이면 MEANING_CHOICE (단어를 보고 뜻 고르기)
    private QuizType quizType;

    // true면 accountId 계정의 오답노트 단어에서 출제 (vocaBookId는 무시)
    private Boolean fromWrongNotes;

    // fromWrongNotes=true일 때 필수
    private Long accountId;

    @Builder
    public QuizCreateRequestDto(Long vocaBookId, String title, Integer questionCount,
                                QuizType quizType, Boolean fromWrongNotes, Long accountId) {
        this.vocaBookId = vocaBookId;
        this.title = title;
        this.questionCount = questionCount;
        this.quizType = quizType;
        this.fromWrongNotes = fromWrongNotes;
        this.accountId = accountId;
    }

    public QuizType resolveQuizType() {
        return quizType != null ? quizType : QuizType.MEANING_CHOICE;
    }

    public boolean isFromWrongNotes() {
        return Boolean.TRUE.equals(fromWrongNotes);
    }
}
