package android.example.app.domain.quiz;

import android.example.app.common.BaseTimeEntity;
import android.example.app.domain.book.VocaBook;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "quiz")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Quiz extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private QuizType quizType;

    // null이면 특정 단어장이 아닌 전체 단어 풀에서 출제된 퀴즈
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voca_book_id")
    private VocaBook vocaBook;

    @Builder
    private Quiz(String title, QuizType quizType, VocaBook vocaBook) {
        this.title = title;
        this.quizType = quizType;
        this.vocaBook = vocaBook;
    }
}
