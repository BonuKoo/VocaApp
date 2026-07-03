package android.example.app.controller;

import android.example.app.dto.request.BulkDataCreateRequestDto;
import android.example.app.dto.response.BulkDataResponseDto;
import android.example.app.service.BulkDataService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 개발용 더미 데이터 대량 생성 엔드포인트.
 * app.bulk-dummy-enabled=true 환경에서만 등록되며, 다른 API처럼 JWT 인증이 필요하다.
 */
@RestController
@ConditionalOnProperty(name = "app.bulk-dummy-enabled", havingValue = "true")
@RequestMapping("/api/dev/bulk-data")
@RequiredArgsConstructor
public class BulkDataController {

    private final BulkDataService bulkDataService;

    @PostMapping
    public ResponseEntity<BulkDataResponseDto> generate(@Valid @RequestBody BulkDataCreateRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bulkDataService.generate(requestDto));
    }
}
