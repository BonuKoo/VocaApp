package android.example.app.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/** 계정 단위 학습 통계. SRS 단계 분포는 0단계부터 최고 단계까지 빈 단계도 0으로 채워 내려준다. */
@Getter
@Builder
public class StudyStatsResponseDto {
    private final Long accountId;

    // SRS 학습 기록 기준
    private final long totalStudiedWords;
    private final long totalCorrectCount;
    private final long totalWrongCount;
    private final long dueCount;
    private final List<StageCountDto> stageDistribution;

    // 오답노트 기준
    private final long wrongNoteCount;

    // 퀴즈 응시 기준
    private final long quizAttemptCount;
    private final long quizTotalScore;
    private final long quizTotalQuestions;
    private final double quizAccuracy; // 0.0 ~ 1.0, 응시 기록이 없으면 0.0

    @Getter
    public static class StageCountDto {
        private final int srsStage;
        private final long count;

        public StageCountDto(int srsStage, long count) {
            this.srsStage = srsStage;
            this.count = count;
        }
    }
}
