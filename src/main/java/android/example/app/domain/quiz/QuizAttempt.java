package android.example.app.domain.quiz;

import android.example.app.common.BaseTimeEntity;
import android.example.app.domain.account.Account;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "quiz_attempt")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuizAttempt extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(nullable = false)
    private int score;

    @Column(nullable = false)
    private int totalCount;

    @Column(nullable = false)
    private LocalDateTime completedAt;

    @Builder
    private QuizAttempt(Quiz quiz, Account account, int score, int totalCount) {
        this.quiz = quiz;
        this.account = account;
        this.score = score;
        this.totalCount = totalCount;
        this.completedAt = LocalDateTime.now();
    }
}
