package android.example.app.repository;

import android.example.app.domain.study.StudyRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface StudyRecordRepository extends JpaRepository<StudyRecord, Long> {
    Optional<StudyRecord> findByAccount_IdAndVocaItem_Id(Long accountId, Long vocaItemId);

    Page<StudyRecord> findAllByAccount_IdAndNextReviewAtLessThanEqualOrderByNextReviewAtAsc(
            Long accountId, LocalDateTime now, Pageable pageable);

    long countByAccount_Id(Long accountId);

    long countByAccount_IdAndNextReviewAtLessThanEqual(Long accountId, LocalDateTime now);

    void deleteAllByAccount_Id(Long accountId);

    interface StageCount {
        int getSrsStage();
        long getRecordCount();
    }

    @Query("select r.srsStage as srsStage, count(r) as recordCount from StudyRecord r " +
            "where r.account.id = :accountId group by r.srsStage")
    List<StageCount> countByStage(@Param("accountId") Long accountId);

    interface StudyTotals {
        Long getCorrectTotal();
        Long getWrongTotal();
    }

    @Query("select sum(r.correctCount) as correctTotal, sum(r.wrongCount) as wrongTotal " +
            "from StudyRecord r where r.account.id = :accountId")
    StudyTotals sumCountsByAccountId(@Param("accountId") Long accountId);
}
