package android.example.app.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 개발용 더미 데이터 대량 생성 요청. 각 항목은 생략(null) 시 0으로 처리된다. */
@Getter
@NoArgsConstructor
public class BulkDataCreateRequestDto {

    @Min(0) @Max(1000)
    private Integer accountCount;

    @Min(0) @Max(10000)
    private Integer vocaItemCount;

    @Min(0) @Max(200)
    private Integer vocaBookCount;

    // 단어장 하나에 연결할 단어 수 (생성/기존 단어 풀에서 랜덤 선택)
    @Min(0) @Max(200)
    private Integer itemsPerBook;

    @Builder
    public BulkDataCreateRequestDto(Integer accountCount, Integer vocaItemCount,
                                    Integer vocaBookCount, Integer itemsPerBook) {
        this.accountCount = accountCount;
        this.vocaItemCount = vocaItemCount;
        this.vocaBookCount = vocaBookCount;
        this.itemsPerBook = itemsPerBook;
    }

    public int accountCountOrZero() {
        return accountCount != null ? accountCount : 0;
    }

    public int vocaItemCountOrZero() {
        return vocaItemCount != null ? vocaItemCount : 0;
    }

    public int vocaBookCountOrZero() {
        return vocaBookCount != null ? vocaBookCount : 0;
    }

    public int itemsPerBookOrDefault() {
        return itemsPerBook != null ? itemsPerBook : 10;
    }
}
