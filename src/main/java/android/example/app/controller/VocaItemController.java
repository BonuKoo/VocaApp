package android.example.app.controller;


import android.example.app.domain.item.PartOfSpeech;
import android.example.app.dto.request.VocaItemCreateRequestDto;
import android.example.app.dto.request.VocaItemUpdateRequestDto;
import android.example.app.dto.response.PageResponseDto;
import android.example.app.dto.response.VocaItemResponseDto;
import android.example.app.service.VocaItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/voca-items")
@RequiredArgsConstructor
public class VocaItemController {

    private final VocaItemService vocaItemService;

    @PostMapping
    public ResponseEntity<VocaItemResponseDto> createItem(@Valid @RequestBody VocaItemCreateRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vocaItemService.createItem(requestDto));
    }

    @GetMapping("/{vocaItemId}")
    public ResponseEntity<VocaItemResponseDto> getItem(@PathVariable Long vocaItemId) {
        return ResponseEntity.ok(vocaItemService.getItem(vocaItemId));
    }

    @GetMapping
    public ResponseEntity<PageResponseDto<VocaItemResponseDto>> searchItems(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) PartOfSpeech partOfSpeech,
            Pageable pageable
    ) {
        return ResponseEntity.ok(vocaItemService.searchItems(keyword, partOfSpeech, pageable));
    }

    @PutMapping("/{vocaItemId}")
    public ResponseEntity<VocaItemResponseDto> updateItem(
            @PathVariable Long vocaItemId,
            @Valid @RequestBody VocaItemUpdateRequestDto requestDto
    ) {
        return ResponseEntity.ok(vocaItemService.updateItem(vocaItemId, requestDto));
    }

    @DeleteMapping("/{vocaItemId}")
    public ResponseEntity<Void> deleteItem(@PathVariable Long vocaItemId) {
        vocaItemService.deleteItem(vocaItemId);
        return ResponseEntity.noContent().build();
    }
}