package android.example.app.repository;

import android.example.app.domain.quiz.QuizQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuizQuestionRepository extends JpaRepository<QuizQuestion, Long> {

    @Query("select qq from QuizQuestion qq " +
            "join fetch qq.vocaItem " +
            "where qq.quiz.id = :quizId order by qq.questionOrder asc")
    List<QuizQuestion> findAllByQuizIdWithVocaItem(@Param("quizId") Long quizId);

    void deleteAllByQuiz_Id(Long quizId);
}
