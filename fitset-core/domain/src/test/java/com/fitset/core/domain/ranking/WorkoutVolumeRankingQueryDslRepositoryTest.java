package com.fitset.core.domain.ranking;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.common.dto.PaginationResponse;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.fixture.workout.WorkoutFixture;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class WorkoutVolumeRankingQueryDslRepositoryTest extends RepositoryTestSupport {

    // KST 2026-06-29(월) 00:00 ~ 2026-07-06(월) 00:00.
    private static final RankingWindow 칠월_첫째주 =
            new RankingWindow(Instant.parse("2026-06-28T15:00:00Z"), Instant.parse("2026-07-05T15:00:00Z"));

    // 동점 정렬을 확인하려면 userId 의 앞뒤가 정해져 있어야 한다.
    private static final UUID 앞선_아이디 = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID 뒤선_아이디 = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private static final BigDecimal 한_번의_볼륨 = new BigDecimal("1080.00");

    @Autowired
    WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;

    private Exercise bench;
    private Exercise pullUp;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
        pullUp = exerciseRepository.save(ExerciseFixture.pullUpEntity(bench.getEquipmentId()));
    }

    private void 운동을_남긴다(UUID userId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        workoutRepository.save(WorkoutFixture.benchWorkout(userId, bench.getId(), start, start.plusSeconds(3900)));
    }

    private void 맨몸_운동을_남긴다(UUID userId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        workoutRepository.save(WorkoutFixture.bodyweightWorkout(userId, pullUp, start, start.plusSeconds(3900)));
    }

    private PaginationResponse<UserVolume> 랭킹을_읽는다(int page, int limit) {
        return workoutVolumeRankingQueryDslRepository.findPage(칠월_첫째주, RankingAudience.everyone(), PageQuery.of(page, limit));
    }

    @Nested
    class 기간_안_볼륨으로_전체_사용자를_줄_세운다 {

        @Test
        void 사용자별로_접어_볼륨_내림차순으로_준다() {
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(뒤선_아이디, "2026-07-02T09:00:00Z");

            PaginationResponse<UserVolume> page = 랭킹을_읽는다(0, 20);

            assertThat(page.items()).extracting(UserVolume::userId).containsExactly(뒤선_아이디, 앞선_아이디);
            assertThat(page.items().getFirst().volume()).isEqualByComparingTo("2160.00");
            assertThat(page.items().getLast().volume()).isEqualByComparingTo(한_번의_볼륨);
        }

        @Test
        void 볼륨이_같으면_userId_가_앞선_사람이_먼저_온다() {
            운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");

            assertThat(랭킹을_읽는다(0, 20).items())
                    .extracting(UserVolume::userId)
                    .containsExactly(앞선_아이디, 뒤선_아이디);
        }

        @Test
        void 기록이_없으면_빈_목록이다() {
            assertThat(랭킹을_읽는다(0, 20).items()).isEmpty();
        }

        @Test
        void 맨몸_기록만_있으면_줄에_서지_않는다() {
            맨몸_운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");

            assertThat(랭킹을_읽는다(0, 20).items()).isEmpty();
        }
    }

    @Nested
    class 기간의_경계는_KST_로_끊는다 {

        @Test
        void UTC_로_일요일_밤이어도_KST_로_월요일이면_센다() {
            운동을_남긴다(앞선_아이디, "2026-06-28T15:30:00Z");

            assertThat(랭킹을_읽는다(0, 20).items()).hasSize(1);
        }

        @Test
        void KST_로_다음_주_월요일이면_세지_않는다() {
            운동을_남긴다(앞선_아이디, "2026-07-05T15:00:00Z");

            assertThat(랭킹을_읽는다(0, 20).items()).isEmpty();
        }
    }

    @Nested
    class 페이지를_나눠도_같은_사람이_두_번_나오지_않는다 {

        @Test
        void 다음_페이지가_남아_있으면_hasNext_가_참이다() {
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z");

            PaginationResponse<UserVolume> first = 랭킹을_읽는다(0, 1);
            PaginationResponse<UserVolume> second = 랭킹을_읽는다(1, 1);

            assertThat(first.hasNext()).isTrue();
            assertThat(first.items()).extracting(UserVolume::userId).containsExactly(앞선_아이디);
            assertThat(second.hasNext()).isFalse();
            assertThat(second.items()).extracting(UserVolume::userId).containsExactly(뒤선_아이디);
        }
    }

    @Nested
    class 내_순위를_세기_위해_내_볼륨과_앞선_사람을_센다 {

        @Test
        void 내_볼륨은_기간_안_기록을_접은_값이다() {
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(앞선_아이디, "2026-07-02T09:00:00Z");

            assertThat(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(앞선_아이디, 칠월_첫째주))
                    .isEqualByComparingTo("2160.00");
        }

        @Test
        void 기간_안_중량_기록이_없으면_null_이다() {
            맨몸_운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");

            assertThat(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(앞선_아이디, 칠월_첫째주)).isNull();
        }

        @Test
        void 참가자는_기간_안_중량_기록을_남긴_사람_수다() {
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(앞선_아이디, "2026-07-02T09:00:00Z");
            운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z");
            맨몸_운동을_남긴다(UUID.randomUUID(), "2026-06-30T09:00:00Z");

            assertThat(workoutVolumeRankingQueryDslRepository.countParticipants(칠월_첫째주, RankingAudience.everyone())).isEqualTo(2);
        }

        @Test
        void 볼륨이_더_큰_사람을_앞선_사람으로_센다() {
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(앞선_아이디, "2026-07-02T09:00:00Z");
            운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z");

            assertThat(workoutVolumeRankingQueryDslRepository.countAhead(뒤선_아이디, 한_번의_볼륨, 칠월_첫째주, RankingAudience.everyone())).isEqualTo(1);
            assertThat(workoutVolumeRankingQueryDslRepository.countAhead(앞선_아이디, new BigDecimal("2160.00"), 칠월_첫째주, RankingAudience.everyone())).isZero();
        }

        @Test
        void 동점이면_userId_가_앞선_사람만_앞선_사람으로_센다() {
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z");

            assertThat(workoutVolumeRankingQueryDslRepository.countAhead(뒤선_아이디, 한_번의_볼륨, 칠월_첫째주, RankingAudience.everyone())).isEqualTo(1);
            assertThat(workoutVolumeRankingQueryDslRepository.countAhead(앞선_아이디, 한_번의_볼륨, 칠월_첫째주, RankingAudience.everyone())).isZero();
        }
    }

    @Nested
    class 팔로잉_랭킹은_나와_팔로잉만_세고_지운_기록은_세지_않는다 {

        @Test
        void 고른_사람_밖과_지운_기록은_빠진다() {
            UUID followee = UUID.randomUUID();
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(followee, "2026-06-30T09:00:00Z");
            운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z");
            workoutRepository.getByIdAndDeletedAtIsNull(workoutRepository.save(WorkoutFixture.benchWorkout(followee, bench.getId(), Instant.parse("2026-07-01T09:00:00Z"), Instant.parse("2026-07-01T10:05:00Z"))).getId()).delete();
            RankingAudience audience = RankingAudience.followingOf(앞선_아이디, List.of(followee));

            assertThat(workoutVolumeRankingQueryDslRepository.findPage(칠월_첫째주, audience, PageQuery.of(0, 20)).items())
                    .extracting(UserVolume::userId)
                    .containsExactly(앞선_아이디, followee);
            assertThat(workoutVolumeRankingQueryDslRepository.countParticipants(칠월_첫째주, audience)).isEqualTo(2);
        }
    }
}
