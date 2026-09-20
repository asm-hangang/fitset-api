package com.fitset.ranking.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.ranking.domain.UserVolume;
import com.fitset.user.entity.UserProfileEntity;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutVolumeRankingResponseTest {

    private final UUID firstUserId = UUID.randomUUID();
    private final UUID secondUserId = UUID.randomUUID();

    private final List<UserVolume> volumes = List.of(
            new UserVolume(firstUserId, new BigDecimal("2160.00")),
            new UserVolume(secondUserId, new BigDecimal("1080.00")));

    private final List<UserProfileEntity> profiles = List.of(
            UserProfileFixture.profileEntity(firstUserId, "일등"),
            UserProfileFixture.profileEntity(secondUserId, "이등"));

    @Nested
    class 순위는_조회된_차례대로_순번을_매긴다 {

        @Test
        void 첫_페이지는_1위부터_시작한다() {
            List<WorkoutVolumeRankingResponse> ranks = WorkoutVolumeRankingResponse.ofAll(volumes, profiles, 1);

            assertThat(ranks).extracting(WorkoutVolumeRankingResponse::rank).containsExactly(1, 2);
            assertThat(ranks).extracting(WorkoutVolumeRankingResponse::nickname).containsExactly("일등", "이등");
        }

        @Test
        void 다음_페이지는_앞_페이지_다음_번호로_이어진다() {
            List<WorkoutVolumeRankingResponse> ranks = WorkoutVolumeRankingResponse.ofAll(volumes, profiles, 21);

            assertThat(ranks).extracting(WorkoutVolumeRankingResponse::rank).containsExactly(21, 22);
        }

        @Test
        void 볼륨이_같아도_순위를_묶지_않는다() {
            List<UserVolume> tied = List.of(
                    new UserVolume(firstUserId, new BigDecimal("1080.00")),
                    new UserVolume(secondUserId, new BigDecimal("1080.00")));

            assertThat(WorkoutVolumeRankingResponse.ofAll(tied, profiles, 1)).extracting(WorkoutVolumeRankingResponse::rank).containsExactly(1, 2);
        }

        @Test
        void 조회된_것이_없으면_빈_목록이다() {
            assertThat(WorkoutVolumeRankingResponse.ofAll(List.of(), List.of(), 1)).isEmpty();
        }
    }
}
