package android.example.app.service;

import android.example.app.domain.item.PartOfSpeech;
import android.example.app.domain.item.VocaItem;
import android.example.app.dto.request.VocaItemCreateRequestDto;
import android.example.app.dto.request.VocaItemUpdateRequestDto;
import android.example.app.dto.response.PageResponseDto;
import android.example.app.dto.response.VocaItemResponseDto;
import android.example.app.exception.VocaItemInUseException;
import android.example.app.exception.VocaItemNotFoundException;
import android.example.app.repository.VocaBookItemRepository;
import android.example.app.repository.VocaItemRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VocaItemService {

    private final VocaItemRepository vocaItemRepository;
    private final VocaBookItemRepository vocaBookItemRepository;


    @Transactional
    public VocaItemResponseDto createItem(VocaItemCreateRequestDto requestDto) {
        VocaItem vocaItem = vocaItemRepository.findByWord(requestDto.getWord())
                .orElseGet(() -> vocaItemRepository.save(
                        VocaItem.builder()
                                .word(requestDto.getWord())
                                .meaning(requestDto.getMeaning())
                                .partOfSpeech(requestDto.getPartOfSpeech())
                                .build()
                ));
        return new VocaItemResponseDto(vocaItem);
    }

    @Transactional
    public VocaItemResponseDto getItem(Long vocaItemId) {
        return new VocaItemResponseDto(findItemOrThrow(vocaItemId));
    }

    private VocaItem findItemOrThrow(Long vocaItemId) {
        return vocaItemRepository.findById(vocaItemId)
                .orElseThrow(() -> new VocaItemNotFoundException(vocaItemId));
    }

    @Transactional
    public VocaItemResponseDto updateItem(Long vocaItemId, VocaItemUpdateRequestDto requestDto) {
        VocaItem vocaItem = findItemOrThrow(vocaItemId);
        vocaItem.changeMeaning(requestDto.getMeaning());
        return new VocaItemResponseDto(vocaItem); // 영속 상태 -> flush 시 dirty checking 반영
    }

    @Transactional
    public void deleteItem(Long vocaItemId) {
        VocaItem vocaItem = findItemOrThrow(vocaItemId);
        if (vocaBookItemRepository.existsByVocaItem_Id(vocaItemId)) {
            throw new VocaItemInUseException(vocaItemId);
        }
        vocaItemRepository.delete(vocaItem);
    }

    @Transactional //(readOnly = true)
    public PageResponseDto<VocaItemResponseDto> searchItems(String keyword, PartOfSpeech partOfSpeech, Pageable pageable) {
        Page<VocaItem> result = vocaItemRepository.search(keyword, partOfSpeech, pageable);
        return new PageResponseDto<>(result, VocaItemResponseDto::new);
    }

}