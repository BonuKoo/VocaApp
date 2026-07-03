package android.example.app.dto.request;

import android.example.app.domain.book.BookType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class VocaBookCreateRequestDto {

    @NotBlank
    private String title;

    @NotNull
    private BookType bookType;

    @NotNull
    private Long creatorId;

    @Builder
    public VocaBookCreateRequestDto(String title, BookType bookType, Long creatorId) {
        this.title = title;
        this.bookType = bookType;
        this.creatorId = creatorId;
    }

}
