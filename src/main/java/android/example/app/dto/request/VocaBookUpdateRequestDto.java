package android.example.app.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class VocaBookUpdateRequestDto {
    @NotBlank
    private String title;

    @Builder
    public VocaBookUpdateRequestDto(String title) {
        this.title = title;
    }
}
