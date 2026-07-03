package android.example.app.repository;

import android.example.app.domain.quiz.QuizAttempt;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {
    Page<QuizAttempt> findAllByAccount_IdOrderByCompletedAtDesc(Long accountId, Pageable pageable);

    Page<QuizAttempt> findAllByQuiz_IdOrderByCompletedAtDesc(Long quizId, Pageable pageable);

    void deleteAllByQuiz_Id(Long quizId);

    void deleteAllByAccount_Id(Long accountId);

    long countByAccount_Id(Long accountId);

    interface AttemptTotals {
        Long getScoreTotal();
        Long getQuestionTotal();
    }

    // 응시 기록이 없으면 null 필드가 반환될 수 있다.
    @Query("select sum(a.score) as scoreTotal, sum(a.totalCount) as questionTotal " +
            "from QuizAttempt a where a.account.id = :accountId")
    AttemptTotals sumScoreAndTotalByAccountId(@Param("accountId") Long accountId);
}
