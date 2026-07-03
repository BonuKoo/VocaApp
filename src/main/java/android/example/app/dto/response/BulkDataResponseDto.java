package android.example.app.dto.response;

import lombok.Builder;
import lombok.Getter;

/** 더미 데이터 대량 생성 결과. 생성된 계정은 sampleAccountEmail + accountPassword로 로그인할 수 있다. */
@Getter
@Builder
public class BulkDataResponseDto {
    private final int createdAccounts;
    private final int createdVocaItems;
    private final int createdVocaBooks;
    private final int createdBookItems;
    private final String sampleAccountEmail; // 생성된 계정이 없으면 null
    private final String accountPassword;    // 생성된 계정 공통 비밀번호 (개발용)
    private final long elapsedMs;
}
