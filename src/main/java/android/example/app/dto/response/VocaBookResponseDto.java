package android.example.app.dto.response;

import android.example.app.domain.book.VocaBook;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class VocaBookResponseDto {
    private final Long id;
    private final String title;
    private final String bookType;
    private final Long creatorId;
    private final String creatorName;
    private final String bookTypeDescription;

    public VocaBookResponseDto(VocaBook vocaBook) {
        this.id = vocaBook.getId();
        this.title = vocaBook.getTitle();
        this.bookType = vocaBook.getBookType().name();
        this.creatorId = vocaBook.getCreator().getId();
        this.creatorName = vocaBook.getCreator().getName();
        this.bookTypeDescription = vocaBook.getBookType().getDescription();
    }
}
