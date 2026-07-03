package android.example.app.controller;

import android.example.app.dto.response.PageResponseDto;
import android.example.app.dto.response.WrongAnswerNoteResponseDto;
import android.example.app.service.WrongAnswerNoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wrong-notes")
@RequiredArgsConstructor
public class WrongAnswerNoteController {

    private final WrongAnswerNoteService wrongAnswerNoteService;

    @GetMapping
    public ResponseEntity<PageResponseDto<WrongAnswerNoteResponseDto>> getNotes(
            @RequestParam Long accountId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(wrongAnswerNoteService.getNotes(accountId, pageable));
    }

    @DeleteMapping("/{noteId}")
    public ResponseEntity<Void> resolveNote(@PathVariable Long noteId) {
        wrongAnswerNoteService.resolveNote(noteId);
        return ResponseEntity.noContent().build();
    }
}
