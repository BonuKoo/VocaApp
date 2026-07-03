package android.example.app.repository;

import android.example.app.domain.wrongnote.WrongAnswerNote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WrongAnswerNoteRepository extends JpaRepository<WrongAnswerNote, Long> {
    Optional<WrongAnswerNote> findByAccount_IdAndVocaItem_Id(Long accountId, Long vocaItemId);
    Page<WrongAnswerNote> findAllByAccount_IdOrderByLastWrongAtDesc(Long accountId, Pageable pageable);
    List<WrongAnswerNote> findAllByAccount_Id(Long accountId);
    void deleteAllByAccount_Id(Long accountId);
    long countByAccount_Id(Long accountId);
}
