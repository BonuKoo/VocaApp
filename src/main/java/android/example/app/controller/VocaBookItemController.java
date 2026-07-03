package android.example.app.controller;

import android.example.app.dto.request.VocaBookItemCreateRequestDto;
import android.example.app.dto.response.VocaBookItemResponseDto;
import android.example.app.service.VocaBookItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/voca-books/{vocaBookId}/items")
@RequiredArgsConstructor
public class VocaBookItemController {
    private final VocaBookItemService vocaBookItemService;

    @PostMapping
    public ResponseEntity<VocaBookItemResponseDto> addItem(
            @PathVariable Long vocaBookId,
            @Valid @RequestBody VocaBookItemCreateRequestDto requestDto
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(vocaBookItemService.addItemToBook(vocaBookId, requestDto));
    }

    @GetMapping
    public ResponseEntity<List<VocaBookItemResponseDto>> getItems(@PathVariable Long vocaBookId) {
        return ResponseEntity.ok(vocaBookItemService.getItemsByBook(vocaBookId));
    }

    @DeleteMapping("/{vocaBookItemId}")
    public ResponseEntity<Void> removeItem(
            @PathVariable Long vocaBookId,
            @PathVariable Long vocaBookItemId
    ) {
        vocaBookItemService.removeItemFromBook(vocaBookId, vocaBookItemId);
        return ResponseEntity.noContent().build();
    }
}
