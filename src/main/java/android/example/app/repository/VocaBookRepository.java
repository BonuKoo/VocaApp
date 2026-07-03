package android.example.app.repository;

import android.example.app.domain.book.BookType;
import android.example.app.domain.book.VocaBook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface VocaBookRepository extends JpaRepository<VocaBook, Long> {
    Optional<VocaBook> findFirstByBookType(BookType bookType);

    boolean existsByCreator_Id(Long creatorId);

    @Query("select b from VocaBook b where " +
            "(:bookType is null or b.bookType = :bookType) " +
            "and (:creatorId is null or b.creator.id = :creatorId)")
    Page<VocaBook> search(@Param("bookType") BookType bookType,
                          @Param("creatorId") Long creatorId,
                          Pageable pageable);



}