package android.example.app.dto.response;

import android.example.app.domain.study.StudyRecord;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class StudyRecordResponseDto {
    private final Long id;
    private final Long accountId;
    private final Long vocaItemId;
    private final String word;
    private final String meaning;
    private final String partOfSpeechDescription;
    private final int srsStage;
    private final int correctCount;
    private final int wrongCount;
    private final LocalDateTime lastStudiedAt;
    private final LocalDateTime nextReviewAt;

    public StudyRecordResponseDto(StudyRecord studyRecord) {
        this.id = studyRecord.getId();
        this.accountId = studyRecord.getAccount().getId();
        this.vocaItemId = studyRecord.getVocaItem().getId();
        this.word = studyRecord.getVocaItem().getWord();
        this.meaning = studyRecord.getVocaItem().getMeaning();
        this.partOfSpeechDescription = studyRecord.getVocaItem().getPartOfSpeech().getDescription();
        this.srsStage = studyRecord.getSrsStage();
        this.correctCount = studyRecord.getCorrectCount();
        this.wrongCount = studyRecord.getWrongCount();
        this.lastStudiedAt = studyRecord.getLastStudiedAt();
        this.nextReviewAt = studyRecord.getNextReviewAt();
    }
}
