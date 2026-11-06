package com.fitset.domain.ranking.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;

import com.fitset.domain.ranking.domain.RankingBoard;
import com.fitset.domain.ranking.domain.RankingEntry;
import com.fitset.domain.ranking.domain.UserDuration;
import com.fitset.domain.ranking.domain.UserVolume;
import com.fitset.domain.ranking.repository.RankingBoardRedisRepository;
import com.fitset.domain.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.domain.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.domain.training.workout.domain.WorkoutChangedEvent;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("랭킹 보드 서비스")
class RankingBoardServiceTest {

    @Mock WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
    @Mock WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;
    @Mock RankingBoardRedisRepository rankingBoardRedisRepository;
    @InjectMocks RankingBoardService rankingBoardService;

    private final UUID userId = UUID.randomUUID();

    @Nested
    @DisplayName("기록이 바뀌었을 때")
    class UpdateBoards {

        @Test
        @DisplayName("그 사용자의 주간·월간 볼륨과 운동 시간 합계를 다시 읽어 보드에 반영한다")
        void savesRecomputedTotals() {
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(userId), any())).willReturn(new BigDecimal("1080.50"));
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(userId), any())).willReturn(3600L);

            rankingBoardService.updateBoards(new WorkoutChangedEvent(userId));

            then(rankingBoardRedisRepository).should(times(2)).saveIfExists(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(userId), eq(108050L));
            then(rankingBoardRedisRepository).should(times(2)).saveIfExists(eq(RankingBoard.WORKOUT_DURATION), any(), eq(userId), eq(3600L));
        }

        @Test
        @DisplayName("남은 기록이 없으면 보드에서 뺀다")
        void removesWhenNoWorkoutLeft() {
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(userId), any())).willReturn(null);

            rankingBoardService.updateBoards(new WorkoutChangedEvent(userId));

            then(rankingBoardRedisRepository).should(times(2)).saveIfExists(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(userId), eq(null));
            then(rankingBoardRedisRepository).should(times(2)).saveIfExists(eq(RankingBoard.WORKOUT_DURATION), any(), eq(userId), eq(null));
        }
    }

    @Nested
    @DisplayName("보드를 다시 만들 때")
    class RebuildBoards {

        @Test
        @DisplayName("주간·월간 볼륨과 운동 시간 합계를 DB 에서 모아 통째로 바꾼다")
        void replacesBoardsOfCurrentWindows() {
            given(workoutVolumeRankingQueryDslRepository.findAll(any()))
                    .willReturn(List.of(new UserVolume(userId, new BigDecimal("1080.50"))));
            given(workoutDurationRankingQueryDslRepository.findAll(any()))
                    .willReturn(List.of(new UserDuration(userId, 3600)));

            rankingBoardService.rebuildBoards();

            then(rankingBoardRedisRepository).should(times(2))
                    .replaceAll(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(List.of(new RankingEntry(userId, 108050L))));
            then(rankingBoardRedisRepository).should(times(2))
                    .replaceAll(eq(RankingBoard.WORKOUT_DURATION), any(), eq(List.of(new RankingEntry(userId, 3600L))));
        }
    }
}
