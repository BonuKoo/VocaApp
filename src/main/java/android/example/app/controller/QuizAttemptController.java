package android.example.app.controller;

import android.example.app.dto.response.PageResponseDto;
import android.example.app.dto.response.QuizAttemptSummaryResponseDto;
import android.example.app.service.QuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 계정 단위 퀴즈 응시 이력 조회.
 * /api/quizzes/attempts 로 두면 GET /api/quizzes/{quizId} 경로와 충돌하므로 별도 리소스로 분리했다.
 */
@RestController
@RequestMapping("/api/quiz-attempts")
@RequiredArgsConstructor
public class QuizAttemptController {

    private final QuizService quizService;

    @GetMapping
    public ResponseEntity<PageResponseDto<QuizAttemptSummaryResponseDto>> getAccountAttempts(
            @RequestParam Long accountId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(quizService.getAccountAttempts(accountId, pageable));
    }
}
