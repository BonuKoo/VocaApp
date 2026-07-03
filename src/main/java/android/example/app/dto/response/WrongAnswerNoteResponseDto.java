package android.example.app.dto.response;

import android.example.app.domain.wrongnote.WrongAnswerNote;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class WrongAnswerNoteResponseDto {
    private final Long id;
    private final Long accountId;
    private final Long vocaItemId;
    private final String word;
    private final String meaning;
    private final String partOfSpeechDescription;
    private final int wrongCount;
    private final LocalDateTime lastWrongAt;

    public WrongAnswerNoteResponseDto(WrongAnswerNote note) {
        this.id = note.getId();
        this.accountId = note.getAccount().getId();
        this.vocaItemId = note.getVocaItem().getId();
        this.word = note.getVocaItem().getWord();
        this.meaning = note.getVocaItem().getMeaning();
        this.partOfSpeechDescription = note.getVocaItem().getPartOfSpeech().getDescription();
        this.wrongCount = note.getWrongCount();
        this.lastWrongAt = note.getLastWrongAt();
    }
}
