package android.example.app.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class VocaBookItemCreateRequestDto {

    @NotNull
    private Long vocaItemId;

    @Builder
    public VocaBookItemCreateRequestDto(Long vocaItemId) {
        this.vocaItemId = vocaItemId;
    }
}