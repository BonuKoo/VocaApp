package android.example.app.controller;

import android.example.app.domain.book.BookType;
import android.example.app.dto.request.VocaBookCreateRequestDto;
import android.example.app.dto.request.VocaBookUpdateRequestDto;
import android.example.app.dto.response.PageResponseDto;
import android.example.app.dto.response.VocaBookResponseDto;
import android.example.app.service.VocaBookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/voca-books")
@RequiredArgsConstructor
public class VocaBookController {

    private final VocaBookService vocaBookService;

    @PostMapping
    public ResponseEntity<VocaBookResponseDto> createBook(@Valid @RequestBody VocaBookCreateRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vocaBookService.createBook(requestDto));
    }

    @GetMapping("/{vocaBookId}")
    public ResponseEntity<VocaBookResponseDto> getBook(@PathVariable Long vocaBookId) {
        return ResponseEntity.ok(vocaBookService.getBook(vocaBookId));
    }

    @GetMapping
    public ResponseEntity<PageResponseDto<VocaBookResponseDto>> searchBooks(
            @RequestParam(required = false) BookType bookType,
            @RequestParam(required = false) Long creatorId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(vocaBookService.searchBooks(bookType, creatorId, pageable));
    }

    @PutMapping("/{vocaBookId}")
    public ResponseEntity<VocaBookResponseDto> updateBook(
            @PathVariable Long vocaBookId,
            @Valid @RequestBody VocaBookUpdateRequestDto requestDto
    ) {
        return ResponseEntity.ok(vocaBookService.updateBook(vocaBookId, requestDto));
    }

    @DeleteMapping("/{vocaBookId}")
    public ResponseEntity<Void> deleteBook(@PathVariable Long vocaBookId) {
        vocaBookService.deleteBook(vocaBookId);
        return ResponseEntity.noContent().build();
    }
}