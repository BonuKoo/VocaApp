package android.example.app.controller;

import android.example.app.dto.request.QuizAttemptRequestDto;
import android.example.app.dto.request.QuizCreateRequestDto;
import android.example.app.dto.response.PageResponseDto;
import android.example.app.dto.response.QuizAttemptResultDto;
import android.example.app.dto.response.QuizAttemptSummaryResponseDto;
import android.example.app.dto.response.QuizResponseDto;
import android.example.app.dto.response.QuizSummaryResponseDto;
import android.example.app.service.QuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/quizzes")
@RequiredArgsConstructor
public class QuizController {

    private final QuizService quizService;

    @PostMapping
    public ResponseEntity<QuizResponseDto> createQuiz(@Valid @RequestBody QuizCreateRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(quizService.createQuiz(requestDto));
    }

    @GetMapping("/{quizId}")
    public ResponseEntity<QuizResponseDto> getQuiz(@PathVariable Long quizId) {
        return ResponseEntity.ok(quizService.getQuiz(quizId));
    }

    @GetMapping
    public ResponseEntity<PageResponseDto<QuizSummaryResponseDto>> searchQuizzes(
            @RequestParam(required = false) Long vocaBookId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(quizService.searchQuizzes(vocaBookId, pageable));
    }

    @PostMapping("/{quizId}/attempts")
    public ResponseEntity<QuizAttemptResultDto> submitAttempt(
            @PathVariable Long quizId,
            @Valid @RequestBody QuizAttemptRequestDto requestDto
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(quizService.submitAttempt(quizId, requestDto));
    }

    @GetMapping("/{quizId}/attempts")
    public ResponseEntity<PageResponseDto<QuizAttemptSummaryResponseDto>> getQuizAttempts(
            @PathVariable Long quizId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(quizService.getQuizAttempts(quizId, pageable));
    }

    @DeleteMapping("/{quizId}")
    public ResponseEntity<Void> deleteQuiz(@PathVariable Long quizId) {
        quizService.deleteQuiz(quizId);
        return ResponseEntity.noContent().build();
    }
}
