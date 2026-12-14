package com.fitset.core.ranking.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;

import com.fitset.core.ranking.cache.RedisRankingBoardCache;
import com.fitset.core.ranking.domain.RankingBoard;
import com.fitset.core.ranking.domain.RankingEntry;
import com.fitset.core.ranking.domain.UserDuration;
import com.fitset.core.ranking.domain.UserVolume;
import com.fitset.core.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("랭킹 보드 갱신 서비스")
class RankingBoardServiceTest {

    @Mock
    WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;

    @Mock
    WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;

    @Mock
    RedisRankingBoardCache redisRankingBoardCache;

    @Spy
    Clock clock = Clock.fixed(Instant.parse("2026-07-03T09:00:00Z"), ZoneOffset.UTC);

    @Spy
    SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

    @InjectMocks
    RankingBoardService rankingBoardService;

    private final UUID userId = UUID.randomUUID();

    @Nested
    @DisplayName("보드를 갱신하거나 다시 만들 때")
    class UpdateAndRebuildBoards {

        @Test
        @DisplayName("기록이 바뀌면 주간·월간 점수를 읽어 보드에 반영하고 볼륨은 소수 둘째 자리를 정수로 변환한다")
        void updatesBothBoardsForAllWindows() {
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(userId), any()))
                    .willReturn(new BigDecimal("1080.50"));
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(userId), any()))
                    .willReturn(3600L);

            rankingBoardService.updateUserRankings(userId);

            then(redisRankingBoardCache)
                    .should(times(2))
                    .save(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(userId), eq(108050L));
            then(redisRankingBoardCache)
                    .should(times(2))
                    .save(eq(RankingBoard.WORKOUT_DURATION), any(), eq(userId), eq(3600L));
        }

        @Test
        @DisplayName("기간 안 기록이 없으면 점수 없이 보드에 반영한다")
        void savesNullScoreWhenNoWorkout() {
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(userId), any()))
                    .willReturn(null);
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(userId), any()))
                    .willReturn(null);

            rankingBoardService.updateUserRankings(userId);

            then(redisRankingBoardCache)
                    .should(times(2))
                    .save(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(userId), eq(null));
        }

        @Test
        @DisplayName("보드를 다시 만들면 주간·월간 전체 집계를 엔트리로 변환해 보드에 덮어쓴다")
        void rebuildsBothBoardsForAllWindows() {
            given(workoutVolumeRankingQueryDslRepository.findAll(any()))
                    .willReturn(List.of(new UserVolume(userId, new BigDecimal("1080.50"))));
            given(workoutDurationRankingQueryDslRepository.findAll(any()))
                    .willReturn(List.of(new UserDuration(userId, 3600)));

            rankingBoardService.rebuildBoards();

            then(redisRankingBoardCache)
                    .should(times(2))
                    .replaceAll(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(List.of(new RankingEntry(userId, 108050L))));
            then(redisRankingBoardCache)
                    .should(times(2))
                    .replaceAll(eq(RankingBoard.WORKOUT_DURATION), any(), eq(List.of(new RankingEntry(userId, 3600L))));
        }
    }
}
