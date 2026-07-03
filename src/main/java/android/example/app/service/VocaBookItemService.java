package android.example.app.service;

import android.example.app.domain.book.VocaBook;
import android.example.app.domain.bookitem.VocaBookItem;
import android.example.app.domain.item.VocaItem;
import android.example.app.dto.request.VocaBookItemCreateRequestDto;
import android.example.app.dto.response.VocaBookItemResponseDto;
import android.example.app.exception.DuplicateVocaItemException;
import android.example.app.exception.VocaBookItemNotFoundException;
import android.example.app.exception.VocaBookNotFoundException;
import android.example.app.exception.VocaItemNotFoundException;
import android.example.app.repository.VocaBookItemRepository;
import android.example.app.repository.VocaBookRepository;
import android.example.app.repository.VocaItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VocaBookItemService {

    private final VocaBookRepository vocaBookRepository;
    private final VocaItemRepository vocaItemRepository;
    private final VocaBookItemRepository vocaBookItemRepository;

    @Transactional
    public VocaBookItemResponseDto addItemToBook(Long vocaBookId, VocaBookItemCreateRequestDto requestDto) {
        VocaBook vocaBook = vocaBookRepository.findById(vocaBookId)
                .orElseThrow(() -> new VocaBookNotFoundException(vocaBookId));
        VocaItem vocaItem = vocaItemRepository.findById(requestDto.getVocaItemId())
                .orElseThrow(() -> new VocaItemNotFoundException(requestDto.getVocaItemId()));

        if (vocaBookItemRepository.existsByVocaBook_IdAndVocaItem_Id(vocaBookId, vocaItem.getId())) {
            throw new DuplicateVocaItemException(vocaItem.getWord(), vocaBookId);
        }

        VocaBookItem vocaBookItem = VocaBookItem.builder()
                .vocaBook(vocaBook)
                .vocaItem(vocaItem)
                .build();

        return new VocaBookItemResponseDto(vocaBookItemRepository.save(vocaBookItem));
    }

    @Transactional(readOnly = true)
    public List<VocaBookItemResponseDto> getItemsByBook(Long vocaBookId) {
        if (!vocaBookRepository.existsById(vocaBookId)) {
            throw new VocaBookNotFoundException(vocaBookId);
        }
        return vocaBookItemRepository.findAllByVocaBookIdWithVocaItem(vocaBookId).stream()
                .map(VocaBookItemResponseDto::new)
                .toList();
    }

    @Transactional
    public void removeItemFromBook(Long vocaBookId, Long vocaBookItemId) {
        VocaBookItem vocaBookItem = vocaBookItemRepository.findByIdAndVocaBook_Id(vocaBookItemId, vocaBookId)
                .orElseThrow(() -> new VocaBookItemNotFoundException(vocaBookItemId));
        vocaBookItemRepository.delete(vocaBookItem);
    }
}
