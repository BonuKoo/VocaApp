package android.example.app.dto.response;


import android.example.app.domain.bookitem.VocaBookItem;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class VocaBookItemResponseDto {
    private final Long id;
    private final Long vocaBookId;
    private final VocaItemResponseDto vocaItem;


    public VocaBookItemResponseDto(VocaBookItem vocaBookItem) {
        this.id = vocaBookItem.getId();
        this.vocaBookId = vocaBookItem.getVocaBook().getId();
        this.vocaItem = new VocaItemResponseDto(vocaBookItem.getVocaItem());
    }
}
