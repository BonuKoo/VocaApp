package android.example.app.repository;

import android.example.app.domain.quiz.Quiz;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    @Query("select q from Quiz q where (:vocaBookId is null or q.vocaBook.id = :vocaBookId)")
    Page<Quiz> search(@Param("vocaBookId") Long vocaBookId, Pageable pageable);
}
