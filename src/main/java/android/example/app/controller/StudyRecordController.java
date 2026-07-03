package android.example.app.controller;

import android.example.app.dto.request.StudyReviewRequestDto;
import android.example.app.dto.response.PageResponseDto;
import android.example.app.dto.response.StudyRecordResponseDto;
import android.example.app.dto.response.StudyStatsResponseDto;
import android.example.app.service.StudyRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/study")
@RequiredArgsConstructor
public class StudyRecordController {

    private final StudyRecordService studyRecordService;

    @PostMapping("/reviews")
    public ResponseEntity<StudyRecordResponseDto> review(@Valid @RequestBody StudyReviewRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.OK).body(studyRecordService.review(requestDto));
    }

    @GetMapping("/reviews/due")
    public ResponseEntity<PageResponseDto<StudyRecordResponseDto>> getDueRecords(
            @RequestParam Long accountId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(studyRecordService.getDueRecords(accountId, pageable));
    }

    @GetMapping("/stats")
    public ResponseEntity<StudyStatsResponseDto> getStats(@RequestParam Long accountId) {
        return ResponseEntity.ok(studyRecordService.getStats(accountId));
    }
}
